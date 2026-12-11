package com.gaslac.arrendamientos.service;

import com.gaslac.arrendamientos.dto.Listado;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import com.gaslac.arrendamientos.exception.ReglaNegocioException;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.gaslac.arrendamientos.dto.MantenimientoRequestDTO;
import com.gaslac.arrendamientos.dto.MantenimientoResponseDTO;
import com.gaslac.arrendamientos.entity.Habitaciones;
import com.gaslac.arrendamientos.entity.MantenimientoTickets;
import com.gaslac.arrendamientos.entity.MantenimientoTickets.EstadoTicket;
import com.gaslac.arrendamientos.entity.MantenimientoTickets.Prioridad;
import com.gaslac.arrendamientos.entity.Propiedades;
import com.gaslac.arrendamientos.repository.HabitacionesRepository;
import com.gaslac.arrendamientos.repository.MantenimientoRepository;
import com.gaslac.arrendamientos.repository.PropiedadesRepository;
import com.gaslac.arrendamientos.security.AuthenticatedUser;
import com.gaslac.arrendamientos.security.Rol;
import com.gaslac.arrendamientos.security.SecurityUtils;

import lombok.RequiredArgsConstructor;

/**
 * CRUD de tickets de mantenimiento. El SUPERADMIN gestiona todos; un
 * ADMINISTRADOR (propietario) solo los de sus propias propiedades.
 */
@Service
@RequiredArgsConstructor
public class MantenimientoService {

    private final MantenimientoRepository repository;

    private final PropiedadesRepository propiedadesRepository;

    private final HabitacionesRepository habitacionesRepository;


    /** Datos ya limpios y validados. prioridad/estado null = no enviado. */
    private record Datos(
            String problema,
            Prioridad prioridad,
            EstadoTicket estado,
            String detalles
    ) {}





    @Transactional(readOnly = true)
    public Listado<MantenimientoResponseDTO> listar(
            Long propiedadId,
            Long habitacionId,
            String estado,
            String prioridad,
            Integer page,
            Integer size
    ){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();
        Long dueno = current.getRol() == Rol.SUPERADMIN ? null : current.getId();
        EstadoTicket filtroEstado = null;
        Prioridad filtroPrioridad = null;

        try {

            if(estado != null && !estado.isBlank()){
                filtroEstado = EstadoTicket.valueOf(estado.trim().toUpperCase());
            }

            if(prioridad != null && !prioridad.isBlank()){
                filtroPrioridad = Prioridad.valueOf(prioridad.trim().toUpperCase());
            }

        } catch (IllegalArgumentException e) {
            throw new ReglaNegocioException("El estado o la prioridad indicados no son válidos.");
        }

        Specification<MantenimientoTickets> filtro = Consultas.<MantenimientoTickets>igual("propiedad.propietario.id", dueno)
                .and(Consultas.igual("propiedad.id", propiedadId))
                .and(Consultas.igual("habitacion.id", habitacionId))
                .and(Consultas.igual("estado", filtroEstado))
                .and(Consultas.igual("prioridad", filtroPrioridad));

        return Consultas.listar(repository, filtro, Sort.by("id"), page, size,
                lista -> lista.stream().map(this::toDTO).toList());

    }





    @Transactional(readOnly = true)
    public MantenimientoResponseDTO obtener(Long id){

        Optional<MantenimientoTickets> ticket = buscar(id);

        if(ticket.isEmpty()){

            throw new RecursoNoEncontradoException("Ticket no encontrado.");

        }

        return toDTO(ticket.get());

    }





    @Transactional
    public MantenimientoResponseDTO guardar(MantenimientoRequestDTO dto){

        if(dto.getPropiedadId() == null){

            throw new ReglaNegocioException("La propiedad es obligatoria.");

        }

        if(dto.getHabitacionId() == null){

            throw new ReglaNegocioException("La habitación es obligatoria.");

        }

        Datos datos;

        try {

            datos = normalizar(dto, true);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }


        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        Optional<Propiedades> propiedad = buscarPropiedad(dto.getPropiedadId(), current);

        if(propiedad.isEmpty()){

            throw new ReglaNegocioException("La propiedad no existe.");

        }


        Optional<Habitaciones> habitacion = buscarHabitacion(dto.getHabitacionId(), current);

        if(habitacion.isEmpty()
                || !habitacion.get().getPropiedad().getId().equals(propiedad.get().getId())){

            throw new ReglaNegocioException("La habitación no existe o no pertenece a la propiedad indicada.");

        }


        MantenimientoTickets ticket = new MantenimientoTickets();

        ticket.setPropiedad(propiedad.get());
        ticket.setHabitacion(habitacion.get());
        ticket.setProblema(datos.problema());
        ticket.setPrioridad(datos.prioridad() != null ? datos.prioridad() : Prioridad.MEDIA);
        ticket.setEstado(EstadoTicket.ABIERTO);
        ticket.setDetalles(datos.detalles());


        return toDTO(repository.save(ticket));

    }





    @Transactional
    public MantenimientoResponseDTO actualizar(Long id, MantenimientoRequestDTO dto){

        Optional<MantenimientoTickets> optional = buscar(id);

        if(optional.isEmpty()){

            throw new RecursoNoEncontradoException("Ticket no encontrado.");

        }

        MantenimientoTickets ticket = optional.get();


        Datos datos;

        try {

            datos = normalizar(dto, false);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }


        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        // Si no se envían, se quedan en la propiedad/habitación actuales.
        Propiedades propiedad = ticket.getPropiedad();
        Habitaciones habitacion = ticket.getHabitacion();

        if(dto.getPropiedadId() != null && !dto.getPropiedadId().equals(propiedad.getId())){

            Optional<Propiedades> nueva = buscarPropiedad(dto.getPropiedadId(), current);

            if(nueva.isEmpty()){

                throw new ReglaNegocioException("La propiedad no existe.");

            }

            propiedad = nueva.get();

        }

        if(dto.getHabitacionId() != null && !dto.getHabitacionId().equals(habitacion.getId())){

            Optional<Habitaciones> nueva = buscarHabitacion(dto.getHabitacionId(), current);

            if(nueva.isEmpty()){

                throw new ReglaNegocioException("La habitación no existe.");

            }

            habitacion = nueva.get();

        }

        if(!habitacion.getPropiedad().getId().equals(propiedad.getId())){

            throw new ReglaNegocioException("La habitación no pertenece a la propiedad indicada.");

        }


        ticket.setPropiedad(propiedad);
        ticket.setHabitacion(habitacion);
        ticket.setProblema(datos.problema());
        ticket.setDetalles(datos.detalles());

        // Si no se envían, se conservan los valores actuales.
        if(datos.prioridad() != null){
            ticket.setPrioridad(datos.prioridad());
        }

        if(datos.estado() != null && datos.estado() != ticket.getEstado()){

            ticket.setEstado(datos.estado());

            ticket.setResueltoEn(
                    datos.estado() == EstadoTicket.RESUELTO ? LocalDateTime.now() : null
            );

        }


        return toDTO(repository.save(ticket));

    }





    @Transactional
    public void eliminar(Long id){

        Optional<MantenimientoTickets> ticket = buscar(id);

        if(ticket.isEmpty()){

            throw new RecursoNoEncontradoException("Ticket no encontrado.");

        }

        repository.deleteById(id);

    }





    // ==================================================================
    // Auxiliares
    // ==================================================================

    private Optional<MantenimientoTickets> buscar(Long id){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        return current.getRol() == Rol.SUPERADMIN
                ? repository.findById(id)
                : repository.findByIdAndPropiedadPropietarioId(id, current.getId());

    }



    private Optional<Propiedades> buscarPropiedad(Long id, AuthenticatedUser current){

        return current.getRol() == Rol.SUPERADMIN
                ? propiedadesRepository.findById(id)
                : propiedadesRepository.findByIdAndPropietarioId(id, current.getId());

    }



    private Optional<Habitaciones> buscarHabitacion(Long id, AuthenticatedUser current){

        return current.getRol() == Rol.SUPERADMIN
                ? habitacionesRepository.findById(id)
                : habitacionesRepository.findByIdAndPropiedadPropietarioId(id, current.getId());

    }



    /**
     * Limpia y valida los campos. Lanza IllegalArgumentException con el
     * mensaje para el usuario si algo no es válido. "problema" es siempre
     * obligatorio (al crear y al editar); prioridad/estado son opcionales.
     */
    private Datos normalizar(MantenimientoRequestDTO dto, boolean esNuevo){

        String problema = texto(dto.getProblema());

        if(problema == null){
            throw new IllegalArgumentException("El problema o avería es obligatorio.");
        }

        if(problema.length() > 200){
            throw new IllegalArgumentException("El problema no puede superar los 200 caracteres.");
        }


        Prioridad prioridad = null;

        if(texto(dto.getPrioridad()) != null){

            try {

                prioridad = Prioridad.valueOf(dto.getPrioridad().trim().toUpperCase());

            } catch (IllegalArgumentException e) {

                throw new IllegalArgumentException("La prioridad debe ser BAJA, MEDIA, ALTA o URGENTE.");

            }

        }


        EstadoTicket estado = null;

        if(!esNuevo && texto(dto.getEstado()) != null){

            try {

                estado = EstadoTicket.valueOf(dto.getEstado().trim().toUpperCase());

            } catch (IllegalArgumentException e) {

                throw new IllegalArgumentException(
                        "El estado debe ser ABIERTO, EN_PROCESO, RESUELTO o CANCELADO.");

            }

        }


        String detalles = texto(dto.getDetalles());

        if(detalles != null && detalles.length() > 1000){
            throw new IllegalArgumentException("Los detalles no pueden superar los 1000 caracteres.");
        }


        return new Datos(problema, prioridad, estado, detalles);

    }



    /** Texto sin espacios en los extremos; null si está vacío. */
    private String texto(String valor){

        if(valor == null){
            return null;
        }

        String limpio = valor.trim();

        return limpio.isEmpty() ? null : limpio;

    }



    private MantenimientoResponseDTO toDTO(MantenimientoTickets t){

        return MantenimientoResponseDTO.builder()
                .id(t.getId())
                .propiedadId(t.getPropiedad().getId())
                .propiedadNombre(t.getPropiedad().getNombre())
                .habitacionId(t.getHabitacion().getId())
                .habitacionNumero(t.getHabitacion().getNumero())
                .problema(t.getProblema())
                .prioridad(t.getPrioridad().name())
                .estado(t.getEstado().name())
                .detalles(t.getDetalles())
                .resueltoEn(t.getResueltoEn())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();

    }


}
