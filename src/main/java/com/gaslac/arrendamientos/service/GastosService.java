package com.gaslac.arrendamientos.service;

import com.gaslac.arrendamientos.dto.Listado;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import com.gaslac.arrendamientos.exception.ReglaNegocioException;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.gaslac.arrendamientos.dto.GastoRequestDTO;
import com.gaslac.arrendamientos.dto.GastoResponseDTO;
import com.gaslac.arrendamientos.entity.Gastos;
import com.gaslac.arrendamientos.entity.Gastos.CategoriaGasto;
import com.gaslac.arrendamientos.entity.Propiedades;
import com.gaslac.arrendamientos.repository.GastosRepository;
import com.gaslac.arrendamientos.repository.PropiedadesRepository;
import com.gaslac.arrendamientos.security.AuthenticatedUser;
import com.gaslac.arrendamientos.security.Rol;
import com.gaslac.arrendamientos.security.SecurityUtils;

import lombok.RequiredArgsConstructor;

/**
 * CRUD de gastos de propiedad. El SUPERADMIN gestiona todos; un ADMINISTRADOR
 * (propietario) solo los de sus propias propiedades.
 */
@Service
@RequiredArgsConstructor
public class GastosService {

    private static final BigDecimal MONTO_MAXIMO = new BigDecimal("999999.99");

    private final GastosRepository repository;

    private final PropiedadesRepository propiedadesRepository;


    /** Datos ya limpios y validados. categoria null = no enviada. */
    private record Datos(
            CategoriaGasto categoria,
            String descripcion,
            BigDecimal monto,
            LocalDate fecha
    ) {}





    @Transactional(readOnly = true)
    public Listado<GastoResponseDTO> listar(
            Long propiedadId,
            String categoria,
            Integer page,
            Integer size
    ){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();
        Long dueno = current.getRol() == Rol.SUPERADMIN ? null : current.getId();
        CategoriaGasto filtroCategoria = null;

        if(categoria != null && !categoria.isBlank()){

            try {
                filtroCategoria = CategoriaGasto.valueOf(categoria.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new ReglaNegocioException("La categoría indicada no es válida.");
            }

        }

        Specification<Gastos> filtro = Consultas.<Gastos>igual("propiedad.propietario.id", dueno)
                .and(Consultas.igual("propiedad.id", propiedadId))
                .and(Consultas.igual("categoria", filtroCategoria));

        return Consultas.listar(repository, filtro, Sort.by(Sort.Order.desc("fecha"), Sort.Order.desc("id")), page, size,
                lista -> lista.stream().map(this::toDTO).toList());

    }





    @Transactional(readOnly = true)
    public GastoResponseDTO obtener(Long id){

        Optional<Gastos> gasto = buscar(id);

        if(gasto.isEmpty()){

            throw new RecursoNoEncontradoException("Gasto no encontrado.");

        }

        return toDTO(gasto.get());

    }





    @Transactional
    public GastoResponseDTO guardar(GastoRequestDTO dto){

        if(dto.getPropiedadId() == null){

            throw new ReglaNegocioException("La propiedad es obligatoria.");

        }

        Datos datos;

        try {

            datos = normalizar(dto);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }


        Optional<Propiedades> propiedad = buscarPropiedad(dto.getPropiedadId());

        if(propiedad.isEmpty()){

            throw new ReglaNegocioException("La propiedad no existe.");

        }


        Gastos gasto = new Gastos();

        gasto.setPropiedad(propiedad.get());
        gasto.setCategoria(datos.categoria() != null ? datos.categoria() : CategoriaGasto.OTROS);
        gasto.setDescripcion(datos.descripcion());
        gasto.setMonto(datos.monto());
        gasto.setFecha(datos.fecha());


        return toDTO(repository.save(gasto));

    }





    @Transactional
    public GastoResponseDTO actualizar(Long id, GastoRequestDTO dto){

        Optional<Gastos> optional = buscar(id);

        if(optional.isEmpty()){

            throw new RecursoNoEncontradoException("Gasto no encontrado.");

        }

        Gastos gasto = optional.get();


        Datos datos;

        try {

            datos = normalizar(dto);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }


        // Si no se envía, se queda en la propiedad actual.
        Propiedades propiedad = gasto.getPropiedad();

        if(dto.getPropiedadId() != null && !dto.getPropiedadId().equals(propiedad.getId())){

            Optional<Propiedades> nueva = buscarPropiedad(dto.getPropiedadId());

            if(nueva.isEmpty()){

                throw new ReglaNegocioException("La propiedad no existe.");

            }

            propiedad = nueva.get();

        }


        gasto.setPropiedad(propiedad);
        gasto.setDescripcion(datos.descripcion());
        gasto.setMonto(datos.monto());
        gasto.setFecha(datos.fecha());

        // Si no se envía, se conserva la categoría actual.
        if(datos.categoria() != null){
            gasto.setCategoria(datos.categoria());
        }


        return toDTO(repository.save(gasto));

    }





    @Transactional
    public void eliminar(Long id){

        Optional<Gastos> gasto = buscar(id);

        if(gasto.isEmpty()){

            throw new RecursoNoEncontradoException("Gasto no encontrado.");

        }

        repository.deleteById(id);

    }





    // ==================================================================
    // Auxiliares
    // ==================================================================

    private Optional<Gastos> buscar(Long id){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        return current.getRol() == Rol.SUPERADMIN
                ? repository.findById(id)
                : repository.findByIdAndPropiedadPropietarioId(id, current.getId());

    }



    private Optional<Propiedades> buscarPropiedad(Long id){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        return current.getRol() == Rol.SUPERADMIN
                ? propiedadesRepository.findById(id)
                : propiedadesRepository.findByIdAndPropietarioId(id, current.getId());

    }



    /**
     * Limpia y valida los campos. Lanza IllegalArgumentException con el
     * mensaje para el usuario si algo no es válido. Descripción, monto y
     * fecha son siempre obligatorios; la categoría es opcional.
     */
    private Datos normalizar(GastoRequestDTO dto){

        String descripcion = texto(dto.getDescripcion());

        if(descripcion == null){
            throw new IllegalArgumentException("La descripción del gasto es obligatoria.");
        }

        if(descripcion.length() > 200){
            throw new IllegalArgumentException("La descripción no puede superar los 200 caracteres.");
        }


        BigDecimal monto = dto.getMonto();

        if(monto == null || monto.signum() <= 0){
            throw new IllegalArgumentException("El monto debe ser mayor a 0.");
        }

        if(monto.compareTo(MONTO_MAXIMO) > 0){
            throw new IllegalArgumentException("El monto no puede superar S/ 999,999.99.");
        }

        monto = monto.setScale(2, RoundingMode.HALF_UP);


        if(dto.getFecha() == null){
            throw new IllegalArgumentException("La fecha del gasto es obligatoria.");
        }


        CategoriaGasto categoria = null;

        if(texto(dto.getCategoria()) != null){

            try {

                categoria = CategoriaGasto.valueOf(dto.getCategoria().trim().toUpperCase());

            } catch (IllegalArgumentException e) {

                throw new IllegalArgumentException(
                        "La categoría debe ser LUZ, AGUA, INTERNET, LIMPIEZA, MANTENIMIENTO, IMPUESTOS u OTROS.");

            }

        }


        return new Datos(categoria, descripcion, monto, dto.getFecha());

    }



    /** Texto sin espacios en los extremos; null si está vacío. */
    private String texto(String valor){

        if(valor == null){
            return null;
        }

        String limpio = valor.trim();

        return limpio.isEmpty() ? null : limpio;

    }



    private GastoResponseDTO toDTO(Gastos g){

        return GastoResponseDTO.builder()
                .id(g.getId())
                .propiedadId(g.getPropiedad().getId())
                .propiedadNombre(g.getPropiedad().getNombre())
                .categoria(g.getCategoria().name())
                .descripcion(g.getDescripcion())
                .monto(g.getMonto())
                .fecha(g.getFecha())
                .createdAt(g.getCreatedAt())
                .updatedAt(g.getUpdatedAt())
                .build();

    }


}
