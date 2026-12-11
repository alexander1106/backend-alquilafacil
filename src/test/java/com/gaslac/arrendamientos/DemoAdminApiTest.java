package com.gaslac.arrendamientos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.gaslac.arrendamientos.ApiClient.Res;

/** Estado y reinicio de la cuenta demo: solo el SUPERADMIN, y deja los datos de ejemplo intactos. */
class DemoAdminApiTest extends IntegrationTestBase {

    @Test
    void soloElSuperadminVeElEstadoYReiniciaLaDemo() {

        String demo = loginDemo();

        assertEquals(403, api.get("/api/demo", demo).status());
        assertEquals(403, api.post("/api/demo/reiniciar", demo, "{}").status());
        assertEquals(401, api.get("/api/demo", null).status());

        Res estado = api.get("/api/demo", loginSuperadmin());

        assertEquals(200, estado.status());
        assertTrue(estado.<Boolean>json("$.data.habilitada"));
        assertTrue(estado.<Boolean>json("$.data.creada"));
        assertEquals("demo", estado.json("$.data.usuario"));
    }

    @Test
    void laDemoDelSuperadminVeTodoPeroNoPuedeCambiarNada() {

        Res ingreso = api.post("/api/auth/demo/superadmin", null, "{}");
        assertEquals(200, ingreso.status());
        assertEquals("SUPERADMIN", ingreso.json("$.data.rol"));
        String token = ingreso.json("$.data.token");

        assertEquals(200, api.get("/api/propietarios", token).status());
        assertEquals(200, api.get("/api/demo", token).status());

        assertEquals(403, api.post("/api/demo/reiniciar", token, "{}").status());
        assertEquals(403, api.post("/api/ciudades", token, "{}").status());
        assertEquals(403, api.delete("/api/propietarios/1", token).status());
        assertEquals(403, api.put("/api/auth/password", token, "{}").status());

        // Volver a pulsar el botón con la sesión abierta sigue funcionando.
        assertEquals(200, api.post("/api/auth/demo/superadmin", token, "{}").status());
    }

    @Test
    void reiniciarBorraLoQueDejoUnVisitanteYRestauraLosDatosDeEjemplo() {

        String demo = loginDemo();
        String su = loginSuperadmin();

        // Fotografía de la demo recién creada (otros tests comparten la base y pueden haberla tocado).
        assertEquals(200, api.post("/api/demo/reiniciar", su, "{}").status());
        int pagos = api.get("/api/pagos", demo).size();
        int gastos = api.get("/api/gastos", demo).size();
        int tickets = api.get("/api/soporte", demo).size();
        assertTrue(pagos > 0 && gastos > 0 && tickets > 0, "La demo debería traer datos de ejemplo");

        // Un visitante la destroza: borra un pago y llena de basura los gastos.
        long primerPago = ((Number) api.get("/api/pagos", demo).json("$.data[0].id")).longValue();
        assertEquals(200, api.delete("/api/pagos/" + primerPago, demo).status());

        long propiedad = ((Number) api.get("/api/propiedades", demo).json("$.data[0].id")).longValue();
        long basura = api.post("/api/gastos", demo, """
                {"propiedadId":%d,"categoria":"otros","descripcion":"BASURA DE UN VISITANTE","monto":1,"fecha":"%s"}"""
                .formatted(propiedad, LocalDate.now())).id();

        assertEquals(pagos - 1, api.get("/api/pagos", demo).size());

        // El superadmin la reinicia.
        Res reinicio = api.post("/api/demo/reiniciar", su, "{}");

        assertEquals(200, reinicio.status());

        assertEquals(pagos, api.get("/api/pagos", demo).size());
        assertEquals(gastos, api.get("/api/gastos", demo).size());
        assertEquals(tickets, api.get("/api/soporte", demo).size());
        assertEquals(404, api.get("/api/gastos/" + basura, demo).status());
    }

    @Test
    void elCatalogoPublicoMuestraCuartosDeEjemploConFotos() {

        Res catalogo = api.get("/api/cuartos?q=universidad", null);

        assertEquals(200, catalogo.status());
        assertEquals(1, catalogo.size());
        assertTrue(catalogo.<String>json("$.data[0].portada").startsWith("https://images.unsplash.com/"));
    }
}
