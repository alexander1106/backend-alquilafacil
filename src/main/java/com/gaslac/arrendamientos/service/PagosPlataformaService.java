package com.gaslac.arrendamientos.service;

import com.gaslac.arrendamientos.dto.Listado;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import com.gaslac.arrendamientos.exception.ReglaNegocioException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gaslac.arrendamientos.dto.PagoPlataformaRequestDTO;
import com.gaslac.arrendamientos.dto.PagoPlataformaResponseDTO;
import com.gaslac.arrendamientos.entity.Pagos.EstadoPago;
import com.gaslac.arrendamientos.entity.Pagos.MetodoPago;
import com.gaslac.arrendamientos.entity.PagosPlataforma;
import com.gaslac.arrendamientos.entity.Usuarios;
import com.gaslac.arrendamientos.entity.Usuarios.EstadoPagoPlan;
import com.gaslac.arrendamientos.repository.PagosPlataformaRepository;
import com.gaslac.arrendamientos.repository.UsuariosRepository;
import com.gaslac.arrendamientos.security.Rol;

import lombok.RequiredArgsConstructor;

/**
 * CRUD de los cobros de suscripción de los propietarios a la plataforma.
 * Solo el SUPERADMIN llega aquí (lo exige SecurityConfig). Cada cambio deja
 * actualizado el estado de pago del plan del propietario.
 */
@Service
@RequiredArgsConstructor
public class PagosPlataformaService {

    private static final BigDecimal MONTO_MAXIMO = new BigDecimal("999999.99");

    /** Día del mes en que vence la mensualidad si no se indica otro. */
    static final int DIA_VENCIMIENTO = 5;

    private final PagosPlataformaRepository repository;

    private final UsuariosRepository usuariosRepository;


    /** Datos ya limpios y validados. Los null son "no enviado". */
    private record Datos(
            LocalDate periodo,
            BigDecimal monto,
            LocalDate fechaVencimiento,
            EstadoPago estado,
            LocalDate fechaPago,
            MetodoPago metodo,
            String notas
    ) {}





    @Transactional(readOnly = true)
    public Listado<PagoPlataformaResponseDTO> listar(
            Long propietarioId,
            String estado,
            Integer page,
            Integer size
    ){

        EstadoPago filtroEstado = null;

        if(estado != null && !estado.isBlank()){

            try {
                filtroEstado = EstadoPago.valueOf(estado.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new ReglaNegocioException("El estado debe ser PENDIENTE o PAGADO.");
            }

        }

        Specification<PagosPlataforma> filtro = Consultas.<PagosPlataforma>igual("propietario.id", propietarioId)
                .and(Consultas.igual("estado", filtroEstado));

        return Consultas.listar(repository, filtro, Sort.by(Sort.Order.desc("periodo"), Sort.Order.desc("id")), page, size,
                lista -> lista.stream().map(this::toDTO).toList());

    }





    @Transactional(readOnly = true)
    public PagoPlataformaResponseDTO obtener(Long id){

        Optional<PagosPlataforma> pago = repository.findById(id);

        if(pago.isEmpty()){

            throw new RecursoNoEncontradoException("Pago no encontrado.");

        }

        return toDTO(pago.get());

    }





    @Transactional
    public PagoPlataformaResponseDTO guardar(PagoPlataformaRequestDTO dto){

        if(dto.getPropietarioId() == null){

            throw new ReglaNegocioException("El propietario es obligatorio.");

        }

        Datos datos;

        try {

            datos = normalizar(dto);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }


        Optional<Usuarios> propietario = usuariosRepository.findByIdAndRol(dto.getPropietarioId(), Rol.ADMINISTRADOR);

        if(propietario.isEmpty()){

            throw new ReglaNegocioException("El propietario no existe.");

        }

        // Sin monto, se cobra el precio mensual de su plan.
        BigDecimal monto = datos.monto() != null ? datos.monto() : precioDelPlan(propietario.get());

        if(monto == null || monto.signum() <= 0){

            throw new ReglaNegocioException("El monto debe ser mayor a 0.");

        }

        if(repository.existsByPropietarioIdAndPeriodo(propietario.get().getId(), datos.periodo())){

            throw new ReglaNegocioException("Ese propietario ya tiene un cobro registrado para ese mes.");

        }


        PagosPlataforma pago = new PagosPlataforma();

        aplicar(pago, propietario.get(), datos, monto);

        PagosPlataforma guardado = repository.save(pago);

        sincronizarEstadoPlan(propietario.get());


        return toDTO(guardado);

    }





    @Transactional
    public PagoPlataformaResponseDTO actualizar(Long id, PagoPlataformaRequestDTO dto){

        Optional<PagosPlataforma> optional = repository.findById(id);

        if(optional.isEmpty()){

            throw new RecursoNoEncontradoException("Pago no encontrado.");

        }

        PagosPlataforma pago = optional.get();


        Datos datos;

        try {

            datos = normalizar(dto);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }


        // Si no se envía, se queda en el propietario actual.
        Usuarios propietario = pago.getPropietario();

        if(dto.getPropietarioId() != null && !dto.getPropietarioId().equals(propietario.getId())){

            Optional<Usuarios> nuevo = usuariosRepository.findByIdAndRol(dto.getPropietarioId(), Rol.ADMINISTRADOR);

            if(nuevo.isEmpty()){

                throw new ReglaNegocioException("El propietario no existe.");

            }

            propietario = nuevo.get();

        }

        if(repository.existsByPropietarioIdAndPeriodoAndIdNot(propietario.getId(), datos.periodo(), id)){

            throw new ReglaNegocioException("Ese propietario ya tiene un cobro registrado para ese mes.");

        }


        Usuarios anterior = pago.getPropietario();

        // Si no se envía monto, se conserva el actual.
        aplicar(pago, propietario, datos, datos.monto() != null ? datos.monto() : pago.getMonto());

        PagosPlataforma guardado = repository.save(pago);

        sincronizarEstadoPlan(propietario);

        if(!anterior.getId().equals(propietario.getId())){
            sincronizarEstadoPlan(anterior);
        }


        return toDTO(guardado);

    }





    @Transactional
    public void eliminar(Long id){

        Optional<PagosPlataforma> pago = repository.findById(id);

        if(pago.isEmpty()){

            throw new RecursoNoEncontradoException("Pago no encontrado.");

        }

        Usuarios propietario = pago.get().getPropietario();

        repository.deleteById(id);

        sincronizarEstadoPlan(propietario);

    }





    // ==================================================================
    // Auxiliares
    // ==================================================================

    private BigDecimal precioDelPlan(Usuarios propietario){

        return propietario.getPlan() != null ? propietario.getPlan().getPrecioMensual() : null;

    }



    /**
     * Pasa los datos validados al pago. PENDIENTE no lleva fecha ni método de
     * pago; PAGADO los completa con hoy y EFECTIVO si no se enviaron.
     */
    private void aplicar(PagosPlataforma pago, Usuarios propietario, Datos datos, BigDecimal monto){

        pago.setPropietario(propietario);
        pago.setPeriodo(datos.periodo());
        pago.setMonto(monto);
        pago.setNotas(datos.notas());

        pago.setFechaVencimiento(
                datos.fechaVencimiento() != null
                        ? datos.fechaVencimiento()
                        : datos.periodo().withDayOfMonth(Math.min(DIA_VENCIMIENTO, datos.periodo().lengthOfMonth()))
        );

        // Si no se envía, se conserva el estado actual (PENDIENTE en un cobro nuevo).
        if(datos.estado() != null){
            pago.setEstado(datos.estado());
        }

        if(pago.getEstado() == EstadoPago.PAGADO){

            pago.setFechaPago(
                    datos.fechaPago() != null ? datos.fechaPago()
                            : (pago.getFechaPago() != null ? pago.getFechaPago() : LocalDate.now())
            );

            pago.setMetodo(
                    datos.metodo() != null ? datos.metodo()
                            : (pago.getMetodo() != null ? pago.getMetodo() : MetodoPago.EFECTIVO)
            );

        } else {

            pago.setFechaPago(null);
            pago.setMetodo(null);

        }

    }



    /**
     * Deja el estado de pago del plan acorde a sus cobros: VENCIDO si tiene
     * alguno pendiente y vencido; si no, AL_DIA cuando ya pagó alguno. Sin
     * cobros no toca nada (sigue EN_PRUEBA o lo que tenga).
     */
    private void sincronizarEstadoPlan(Usuarios propietario){

        List<PagosPlataforma> cobros = repository.findAllByPropietarioId(propietario.getId());

        if(cobros.isEmpty()){
            return;
        }

        LocalDate hoy = LocalDate.now();

        boolean vencido = cobros.stream()
                .anyMatch(c -> c.getEstado() == EstadoPago.PENDIENTE && c.getFechaVencimiento().isBefore(hoy));

        boolean pagado = cobros.stream().anyMatch(c -> c.getEstado() == EstadoPago.PAGADO);

        if(vencido){

            propietario.setEstadoPagoPlan(EstadoPagoPlan.VENCIDO);

        } else if(pagado){

            propietario.setEstadoPagoPlan(EstadoPagoPlan.AL_DIA);

        } else {

            return;

        }

        usuariosRepository.save(propietario);

    }



    /**
     * Limpia y valida los campos. Lanza IllegalArgumentException con el
     * mensaje para el usuario si algo no es válido. El periodo es siempre
     * obligatorio; el monto es opcional pero, si llega, debe ser válido.
     */
    private Datos normalizar(PagoPlataformaRequestDTO dto){

        if(dto.getPeriodo() == null){
            throw new IllegalArgumentException("El mes a cobrar es obligatorio.");
        }

        LocalDate periodo = dto.getPeriodo().withDayOfMonth(1);


        BigDecimal monto = dto.getMonto();

        if(monto != null){

            if(monto.signum() <= 0){
                throw new IllegalArgumentException("El monto debe ser mayor a 0.");
            }

            if(monto.compareTo(MONTO_MAXIMO) > 0){
                throw new IllegalArgumentException("El monto no puede superar S/ 999,999.99.");
            }

            monto = monto.setScale(2, RoundingMode.HALF_UP);

        }


        EstadoPago estado = null;

        if(texto(dto.getEstado()) != null){

            try {

                estado = EstadoPago.valueOf(dto.getEstado().trim().toUpperCase());

            } catch (IllegalArgumentException e) {

                throw new IllegalArgumentException("El estado debe ser PENDIENTE o PAGADO.");

            }

        }


        MetodoPago metodo = null;

        if(texto(dto.getMetodo()) != null){

            try {

                metodo = MetodoPago.valueOf(dto.getMetodo().trim().toUpperCase());

            } catch (IllegalArgumentException e) {

                throw new IllegalArgumentException("El método debe ser EFECTIVO, TRANSFERENCIA, YAPE o PLIN.");

            }

        }


        String notas = texto(dto.getNotas());

        if(notas != null && notas.length() > 300){
            throw new IllegalArgumentException("Las notas no pueden superar los 300 caracteres.");
        }


        return new Datos(periodo, monto, dto.getFechaVencimiento(), estado, dto.getFechaPago(), metodo, notas);

    }



    /** Texto sin espacios en los extremos; null si está vacío. */
    private String texto(String valor){

        if(valor == null){
            return null;
        }

        String limpio = valor.trim();

        return limpio.isEmpty() ? null : limpio;

    }



    private PagoPlataformaResponseDTO toDTO(PagosPlataforma p){

        Usuarios u = p.getPropietario();

        return PagoPlataformaResponseDTO.builder()
                .id(p.getId())
                .propietarioId(u.getId())
                .propietarioNombre(u.getNombre())
                .planNombre(u.getPlan() != null ? u.getPlan().getNombre() : null)
                .periodo(p.getPeriodo())
                .monto(p.getMonto())
                .fechaVencimiento(p.getFechaVencimiento())
                .fechaPago(p.getFechaPago())
                .metodo(p.getMetodo() != null ? p.getMetodo().name() : null)
                .estado(p.getEstado().name())
                .vencido(p.getEstado() == EstadoPago.PENDIENTE
                        && p.getFechaVencimiento().isBefore(LocalDate.now()))
                .notas(p.getNotas())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();

    }


}
