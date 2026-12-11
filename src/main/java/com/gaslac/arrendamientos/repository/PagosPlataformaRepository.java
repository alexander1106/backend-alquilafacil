package com.gaslac.arrendamientos.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.gaslac.arrendamientos.entity.PagosPlataforma;

public interface PagosPlataformaRepository extends JpaRepository<PagosPlataforma, Long>, JpaSpecificationExecutor<PagosPlataforma> {

    /** Listado filtrado con sus relaciones en la misma consulta (evita N+1). */
    @Override
    @EntityGraph(attributePaths = {"propietario", "propietario.plan"})
    List<PagosPlataforma> findAll(Specification<PagosPlataforma> spec, Sort sort);

    @Override
    @EntityGraph(attributePaths = {"propietario", "propietario.plan"})
    Page<PagosPlataforma> findAll(Specification<PagosPlataforma> spec, Pageable pageable);

    List<PagosPlataforma> findAllByPropietarioId(Long propietarioId);

    boolean existsByPropietarioId(Long propietarioId);

    boolean existsByPropietarioIdAndPeriodo(Long propietarioId, LocalDate periodo);

    boolean existsByPropietarioIdAndPeriodoAndIdNot(Long propietarioId, LocalDate periodo, Long id);

}
