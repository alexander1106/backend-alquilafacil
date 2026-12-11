package com.gaslac.arrendamientos.entity;

import java.time.LocalDateTime;

import org.hibernate.annotations.ColumnDefault;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.gaslac.arrendamientos.security.Rol;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.Data;

/**
 * Única tabla de cuentas con acceso al sistema. El {@link #rol} distingue
 * al dueño de la plataforma (SUPERADMIN) de los propietarios (ADMINISTRADOR).
 *
 * Los campos ciudad, plan y estadoPagoPlan solo aplican a los ADMINISTRADOR
 * (propietarios); en el SUPERADMIN quedan null. Los límites de propiedades y
 * cuartos de un propietario salen de su {@link Planes plan}.
 */
@Entity
@Table(name = "usuarios")
@Data
public class Usuarios {


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    @Column(nullable = false, length = 150)
    private String nombre;


    @Column(nullable = false, unique = true, length = 50)
    private String usuario;


    @Column(nullable = false, unique = true, length = 150)
    private String email;


    @JsonIgnore
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;



    @Column(unique = true, length = 20)
    private String telefono;


    @Enumerated(EnumType.STRING)
    @ColumnDefault("'SUPERADMIN'")
    @Column(nullable = false)
    private Rol rol;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ciudad_id")
    private Ciudad ciudad;


    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id")
    private Planes plan;


    @Enumerated(EnumType.STRING)
    @ColumnDefault("'activo'")
    @Column(name = "estado_cuenta", nullable = false)
    private EstadoCuenta estadoCuenta = EstadoCuenta.activo;


    @Convert(converter = EstadoPagoPlanConverter.class)
    @Column(name = "estado_pago_plan")
    private EstadoPagoPlan estadoPagoPlan;


    @Column(name = "fecha_registro")
    private LocalDateTime fechaRegistro;


    @Column(name = "updated_at")
    private LocalDateTime updatedAt;



    public enum EstadoCuenta {

        activo,
        inactivo

    }


    public enum EstadoPagoPlan {

        AL_DIA,
        VENCIDO,
        EN_PRUEBA

    }



    @PrePersist
    public void prePersist(){

        fechaRegistro = LocalDateTime.now();
        updatedAt = LocalDateTime.now();

    }


    @PreUpdate
    public void preUpdate(){

        updatedAt = LocalDateTime.now();

    }

}
