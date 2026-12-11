package com.gaslac.arrendamientos.service;

import com.gaslac.arrendamientos.exception.AccesoDenegadoException;
import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import com.gaslac.arrendamientos.exception.ReglaNegocioException;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gaslac.arrendamientos.dto.SoporteRequestDTO;
import com.gaslac.arrendamientos.dto.SoporteResponseDTO;
import com.gaslac.arrendamientos.dto.SoporteRespuestaDTO;
import com.gaslac.arrendamientos.entity.TicketsSoporte;
import com.gaslac.arrendamientos.entity.TicketsSoporte.EstadoSoporte;
import com.gaslac.arrendamientos.entity.TicketsSoporte.Prioridad;
import com.gaslac.arrendamientos.entity.Usuarios;
import com.gaslac.arrendamientos.repository.TicketsSoporteRepository;
import com.gaslac.arrendamientos.repository.UsuariosRepository;
import com.gaslac.arrendamientos.security.AuthenticatedUser;
import com.gaslac.arrendamientos.security.Rol;
import com.gaslac.arrendamientos.security.SecurityUtils;

import lombok.RequiredArgsConstructor;

/**
 * Soporte entre propietarios y la plataforma. Un ADMINISTRADOR (propietario)
 * crea consultas y ve solo las suyas; el SUPERADMIN ve todas y las responde.
 */
@Service
@RequiredArgsConstructor
public class SoporteService {

    private static final int ASUNTO_MAX = 200;

    private static final int MENSAJE_MAX = 2000;

    private final TicketsSoporteRepository repository;

    private final UsuariosRepository usuariosRepository;





    @Transactional(readOnly = true)
    public List<SoporteResponseDTO> listar(String estado){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        EstadoSoporte filtroEstado = null;

        if(estado != null && !estado.isBlank()){

            try {

                filtroEstado = EstadoSoporte.valueOf(estado.trim().toUpperCase());

            } catch (IllegalArgumentException e) {

                throw new ReglaNegocioException("El estado debe ser ABIERTO o RESUELTO.");

            }

        }

        final EstadoSoporte estadoFinal = filtroEstado;

        List<TicketsSoporte> tickets =
                current.getRol() == Rol.SUPERADMIN
                        ? repository.findAll()
                        : repository.findAllByPropietarioId(current.getId());

        // Los abiertos primero; dentro de cada grupo, los más recientes arriba.
        List<SoporteResponseDTO> data = tickets.stream()
                .filter(t -> estadoFinal == null || t.getEstado() == estadoFinal)
                .sorted(Comparator.comparing((TicketsSoporte t) -> t.getEstado() == EstadoSoporte.RESUELTO)
                        .thenComparing(TicketsSoporte::getCreatedAt, Comparator.reverseOrder()))
                .map(this::toDTO)
                .toList();

        return data;

    }





    @Transactional
    public SoporteResponseDTO guardar(SoporteRequestDTO dto){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        if(current.getRol() != Rol.ADMINISTRADOR){

            throw new AccesoDenegadoException("Solo los propietarios pueden enviar consultas de soporte.");

        }


        String asunto = texto(dto.getAsunto());

        if(asunto == null){

            throw new ReglaNegocioException("El asunto es obligatorio.");

        }

        if(asunto.length() > ASUNTO_MAX){

            throw new ReglaNegocioException("El asunto no puede superar los " + ASUNTO_MAX + " caracteres.");

        }


        String mensaje = texto(dto.getMensaje());

        if(mensaje == null){

            throw new ReglaNegocioException("El mensaje es obligatorio.");

        }

        if(mensaje.length() > MENSAJE_MAX){

            throw new ReglaNegocioException("El mensaje no puede superar los " + MENSAJE_MAX + " caracteres.");

        }


        Prioridad prioridad = Prioridad.MEDIA;

        if(texto(dto.getPrioridad()) != null){

            try {

                prioridad = Prioridad.valueOf(dto.getPrioridad().trim().toUpperCase());

            } catch (IllegalArgumentException e) {

                throw new ReglaNegocioException("La prioridad debe ser BAJA, MEDIA o ALTA.");

            }

        }


        Optional<Usuarios> propietario = usuariosRepository.findById(current.getId());

        if(propietario.isEmpty()){

            throw new RecursoNoEncontradoException("Cuenta no encontrada.");

        }


        TicketsSoporte ticket = new TicketsSoporte();

        ticket.setPropietario(propietario.get());
        ticket.setAsunto(asunto);
        ticket.setMensaje(mensaje);
        ticket.setPrioridad(prioridad);
        ticket.setEstado(EstadoSoporte.ABIERTO);


        return toDTO(repository.save(ticket));

    }





    /** Solo el SUPERADMIN: responde y/o cambia el estado. Los campos omitidos no cambian. */
    @Transactional
    public SoporteResponseDTO responder(Long id, SoporteRespuestaDTO dto){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        if(current.getRol() != Rol.SUPERADMIN){

            throw new AccesoDenegadoException("No tienes permisos para atender tickets.");

        }

        Optional<TicketsSoporte> optional = repository.findById(id);

        if(optional.isEmpty()){

            throw new RecursoNoEncontradoException("Ticket no encontrado.");

        }

        TicketsSoporte ticket = optional.get();


        String respuesta = texto(dto.getRespuesta());

        if(respuesta != null && respuesta.length() > MENSAJE_MAX){

            throw new ReglaNegocioException("La respuesta no puede superar los " + MENSAJE_MAX + " caracteres.");

        }


        EstadoSoporte estado = null;

        if(texto(dto.getEstado()) != null){

            try {

                estado = EstadoSoporte.valueOf(dto.getEstado().trim().toUpperCase());

            } catch (IllegalArgumentException e) {

                throw new ReglaNegocioException("El estado debe ser ABIERTO o RESUELTO.");

            }

        }

        if(respuesta == null && estado == null){

            throw new ReglaNegocioException("Indica una respuesta o un estado.");

        }


        if(respuesta != null){

            ticket.setRespuesta(respuesta);
            ticket.setRespondidoEn(LocalDateTime.now());

        }

        if(estado != null){
            ticket.setEstado(estado);
        }


        return toDTO(repository.save(ticket));

    }





    // ==================================================================
    // Auxiliares
    // ==================================================================

    /** Texto sin espacios en los extremos; null si está vacío. */
    private String texto(String valor){

        if(valor == null){
            return null;
        }

        String limpio = valor.trim();

        return limpio.isEmpty() ? null : limpio;

    }



    private SoporteResponseDTO toDTO(TicketsSoporte t){

        return SoporteResponseDTO.builder()
                .id(t.getId())
                .propietarioId(t.getPropietario().getId())
                .propietarioNombre(t.getPropietario().getNombre())
                .asunto(t.getAsunto())
                .mensaje(t.getMensaje())
                .prioridad(t.getPrioridad().name())
                .estado(t.getEstado().name())
                .respuesta(t.getRespuesta())
                .respondidoEn(t.getRespondidoEn())
                .createdAt(t.getCreatedAt())
                .updatedAt(t.getUpdatedAt())
                .build();

    }


}
