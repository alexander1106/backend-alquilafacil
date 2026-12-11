package com.gaslac.arrendamientos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.gaslac.arrendamientos.ApiClient.Res;

/** Pagos de plataforma (solo SUPERADMIN) y soporte entre propietarios y la plataforma. */
class PlataformaYSoporteApiTest extends IntegrationTestBase {

    /** Propietario con plan de S/ 49; devuelve {id, token}. */
    private record Dueno(long id, String token) {}

    private Dueno crearDueno(String su, double precioPlan) {

        String usuario = unico("dueno");
        long id = crearPropietario(su, usuario, crearCiudad(su), crearPlan(su, precioPlan, 3, 10));

        return new Dueno(id, login(usuario, OWNER_PASS));
    }

    private String cobro(long propietarioId, LocalDate periodo, String extra) {
        return "{\"propietarioId\":%d,\"periodo\":\"%s\"%s}".formatted(propietarioId, periodo, extra);
    }

    private String estadoPlan(String su, long propietarioId) {
        return api.get("/api/propietarios/" + propietarioId, su).json("$.data.estadoPagoPlan");
    }

    // ---------- Pagos de plataforma ----------

    @Test
    void soloElSuperadminAccedeALosPagosDePlataforma() {

        String su = loginSuperadmin();
        Dueno d = crearDueno(su, 49);

        assertEquals(403, api.get("/api/pagos-plataforma", d.token()).status());
        assertEquals(403, api.post("/api/pagos-plataforma", d.token(), cobro(d.id(), LocalDate.now(), "")).status());
        assertEquals(401, api.get("/api/pagos-plataforma", null).status());
        assertEquals(200, api.get("/api/pagos-plataforma", su).status());
    }

    @Test
    void sinMontoSeCobraElPrecioDelPlanYVenceElDia5() {

        String su = loginSuperadmin();
        Dueno d = crearDueno(su, 49);

        Res res = api.post("/api/pagos-plataforma", su, cobro(d.id(), LocalDate.of(2031, 6, 18), ""));

        assertEquals(201, res.status());
        assertEquals(49.0, ((Number) res.json("$.data.monto")).doubleValue());
        assertEquals("2031-06-01", res.json("$.data.periodo"));
        assertEquals("2031-06-05", res.json("$.data.fechaVencimiento"));
        assertEquals("PENDIENTE", res.json("$.data.estado"));
    }

    @Test
    void validaPropietarioMesYDuplicados() {

        String su = loginSuperadmin();
        Dueno d = crearDueno(su, 49);
        LocalDate mes = LocalDate.of(2031, 7, 1);

        assertEquals(400, api.post("/api/pagos-plataforma", su, "{\"periodo\":\"2031-07-01\"}").status());
        assertEquals(400, api.post("/api/pagos-plataforma", su, "{\"propietarioId\":" + d.id() + "}").status());
        assertEquals(400, api.post("/api/pagos-plataforma", su, cobro(999999, mes, "")).status());
        assertEquals(400, api.post("/api/pagos-plataforma", su, cobro(d.id(), mes, ",\"monto\":-5")).status());

        assertEquals(201, api.post("/api/pagos-plataforma", su, cobro(d.id(), mes, "")).status());
        assertEquals(400, api.post("/api/pagos-plataforma", su, cobro(d.id(), mes, "")).status());
    }

    @Test
    void elEstadoDePagoDelPlanSigueALosCobros() {

        String su = loginSuperadmin();
        Dueno d = crearDueno(su, 49);

        assertTrue(estadoPlan(su, d.id()).equalsIgnoreCase("EN_PRUEBA"));

        // Un cobro pendiente de hace meses deja al propietario vencido.
        long id = api.post("/api/pagos-plataforma", su, cobro(d.id(), LocalDate.now().minusMonths(3), "")).id();
        assertTrue(estadoPlan(su, d.id()).equalsIgnoreCase("VENCIDO"));

        // Al pagarlo queda al día.
        Res pagado = api.put("/api/pagos-plataforma/" + id, su,
                cobro(d.id(), LocalDate.now().minusMonths(3), ",\"estado\":\"PAGADO\",\"metodo\":\"YAPE\""));
        assertEquals(200, pagado.status());
        assertEquals("YAPE", pagado.json("$.data.metodo"));
        assertTrue(estadoPlan(su, d.id()).equalsIgnoreCase("AL_DIA"));
    }

    @Test
    void unCobroSePuedeEliminarYUnPropietarioConCobrosNoSeBorra() {

        String su = loginSuperadmin();
        Dueno d = crearDueno(su, 49);

        long id = api.post("/api/pagos-plataforma", su, cobro(d.id(), LocalDate.now(), "")).id();

        Res bloqueado = api.delete("/api/propietarios/" + d.id(), su);

        assertEquals(409, bloqueado.status());
        assertTrue(bloqueado.message().contains("cobros de suscripción"));

        assertEquals(200, api.delete("/api/pagos-plataforma/" + id, su).status());
        assertEquals(404, api.get("/api/pagos-plataforma/" + id, su).status());
    }

    // ---------- Soporte ----------

    private String ticket(String asunto, String mensaje) {
        return "{\"asunto\":\"%s\",\"mensaje\":\"%s\"}".formatted(asunto, mensaje);
    }

    @Test
    void cadaPropietarioVeSoloSusTicketsYElSuperadminTodos() {

        String su = loginSuperadmin();
        Dueno a = crearDueno(su, 0);
        Dueno b = crearDueno(su, 0);

        Res creado = api.post("/api/soporte", a.token(), ticket("No me carga el reporte", "Sale en blanco"));

        assertEquals(201, creado.status());
        assertEquals("ABIERTO", creado.json("$.data.estado"));
        assertEquals("MEDIA", creado.json("$.data.prioridad"));
        long id = creado.id();

        assertEquals(1, api.get("/api/soporte", a.token()).count("@.id == " + id));
        assertEquals(0, api.get("/api/soporte", b.token()).count("@.id == " + id));
        assertEquals(1, api.get("/api/soporte", su).count("@.id == " + id));
    }

    @Test
    void validaAsuntoMensajeYPrioridad() {

        String su = loginSuperadmin();
        Dueno a = crearDueno(su, 0);

        assertEquals(400, api.post("/api/soporte", a.token(), ticket(" ", "hola")).status());
        assertEquals(400, api.post("/api/soporte", a.token(), ticket("Asunto", " ")).status());
        assertEquals(400, api.post("/api/soporte", a.token(), ticket("x".repeat(201), "hola")).status());
        assertEquals(400, api.post("/api/soporte", a.token(),
                "{\"asunto\":\"A\",\"mensaje\":\"B\",\"prioridad\":\"URGENTISIMA\"}").status());
    }

    @Test
    void soloElSuperadminResponde() {

        String su = loginSuperadmin();
        Dueno a = crearDueno(su, 0);
        long id = api.post("/api/soporte", a.token(), ticket("Duda de facturación", "¿Cómo pago?")).id();

        // El propietario no puede atender (ni el suyo).
        assertEquals(403, api.put("/api/soporte/" + id, a.token(), "{\"estado\":\"RESUELTO\"}").status());

        assertEquals(400, api.put("/api/soporte/" + id, su, "{}").status());
        assertEquals(400, api.put("/api/soporte/" + id, su, "{\"estado\":\"QUIZAS\"}").status());
        assertEquals(404, api.put("/api/soporte/999999", su, "{\"estado\":\"RESUELTO\"}").status());

        Res res = api.put("/api/soporte/" + id, su, "{\"respuesta\":\"Puedes pagar por Yape\",\"estado\":\"RESUELTO\"}");

        assertEquals(200, res.status());
        assertEquals("RESUELTO", res.json("$.data.estado"));
        assertNotNull(res.json("$.data.respondidoEn"));

        // El propietario ve la respuesta.
        Res suyo = api.get("/api/soporte?estado=RESUELTO", a.token());
        assertEquals(1, suyo.count("@.id == " + id + " && @.respuesta == 'Puedes pagar por Yape'"));
    }

    @Test
    void elSuperadminNoCreaTickets() {

        assertEquals(403, api.post("/api/soporte", loginSuperadmin(), ticket("Hola", "Mundo")).status());
    }

    @Test
    void unTicketNuevoNoTieneRespuesta() {

        String su = loginSuperadmin();
        Dueno a = crearDueno(su, 0);

        Res res = api.post("/api/soporte", a.token(), ticket("Consulta", "Texto"));

        assertNull(res.json("$.data.respuesta"));
        assertNull(res.json("$.data.respondidoEn"));
    }
}
