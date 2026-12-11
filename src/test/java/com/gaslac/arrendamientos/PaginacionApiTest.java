package com.gaslac.arrendamientos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.gaslac.arrendamientos.ApiClient.Res;

import jakarta.persistence.EntityManagerFactory;

class PaginacionApiTest extends IntegrationTestBase {

    @Autowired
    EntityManagerFactory entityManagerFactory;

    private void crearPagos(Escenario e, int cuantos) {
        for (int i = 0; i < cuantos; i++) {
            assertEquals(201, api.post("/api/pagos", e.token(), "{\"inquilinoId\":%d,\"periodo\":\"%s\",\"monto\":100}"
                    .formatted(e.inquilinoId(), LocalDate.of(2030, 1, 1).plusMonths(i))).status());
        }
    }

    @Test
    void sinPageNiSizeSeDevuelveTodoYSinDatosDePagina() {

        Escenario e = crearEscenario();
        crearPagos(e, 5);

        Res res = api.get("/api/pagos", e.token());

        assertEquals(5, res.size());
        assertTrue(!res.body().contains("\"pagina\""));
    }

    @Test
    void conSizeDevuelveUnaPaginaOrdenadaConLosTotales() {

        Escenario e = crearEscenario();
        crearPagos(e, 5);

        Res res = api.get("/api/pagos?page=1&size=2", e.token());

        assertEquals(2, res.size());
        assertEquals(1, res.<Integer>json("$.pagina.page"));
        assertEquals(5, res.<Integer>json("$.pagina.totalElementos"));
        assertEquals(3, res.<Integer>json("$.pagina.totalPaginas"));
        // Del más reciente al más antiguo: la página 1 trae marzo y febrero.
        assertEquals("2030-03-01", res.json("$.data[0].periodo"));
        assertEquals("2030-02-01", res.json("$.data[1].periodo"));
    }

    @Test
    void laPaginacionRespetaElDuenoYValidaLosLimites() {

        Escenario a = crearEscenario();
        Escenario b = crearEscenario();
        crearPagos(a, 3);

        assertEquals(0, api.get("/api/pagos?size=10", b.token()).<Integer>json("$.pagina.totalElementos"));
        assertEquals(400, api.get("/api/pagos?size=0", a.token()).status());
        assertEquals(400, api.get("/api/pagos?size=101", a.token()).status());
        assertEquals(400, api.get("/api/pagos?page=-1", a.token()).status());
    }

    /** El número de consultas SQL no debe crecer con el número de filas. */
    @Test
    void losListadosNoHacenUnaConsultaPorFila() {

        Escenario e = crearEscenario();
        crearPagos(e, 8);

        Statistics sql = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        sql.setStatisticsEnabled(true);

        for (String ruta : new String[] { "/api/pagos", "/api/inquilinos", "/api/contratos", "/api/gastos" }) {

            sql.clear();
            assertEquals(200, api.get(ruta, e.token()).status());

            // Usuario del token, listado y, en inquilinos, los contratos en bloque.
            assertTrue(sql.getPrepareStatementCount() <= 4, ruta + " hizo " + sql.getPrepareStatementCount());
        }

        sql.setStatisticsEnabled(false);
    }
}
