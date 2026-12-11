package com.gaslac.arrendamientos.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.gaslac.arrendamientos.entity.Habitaciones;

public interface HabitacionesRepository
        extends JpaRepository<Habitaciones, Long>, JpaSpecificationExecutor<Habitaciones> {

    List<Habitaciones> findAllByPropiedadId(Long propiedadId);

    List<Habitaciones> findAllByPropiedadPropietarioId(Long propietarioId);

    List<Habitaciones> findAllByPropiedadIdAndPropiedadPropietarioId(
            Long propiedadId,
            Long propietarioId
    );

    Optional<Habitaciones> findByIdAndPropiedadPropietarioId(Long id, Long propietarioId);

    /** Total de habitaciones de un propietario (suma de todas sus propiedades). */
    long countByPropiedadPropietarioId(Long propietarioId);

    boolean existsByPropiedadId(Long propiedadId);

    boolean existsByPropiedadIdAndNumeroIgnoreCase(Long propiedadId, String numero);

    boolean existsByPropiedadIdAndNumeroIgnoreCaseAndIdNot(
            Long propiedadId,
            String numero,
            Long id
    );

}
