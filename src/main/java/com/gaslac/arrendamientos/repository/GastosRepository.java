package com.gaslac.arrendamientos.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.gaslac.arrendamientos.entity.Gastos;

public interface GastosRepository extends JpaRepository<Gastos, Long>, JpaSpecificationExecutor<Gastos> {

    /** Listado filtrado con sus relaciones en la misma consulta (evita N+1). */
    @Override
    @EntityGraph(attributePaths = {"propiedad"})
    List<Gastos> findAll(Specification<Gastos> spec, Sort sort);

    @Override
    @EntityGraph(attributePaths = {"propiedad"})
    Page<Gastos> findAll(Specification<Gastos> spec, Pageable pageable);

    List<Gastos> findAllByPropiedadPropietarioId(Long propietarioId);

    Optional<Gastos> findByIdAndPropiedadPropietarioId(Long id, Long propietarioId);

    boolean existsByPropiedadId(Long propiedadId);

}
