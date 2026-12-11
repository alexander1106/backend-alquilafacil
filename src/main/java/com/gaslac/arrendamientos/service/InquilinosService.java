package com.gaslac.arrendamientos.service;

import com.gaslac.arrendamientos.dto.Listado;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import com.gaslac.arrendamientos.exception.ConflictoException;
import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import com.gaslac.arrendamientos.exception.ReglaNegocioException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.gaslac.arrendamientos.dto.ContratoResponseDTO;
import com.gaslac.arrendamientos.dto.InquilinoRequestDTO;
import com.gaslac.arrendamientos.dto.InquilinoResponseDTO;
import com.gaslac.arrendamientos.dto.InquilinoRetiroDTO;
import com.gaslac.arrendamientos.entity.Contratos;
import com.gaslac.arrendamientos.entity.Contratos.EstadoContrato;
import com.gaslac.arrendamientos.entity.Habitaciones;
import com.gaslac.arrendamientos.entity.Habitaciones.EstadoHabitacion;
import com.gaslac.arrendamientos.entity.Inquilinos;
import com.gaslac.arrendamientos.entity.Inquilinos.EstadoInquilino;
import com.gaslac.arrendamientos.repository.ContratosRepository;
import com.gaslac.arrendamientos.repository.HabitacionesRepository;
import com.gaslac.arrendamientos.repository.InquilinosRepository;
import com.gaslac.arrendamientos.repository.PagosRepository;
import com.gaslac.arrendamientos.security.AuthenticatedUser;
import com.gaslac.arrendamientos.security.Rol;
import com.gaslac.arrendamientos.security.SecurityUtils;

import lombok.RequiredArgsConstructor;

/**
 * CRUD de inquilinos. El SUPERADMIN gestiona todos; un ADMINISTRADOR
 * (propietario) solo los de las habitaciones de sus propiedades.
 *
 * Reglas:
 *  - registrar un inquilino ocupa su habitación (OCUPADA); solo se acepta
 *    una habitación DISPONIBLE o RESERVADA;
 *  - retirarlo (o borrarlo si está activo) libera la habitación;
 *  - no puede haber dos inquilinos ACTIVOS con el mismo DNI dentro de los
 *    inquilinos de un mismo propietario.
 */
@Service
@RequiredArgsConstructor
public class InquilinosService {

    /**
     * DNI peruano (8 dígitos) o Carné de Extranjería (alfanumérico, 8 a 12
     * caracteres). El formato exacto del CE varía; si tu operación necesita
     * uno más estricto, ajusta este patrón.
     */
    private static final Pattern DNI = Pattern.compile("^(\\d{8}|[A-Za-z0-9]{8,12})$");

    private static final Pattern TELEFONO = Pattern.compile("^[0-9+()\\-\\s]{6,20}$");

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final InquilinosRepository repository;

    private final HabitacionesRepository habitacionesRepository;

    private final ContratosRepository contratosRepository;

    private final PagosRepository pagosRepository;

    private final ContratosService contratosService;


    /** Datos ya limpios y validados. */
    private record Datos(
            String nombre,
            String dni,
            String telefono,
            String email,
            LocalDate fechaIngreso,
            Integer diaPago
    ) {}





    @Transactional(readOnly = true)
    public Listado<InquilinoResponseDTO> listar(
            Long propiedadId,
            Long habitacionId,
            String estado,
            Integer page,
            Integer size
    ){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();
        Long dueno = current.getRol() == Rol.SUPERADMIN ? null : current.getId();
        EstadoInquilino filtroEstado = null;

        if(estado != null && !estado.isBlank()){

            try {
                filtroEstado = EstadoInquilino.valueOf(estado.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new ReglaNegocioException("El estado debe ser ACTIVO o RETIRADO.");
            }

        }

        Specification<Inquilinos> filtro = Consultas.<Inquilinos>igual("habitacion.propiedad.propietario.id", dueno)
                .and(Consultas.igual("habitacion.propiedad.id", propiedadId))
                .and(Consultas.igual("habitacion.id", habitacionId))
                .and(Consultas.igual("estado", filtroEstado));

        return Consultas.listar(repository, filtro, Sort.by("id"), page, size,
                this::toDTOs);

    }





    @Transactional(readOnly = true)
    public InquilinoResponseDTO obtener(Long id){

        Optional<Inquilinos> inquilino = buscar(id);

        if(inquilino.isEmpty()){

            throw new RecursoNoEncontradoException("Inquilino no encontrado.");

        }

        return toDTO(inquilino.get());

    }





    @Transactional
    public InquilinoResponseDTO guardar(InquilinoRequestDTO dto){

        if(dto.getHabitacionId() == null){

            throw new ReglaNegocioException("La habitación es obligatoria.");

        }

        Datos datos;

        try {

            datos = normalizar(dto);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }


        Optional<Habitaciones> habitacion = buscarHabitacion(dto.getHabitacionId());

        if(habitacion.isEmpty()){

            throw new ReglaNegocioException("La habitación no existe.");

        }

        validarHabitacion(habitacion.get(), dto.getPropiedadId());


        Long propietarioId = habitacion.get().getPropiedad().getPropietario().getId();

        if(repository.existsByDniAndEstadoAndHabitacionPropiedadPropietarioId(
                datos.dni(), EstadoInquilino.ACTIVO, propietarioId)){

            throw new ConflictoException("Ya hay un inquilino activo con ese DNI.");

        }


        Inquilinos inquilino = new Inquilinos();

        inquilino.setHabitacion(habitacion.get());
        aplicar(inquilino, datos);
        inquilino.setEstado(EstadoInquilino.ACTIVO);

        habitacion.get().setEstado(EstadoHabitacion.OCUPADA);
        habitacionesRepository.save(habitacion.get());

        Inquilinos guardado = repository.save(inquilino);


        // "Generar Contrato de Arrendamiento": si se envía, se crea en la
        // MISMA transacción. Si el contrato no es válido, todo se revierte
        // (el inquilino tampoco queda creado ni la habitación ocupada).
        if(dto.getContrato() != null){

            try {

                contratosService.crearParaInquilino(guardado, dto.getContrato());

            } catch (IllegalArgumentException e) {

                // El contrato no es válido: hay que deshacer TODO (el
                // inquilino recién guardado y la habitación que se marcó
                // OCUPADA), no solo devolver el error. Como seguimos dentro
                // del mismo @Transactional y vamos a retornar normalmente
                // (sin relanzar la excepción), hay que marcar la
                // transacción para rollback a mano: si no, Spring la
                // confirmaría tal cual, dejando el inquilino creado sin
                // contrato pese al error devuelto al cliente.

                throw new ReglaNegocioException(e.getMessage());

            }

        }


        return toDTO(guardado);

    }





    @Transactional
    public InquilinoResponseDTO actualizar(Long id, InquilinoRequestDTO dto){

        Optional<Inquilinos> optional = buscar(id);

        if(optional.isEmpty()){

            throw new RecursoNoEncontradoException("Inquilino no encontrado.");

        }

        Inquilinos inquilino = optional.get();


        Datos datos;

        try {

            datos = normalizar(dto);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }


        if(inquilino.getFechaSalida() != null
                && datos.fechaIngreso().isAfter(inquilino.getFechaSalida())){

            throw new ReglaNegocioException("La fecha de ingreso no puede ser posterior a la fecha de salida.");

        }


        // Si no se envía habitacionId, el inquilino se queda en su habitación.
        Habitaciones actual = inquilino.getHabitacion();

        Habitaciones destino = actual;

        boolean cambiaHabitacion =
                dto.getHabitacionId() != null
                && !dto.getHabitacionId().equals(actual.getId());

        if(cambiaHabitacion){

            if(inquilino.getEstado() != EstadoInquilino.ACTIVO){

                throw new ConflictoException("No se puede cambiar de habitación a un inquilino retirado.");

            }

            Optional<Habitaciones> nueva = buscarHabitacion(dto.getHabitacionId());

            if(nueva.isEmpty()){

                throw new ReglaNegocioException("La habitación no existe.");

            }

            validarHabitacion(nueva.get(), dto.getPropiedadId());

            destino = nueva.get();

        }


        if(inquilino.getEstado() == EstadoInquilino.ACTIVO){

            Long propietarioId = destino.getPropiedad().getPropietario().getId();

            if(repository.existsByDniAndEstadoAndHabitacionPropiedadPropietarioIdAndIdNot(
                    datos.dni(), EstadoInquilino.ACTIVO, propietarioId, id)){

                throw new ConflictoException("Ya hay otro inquilino activo con ese DNI.");

            }

        }


        if(cambiaHabitacion){

            // La habitación anterior se libera y la nueva pasa a ocupada.
            if(actual.getEstado() == EstadoHabitacion.OCUPADA){
                actual.setEstado(EstadoHabitacion.DISPONIBLE);
                habitacionesRepository.save(actual);
            }

            destino.setEstado(EstadoHabitacion.OCUPADA);
            habitacionesRepository.save(destino);

            inquilino.setHabitacion(destino);

        }

        aplicar(inquilino, datos);


        return toDTO(repository.save(inquilino));

    }





    /**
     * Retira al inquilino: queda como RETIRADO (historial) y su habitación
     * pasa a DISPONIBLE.
     */
    @Transactional
    public InquilinoResponseDTO retirar(Long id, InquilinoRetiroDTO dto){

        Optional<Inquilinos> optional = buscar(id);

        if(optional.isEmpty()){

            throw new RecursoNoEncontradoException("Inquilino no encontrado.");

        }

        Inquilinos inquilino = optional.get();

        if(inquilino.getEstado() == EstadoInquilino.RETIRADO){

            throw new ConflictoException("El inquilino ya fue retirado.");

        }


        LocalDate salida = LocalDate.now();

        if(dto != null && dto.getFechaSalida() != null && !dto.getFechaSalida().isBlank()){

            try {

                salida = LocalDate.parse(dto.getFechaSalida().trim());

            } catch (DateTimeParseException e) {

                throw new ReglaNegocioException("La fecha de salida no es válida (usa AAAA-MM-DD).");

            }

        }

        if(salida.isBefore(inquilino.getFechaIngreso())){

            throw new ReglaNegocioException("La fecha de salida no puede ser anterior a la fecha de ingreso.");

        }


        inquilino.setEstado(EstadoInquilino.RETIRADO);
        inquilino.setFechaSalida(salida);

        liberarHabitacion(inquilino.getHabitacion());

        contratosService.finalizarActivoDe(inquilino.getId(), salida);


        return toDTO(repository.save(inquilino));

    }





    /** Elimina el registro. Si estaba activo, su habitación queda disponible. */
    @Transactional
    public void eliminar(Long id){

        Optional<Inquilinos> optional = buscar(id);

        if(optional.isEmpty()){

            throw new RecursoNoEncontradoException("Inquilino no encontrado.");

        }

        Inquilinos inquilino = optional.get();

        if(contratosRepository.existsByInquilinoId(id)){

            throw new ConflictoException("No se puede eliminar: el inquilino tiene contratos registrados (historial). Elimina primero esos contratos.");

        }

        if(pagosRepository.existsByInquilinoId(id)){

            throw new ConflictoException("No se puede eliminar: el inquilino tiene pagos registrados (historial). Elimina primero esos pagos.");

        }

        if(inquilino.getEstado() == EstadoInquilino.ACTIVO){
            liberarHabitacion(inquilino.getHabitacion());
        }

        repository.delete(inquilino);


    }





    // ==================================================================
    // Auxiliares
    // ==================================================================

    private Optional<Inquilinos> buscar(Long id){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        return current.getRol() == Rol.SUPERADMIN
                ? repository.findById(id)
                : repository.findByIdAndHabitacionPropiedadPropietarioId(id, current.getId());

    }



    private Optional<Habitaciones> buscarHabitacion(Long id){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        return current.getRol() == Rol.SUPERADMIN
                ? habitacionesRepository.findById(id)
                : habitacionesRepository.findByIdAndPropiedadPropietarioId(id, current.getId());

    }



    /** La habitación debe coincidir con la propiedad indicada (si se envió) y estar libre. */
    private void validarHabitacion(
            Habitaciones habitacion,
            Long propiedadId
    ){

        if(propiedadId != null
                && !propiedadId.equals(habitacion.getPropiedad().getId())){

            throw new ReglaNegocioException("La habitación no pertenece a la propiedad indicada.");

        }

        EstadoHabitacion estado = habitacion.getEstado();

        if(estado != EstadoHabitacion.DISPONIBLE && estado != EstadoHabitacion.RESERVADA){

            throw new ConflictoException("La habitación no está disponible (estado: " + estado.name() + ").");

        }

    }



    private void liberarHabitacion(Habitaciones habitacion){

        if(habitacion.getEstado() == EstadoHabitacion.OCUPADA){

            habitacion.setEstado(EstadoHabitacion.DISPONIBLE);

            habitacionesRepository.save(habitacion);

        }

    }



    private void aplicar(Inquilinos inquilino, Datos datos){

        inquilino.setNombre(datos.nombre());
        inquilino.setDni(datos.dni());
        inquilino.setTelefono(datos.telefono());
        inquilino.setEmail(datos.email());
        inquilino.setFechaIngreso(datos.fechaIngreso());
        inquilino.setDiaPago(datos.diaPago());

    }



    /**
     * Limpia y valida los campos. Lanza IllegalArgumentException con el
     * mensaje para el usuario si algo no es válido.
     */
    private Datos normalizar(InquilinoRequestDTO dto){

        String nombre = texto(dto.getNombre());

        if(nombre == null){
            throw new IllegalArgumentException("El nombre completo es obligatorio.");
        }

        if(nombre.length() > 150){
            throw new IllegalArgumentException("El nombre no puede superar los 150 caracteres.");
        }


        String dni = texto(dto.getDni());

        if(dni == null){
            throw new IllegalArgumentException("El DNI es obligatorio.");
        }

        if(!DNI.matcher(dni).matches()){
            throw new IllegalArgumentException(
                    "El documento debe ser un DNI de 8 dígitos o un Carné de Extranjería válido.");
        }


        String telefono = texto(dto.getTelefono());

        if(telefono == null){
            throw new IllegalArgumentException("El teléfono es obligatorio.");
        }

        if(!TELEFONO.matcher(telefono).matches()){
            throw new IllegalArgumentException("El teléfono no es válido.");
        }


        String email = texto(dto.getEmail());

        if(email != null && (email.length() > 150 || !EMAIL.matcher(email).matches())){
            throw new IllegalArgumentException("El email no es válido.");
        }


        String fecha = texto(dto.getFechaIngreso());

        if(fecha == null){
            throw new IllegalArgumentException("La fecha de ingreso es obligatoria.");
        }

        LocalDate fechaIngreso;

        try {

            fechaIngreso = LocalDate.parse(fecha);

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException("La fecha de ingreso no es válida (usa AAAA-MM-DD).");

        }


        if(dto.getDiaPago() == null){
            throw new IllegalArgumentException("El día de pago es obligatorio.");
        }

        if(dto.getDiaPago() < 1 || dto.getDiaPago() > 31){
            throw new IllegalArgumentException("El día de pago debe estar entre 1 y 31.");
        }


        return new Datos(nombre, dni, telefono, email, fechaIngreso, dto.getDiaPago());

    }



    /** Texto sin espacios en los extremos; null si está vacío. */
    private String texto(String valor){

        if(valor == null){
            return null;
        }

        String limpio = valor.trim();

        return limpio.isEmpty() ? null : limpio;

    }



    /** Convierte una lista trayendo los contratos activos en una sola consulta (sin N+1). */
    private List<InquilinoResponseDTO> toDTOs(List<Inquilinos> inquilinos){

        Map<Long, Contratos> activos = contratosRepository
                .findAllByInquilinoIdInAndEstado(inquilinos.stream().map(Inquilinos::getId).toList(), EstadoContrato.ACTIVO)
                .stream()
                .collect(Collectors.toMap(c -> c.getInquilino().getId(), c -> c,
                        (a, b) -> a.getId() > b.getId() ? a : b));

        return inquilinos.stream()
                .map(i -> toDTO(i, activos.get(i.getId())))
                .toList();

    }


    private InquilinoResponseDTO toDTO(Inquilinos i){

        return toDTO(i, contratosRepository
                .findFirstByInquilinoIdAndEstadoOrderByIdDesc(i.getId(), EstadoContrato.ACTIVO)
                .orElse(null));

    }


    private InquilinoResponseDTO toDTO(Inquilinos i, Contratos contratoActivo){

        Habitaciones h = i.getHabitacion();

        return InquilinoResponseDTO.builder()
                .id(i.getId())
                .nombre(i.getNombre())
                .dni(i.getDni())
                .telefono(i.getTelefono())
                .email(i.getEmail())
                .propiedadId(h.getPropiedad().getId())
                .propiedadNombre(h.getPropiedad().getNombre())
                .habitacionId(h.getId())
                .habitacionNumero(h.getNumero())
                .fechaIngreso(i.getFechaIngreso())
                .diaPago(i.getDiaPago())
                .estado(i.getEstado().name())
                .fechaSalida(i.getFechaSalida())
                .createdAt(i.getCreatedAt())
                .updatedAt(i.getUpdatedAt())
                .contratoActivo(contratoActivo != null ? contratoDTO(contratoActivo) : null)
                .build();

    }



    private ContratoResponseDTO contratoDTO(Contratos c){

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
