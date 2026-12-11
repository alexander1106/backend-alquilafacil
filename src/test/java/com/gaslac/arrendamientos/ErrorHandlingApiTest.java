package com.gaslac.arrendamientos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

import com.gaslac.arrendamientos.ApiClient.Res;

/** Todo error llega al cliente con la misma forma (ApiResponse) y sin detalles internos. */
class ErrorHandlingApiTest extends IntegrationTestBase {

    private void assertApiError(Res res, int status) {

        assertEquals(status, res.status());
        assertFalse(res.<Boolean>json("$.success"));
        assertEquals(status, ((Number) res.json("$.status")).intValue());
    }

    @Test
    void unJsonMalFormadoDa400ConApiResponse() {

        Res res = api.post("/api/pagos", loginDemo(), "{esto no es json");

        assertApiError(res, 400);
        assertEquals("Los datos enviados no son válidos. Revisa los campos e inténtalo de nuevo.", res.message());
    }

    @Test
    void unaFechaConFormatoInvalidoDa400() {

        Res res = api.post("/api/pagos", loginDemo(), "{\"inquilinoId\":1,\"periodo\":\"mañana\",\"monto\":10}");

        assertApiError(res, 400);
    }

    @Test
    void unParametroConTipoInvalidoDa400() {

        Res res = api.get("/api/pagos?propiedadId=abc", loginDemo());

        assertApiError(res, 400);
        assertEquals("El parámetro 'propiedadId' no es válido.", res.message());
    }

    @Test
    void unaRutaInexistenteDa404() {

        assertApiError(api.get("/api/no-existe", loginDemo()), 404);
    }

    @Test
    void unMetodoNoPermitidoDa405() {

        assertApiError(api.delete("/api/auth/me", loginDemo()), 405);
    }

    @Test
    void ningunErrorFiltraTrazasNiClasesInternas() {

        Res res = api.post("/api/pagos", loginDemo(), "{esto no es json");

        assertFalse(res.body().contains("Exception"));
        assertFalse(res.body().contains("com.gaslac"));
    }
}
