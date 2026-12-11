package com.gaslac.arrendamientos.config;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.gaslac.arrendamientos.entity.Ciudad;
import com.gaslac.arrendamientos.entity.Habitaciones;
import com.gaslac.arrendamientos.entity.Propiedades;
import com.gaslac.arrendamientos.entity.Usuarios;
import com.gaslac.arrendamientos.entity.Usuarios.EstadoCuenta;
import com.gaslac.arrendamientos.entity.Usuarios.EstadoPagoPlan;
import com.gaslac.arrendamientos.repository.CiudadRepository;
import com.gaslac.arrendamientos.repository.HabitacionesRepository;
import com.gaslac.arrendamientos.repository.PlanesRepository;
import com.gaslac.arrendamientos.repository.PropiedadesRepository;
import com.gaslac.arrendamientos.repository.UsuariosRepository;
import com.gaslac.arrendamientos.security.Rol;

import lombok.RequiredArgsConstructor;

/**
 * Llena el catálogo público de la demo con habitaciones disponibles, con fotos
 * y servicios. Van en una cuenta propia, a la que nadie entra: así no cambian
 * las cifras del panel demo y los visitantes no pueden borrarlas ni editarlas.
 *
 * Las fotos son enlaces a Unsplash (licencia libre). Solo actúa con
 * app.demo.enabled=true y mientras la cuenta no tenga propiedades.
 */
@Component
@Order(3)
@RequiredArgsConstructor
public class CatalogoDemoSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogoDemoSeeder.class);

    private static final String USUARIO = "demo-catalogo";

    private static final String EMAIL = "demo-catalogo@alquilafacil.com";

    /** Número de ejemplo, no pertenece a nadie. */
    private static final String TELEFONO = "900000000";

    private static final String FOTO =
            "https://images.unsplash.com/photo-%s?w=1200&h=800&fit=crop&q=70";

    private final UsuariosRepository usuariosRepository;
    private final CiudadRepository ciudadRepository;
    private final PlanesRepository planesRepository;
    private final PropiedadesRepository propiedadesRepository;
    private final HabitacionesRepository habitacionesRepository;
    private final PasswordEncoder passwordEncoder;
    private final PlatformTransactionManager transactionManager;

    @Value("${app.demo.enabled}")
    private boolean enabled;

    @Override
    public void run(String... args) {

        if (!enabled) {
            return;
        }

        try {
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> cargar());
        } catch (Exception e) {
            log.warn("No se pudo preparar el catálogo de la demo: {}", e.getMessage());
        }
    }


    private void cargar() {

        Usuarios duenio = usuariosRepository.findByUsuarioIgnoreCase(USUARIO).orElseGet(this::crearDuenio);

        if (!propiedadesRepository.findAllByPropietarioId(duenio.getId()).isEmpty()) {
            return;
        }

        Propiedades jardines = propiedad(duenio, "Casa Los Jardines", ciudad("Tarapoto", "San Martín"));
        Propiedades plaza = propiedad(duenio, "Residencial Plaza", ciudad("Moyobamba", "San Martín"));
        Propiedades mirador = propiedad(duenio, "Edificio El Mirador", ciudad("Rioja", "San Martín"));

        cuarto(jardines, "101", "Individual", 1, "320.00",
                "Cuarto iluminado con velador y closet, a cinco minutos de la universidad.",
                List.of("WiFi Alta Velocidad", "Agua incluida", "Escritorio"),
                "1522771739844-6a9f6d5f14af", "1552321554-5fefe8c9ef14", "1556911220-bff31c812dba");

        cuarto(jardines, "201", "Doble", 2, "480.00",
                "Dormitorio amplio con vista a la calle y mucha luz natural.",
                List.of("Baño Propio", "WiFi Alta Velocidad", "Agua y luz incluidas"),
                "1595526114035-0d45ed16cfbf", "1584622650111-993a426fbf0a", "1505691938895-1758d7feb511");

        cuarto(jardines, "202", "Suite", 2, "650.00",
                "Suite con baño privado y sala de estar, lista para mudarse.",
                List.of("Baño Propio", "Amoblado", "WiFi Alta Velocidad", "TV por cable"),
                "1540518614846-7eded433c457", "1584622650111-993a426fbf0a", "1560448204-e02f11c3d0e2");

        cuarto(plaza, "A-1", "Estudio", 1, "550.00",
                "Estudio con cocina y comedor, a una cuadra de la plaza.",
                List.of("Cocina equipada", "Baño Propio", "WiFi Alta Velocidad"),
                "1522708323590-d24dbb6b0267", "1556911220-bff31c812dba", "1552321554-5fefe8c9ef14");

        cuarto(plaza, "A-2", "Individual", 1, "300.00",
                "Cuarto tranquilo, ideal para estudiantes.",
                List.of("WiFi Alta Velocidad", "Agua incluida", "Lavandería"),
                "1513694203232-719a280e022f", "1552321554-5fefe8c9ef14");

        cuarto(plaza, "B-1", "Departamento", 2, "900.00",
                "Departamento de un dormitorio con sala, cocina y comedor.",
                List.of("Amoblado", "Cocina equipada", "Baño Propio", "Cochera"),
                "1554995207-c18c203602cb", "1616594039964-ae9021a400a0", "1556911220-bff31c812dba",
                "1584622650111-993a426fbf0a");

        cuarto(mirador, "301", "Doble", 3, "520.00",
                "Habitación en tercer piso con ventanal y vista a la ciudad.",
                List.of("Baño Propio", "Amoblado", "WiFi Alta Velocidad"),
                "1631049307264-da0ec9d70304", "1584622650111-993a426fbf0a");

        cuarto(mirador, "302", "Suite", 3, "700.00",
                "Suite amoblada con cama queen y acabados modernos.",
                List.of("Baño Propio", "Amoblado", "Agua y luz incluidas", "TV por cable"),
                "1616594039964-ae9021a400a0", "1505693416388-ac5ce068fe85", "1584622650111-993a426fbf0a");

        cuarto(mirador, "303", "Estudio", 3, "580.00",
                "Estudio con sala propia y balcón.",
                List.of("Balcón", "Cocina equipada", "WiFi Alta Velocidad"),
                "1493809842364-78817add7ffb", "1502672260266-1c1ef2d93688", "1586023492125-27b2c045efd7");

        log.info("Se cargaron las habitaciones del catálogo de la demo.");
    }


    private Usuarios crearDuenio() {

        Usuarios duenio = new Usuarios();
        duenio.setRol(Rol.ADMINISTRADOR);
        duenio.setNombre("Inmobiliaria de Ejemplo");
        duenio.setUsuario(USUARIO);
        duenio.setEmail(EMAIL);
        duenio.setTelefono("900000002");
        duenio.setCiudad(ciudad("Tarapoto", "San Martín"));
        duenio.setPlan(planesRepository.findAll().stream()
                .filter(p -> "Plan Pro".equalsIgnoreCase(p.getNombre()))
                .findFirst()
                .orElse(null));
        duenio.setEstadoCuenta(EstadoCuenta.activo);
        duenio.setEstadoPagoPlan(EstadoPagoPlan.AL_DIA);
        duenio.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));

        return usuariosRepository.save(duenio);
    }


    private Ciudad ciudad(String nombre, String departamento) {

        return ciudadRepository.findAll().stream()
                .filter(c -> c.getNombre().equalsIgnoreCase(nombre))
                .findFirst()
                .orElseGet(() -> {
                    Ciudad ciudad = new Ciudad();
                    ciudad.setNombre(nombre);
                    ciudad.setDepartamento(departamento);
                    return ciudadRepository.save(ciudad);
                });
    }


    private Propiedades propiedad(Usuarios duenio, String nombre, Ciudad ciudad) {

        Propiedades propiedad = new Propiedades();
        propiedad.setNombre(nombre);
        propiedad.setDireccion("Dirección de ejemplo");
        propiedad.setCiudad(ciudad);
        propiedad.setPropietario(duenio);
        propiedad.setNumeroPisos(3);
        propiedad.setActivo(true);

        return propiedadesRepository.save(propiedad);
    }


    private void cuarto(
            Propiedades propiedad,
            String numero,
            String tipo,
            int piso,
            String precio,
            String descripcion,
            List<String> servicios,
            String... fotos
    ) {

        Habitaciones h = new Habitaciones();
        h.setPropiedad(propiedad);
        h.setNumero(numero);
        h.setTipo(tipo);
        h.setPiso(piso);
        h.setPrecioMensual(new BigDecimal(precio));
        h.setGarantia(new BigDecimal(precio));
        h.setTelefonoContacto(TELEFONO);
        h.setDescripcion(descripcion);
        h.setServicios(new ArrayList<>(servicios));
        h.setFotos(new ArrayList<>(List.of(fotos).stream().map(FOTO::formatted).toList()));

        habitacionesRepository.save(h);
    }

}
