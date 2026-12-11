package com.gaslac.arrendamientos.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.gaslac.arrendamientos.entity.Pagos;

public interface PagosRepository extends JpaRepository<Pagos, Long>, JpaSpecificationExecutor<Pagos> {

    /** Listado filtrado con sus relaciones en la misma consulta (evita N+1). */
    @Override
    @EntityGraph(attributePaths = {"inquilino", "inquilino.habitacion", "inquilino.habitacion.propiedad"})
    List<Pagos> findAll(Specification<Pagos> spec, Sort sort);

    @Override
    @EntityGraph(attributePaths = {"inquilino", "inquilino.habitacion", "inquilino.habitacion.propiedad"})
    Page<Pagos> findAll(Specification<Pagos> spec, Pageable pageable);

    List<Pagos> findAllByInquilinoHabitacionPropiedadPropietarioId(Long propietarioId);

    Optional<Pagos> findByIdAndInquilinoHabitacionPropiedadPropietarioId(Long id, Long propietarioId);

    boolean existsByInquilinoId(Long inquilinoId);

    boolean existsByInquilinoIdAndPeriodo(Long inquilinoId, LocalDate periodo);

    boolean existsByInquilinoIdAndPeriodoAndIdNot(Long inquilinoId, LocalDate periodo, Long id);

    @EntityGraph(attributePaths = {"inquilino", "inquilino.habitacion", "inquilino.habitacion.propiedad",
            "inquilino.habitacion.propiedad.propietario"})
    List<Pagos> findAllByEstadoAndFechaVencimientoLessThanEqual(Pagos.EstadoPago estado, LocalDate fecha);

}
