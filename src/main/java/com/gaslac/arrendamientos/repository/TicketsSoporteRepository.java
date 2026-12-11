package com.gaslac.arrendamientos.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gaslac.arrendamientos.entity.TicketsSoporte;

public interface TicketsSoporteRepository extends JpaRepository<TicketsSoporte, Long> {

    List<TicketsSoporte> findAllByPropietarioId(Long propietarioId);

    Optional<TicketsSoporte> findByIdAndPropietarioId(Long id, Long propietarioId);

    boolean existsByPropietarioId(Long propietarioId);

}
