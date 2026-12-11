package com.gaslac.arrendamientos.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.gaslac.arrendamientos.entity.Contratos;
import com.gaslac.arrendamientos.entity.Contratos.EstadoContrato;

public interface ContratosRepository extends JpaRepository<Contratos, Long>, JpaSpecificationExecutor<Contratos> {

    /** Listado filtrado con sus relaciones en la misma consulta (evita N+1). */
    @Override
    @EntityGraph(attributePaths = {"inquilino", "habitacion", "habitacion.propiedad"})
    List<Contratos> findAll(Specification<Contratos> spec, Sort sort);

    @Override
    @EntityGraph(attributePaths = {"inquilino", "habitacion", "habitacion.propiedad"})
    Page<Contratos> findAll(Specification<Contratos> spec, Pageable pageable);

    List<Contratos> findAllByHabitacionPropiedadPropietarioId(Long propietarioId);

    Optional<Contratos> findByIdAndHabitacionPropiedadPropietarioId(Long id, Long propietarioId);

    Optional<Contratos> findFirstByInquilinoIdAndEstadoOrderByIdDesc(Long inquilinoId, EstadoContrato estado);

    List<Contratos> findAllByInquilinoIdAndEstado(Long inquilinoId, EstadoContrato estado);

    boolean existsByInquilinoId(Long inquilinoId);

    boolean existsByInquilinoIdAndEstado(Long inquilinoId, EstadoContrato estado);

    List<Contratos> findAllByInquilinoIdInAndEstado(Collection<Long> inquilinoIds, EstadoContrato estado);

}
