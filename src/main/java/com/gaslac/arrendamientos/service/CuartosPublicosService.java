package com.gaslac.arrendamientos.service;

import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gaslac.arrendamientos.dto.CiudadConteoDTO;
import com.gaslac.arrendamientos.dto.CuartoPublicoDTO;
import com.gaslac.arrendamientos.dto.CuartosFiltrosDTO;
import com.gaslac.arrendamientos.dto.TipoConteoDTO;
import com.gaslac.arrendamientos.entity.Habitaciones;
import com.gaslac.arrendamientos.entity.Habitaciones.EstadoHabitacion;
import com.gaslac.arrendamientos.entity.Usuarios.EstadoCuenta;
import com.gaslac.arrendamientos.repository.HabitacionesRepository;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import lombok.RequiredArgsConstructor;

/**
 * Catálogo público de habitaciones (sin sesión) para que un interesado
 * busque cuarto y contacte al propietario por WhatsApp.
 *
 * Solo se muestran habitaciones de propiedades activas cuyo propietario
 * tiene la cuenta activa; nunca se exponen datos del propietario (nombre,
 * email, credenciales) ni la dirección exacta de la propiedad.
 */
@Service
@RequiredArgsConstructor
public class CuartosPublicosService {

    private static final BigDecimal PRECIO_MAX_ABSOLUTO = new BigDecimal("999999.99");

    private final HabitacionesRepository repository;


    @Transactional(readOnly = true)
    public List<CuartoPublicoDTO> buscar(
            Long ciudadId,
            String tipo,
            BigDecimal precioMax,
            String q,
            Boolean soloDisponibles
    ){

        boolean filtrarDisponibles = soloDisponibles == null || soloDisponibles;

        Specification<Habitaciones> spec = visiblesPublicamente();

        if(filtrarDisponibles){
            spec = spec.and(conEstado(EstadoHabitacion.DISPONIBLE));
        }

        if(ciudadId != null){
            spec = spec.and(conCiudad(ciudadId));
        }

        if(tipoValido(tipo)){
            spec = spec.and(conTipo(tipo.trim()));
        }

        if(precioMax != null
                && precioMax.compareTo(BigDecimal.ZERO) > 0
                && precioMax.compareTo(PRECIO_MAX_ABSOLUTO) <= 0){
            spec = spec.and(conPrecioMaximo(precioMax));
        }

        if(qValido(q)){
            spec = spec.and(conPalabraClave(q.trim()));
        }

        List<Habitaciones> habitaciones = repository.findAll(
                spec,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );

        List<CuartoPublicoDTO> data = habitaciones.stream()
                .map(this::toDTO)
                .toList();

        return data;

    }





    @Transactional(readOnly = true)
    public CuartoPublicoDTO obtener(Long id){

        Specification<Habitaciones> spec =
                visiblesPublicamente().and((root, query, cb) -> cb.equal(root.get("id"), id));

        Optional<Habitaciones> habitacion = repository.findOne(spec);

        if(habitacion.isEmpty()){

            throw new RecursoNoEncontradoException("Habitación no encontrada.");

        }

        return toDTO(habitacion.get());

    }





    /**
     * Datos para armar los filtros de la página (chips de ciudad, tipos,
     * rango de precio). Se calculan sobre las habitaciones DISPONIBLES,
     * que es lo que se ve por defecto al entrar al catálogo.
     */
    @Transactional(readOnly = true)
    public CuartosFiltrosDTO filtros(){

        Specification<Habitaciones> spec =
                visiblesPublicamente().and(conEstado(EstadoHabitacion.DISPONIBLE));

        List<Habitaciones> disponibles = repository.findAll(spec);

        Map<Long, List<Habitaciones>> porCiudad = disponibles.stream()
                .filter(h -> h.getPropiedad().getCiudad() != null)
                .collect(Collectors.groupingBy(h -> h.getPropiedad().getCiudad().getId()));

        List<CiudadConteoDTO> ciudades = porCiudad.entrySet().stream()
                .map(e -> new CiudadConteoDTO(
                        e.getKey(),
                        e.getValue().get(0).getPropiedad().getCiudad().getNombre(),
                        e.getValue().size()
                ))
                .sorted(Comparator.comparing(CiudadConteoDTO::getNombre))
                .toList();

        Map<String, Long> porTipo = disponibles.stream()
                .collect(Collectors.groupingBy(Habitaciones::getTipo, Collectors.counting()));

        List<TipoConteoDTO> tipos = porTipo.entrySet().stream()
                .map(e -> new TipoConteoDTO(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(TipoConteoDTO::getTipo))
                .toList();

        BigDecimal precioMinimo = disponibles.stream()
                .map(Habitaciones::getPrecioMensual)
                .min(Comparator.naturalOrder())
                .orElse(BigDecimal.ZERO);

        BigDecimal precioMaximo = disponibles.stream()
                .map(Habitaciones::getPrecioMensual)
                .max(Comparator.naturalOrder())
                .orElse(BigDecimal.ZERO);

        CuartosFiltrosDTO filtros = CuartosFiltrosDTO.builder()
                .ciudades(ciudades)
                .tipos(tipos)
                .precioMinimo(precioMinimo)
                .precioMaximo(precioMaximo)
                .total(disponibles.size())
                .build();

        return filtros;

    }





    // ==================================================================
    // Specifications (criterios de visibilidad y filtros)
    // ==================================================================

    private Specification<Habitaciones> visiblesPublicamente(){

        return (root, query, cb) -> cb.and(
                cb.isTrue(root.get("propiedad").get("activo")),
                cb.equal(root.get("propiedad").get("propietario").get("estadoCuenta"), EstadoCuenta.activo)
        );

    }



    private Specification<Habitaciones> conEstado(EstadoHabitacion estado){

        return (root, query, cb) -> cb.equal(root.get("estado"), estado);

    }



    private Specification<Habitaciones> conCiudad(Long ciudadId){

        return (root, query, cb) ->
                cb.equal(root.get("propiedad").get("ciudad").get("id"), ciudadId);

    }



    private Specification<Habitaciones> conTipo(String tipo){

        return (root, query, cb) -> cb.equal(cb.lower(root.get("tipo")), tipo.toLowerCase());

    }



    private Specification<Habitaciones> conPrecioMaximo(BigDecimal precioMax){

        return (root, query, cb) -> cb.lessThanOrEqualTo(root.get("precioMensual"), precioMax);

    }



    /** Busca la palabra en la descripción o en cualquiera de los servicios. */
    private Specification<Habitaciones> conPalabraClave(String q){

        String patron = "%" + q.toLowerCase() + "%";

        return (root, query, cb) -> {

            query.distinct(true);

            Join<Object, Object> servicios = root.join("servicios", JoinType.LEFT);

            return cb.or(
                    cb.like(cb.lower(root.get("descripcion")), patron),
                    cb.like(cb.lower(root.get("numero")), patron),
                    cb.like(cb.lower(servicios.as(String.class)), patron)
            );

        };

    }



    private boolean tipoValido(String tipo){
        return tipo != null && !tipo.isBlank();
    }



    private boolean qValido(String q){
        return q != null && !q.isBlank() && q.trim().length() <= 100;
    }




    private CuartoPublicoDTO toDTO(Habitaciones h){

        List<String> fotos = new ArrayList<>(h.getFotos());

        return CuartoPublicoDTO.builder()
                .id(h.getId())
                .propiedadNombre(h.getPropiedad().getNombre())
                .ciudadNombre(h.getPropiedad().getCiudad() != null
                        ? h.getPropiedad().getCiudad().getNombre()
                        : null)
                .numero(h.getNumero())
                .tipo(h.getTipo())
                .piso(h.getPiso())
                .precioMensual(h.getPrecioMensual())
                .garantia(h.getGarantia())
                .estado(h.getEstado().name())
                .telefonoContacto(h.getTelefonoContacto())
                .descripcion(h.getDescripcion())
                .portada(fotos.isEmpty() ? null : fotos.get(0))
                .fotos(fotos)
                .servicios(new ArrayList<>(h.getServicios()))
                .createdAt(h.getCreatedAt())
                .build();

    }

}
