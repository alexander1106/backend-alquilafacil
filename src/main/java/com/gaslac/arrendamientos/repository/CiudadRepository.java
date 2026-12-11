package com.gaslac.arrendamientos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.gaslac.arrendamientos.entity.Ciudad;

public interface CiudadRepository extends JpaRepository<Ciudad, Long> {

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

}