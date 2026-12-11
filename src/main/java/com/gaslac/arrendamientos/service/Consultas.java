package com.gaslac.arrendamientos.service;

import java.util.List;
import java.util.function.Function;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.gaslac.arrendamientos.dto.Listado;
import com.gaslac.arrendamientos.dto.PaginaInfo;
import com.gaslac.arrendamientos.exception.ReglaNegocioException;

import jakarta.persistence.criteria.Path;

/** Filtros y paginación que se resuelven en la base de datos, no en memoria. */
final class Consultas {

    static final int TAMANO_POR_DEFECTO = 20;

    static final int TAMANO_MAXIMO = 100;

    private Consultas() {
    }

    /** Igualdad sobre una ruta ("habitacion.propiedad.id"). Con valor null no filtra. */
    static <T> Specification<T> igual(String ruta, Object valor) {

        return (root, query, cb) -> {

            if (valor == null) {
                return cb.conjunction();
            }

            Path<?> path = root;

            for (String parte : ruta.split("\\.")) {
                path = path.get(parte);
            }

            return cb.equal(path, valor);
        };
    }

    /** Sin page ni size devuelve todo (compatible con el frontend); con alguno de los dos, una página. */
    static <T, R> Listado<R> listar(
            JpaSpecificationExecutor<T> repositorio,
            Specification<T> filtro,
            Sort orden,
            Integer page,
            Integer size,
            Function<List<T>, List<R>> convertir
    ) {

        if (page == null && size == null) {
            return new Listado<>(convertir.apply(repositorio.findAll(filtro, orden)), null);
        }

        int numero = page == null ? 0 : page;
        int tamano = size == null ? TAMANO_POR_DEFECTO : size;

        if (numero < 0 || tamano < 1 || tamano > TAMANO_MAXIMO) {
            throw new ReglaNegocioException(
                    "page debe ser 0 o más y size estar entre 1 y " + TAMANO_MAXIMO + ".");
        }

        Page<T> pagina = repositorio.findAll(filtro, PageRequest.of(numero, tamano, orden));

        return new Listado<>(
                convertir.apply(pagina.getContent()),
                new PaginaInfo(numero, tamano, pagina.getTotalElements(), pagina.getTotalPages()));
    }
}
