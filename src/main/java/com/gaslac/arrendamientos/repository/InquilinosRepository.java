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

import com.gaslac.arrendamientos.entity.Inquilinos;
import com.gaslac.arrendamientos.entity.Inquilinos.EstadoInquilino;

public interface InquilinosRepository extends JpaRepository<Inquilinos, Long>, JpaSpecificationExecutor<Inquilinos> {

    /** Listado filtrado con sus relaciones en la misma consulta (evita N+1). */
    @Override
    @EntityGraph(attributePaths = {"habitacion", "habitacion.propiedad"})
    List<Inquilinos> findAll(Specification<Inquilinos> spec, Sort sort);

    @Override
    @EntityGraph(attributePaths = {"habitacion", "habitacion.propiedad"})
    Page<Inquilinos> findAll(Specification<Inquilinos> spec, Pageable pageable);

    List<Inquilinos> findAllByHabitacionPropiedadPropietarioId(Long propietarioId);

    Optional<Inquilinos> findByIdAndHabitacionPropiedadPropietarioId(Long id, Long propietarioId);

    boolean existsByHabitacionId(Long habitacionId);

    boolean existsByHabitacionIdAndEstado(Long habitacionId, EstadoInquilino estado);

    /** DNI ya registrado como inquilino con ese estado entre los inquilinos de un propietario. */
    boolean existsByDniAndEstadoAndHabitacionPropiedadPropietarioId(
            String dni,
            EstadoInquilino estado,
            Long propietarioId
    );

    boolean existsByDniAndEstadoAndHabitacionPropiedadPropietarioIdAndIdNot(
            String dni,
            EstadoInquilino estado,
            Long propietarioId,
            Long id
    );

    @EntityGraph(attributePaths = {"habitacion", "habitacion.propiedad", "habitacion.propiedad.propietario"})
    List<Inquilinos> findAllByEstado(EstadoInquilino estado);

}
