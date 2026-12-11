package com.gaslac.arrendamientos.repository;

import java.time.LocalDate;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gaslac.arrendamientos.entity.CargosGenerados;

public interface CargosGeneradosRepository extends JpaRepository<CargosGenerados, Long> {

    boolean existsByInquilinoIdAndPeriodo(Long inquilinoId, LocalDate periodo);

}
