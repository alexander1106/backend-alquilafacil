package com.gaslac.arrendamientos.tareas;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.gaslac.arrendamientos.entity.CargosGenerados;
import com.gaslac.arrendamientos.entity.Contratos;
import com.gaslac.arrendamientos.entity.Contratos.EstadoContrato;
import com.gaslac.arrendamientos.entity.Inquilinos;
import com.gaslac.arrendamientos.entity.Inquilinos.EstadoInquilino;
import com.gaslac.arrendamientos.entity.Pagos;
import com.gaslac.arrendamientos.entity.Pagos.EstadoPago;
import com.gaslac.arrendamientos.entity.RecordatoriosEnviados;
import com.gaslac.arrendamientos.entity.RecordatoriosEnviados.Tipo;
import com.gaslac.arrendamientos.entity.Usuarios;
import com.gaslac.arrendamientos.entity.Usuarios.EstadoCuenta;
import com.gaslac.arrendamientos.repository.CargosGeneradosRepository;
import com.gaslac.arrendamientos.repository.ContratosRepository;
import com.gaslac.arrendamientos.repository.InquilinosRepository;
import com.gaslac.arrendamientos.repository.PagosRepository;
import com.gaslac.arrendamientos.repository.RecordatoriosEnviadosRepository;

/**
 * Cobranza automática: genera el pago del mes de cada inquilino activo y envía los recordatorios.
 * Se puede ejecutar las veces que sea: lo ya hecho queda registrado y no se repite.
 */
@Service
public class CobranzaService {

    private static final Logger log = LoggerFactory.getLogger(CobranzaService.class);

    private final InquilinosRepository inquilinos;
    private final ContratosRepository contratos;
    private final PagosRepository pagos;
    private final CargosGeneradosRepository cargos;
    private final RecordatoriosEnviadosRepository enviados;
    private final List<Notificador> notificadores;
    private final TransactionTemplate transaccion;
    private final int diasAnticipacion;
    private final String usuarioDemo;

    public CobranzaService(
            InquilinosRepository inquilinos,
            ContratosRepository contratos,
            PagosRepository pagos,
            CargosGeneradosRepository cargos,
            RecordatoriosEnviadosRepository enviados,
            List<Notificador> notificadores,
            PlatformTransactionManager transactionManager,
            @Value("${app.tareas.dias-anticipacion}") int diasAnticipacion,
            @Value("${app.demo.usuario}") String usuarioDemo
    ) {
        this.inquilinos = inquilinos;
        this.contratos = contratos;
        this.pagos = pagos;
        this.cargos = cargos;
        this.enviados = enviados;
        this.notificadores = notificadores;
        this.transaccion = new TransactionTemplate(transactionManager);
        this.diasAnticipacion = diasAnticipacion;
        this.usuarioDemo = usuarioDemo;
    }

    /** Crea los pagos PENDIENTE del mes de "hoy" que falten. Devuelve cuántos creó. */
    public int generarPagosDelMes(LocalDate hoy) {

        LocalDate periodo = hoy.withDayOfMonth(1);

        return transaccion.execute(status -> {

            int creados = 0;

            for (Inquilinos i : inquilinos.findAllByEstado(EstadoInquilino.ACTIVO)) {

                if (!cuentaActiva(i)) {
                    continue;
                }

                LocalDate vence = periodo.withDayOfMonth(Math.min(i.getDiaPago(), periodo.lengthOfMonth()));

                // Quien ingresó después del día de pago de este mes empieza a pagar el siguiente.
                if (vence.isBefore(i.getFechaIngreso())) {
                    continue;
                }

                if (cargos.existsByInquilinoIdAndPeriodo(i.getId(), periodo)
                        || pagos.existsByInquilinoIdAndPeriodo(i.getId(), periodo)) {
                    continue;
                }

                Pagos pago = new Pagos();
                pago.setInquilino(i);
                pago.setPeriodo(periodo);
                pago.setMonto(renta(i));
                pago.setFechaVencimiento(vence);
                pagos.save(pago);

                cargos.save(new CargosGenerados(null, i.getId(), periodo, LocalDateTime.now()));
                creados++;
            }

            return creados;
        });
    }

    /** Envía los recordatorios que correspondan a "hoy" y aún no hayan salido. Devuelve cuántos envió. */
    public int enviarRecordatorios(LocalDate hoy) {

        int total = 0;

        for (Recordatorio r : pendientes(hoy)) {

            Notificador canal = notificadores.stream().filter(n -> n.puedeEnviar(r)).findFirst().orElse(null);

            if (canal == null) {
                continue;
            }

            try {

                canal.enviar(r);
                enviados.save(new RecordatoriosEnviados(null, r.pagoId(), r.tipo(), canal.canal(), LocalDateTime.now()));
                total++;

            } catch (RuntimeException e) {

                // No se registra: se reintenta en la próxima ejecución. Los demás siguen saliendo.
                log.warn("No se pudo enviar el recordatorio del pago {}: {}", r.pagoId(), e.getMessage());

            }
        }

        return total;
    }

    private List<Recordatorio> pendientes(LocalDate hoy) {

        return transaccion.execute(status -> {

            List<Recordatorio> lista = new ArrayList<>();
            LocalDate limite = hoy.plusDays(diasAnticipacion);

            for (Pagos p : pagos.findAllByEstadoAndFechaVencimientoLessThanEqual(EstadoPago.PENDIENTE, limite)) {

                Inquilinos i = p.getInquilino();
                Usuarios dueno = i.getHabitacion().getPropiedad().getPropietario();

                // La cuenta demo tiene inquilinos inventados: nunca se les escribe.
                if (!cuentaActiva(i) || dueno.getUsuario().equalsIgnoreCase(usuarioDemo)) {
                    continue;
                }

                Tipo tipo = p.getFechaVencimiento().isAfter(hoy) ? Tipo.ANTES
                        : p.getFechaVencimiento().isEqual(hoy) ? Tipo.HOY : Tipo.VENCIDO;

                if (enviados.existsByPagoIdAndTipo(p.getId(), tipo)) {
                    continue;
                }

                lista.add(new Recordatorio(p.getId(), tipo, i.getNombre(), i.getEmail(), i.getTelefono(),
                        dueno.getNombre(), i.getHabitacion().getPropiedad().getNombre(),
                        i.getHabitacion().getNumero(), p.getMonto(), p.getFechaVencimiento()));
            }

            return lista;
        });
    }

    private boolean cuentaActiva(Inquilinos i) {
        return i.getHabitacion().getPropiedad().getPropietario().getEstadoCuenta() == EstadoCuenta.activo;
    }

    /** La renta pactada en el contrato vigente; si no tiene, el precio de la habitación. */
    private BigDecimal renta(Inquilinos i) {
        return contratos.findFirstByInquilinoIdAndEstadoOrderByIdDesc(i.getId(), EstadoContrato.ACTIVO)
                .map(Contratos::getRentaMensual)
                .orElse(i.getHabitacion().getPrecioMensual());
    }
}
