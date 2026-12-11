package com.gaslac.arrendamientos.service;

import com.gaslac.arrendamientos.dto.Listado;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import com.gaslac.arrendamientos.exception.ConflictoException;
import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import com.gaslac.arrendamientos.exception.ReglaNegocioException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gaslac.arrendamientos.dto.ContratoRequestDTO;
import com.gaslac.arrendamientos.dto.ContratoResponseDTO;
import com.gaslac.arrendamientos.entity.Contratos;
import com.gaslac.arrendamientos.entity.Contratos.EstadoContrato;
import com.gaslac.arrendamientos.entity.Contratos.Plazo;
import com.gaslac.arrendamientos.entity.Habitaciones;
import com.gaslac.arrendamientos.entity.Inquilinos;
import com.gaslac.arrendamientos.repository.ContratosRepository;
import com.gaslac.arrendamientos.repository.InquilinosRepository;
import com.gaslac.arrendamientos.security.AuthenticatedUser;
import com.gaslac.arrendamientos.security.Rol;
import com.gaslac.arrendamientos.security.SecurityUtils;

import lombok.RequiredArgsConstructor;

/**
 * CRUD de contratos de arrendamiento. El SUPERADMIN gestiona todos; un
 * ADMINISTRADOR (propietario) solo los de sus propias propiedades.
 *
 * El caso normal es generar el contrato junto con el inquilino (ver
 * {@link #crearParaInquilino}, usado por InquilinosService en la misma
 * transacción). También se puede crear uno suelto para un inquilino que ya
 * existe (ej. una renovación), vía {@link #guardar}.
 */
@Service
@RequiredArgsConstructor
public class ContratosService {

    private final ContratosRepository repository;

    private final InquilinosRepository inquilinosRepository;


    /** Datos ya limpios y validados. estado null = no enviado (solo aplica al editar). */
    private record Datos(
            Plazo plazo,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            BigDecimal rentaMensual,
            BigDecimal depositoGarantia,
            boolean clausulaAllanamientoFuturo,
            boolean clausulaServiciosBasicos,
            boolean clausulaProhibicionSubarriendo,
            boolean clausulaNormasConvivencia,
            String condicionesAdicionales,
            EstadoContrato estado
    ) {}





    @Transactional(readOnly = true)
    public Listado<ContratoResponseDTO> listar(
            Long inquilinoId,
            Long habitacionId,
            Long propiedadId,
            String estado,
            Integer page,
            Integer size
    ){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();
        Long dueno = current.getRol() == Rol.SUPERADMIN ? null : current.getId();
        EstadoContrato filtroEstado = null;

        if(estado != null && !estado.isBlank()){

            try {
                filtroEstado = EstadoContrato.valueOf(estado.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new ReglaNegocioException("El estado debe ser ACTIVO, FINALIZADO o RESCINDIDO.");
            }

        }

        Specification<Contratos> filtro = Consultas.<Contratos>igual("habitacion.propiedad.propietario.id", dueno)
                .and(Consultas.igual("inquilino.id", inquilinoId))
                .and(Consultas.igual("habitacion.id", habitacionId))
                .and(Consultas.igual("habitacion.propiedad.id", propiedadId))
                .and(Consultas.igual("estado", filtroEstado));

        return Consultas.listar(repository, filtro, Sort.by("id"), page, size,
                lista -> lista.stream().map(this::toDTO).toList());

    }





    @Transactional(readOnly = true)
    public ContratoResponseDTO obtener(Long id){

        Optional<Contratos> contrato = buscar(id);

        if(contrato.isEmpty()){

            throw new RecursoNoEncontradoException("Contrato no encontrado.");

        }

        return toDTO(contrato.get());

    }





    /**
     * Crea un contrato suelto para un inquilino que ya existe (ej. una
     * renovación). La habitación del contrato es siempre la habitación
     * ACTUAL del inquilino: no se puede elegir otra.
     */
    @Transactional
    public ContratoResponseDTO guardar(ContratoRequestDTO dto){

        if(dto.getInquilinoId() == null){

            throw new ReglaNegocioException("El inquilino es obligatorio.");

        }

        Optional<Inquilinos> inquilino = buscarInquilino(dto.getInquilinoId());

        if(inquilino.isEmpty()){

            throw new ReglaNegocioException("El inquilino no existe.");

        }

        if(repository.existsByInquilinoIdAndEstado(dto.getInquilinoId(), EstadoContrato.ACTIVO)){

            throw new ConflictoException("El inquilino ya tiene un contrato activo. Finalízalo antes de crear uno nuevo.");

        }

        try {

            Contratos contrato = crearParaInquilino(inquilino.get(), dto);

            return toDTO(contrato);

        } catch (IllegalArgumentException e) {

            // Por si en el futuro este método llega a guardar algo antes de
            // validar: aseguramos que un error revierta todo lo hecho en la
            // transacción, no solo lo que devuelve este método.

            throw new ReglaNegocioException(e.getMessage());

        }

    }





    /**
     * Crea y guarda el contrato para un inquilino recién creado (o uno ya
     * existente, desde {@link #guardar}). Pensado para llamarse dentro de
     * la MISMA transacción que crea al inquilino; lanza
     * IllegalArgumentException (con el mensaje para el usuario) si algo no
     * es válido, para que el llamador revierta todo junto.
     *
     * A propósito SIN @Transactional: este método siempre se invoca desde
     * otro método @Transactional (InquilinosService.guardar() o
     * ContratosService.guardar()). Si tuviera su propia demarcación, el
     * interceptor de transacciones de Spring marcaría la transacción como
     * "rollback-only" en cuanto normalizar() lanza la excepción de
     * validación, aunque el llamador la capture después — y el commit
     * final terminaría en un UnexpectedRollbackException (500) en vez del
     * 400 con mensaje que se espera.
     */
    @Transactional
    public Contratos crearParaInquilino(Inquilinos inquilino, ContratoRequestDTO dto){

        Datos datos = normalizar(dto, inquilino.getHabitacion(), true);

        Contratos contrato = new Contratos();

        contrato.setInquilino(inquilino);
        contrato.setHabitacion(inquilino.getHabitacion());
        aplicar(contrato, datos);
        contrato.setEstado(EstadoContrato.ACTIVO);

        return repository.save(contrato);

    }





    @Transactional
    public ContratoResponseDTO actualizar(Long id, ContratoRequestDTO dto){

        Optional<Contratos> optional = buscar(id);

        if(optional.isEmpty()){

            throw new RecursoNoEncontradoException("Contrato no encontrado.");

        }

        Contratos contrato = optional.get();

        Datos datos;

        try {

            datos = normalizar(dto, contrato.getHabitacion(), false);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }

        aplicar(contrato, datos);

        if(datos.estado() != null && datos.estado() != contrato.getEstado()){

            contrato.setEstado(datos.estado());

            contrato.setFechaFinalizacion(
                    datos.estado() == EstadoContrato.ACTIVO ? null : LocalDate.now()
            );

        }

        return toDTO(repository.save(contrato));

    }





    /** Solo se pueden eliminar contratos que ya no están activos (son historial). */
    @Transactional
    public void eliminar(Long id){

        Optional<Contratos> contrato = buscar(id);

        if(contrato.isEmpty()){

            throw new RecursoNoEncontradoException("Contrato no encontrado.");

        }

        if(contrato.get().getEstado() == EstadoContrato.ACTIVO){

            throw new ConflictoException("No se puede eliminar un contrato activo. Finalízalo primero.");

        }

        repository.deleteById(id);

    }





    /**
     * Cierra (FINALIZADO) el contrato activo de un inquilino, si tiene uno.
     * Usado por InquilinosService al retirar o eliminar un inquilino.
     */
    @Transactional
    public void finalizarActivoDe(Long inquilinoId, LocalDate fecha){

        repository.findFirstByInquilinoIdAndEstadoOrderByIdDesc(inquilinoId, EstadoContrato.ACTIVO)
                .ifPresent(contrato -> {

                    contrato.setEstado(EstadoContrato.FINALIZADO);
                    contrato.setFechaFinalizacion(fecha);
                    repository.save(contrato);

                });

    }




    // ==================================================================
    // Auxiliares
    // ==================================================================

    private Optional<Contratos> buscar(Long id){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        return current.getRol() == Rol.SUPERADMIN
                ? repository.findById(id)
                : repository.findByIdAndHabitacionPropiedadPropietarioId(id, current.getId());

    }



    private Optional<Inquilinos> buscarInquilino(Long id){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        return current.getRol() == Rol.SUPERADMIN
                ? inquilinosRepository.findById(id)
                : inquilinosRepository.findByIdAndHabitacionPropiedadPropietarioId(id, current.getId());

    }



    private void aplicar(Contratos contrato, Datos datos){

        contrato.setPlazo(datos.plazo());
        contrato.setFechaInicio(datos.fechaInicio());
        contrato.setFechaFin(datos.fechaFin());
        contrato.setRentaMensual(datos.rentaMensual());
        contrato.setDepositoGarantia(datos.depositoGarantia());
        contrato.setClausulaAllanamientoFuturo(datos.clausulaAllanamientoFuturo());
        contrato.setClausulaServiciosBasicos(datos.clausulaServiciosBasicos());
        contrato.setClausulaProhibicionSubarriendo(datos.clausulaProhibicionSubarriendo());
        contrato.setClausulaNormasConvivencia(datos.clausulaNormasConvivencia());
        contrato.setCondicionesAdicionales(datos.condicionesAdicionales());

    }



    /**
     * Limpia y valida los campos. Lanza IllegalArgumentException con el
     * mensaje para el usuario si algo no es válido. "habitacionParaRenta" es
     * la habitación del contrato, de donde se toma el precio por defecto si
     * no se envía rentaMensual.
     */
    private Datos normalizar(ContratoRequestDTO dto, Habitaciones habitacionParaRenta, boolean esNuevo){

        String plazoTexto = texto(dto.getPlazo());

        if(plazoTexto == null){
            throw new IllegalArgumentException("El plazo del contrato es obligatorio.");
        }

        Plazo plazo;

        try {

            plazo = Plazo.valueOf(plazoTexto.trim().toUpperCase());

        } catch (IllegalArgumentException e) {

            throw new IllegalArgumentException(
                    "El plazo debe ser TRES_MESES, SEIS_MESES, UN_ANIO o PERSONALIZADO.");

        }


        String inicioTexto = texto(dto.getFechaInicio());

        if(inicioTexto == null){
            throw new IllegalArgumentException("La fecha de inicio del contrato es obligatoria.");
        }

        LocalDate fechaInicio;

        try {

            fechaInicio = LocalDate.parse(inicioTexto);

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException("La fecha de inicio no es válida (usa AAAA-MM-DD).");

        }


        // El término se calcula a partir del plazo. Solo en "Personalizado"
        // lo decide quien registra el contrato.
        LocalDate fechaFin;

        if(plazo == Plazo.PERSONALIZADO){

            String finTexto = texto(dto.getFechaFin());

            if(finTexto == null){
                throw new IllegalArgumentException(
                        "La fecha de término es obligatoria cuando el plazo es Personalizado.");
            }

            try {

                fechaFin = LocalDate.parse(finTexto);

            } catch (DateTimeParseException e) {

                throw new IllegalArgumentException("La fecha de término no es válida (usa AAAA-MM-DD).");

            }

            if(!fechaFin.isAfter(fechaInicio)){
                throw new IllegalArgumentException(
                        "La fecha de término debe ser posterior a la fecha de inicio.");
            }

        } else {

            fechaFin = switch (plazo) {
                case TRES_MESES -> fechaInicio.plusMonths(3);
                case SEIS_MESES -> fechaInicio.plusMonths(6);
                case UN_ANIO -> fechaInicio.plusMonths(12);
                default -> fechaInicio;
            };

        }


        BigDecimal rentaMensual = dto.getRentaMensual();

        if(rentaMensual == null || rentaMensual.compareTo(BigDecimal.ZERO) <= 0){
            rentaMensual = habitacionParaRenta.getPrecioMensual();
        }

        if(rentaMensual == null || rentaMensual.compareTo(BigDecimal.ZERO) <= 0){
            throw new IllegalArgumentException("La merced conductiva / renta mensual debe ser mayor a cero.");
        }


        BigDecimal depositoGarantia = dto.getDepositoGarantia();

        if(depositoGarantia == null){
            depositoGarantia = BigDecimal.ZERO;
        } else if(depositoGarantia.compareTo(BigDecimal.ZERO) < 0){
            throw new IllegalArgumentException("El depósito en garantía no puede ser negativo.");
        }


        String condiciones = texto(dto.getCondicionesAdicionales());

        if(condiciones != null && condiciones.length() > 1000){
            throw new IllegalArgumentException(
                    "Las condiciones adicionales no pueden superar los 1000 caracteres.");
        }


        EstadoContrato estado = null;

        if(!esNuevo && texto(dto.getEstado()) != null){

            try {

                estado = EstadoContrato.valueOf(dto.getEstado().trim().toUpperCase());

            } catch (IllegalArgumentException e) {

                throw new IllegalArgumentException(
                        "El estado debe ser ACTIVO, FINALIZADO o RESCINDIDO.");

            }

        }


        return new Datos(
                plazo,
                fechaInicio,
                fechaFin,
                rentaMensual,
                depositoGarantia,
                dto.getClausulaAllanamientoFuturo() == null || dto.getClausulaAllanamientoFuturo(),
                dto.getClausulaServiciosBasicos() == null || dto.getClausulaServiciosBasicos(),
                dto.getClausulaProhibicionSubarriendo() == null || dto.getClausulaProhibicionSubarriendo(),
                dto.getClausulaNormasConvivencia() == null || dto.getClausulaNormasConvivencia(),
                condiciones,
                estado
        );

    }



    /** Texto sin espacios en los extremos; null si está vacío. */
    private String texto(String valor){

        if(valor == null){
            return null;
        }

        String limpio = valor.trim();

        return limpio.isEmpty() ? null : limpio;

    }



    private ContratoResponseDTO toDTO(Contratos c){

        Habitaciones h = c.getHabitacion();

        return ContratoResponseDTO.builder()
                .id(c.getId())
                .inquilinoId(c.getInquilino().getId())
                .inquilinoNombre(c.getInquilino().getNombre())
                .habitacionId(h.getId())
                .habitacionNumero(h.getNumero())
                .propiedadId(h.getPropiedad().getId())
                .propiedadNombre(h.getPropiedad().getNombre())
                .plazo(c.getPlazo().name())
                .fechaInicio(c.getFechaInicio())
                .fechaFin(c.getFechaFin())
                .rentaMensual(c.getRentaMensual())
                .depositoGarantia(c.getDepositoGarantia())
                .clausulaAllanamientoFuturo(c.getClausulaAllanamientoFuturo())
                .clausulaServiciosBasicos(c.getClausulaServiciosBasicos())
                .clausulaProhibicionSubarriendo(c.getClausulaProhibicionSubarriendo())
                .clausulaNormasConvivencia(c.getClausulaNormasConvivencia())
                .condicionesAdicionales(c.getCondicionesAdicionales())
                .estado(c.getEstado().name())
                .fechaFinalizacion(c.getFechaFinalizacion())
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .build();

    }


}
