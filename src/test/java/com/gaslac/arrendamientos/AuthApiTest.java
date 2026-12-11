package com.gaslac.arrendamientos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.gaslac.arrendamientos.ApiClient.Res;

class AuthApiTest extends IntegrationTestBase {

    private String loginJson(String usuario, String password) {
        return "{\"usuario\":\"" + usuario + "\",\"password\":\"" + password + "\"}";
    }

    private String cambio(String actual, String nueva) {
        return "{\"passwordActual\":\"" + actual + "\",\"passwordNueva\":\"" + nueva + "\"}";
    }

    @Test
    void loginDelSuperadminDevuelveTokenYRol() {

        Res res = api.post("/api/auth/login", null, loginJson(SUPER_USER, SUPER_PASS));

        assertEquals(200, res.status());
        assertEquals("SUPERADMIN", res.json("$.data.rol"));
        assertNotNull(res.json("$.data.token"));
    }

    @Test
    void passwordIncorrectaDa401ConMensajeGenerico() {

        Res res = api.post("/api/auth/login", null, loginJson(SUPER_USER, "incorrecta"));

        assertEquals(401, res.status());
        assertEquals("Usuario o contraseña incorrectos.", res.message());
    }

    @Test
    void tras5FallosSeguidosElLoginSeBloqueaConStatus429() {

        String intruso = unico("intruso");

        for (int i = 0; i < 5; i++) {
            assertEquals(401, api.post("/api/auth/login", null, loginJson(intruso, "x")).status());
        }

        Res bloqueado = api.post("/api/auth/login", null, loginJson(intruso, "x"));

        assertEquals(429, bloqueado.status());
        assertTrue(bloqueado.message().startsWith("Demasiados intentos fallidos"));
    }

    @Test
    void unLoginCorrectoReiniciaElContadorDeFallos() {

        String su = loginSuperadmin();
        String usuario = unico("dueno");
        crearPropietario(su, usuario, crearCiudad(su), crearPlan(su, 0, 1, 5));

        for (int ronda = 0; ronda < 2; ronda++) {

            for (int i = 0; i < 4; i++) {
                assertEquals(401, api.post("/api/auth/login", null, loginJson(usuario, "mala")).status());
            }

            assertEquals(200, api.post("/api/auth/login", null, loginJson(usuario, OWNER_PASS)).status());
        }
    }

    @Test
    void sinTokenOConTokenInvalidoLaApiDa401() {

        assertEquals(401, api.get("/api/pagos", null).status());
        assertEquals(401, api.get("/api/pagos", "token.que.no.sirve").status());
    }

    @Test
    void elBotonDemoEntraComoPropietarioDemo() {

        Res res = api.post("/api/auth/demo", null, "{}");

        assertEquals(200, res.status());
        assertEquals("ADMINISTRADOR", res.json("$.data.rol"));
        assertEquals("demo", res.json("$.data.usuario"));
    }

    @Test
    void laCuentaDemoNoPuedeCambiarSuPassword() {

        Res res = api.put("/api/auth/password", loginDemo(), cambio("x", "Nueva-Pass-123"));

        assertEquals(403, res.status());
    }

    @Test
    void cambiarLaPasswordValidaTodoYDejaSoloLaNuevaActiva() {

        String su = loginSuperadmin();
        String usuario = unico("dueno");
        crearPropietario(su, usuario, crearCiudad(su), crearPlan(su, 0, 1, 5));
        String token = login(usuario, OWNER_PASS);

        String nueva = "Nueva-Pass-456";

        assertEquals(400, api.put("/api/auth/password", token, cambio("incorrecta", nueva)).status());
        assertEquals(400, api.put("/api/auth/password", token, cambio(OWNER_PASS, "corta")).status());
        assertEquals(400, api.put("/api/auth/password", token, cambio(OWNER_PASS, OWNER_PASS)).status());
        assertEquals(400, api.put("/api/auth/password", token, cambio("", nueva)).status());

        assertEquals(200, api.put("/api/auth/password", token, cambio(OWNER_PASS, nueva)).status());

        assertEquals(401, api.post("/api/auth/login", null, loginJson(usuario, OWNER_PASS)).status());
        assertEquals(200, api.post("/api/auth/login", null, loginJson(usuario, nueva)).status());
    }

    @Test
    void meDevuelveLosDatosDeContactoDeLaCuenta() {

        Res res = api.get("/api/auth/me", loginDemo());

        assertEquals(200, res.status());
        assertEquals("demo@alquilafacil.com", res.json("$.data.email"));
        assertNotNull(res.json("$.data.planNombre"));
    }

    @Test
    void corsSoloPermiteElOrigenConfigurado() {

        Res ok = api.send("OPTIONS", "/api/pagos", null, null, Map.of(
                "Origin", "http://localhost:4200",
                "Access-Control-Request-Method", "GET",
                "Access-Control-Request-Headers", "authorization"));

        assertEquals(200, ok.status());
        assertEquals("http://localhost:4200", ok.header("Access-Control-Allow-Origin"));

        Res ajeno = api.send("OPTIONS", "/api/pagos", null, null, Map.of(
                "Origin", "http://sitio-malicioso.example.com",
                "Access-Control-Request-Method", "GET"));

        assertEquals(403, ajeno.status());
        assertNull(ajeno.header("Access-Control-Allow-Origin"));
    }
}
