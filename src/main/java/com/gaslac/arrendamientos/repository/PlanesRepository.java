package com.gaslac.arrendamientos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.gaslac.arrendamientos.entity.Planes;

public interface PlanesRepository extends JpaRepository<Planes, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

}