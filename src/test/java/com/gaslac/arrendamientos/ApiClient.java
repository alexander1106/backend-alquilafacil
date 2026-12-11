package com.gaslac.arrendamientos;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.List;
import java.util.Map;

import com.jayway.jsonpath.JsonPath;

/**
 * Cliente HTTP mínimo (JDK) para los tests de integración: llama a la API real
 * levantada en un puerto aleatorio, así se prueba también la seguridad y el CORS.
 */
final class ApiClient {

    /** Respuesta con atajos para leer el JSON. */
    record Res(int status, String body, Map<String, List<String>> headers) {

        <T> T json(String path) {
            return JsonPath.read(body, path);
        }

        long id() {
            return ((Number) JsonPath.read(body, "$.data.id")).longValue();
        }

        String message() {
            return JsonPath.read(body, "$.message");
        }

        String header(String name) {
            return headers.getOrDefault(name.toLowerCase(), List.of()).stream().findFirst().orElse(null);
        }

        /** Cuántos elementos de la lista data cumplen el filtro JsonPath (ej. "@.id == 5"). */
        int count(String filter) {
            List<?> found = JsonPath.read(body, "$.data[?(" + filter + ")]");
            return found.size();
        }

        int size() {
            return ((List<?>) JsonPath.read(body, "$.data")).size();
        }
    }

    private final HttpClient http = HttpClient.newHttpClient();

    private final String base;

    ApiClient(String base) {
        this.base = base;
    }

    Res get(String path, String token) {
        return send("GET", path, token, null, Map.of());
    }

    Res post(String path, String token, String json) {
        return send("POST", path, token, json, Map.of());
    }

    Res put(String path, String token, String json) {
        return send("PUT", path, token, json, Map.of());
    }

    Res delete(String path, String token) {
        return send("DELETE", path, token, null, Map.of());
    }

    Res send(String method, String path, String token, String json, Map<String, String> extraHeaders) {

        try {

            HttpRequest.Builder req = HttpRequest.newBuilder(URI.create(base + path))
                    .method(method, json == null ? BodyPublishers.noBody() : BodyPublishers.ofString(json));

            if (json != null) {
                req.header("Content-Type", "application/json");
            }

            if (token != null) {
                req.header("Authorization", "Bearer " + token);
            }

            extraHeaders.forEach(req::header);

            HttpResponse<String> res = http.send(req.build(), BodyHandlers.ofString());

            return new Res(res.statusCode(), res.body(), res.headers().map());

        } catch (Exception e) {

            throw new IllegalStateException("Falló la llamada " + method + " " + path, e);

        }
    }
}
