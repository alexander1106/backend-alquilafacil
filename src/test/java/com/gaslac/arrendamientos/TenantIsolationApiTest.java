package com.gaslac.arrendamientos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import com.gaslac.arrendamientos.ApiClient.Res;

/**
 * La regla más importante del producto: un propietario jamás ve ni toca los
 * datos de otro, y el SUPERADMIN ve todo.
 */
class TenantIsolationApiTest extends IntegrationTestBase {

    private String pago(long inquilinoId) {
        return "{\"inquilinoId\":%d,\"periodo\":\"%s\",\"monto\":350}".formatted(inquilinoId, LocalDate.now());
    }

    private String gasto(long propiedadId) {
        return "{\"propiedadId\":%d,\"categoria\":\"luz\",\"descripcion\":\"Recibo\",\"monto\":120.5,\"fecha\":\"%s\"}"
                .formatted(propiedadId, LocalDate.now());
    }

    @Test
    void unPropietarioNoVeNiModificaNiBorraLosPagosDeOtro() {

        Escenario a = crearEscenario();
        Escenario b = crearEscenario();

        long pagoA = api.post("/api/pagos", a.token(), pago(a.inquilinoId())).id();

        assertEquals(200, api.get("/api/pagos/" + pagoA, a.token()).status());

        assertEquals(404, api.get("/api/pagos/" + pagoA, b.token()).status());
        assertEquals(404, api.put("/api/pagos/" + pagoA, b.token(), pago(a.inquilinoId())).status());
        assertEquals(404, api.delete("/api/pagos/" + pagoA, b.token()).status());

        assertEquals(1, api.get("/api/pagos", a.token()).count("@.id == " + pagoA));
        assertEquals(0, api.get("/api/pagos", b.token()).count("@.id == " + pagoA));

        // Sigue existiendo para su dueño después de los intentos del otro.
        assertEquals(200, api.get("/api/pagos/" + pagoA, a.token()).status());
    }

    @Test
    void unPropietarioNoVeNiModificaNiBorraLosGastosDeOtro() {

        Escenario a = crearEscenario();
        Escenario b = crearEscenario();

        long gastoA = api.post("/api/gastos", a.token(), gasto(a.propiedadId())).id();

        assertEquals(404, api.get("/api/gastos/" + gastoA, b.token()).status());
        assertEquals(404, api.put("/api/gastos/" + gastoA, b.token(), gasto(a.propiedadId())).status());
        assertEquals(404, api.delete("/api/gastos/" + gastoA, b.token()).status());

        assertEquals(0, api.get("/api/gastos", b.token()).count("@.id == " + gastoA));
        assertEquals(1, api.get("/api/gastos", a.token()).count("@.id == " + gastoA));
    }

    @Test
    void nadieCuelgaPagosOGastosDeInquilinosOPropiedadesAjenas() {

        Escenario a = crearEscenario();
        Escenario b = crearEscenario();

        Res pagoAjeno = api.post("/api/pagos", b.token(), pago(a.inquilinoId()));
        Res gastoAjeno = api.post("/api/gastos", b.token(), gasto(a.propiedadId()));

        assertEquals(400, pagoAjeno.status());
        assertEquals("El inquilino no existe.", pagoAjeno.message());
        assertEquals(400, gastoAjeno.status());
        assertEquals("La propiedad no existe.", gastoAjeno.message());
    }

    @Test
    void elSuperadminVeLosDatosDeTodosLosPropietarios() {

        Escenario a = crearEscenario();
        long pagoA = api.post("/api/pagos", a.token(), pago(a.inquilinoId())).id();
        long gastoA = api.post("/api/gastos", a.token(), gasto(a.propiedadId())).id();

        String su = loginSuperadmin();

        assertEquals(200, api.get("/api/pagos/" + pagoA, su).status());
        assertEquals(200, api.get("/api/gastos/" + gastoA, su).status());
        assertEquals(1, api.get("/api/pagos", su).count("@.id == " + pagoA));
    }

    @Test
    void unInquilinoConPagosNoSePuedeEliminar() {

        Escenario a = crearEscenario();
        long pagoId = api.post("/api/pagos", a.token(), pago(a.inquilinoId())).id();

        Res bloqueado = api.delete("/api/inquilinos/" + a.inquilinoId(), a.token());

        assertEquals(409, bloqueado.status());
        assertTrue(bloqueado.message().contains("pagos registrados"));

        assertEquals(200, api.delete("/api/pagos/" + pagoId, a.token()).status());
        assertEquals(200, api.delete("/api/inquilinos/" + a.inquilinoId(), a.token()).status());
    }

    @Test
    void unaPropiedadConGastosNoSePuedeEliminar() {

        Escenario a = crearEscenario();
        long gastoId = api.post("/api/gastos", a.token(), gasto(a.propiedadId())).id();

        // Se retira lo que la ata (inquilino y habitación) para que solo el gasto la bloquee.
        assertEquals(200, api.delete("/api/inquilinos/" + a.inquilinoId(), a.token()).status());
        assertEquals(200, api.delete("/api/habitaciones/" + a.habitacionId(), a.token()).status());

        Res bloqueada = api.delete("/api/propiedades/" + a.propiedadId(), a.token());

        assertEquals(409, bloqueada.status());
        assertTrue(bloqueada.message().contains("gastos"));

        assertEquals(200, api.delete("/api/gastos/" + gastoId, a.token()).status());
        assertEquals(200, api.delete("/api/propiedades/" + a.propiedadId(), a.token()).status());
    }
}
