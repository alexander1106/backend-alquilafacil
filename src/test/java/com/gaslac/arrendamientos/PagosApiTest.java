package com.gaslac.arrendamientos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.gaslac.arrendamientos.ApiClient.Res;

class PagosApiTest extends IntegrationTestBase {

    private String json(long inquilinoId, LocalDate periodo, String extra) {
        return "{\"inquilinoId\":%d,\"periodo\":\"%s\",\"monto\":350%s}".formatted(inquilinoId, periodo, extra);
    }

    @Test
    void validaLosCamposObligatorios() {

        Escenario e = crearEscenario();

        Res sinInquilino = api.post("/api/pagos", e.token(), "{\"periodo\":\"2026-01-01\",\"monto\":10}");
        Res sinPeriodo = api.post("/api/pagos", e.token(), "{\"inquilinoId\":" + e.inquilinoId() + ",\"monto\":10}");
        Res montoCero = api.post("/api/pagos", e.token(), json(e.inquilinoId(), LocalDate.now(), "").replace("350", "0"));
        Res metodoMalo = api.post("/api/pagos", e.token(), json(e.inquilinoId(), LocalDate.now(), ",\"metodo\":\"BITCOIN\""));

        assertEquals(400, sinInquilino.status());
        assertEquals("El inquilino es obligatorio.", sinInquilino.message());
        assertEquals(400, sinPeriodo.status());
        assertEquals(400, montoCero.status());
        assertEquals("El monto debe ser mayor a 0.", montoCero.message());
        assertEquals(400, metodoMalo.status());
    }

    @Test
    void noPermiteDosPagosDelMismoInquilinoEnElMismoMes() {

        Escenario e = crearEscenario();
        LocalDate mes = LocalDate.now();

        assertEquals(201, api.post("/api/pagos", e.token(), json(e.inquilinoId(), mes, "")).status());

        // Cualquier día del mismo mes cuenta como el mismo periodo.
        Res repetido = api.post("/api/pagos", e.token(), json(e.inquilinoId(), mes.withDayOfMonth(15), ""));

        assertEquals(400, repetido.status());
        assertTrue(repetido.message().contains("ya tiene un pago"));
    }

    @Test
    void elPeriodoSeGuardaComoDia1YElVencimientoEsElDiaDePagoDelInquilino() {

        Escenario e = crearEscenario();

        Res res = api.post("/api/pagos", e.token(), json(e.inquilinoId(), LocalDate.of(2030, 3, 20), ""));

        assertEquals(201, res.status());
        assertEquals("2030-03-01", res.json("$.data.periodo"));
        assertEquals("2030-03-05", res.json("$.data.fechaVencimiento"));
        assertEquals("PENDIENTE", res.json("$.data.estado"));
        assertNull(res.json("$.data.metodo"));
    }

    @Test
    void marcarPagadoCompletaFechaYMetodoYRevertirLosLimpia() {

        Escenario e = crearEscenario();
        LocalDate mes = LocalDate.now().withDayOfMonth(1);
        long id = api.post("/api/pagos", e.token(), json(e.inquilinoId(), mes, "")).id();

        Res pagado = api.put("/api/pagos/" + id, e.token(), json(e.inquilinoId(), mes, ",\"estado\":\"PAGADO\""));

        assertEquals(200, pagado.status());
        assertEquals("PAGADO", pagado.json("$.data.estado"));
        assertEquals(LocalDate.now().toString(), pagado.json("$.data.fechaPago"));
        assertEquals("EFECTIVO", pagado.json("$.data.metodo"));

        Res yape = api.put("/api/pagos/" + id, e.token(),
                json(e.inquilinoId(), mes, ",\"estado\":\"PAGADO\",\"metodo\":\"yape\""));

        assertEquals("YAPE", yape.json("$.data.metodo"));

        Res revertido = api.put("/api/pagos/" + id, e.token(), json(e.inquilinoId(), mes, ",\"estado\":\"PENDIENTE\""));

        assertEquals("PENDIENTE", revertido.json("$.data.estado"));
        assertNull(revertido.json("$.data.fechaPago"));
        assertNull(revertido.json("$.data.metodo"));
    }

    @Test
    void unPendienteDeMesesAtrasSeMarcaVencidoYUnoFuturoNo() {

        Escenario e = crearEscenario();

        Res viejo = api.post("/api/pagos", e.token(), json(e.inquilinoId(), LocalDate.now().minusMonths(3), ""));
        Res futuro = api.post("/api/pagos", e.token(), json(e.inquilinoId(), LocalDate.now().plusMonths(3), ""));

        assertTrue(viejo.<Boolean>json("$.data.vencido"));
        assertFalse(futuro.<Boolean>json("$.data.vencido"));
    }

    @Test
    void elListadoSeFiltraPorEstado() {

        Escenario e = crearEscenario();
        LocalDate mes = LocalDate.now().withDayOfMonth(1);

        long pendiente = api.post("/api/pagos", e.token(), json(e.inquilinoId(), mes.minusMonths(1), "")).id();
        long pagado = api.post("/api/pagos", e.token(), json(e.inquilinoId(), mes, ",\"estado\":\"PAGADO\"")).id();

        Res soloPagados = api.get("/api/pagos?estado=PAGADO", e.token());

        assertEquals(1, soloPagados.count("@.id == " + pagado));
        assertEquals(0, soloPagados.count("@.id == " + pendiente));
        assertEquals(400, api.get("/api/pagos?estado=INVENTADO", e.token()).status());
    }
}
