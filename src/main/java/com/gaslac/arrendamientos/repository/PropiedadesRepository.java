package com.gaslac.arrendamientos.repository;

import com.gaslac.arrendamientos.entity.Propiedades;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PropiedadesRepository extends JpaRepository<Propiedades, Long> {

    List<Propiedades> findAllByPropietarioId(Long propietarioId);

    Optional<Propiedades> findByIdAndPropietarioId(Long id, Long propietarioId);

    boolean existsByCiudadId(Long ciudadId);

    boolean existsByPropietarioId(Long propietarioId);

    long countByPropietarioId(Long propietarioId);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    boolean existsByNombreIgnoreCaseAndPropietarioId(
            String nombre,
            Long propietarioId
    );

    boolean existsByNombreIgnoreCaseAndPropietarioIdAndIdNot(
            String nombre,
            Long propietarioId,
            Long id
    );

}