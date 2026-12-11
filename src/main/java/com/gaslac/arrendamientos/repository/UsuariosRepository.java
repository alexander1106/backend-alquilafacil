package com.gaslac.arrendamientos.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.gaslac.arrendamientos.entity.Usuarios;
import com.gaslac.arrendamientos.security.Rol;

public interface UsuariosRepository extends JpaRepository<Usuarios, Long> {

    Optional<Usuarios> findByUsuarioIgnoreCase(String usuario);


    List<Usuarios> findAllByRol(Rol rol);

    Optional<Usuarios> findByIdAndRol(Long id, Rol rol);

    boolean existsByIdAndRol(Long id, Rol rol);


    boolean existsByUsuarioIgnoreCase(String usuario);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByTelefono(String telefono);

    boolean existsByUsuarioIgnoreCaseAndIdNot(String usuario, Long id);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByTelefonoAndIdNot(String telefono, Long id);


    boolean existsByCiudadId(Long ciudadId);

    boolean existsByPlanId(Long planId);

}
