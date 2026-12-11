package com.gaslac.arrendamientos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;

import com.gaslac.arrendamientos.entity.RecordatoriosEnviados.Tipo;
import com.gaslac.arrendamientos.repository.CargosGeneradosRepository;
import com.gaslac.arrendamientos.repository.ContratosRepository;
import com.gaslac.arrendamientos.repository.InquilinosRepository;
import com.gaslac.arrendamientos.repository.PagosRepository;
import com.gaslac.arrendamientos.repository.RecordatoriosEnviadosRepository;
import com.gaslac.arrendamientos.tareas.CobranzaService;
import com.gaslac.arrendamientos.tareas.Notificador;
import com.gaslac.arrendamientos.tareas.Recordatorio;

/** La cobranza se prueba con fechas fijas del futuro y un canal de envío falso. */
class CobranzaTest extends IntegrationTestBase {

    @Autowired InquilinosRepository inquilinos;
    @Autowired ContratosRepository contratos;
    @Autowired PagosRepository pagos;
    @Autowired CargosGeneradosRepository cargos;
    @Autowired RecordatoriosEnviadosRepository enviados;
    @Autowired PlatformTransactionManager transactionManager;

    /** Canal falso: guarda lo enviado y puede simular que el servidor de correo está caído. */
    private static final class CanalFalso implements Notificador {

        final List<Recordatorio> enviados = new ArrayList<>();
        boolean caido;

        @Override
        public String canal() {
            return "PRUEBA";
        }

        @Override
        public boolean puedeEnviar(Recordatorio r) {
            return r.correo() != null;
        }

        @Override
        public void enviar(Recordatorio r) {
            if (caido) {
                throw new IllegalStateException("servidor caído");
            }
            enviados.add(r);
        }

        List<Tipo> tiposPara(String correo) {
            return enviados.stream().filter(r -> correo.equals(r.correo())).map(Recordatorio::tipo).toList();
        }
    }

    private final CanalFalso canal = new CanalFalso();

    private CobranzaService cobranza() {
        return new CobranzaService(inquilinos, contratos, pagos, cargos, enviados, List.of(canal),
                transactionManager, 3, "demo");
    }

    private String ponerCorreo(Escenario e) {

        String correo = unico("inq") + "@test.com";

        assertEquals(200, api.put("/api/inquilinos/" + e.inquilinoId(), e.token(), """
                {"nombre":"Inquilino Prueba","dni":"11223344","telefono":"987654321","email":"%s",
                 "propiedadId":%d,"habitacionId":%d,"fechaIngreso":"%s","diaPago":5}"""
                .formatted(correo, e.propiedadId(), e.habitacionId(), LocalDate.now())).status());

        return correo;
    }

    private int pagosDe(Escenario e) {
        return api.get("/api/pagos?inquilinoId=" + e.inquilinoId(), e.token()).size();
    }

    @Test
    void generaElPagoDelMesUnaSolaVezConLaRentaYElDiaDePago() {

        Escenario e = crearEscenario();

        cobranza().generarPagosDelMes(LocalDate.of(2035, 3, 1));
        cobranza().generarPagosDelMes(LocalDate.of(2035, 3, 2));

        var res = api.get("/api/pagos?inquilinoId=" + e.inquilinoId(), e.token());

        assertEquals(1, res.size());
        assertEquals("2035-03-05", res.json("$.data[0].fechaVencimiento"));
        assertEquals("PENDIENTE", res.json("$.data[0].estado"));
        assertEquals(350.0, ((Number) res.json("$.data[0].monto")).doubleValue());
    }

    @Test
    void unPagoGeneradoQueElPropietarioBorraNoReaparece() {

        Escenario e = crearEscenario();
        cobranza().generarPagosDelMes(LocalDate.of(2035, 4, 1));

        long id = ((Number) api.get("/api/pagos?inquilinoId=" + e.inquilinoId(), e.token()).json("$.data[0].id")).longValue();
        assertEquals(200, api.delete("/api/pagos/" + id, e.token()).status());

        cobranza().generarPagosDelMes(LocalDate.of(2035, 4, 2));

        assertEquals(0, pagosDe(e));
    }

    @Test
    void noCobraMesesAnterioresAlIngreso() {

        Escenario e = crearEscenario(); // ingresa hoy

        cobranza().generarPagosDelMes(LocalDate.now().minusMonths(2));

        assertEquals(0, pagosDe(e));
    }

    @Test
    void enviaCadaRecordatorioUnaSolaVezSegunLaFecha() {

        Escenario e = crearEscenario();
        String correo = ponerCorreo(e);
        cobranza().generarPagosDelMes(LocalDate.of(2035, 5, 1)); // vence el 5

        cobranza().enviarRecordatorios(LocalDate.of(2035, 5, 1)); // falta más de lo anticipado
        assertTrue(canal.tiposPara(correo).isEmpty());

        for (int dia : new int[] { 2, 3, 5, 5, 6, 9 }) {
            cobranza().enviarRecordatorios(LocalDate.of(2035, 5, dia));
        }

        assertEquals(List.of(Tipo.ANTES, Tipo.HOY, Tipo.VENCIDO), canal.tiposPara(correo));
    }

    @Test
    void siElEnvioFallaSeReintentaDespues() {

        Escenario e = crearEscenario();
        String correo = ponerCorreo(e);
        cobranza().generarPagosDelMes(LocalDate.of(2035, 6, 1));

        canal.caido = true;
        cobranza().enviarRecordatorios(LocalDate.of(2035, 6, 5));
        canal.caido = false;
        cobranza().enviarRecordatorios(LocalDate.of(2035, 6, 5));

        assertEquals(List.of(Tipo.HOY), canal.tiposPara(correo));
    }

    @Test
    void soloElSuperadminPuedeLanzarLaCobranza() {

        assertEquals(403, api.post("/api/tareas/cobranza", loginDemo(), "{}").status());
        assertEquals(401, api.post("/api/tareas/cobranza", null, "{}").status());
        assertEquals(200, api.post("/api/tareas/cobranza", loginSuperadmin(), "{}").status());
    }
}
