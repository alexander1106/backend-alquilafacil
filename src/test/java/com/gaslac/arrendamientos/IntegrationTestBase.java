package com.gaslac.arrendamientos;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.test.context.ActiveProfiles;

import com.gaslac.arrendamientos.ApiClient.Res;

/**
 * Base de los tests de integración: levanta la app completa (H2 en memoria,
 * perfil "test") en un puerto aleatorio. El contexto se comparte entre clases,
 * por eso cada test crea sus datos con nombres únicos.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class IntegrationTestBase {

    static final String SUPER_USER = "superadmin";

    static final String SUPER_PASS = "Test-Admin-1234";

    static final String OWNER_PASS = "Owner-Pass-123";

    private static final AtomicInteger SECUENCIA = new AtomicInteger(100);

    @Value("${local.server.port}")
    int port;

    ApiClient api;

    @BeforeEach
    void iniciarCliente() {
        api = new ApiClient("http://localhost:" + port);
    }

    /** Un propietario con su token y una propiedad, habitación e inquilino listos. */
    record Escenario(String token, long propietarioId, long propiedadId, long habitacionId, long inquilinoId) {}

    static String unico(String prefijo) {
        return prefijo + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    String login(String usuario, String password) {

        Res res = api.post("/api/auth/login", null, """
                {"usuario":"%s","password":"%s"}""".formatted(usuario, password));

        if (res.status() != 200) {
            throw new IllegalStateException("No se pudo iniciar sesión como " + usuario + ": " + res.body());
        }

        return res.json("$.data.token");
    }

    String loginSuperadmin() {
        return login(SUPER_USER, SUPER_PASS);
    }

    String loginDemo() {
        return api.post("/api/auth/demo", null, "{}").json("$.data.token");
    }

    long crearCiudad(String superToken) {

        return api.post("/api/ciudades", superToken, """
                {"nombre":"%s","departamento":"San Martín","notas":null,"activo":true,"destacado":false}"""
                .formatted(unico("Ciudad"))).id();
    }

    long crearPlan(String superToken, double precio, int propiedades, int cuartos) {

        return api.post("/api/planes", superToken, """
                {"nombre":"%s","precioMensual":%s,"propiedadesLimite":%d,"cuartosLimite":%d,
                 "descripcion":null,"destacado":false,"beneficios":[],"activo":true}"""
                .formatted(unico("Plan"), precio, propiedades, cuartos)).id();
    }

    /** Crea un propietario (ADMINISTRADOR) y devuelve su id; su contraseña es {@link #OWNER_PASS}. */
    long crearPropietario(String superToken, String usuario, long ciudadId, long planId) {

        int n = SECUENCIA.incrementAndGet();

        Res res = api.post("/api/propietarios", superToken, """
                {"nombre":"Propietario %s","usuario":"%s","email":"%s@test.com","password":"%s",
                 "telefono":"9%08d","ciudadId":%d,"planId":%d}"""
                .formatted(usuario, usuario, usuario, OWNER_PASS, n, ciudadId, planId));

        if (res.status() != 201) {
            throw new IllegalStateException("No se pudo crear el propietario: " + res.body());
        }

        return res.id();
    }

    /** Propietario nuevo con propiedad, habitación e inquilino activo. */
    Escenario crearEscenario() {

        String su = loginSuperadmin();

        long ciudad = crearCiudad(su);
        long plan = crearPlan(su, 49, 5, 20);

        String usuario = unico("dueno");
        long propietarioId = crearPropietario(su, usuario, ciudad, plan);
        String token = login(usuario, OWNER_PASS);

        long propiedad = api.post("/api/propiedades", token, """
                {"nombre":"%s","direccion":"Jr. Prueba 123","ciudadId":%d,"numeroPisos":2}"""
                .formatted(unico("Casa"), ciudad)).id();

        long habitacion = api.post("/api/habitaciones", token, """
                {"propiedadId":%d,"numero":"101","tipo":"Individual","piso":1,"precioMensual":350,
                 "garantia":null,"estado":"DISPONIBLE","telefonoContacto":null,"descripcion":null,
                 "fotos":[],"servicios":[]}""".formatted(propiedad)).id();

        Res inq = api.post("/api/inquilinos", token, """
                {"nombre":"Inquilino Prueba","dni":"%08d","telefono":"9%08d","email":null,
                 "propiedadId":%d,"habitacionId":%d,"fechaIngreso":"%s","diaPago":5}"""
                .formatted(SECUENCIA.incrementAndGet(), SECUENCIA.incrementAndGet(), propiedad, habitacion, LocalDate.now()));

        if (inq.status() != 201) {
            throw new IllegalStateException("No se pudo crear el inquilino: " + inq.body());
        }

        return new Escenario(token, propietarioId, propiedad, habitacion, inq.id());
    }
}
