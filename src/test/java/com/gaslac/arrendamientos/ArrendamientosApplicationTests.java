package com.gaslac.arrendamientos;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Humo: la aplicación completa arranca con el perfil de test y responde. */
class ArrendamientosApplicationTests extends IntegrationTestBase {

    @Test
    void contextLoadsYElSuperadminPorDefectoPuedeEntrar() {

        assertEquals(200, api.post("/api/auth/login", null,
                "{\"usuario\":\"" + SUPER_USER + "\",\"password\":\"" + SUPER_PASS + "\"}").status());
    }

}
