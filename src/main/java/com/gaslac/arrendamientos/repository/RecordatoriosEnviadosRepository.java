package com.gaslac.arrendamientos.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gaslac.arrendamientos.entity.RecordatoriosEnviados;

public interface RecordatoriosEnviadosRepository extends JpaRepository<RecordatoriosEnviados, Long> {

    boolean existsByPagoIdAndTipo(Long pagoId, RecordatoriosEnviados.Tipo tipo);

}
