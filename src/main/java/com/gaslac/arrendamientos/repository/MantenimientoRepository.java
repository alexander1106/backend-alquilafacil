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

import com.gaslac.arrendamientos.entity.MantenimientoTickets;

public interface MantenimientoRepository extends JpaRepository<MantenimientoTickets, Long>, JpaSpecificationExecutor<MantenimientoTickets> {

    /** Listado filtrado con sus relaciones en la misma consulta (evita N+1). */
    @Override
    @EntityGraph(attributePaths = {"propiedad", "habitacion"})
    List<MantenimientoTickets> findAll(Specification<MantenimientoTickets> spec, Sort sort);

    @Override
    @EntityGraph(attributePaths = {"propiedad", "habitacion"})
    Page<MantenimientoTickets> findAll(Specification<MantenimientoTickets> spec, Pageable pageable);

    List<MantenimientoTickets> findAllByPropiedadPropietarioId(Long propietarioId);

    Optional<MantenimientoTickets> findByIdAndPropiedadPropietarioId(Long id, Long propietarioId);

    boolean existsByHabitacionId(Long habitacionId);

    boolean existsByPropiedadId(Long propiedadId);

}
