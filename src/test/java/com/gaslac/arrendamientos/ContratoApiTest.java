package com.gaslac.arrendamientos;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.gaslac.arrendamientos.ApiClient.Res;
import com.jayway.jsonpath.JsonPath;

/**
 * Contrato de la API: recorre éxitos y errores de cada recurso y compara código, mensaje y campos
 * de cada respuesta con los guardados en contrato-api.txt. Si un cambio es intencional, borra ese
 * archivo, vuelve a correr el test y revisa el diff antes de aceptarlo.
 */
class ContratoApiTest extends IntegrationTestBase {

    private static final Path ESPERADO = Path.of("src/test/resources/contrato-api.txt");

    private final List<String> lineas = new ArrayList<>();

    private Res ver(String paso, Res res) {

        StringBuilder linea = new StringBuilder(paso).append(" | ").append(res.status());

        if (res.body() != null && res.body().startsWith("{")) {
            Object mensaje = JsonPath.parse(res.body()).read("$.message", Object.class);
            linea.append(" | ").append(mensaje);
            try {
                Object data = JsonPath.read(res.body(), "$.data");
                if (data instanceof List<?> lista && !lista.isEmpty()) {
                    data = lista.get(0);
                }
                if (data instanceof Map<?, ?> mapa) {
                    linea.append(" | ").append(new TreeSet<>(mapa.keySet().stream().map(String::valueOf).toList()));
                }
            } catch (com.jayway.jsonpath.PathNotFoundException sinData) {
                // Respuestas sin "data" (errores): solo código y mensaje.
            }
        }

        lineas.add(linea.toString());
        return res;
    }

    @Test
    void laApiRespondeIgualQueSiempre() throws IOException {

        String su = loginSuperadmin();
        LocalDate hoy = LocalDate.now();

        ciudadesYPlanes(su);

        long ciudad = crearCiudad(su);
        long plan = crearPlan(su, 49, 2, 3);
        String usuario = unico("contrato");
        long propietario = propietarios(su, ciudad, plan, usuario);
        String token = login(usuario, OWNER_PASS);
        Escenario otro = crearEscenario();

        // ---------- Propiedades ----------
        String propiedadJson = "{\"nombre\":\"Casa %s\",\"direccion\":\"Jr. 1\",\"ciudadId\":%d,\"numeroPisos\":2}";
        String nombreCasa = unico("c");
        ver("propiedad sin nombre", api.post("/api/propiedades", token, "{\"direccion\":\"x\",\"ciudadId\":" + ciudad + ",\"numeroPisos\":1}"));
        ver("propiedad sin direccion", api.post("/api/propiedades", token, "{\"nombre\":\"x\",\"ciudadId\":" + ciudad + ",\"numeroPisos\":1}"));
        ver("propiedad sin ciudad", api.post("/api/propiedades", token, "{\"nombre\":\"x\",\"direccion\":\"y\",\"numeroPisos\":1}"));
        ver("propiedad sin pisos", api.post("/api/propiedades", token, "{\"nombre\":\"x\",\"direccion\":\"y\",\"ciudadId\":" + ciudad + "}"));
        ver("propiedad ciudad inexistente", api.post("/api/propiedades", token, propiedadJson.formatted("z", 999999)));
        long casa = ver("propiedad crear", api.post("/api/propiedades", token, propiedadJson.formatted(nombreCasa, ciudad))).id();
        ver("propiedad duplicada", api.post("/api/propiedades", token, propiedadJson.formatted(nombreCasa, ciudad)));
        ver("propiedad listar", api.get("/api/propiedades", token));
        ver("propiedad obtener", api.get("/api/propiedades/" + casa, token));
        ver("propiedad ajena", api.get("/api/propiedades/" + otro.propiedadId(), token));
        ver("propiedad actualizar", api.put("/api/propiedades/" + casa, token, propiedadJson.formatted(nombreCasa, ciudad)));
        ver("propiedad actualizar 404", api.put("/api/propiedades/999999", token, propiedadJson.formatted("q", ciudad)));

        // ---------- Habitaciones ----------
        String cuartoJson = "{\"propiedadId\":%d,\"numero\":\"%s\",\"tipo\":\"Individual\",\"piso\":%d,\"precioMensual\":%s,\"garantia\":null,\"estado\":\"%s\",\"fotos\":[],\"servicios\":[]}";
        ver("cuarto sin numero", api.post("/api/habitaciones", token, cuartoJson.formatted(casa, "", 1, "300", "DISPONIBLE")));
        ver("cuarto precio cero", api.post("/api/habitaciones", token, cuartoJson.formatted(casa, "1", 1, "0", "DISPONIBLE")));
        ver("cuarto piso fuera", api.post("/api/habitaciones", token, cuartoJson.formatted(casa, "1", 9, "300", "DISPONIBLE")));
        ver("cuarto estado malo", api.post("/api/habitaciones", token, cuartoJson.formatted(casa, "1", 1, "300", "ROTA")));
        ver("cuarto propiedad ajena", api.post("/api/habitaciones", token, cuartoJson.formatted(otro.propiedadId(), "1", 1, "300", "DISPONIBLE")));
        long h1 = ver("cuarto crear", api.post("/api/habitaciones", token, cuartoJson.formatted(casa, "101", 1, "300", "DISPONIBLE"))).id();
        ver("cuarto duplicado", api.post("/api/habitaciones", token, cuartoJson.formatted(casa, "101", 1, "300", "DISPONIBLE")));
        long h2 = ver("cuarto crear 2", api.post("/api/habitaciones", token, cuartoJson.formatted(casa, "102", 1, "320", "DISPONIBLE"))).id();
        long h3 = ver("cuarto crear 3", api.post("/api/habitaciones", token, cuartoJson.formatted(casa, "103", 1, "320", "DISPONIBLE"))).id();
        ver("cuarto limite plan", api.post("/api/habitaciones", token, cuartoJson.formatted(casa, "104", 1, "300", "DISPONIBLE")));
        ver("cuarto listar", api.get("/api/habitaciones", token));
        ver("cuarto obtener", api.get("/api/habitaciones/" + h1, token));
        ver("cuarto ajeno", api.get("/api/habitaciones/" + otro.habitacionId(), token));
        ver("cuarto actualizar", api.put("/api/habitaciones/" + h1, token, cuartoJson.formatted(casa, "101", 1, "350", "DISPONIBLE")));

        // ---------- Catálogo público ----------
        ver("catalogo listar", api.get("/api/cuartos", null));
        ver("catalogo filtros", api.get("/api/cuartos/filtros", null));
        ver("catalogo detalle", api.get("/api/cuartos/" + h1, null));
        ver("catalogo 404", api.get("/api/cuartos/999999", null));

        // ---------- Inquilinos ----------
        String inqJson = "{\"nombre\":\"%s\",\"dni\":\"%s\",\"telefono\":\"%s\",\"propiedadId\":%d,\"habitacionId\":%d,\"fechaIngreso\":\"%s\",\"diaPago\":%d}";
        ver("inquilino sin nombre", api.post("/api/inquilinos", token, inqJson.formatted("", "12345678", "987654321", casa, h1, hoy, 5)));
        ver("inquilino dni malo", api.post("/api/inquilinos", token, inqJson.formatted("A", "12", "987654321", casa, h1, hoy, 5)));
        ver("inquilino telefono malo", api.post("/api/inquilinos", token, inqJson.formatted("A", "12345678", "abc", casa, h1, hoy, 5)));
        ver("inquilino dia malo", api.post("/api/inquilinos", token, inqJson.formatted("A", "12345678", "987654321", casa, h1, hoy, 40)));
        ver("inquilino fecha mala", api.post("/api/inquilinos", token, inqJson.formatted("A", "12345678", "987654321", casa, h1, "ayer", 5)));
        ver("inquilino cuarto ajeno", api.post("/api/inquilinos", token, inqJson.formatted("A", "12345678", "987654321", casa, otro.habitacionId(), hoy, 5)));
        String conContratoMalo = inqJson.formatted("A", "12345678", "987654321", casa, h1, hoy, 5);
        ver("inquilino contrato malo", api.post("/api/inquilinos", token, conContratoMalo.replace("}", ",\"contrato\":{\"plazo\":\"NUNCA\",\"fechaInicio\":\"" + hoy + "\",\"rentaMensual\":300}}")));
        long inq = ver("inquilino crear", api.post("/api/inquilinos", token, inqJson.formatted("Ana", "12345678", "987654321", casa, h1, hoy, 5))).id();
        ver("inquilino cuarto ocupado", api.post("/api/inquilinos", token, inqJson.formatted("B", "87654321", "987654322", casa, h1, hoy, 5)));
        ver("inquilino dni repetido", api.post("/api/inquilinos", token, inqJson.formatted("B", "12345678", "987654322", casa, h2, hoy, 5)));
        ver("inquilino listar", api.get("/api/inquilinos", token));
        ver("inquilino listar estado malo", api.get("/api/inquilinos?estado=X", token));
        ver("inquilino obtener", api.get("/api/inquilinos/" + inq, token));
        ver("inquilino ajeno", api.get("/api/inquilinos/" + otro.inquilinoId(), token));
        ver("inquilino actualizar", api.put("/api/inquilinos/" + inq, token, inqJson.formatted("Ana B", "12345678", "987654321", casa, h2, hoy, 6)));

        // ---------- Contratos ----------
        String ctoJson = "{\"inquilinoId\":%d,\"plazo\":\"%s\",\"fechaInicio\":\"%s\",\"rentaMensual\":%s,\"depositoGarantia\":0}";
        ver("contrato sin inquilino", api.post("/api/contratos", token, "{\"plazo\":\"UN_ANIO\",\"fechaInicio\":\"" + hoy + "\",\"rentaMensual\":1}"));
        ver("contrato plazo malo", api.post("/api/contratos", token, ctoJson.formatted(inq, "X", hoy, "300")));
        ver("contrato fecha mala", api.post("/api/contratos", token, ctoJson.formatted(inq, "UN_ANIO", "ayer", "300")));
        ver("contrato inquilino ajeno", api.post("/api/contratos", token, ctoJson.formatted(otro.inquilinoId(), "UN_ANIO", hoy, "300")));
        long cto = ver("contrato crear", api.post("/api/contratos", token, ctoJson.formatted(inq, "UN_ANIO", hoy, "300"))).id();
        ver("contrato duplicado", api.post("/api/contratos", token, ctoJson.formatted(inq, "UN_ANIO", hoy, "300")));
        ver("contrato listar", api.get("/api/contratos", token));
        ver("contrato listar estado malo", api.get("/api/contratos?estado=X", token));
        ver("contrato obtener", api.get("/api/contratos/" + cto, token));
        ver("contrato 404", api.get("/api/contratos/999999", token));
        ver("contrato finalizar", api.put("/api/contratos/" + cto, token, ctoJson.formatted(inq, "UN_ANIO", hoy, "300").replace("}", ",\"estado\":\"FINALIZADO\"}")));

        // ---------- Mantenimiento ----------
        String tktJson = "{\"propiedadId\":%d,\"habitacionId\":%d,\"problema\":\"%s\",\"prioridad\":\"%s\"}";
        ver("ticket sin propiedad", api.post("/api/mantenimiento", token, "{\"habitacionId\":" + h1 + ",\"problema\":\"x\"}"));
        ver("ticket sin cuarto", api.post("/api/mantenimiento", token, "{\"propiedadId\":" + casa + ",\"problema\":\"x\"}"));
        ver("ticket sin problema", api.post("/api/mantenimiento", token, tktJson.formatted(casa, h1, " ", "ALTA")));
        ver("ticket prioridad mala", api.post("/api/mantenimiento", token, tktJson.formatted(casa, h1, "Fuga", "X")));
        ver("ticket cuarto ajeno", api.post("/api/mantenimiento", token, tktJson.formatted(casa, otro.habitacionId(), "Fuga", "ALTA")));
        long tkt = ver("ticket crear", api.post("/api/mantenimiento", token, tktJson.formatted(casa, h1, "Fuga", "ALTA"))).id();
        ver("ticket listar", api.get("/api/mantenimiento", token));
        ver("ticket filtro malo", api.get("/api/mantenimiento?estado=X", token));
        ver("ticket obtener", api.get("/api/mantenimiento/" + tkt, token));
        ver("ticket actualizar sin problema", api.put("/api/mantenimiento/" + tkt, token, "{\"estado\":\"RESUELTO\"}"));
        ver("ticket actualizar", api.put("/api/mantenimiento/" + tkt, token, "{\"problema\":\"Fuga\",\"estado\":\"RESUELTO\"}"));
        ver("ticket 404", api.get("/api/mantenimiento/999999", token));

        // ---------- Borrados con dependencias y retiro ----------
        ver("propiedad con cuartos", api.delete("/api/propiedades/" + casa, token));
        ver("cuarto con inquilino", api.delete("/api/habitaciones/" + h2, token));
        ver("inquilino con contratos", api.delete("/api/inquilinos/" + inq, token));
        ver("retiro fecha mala", api.post("/api/inquilinos/" + inq + "/retirar", token, "{\"fechaSalida\":\"nunca\"}"));
        ver("retiro", api.post("/api/inquilinos/" + inq + "/retirar", token, "{\"fechaSalida\":\"" + hoy + "\"}"));
        ver("retiro repetido", api.post("/api/inquilinos/" + inq + "/retirar", token, "{\"fechaSalida\":\"" + hoy + "\"}"));
        ver("contrato eliminar", api.delete("/api/contratos/" + cto, token));
        ver("inquilino eliminar", api.delete("/api/inquilinos/" + inq, token));
        ver("inquilino eliminar 404", api.delete("/api/inquilinos/" + inq, token));
        ver("cuarto con tickets", api.delete("/api/habitaciones/" + h1, token));
        ver("ticket eliminar", api.delete("/api/mantenimiento/" + tkt, token));
        ver("cuarto eliminar", api.delete("/api/habitaciones/" + h3, token));
        ver("cuarto eliminar 404", api.delete("/api/habitaciones/" + h3, token));
        api.delete("/api/habitaciones/" + h1, token);
        api.delete("/api/habitaciones/" + h2, token);
        ver("propiedad eliminar", api.delete("/api/propiedades/" + casa, token));
        ver("propiedad eliminar 404", api.delete("/api/propiedades/" + casa, token));

        // ---------- Cierre: catálogos en uso y propietario ----------
        ver("ciudad en uso", api.delete("/api/ciudades/" + ciudad, su));
        ver("plan en uso", api.delete("/api/planes/" + plan, su));
        ver("propietario eliminar", api.delete("/api/propietarios/" + propietario, su));
        ver("propietario eliminar 404", api.delete("/api/propietarios/" + propietario, su));
        ver("owner en catalogos", api.post("/api/ciudades", otro.token(), "{\"nombre\":\"x\"}"));

        String actual = String.join("\n", lineas) + "\n";

        // Se deja en target/ para poder compararlo con un diff cuando falla.
        Files.writeString(Path.of("target/contrato-api.actual.txt"), actual, StandardCharsets.UTF_8);

        if (!Files.exists(ESPERADO)) {
            Files.writeString(ESPERADO, actual, StandardCharsets.UTF_8);
        }

        assertEquals(Files.readString(ESPERADO, StandardCharsets.UTF_8).replace("\r\n", "\n"), actual);
    }

    private void ciudadesYPlanes(String su) {

        String nombre = unico("Ciu");
        String ciudadJson = "{\"nombre\":\"%s\",\"departamento\":\"%s\",\"activo\":true,\"destacado\":false}";
        ver("ciudad sin nombre", api.post("/api/ciudades", su, ciudadJson.formatted("", "x")));
        ver("ciudad sin departamento", api.post("/api/ciudades", su, ciudadJson.formatted(unico("c"), "")));
        long id = ver("ciudad crear", api.post("/api/ciudades", su, ciudadJson.formatted(nombre, "SM"))).id();
        ver("ciudad duplicada", api.post("/api/ciudades", su, ciudadJson.formatted(nombre, "SM")));
        ver("ciudad obtener", api.get("/api/ciudades/" + id, su));
        ver("ciudad 404", api.get("/api/ciudades/999999", su));
        ver("ciudad actualizar", api.put("/api/ciudades/" + id, su, ciudadJson.formatted(nombre, "L")));
        ver("ciudad eliminar", api.delete("/api/ciudades/" + id, su));
        ver("ciudad eliminar 404", api.delete("/api/ciudades/" + id, su));

        String plan = unico("Pl");
        String planJson = "{\"nombre\":\"%s\",\"precioMensual\":%s,\"propiedadesLimite\":%d,\"cuartosLimite\":%d,\"beneficios\":[],\"activo\":true,\"destacado\":false}";
        ver("plan sin nombre", api.post("/api/planes", su, planJson.formatted("", "1", 1, 1)));
        ver("plan precio negativo", api.post("/api/planes", su, planJson.formatted(unico("p"), "-1", 1, 1)));
        ver("plan limite cero", api.post("/api/planes", su, planJson.formatted(unico("p"), "1", 0, 1)));
        long planId = ver("plan crear", api.post("/api/planes", su, planJson.formatted(plan, "10", 1, 5))).id();
        ver("plan duplicado", api.post("/api/planes", su, planJson.formatted(plan, "10", 1, 5)));
        ver("plan listar", api.get("/api/planes", su));
        ver("plan obtener", api.get("/api/planes/" + planId, su));
        ver("plan actualizar", api.put("/api/planes/" + planId, su, planJson.formatted(plan, "12", 1, 5)));
        ver("plan eliminar", api.delete("/api/planes/" + planId, su));
        ver("plan eliminar 404", api.delete("/api/planes/" + planId, su));
    }

    private long propietarios(String su, long ciudad, long plan, String usuario) {

        String json = "{\"nombre\":\"%s\",\"usuario\":\"%s\",\"email\":\"%s\",\"password\":\"%s\",\"telefono\":\"%s\",\"ciudadId\":%d,\"planId\":%d}";
        String telefono = "955" + String.format("%06d", (int) (Math.random() * 999999));
        String correo = usuario + "@t.com";

        ver("propietario sin nombre", api.post("/api/propietarios", su, json.formatted("", usuario, correo, OWNER_PASS, telefono, ciudad, plan)));
        ver("propietario sin password", api.post("/api/propietarios", su, json.formatted("P", usuario, correo, "", telefono, ciudad, plan)));
        ver("propietario ciudad mala", api.post("/api/propietarios", su, json.formatted("P", usuario, correo, OWNER_PASS, telefono, 999999, plan)));
        ver("propietario plan malo", api.post("/api/propietarios", su, json.formatted("P", usuario, correo, OWNER_PASS, telefono, ciudad, 999999)));
        long id = ver("propietario crear", api.post("/api/propietarios", su, json.formatted("P", usuario, correo, OWNER_PASS, telefono, ciudad, plan))).id();
        ver("propietario usuario repetido", api.post("/api/propietarios", su, json.formatted("P", usuario, "otro" + correo, OWNER_PASS, "944000111", ciudad, plan)));
        ver("propietario email repetido", api.post("/api/propietarios", su, json.formatted("P", usuario + "x", correo, OWNER_PASS, "944000112", ciudad, plan)));
        ver("propietario telefono repetido", api.post("/api/propietarios", su, json.formatted("P", usuario + "y", "y" + correo, OWNER_PASS, telefono, ciudad, plan)));
        ver("propietario obtener", api.get("/api/propietarios/" + id, su));
        ver("propietario 404", api.get("/api/propietarios/999999", su));
        ver("propietario actualizar", api.put("/api/propietarios/" + id, su, json.formatted("P2", usuario, correo, "", telefono, ciudad, plan)));
        return id;
    }
}
