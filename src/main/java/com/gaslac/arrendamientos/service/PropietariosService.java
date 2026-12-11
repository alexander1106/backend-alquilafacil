package com.gaslac.arrendamientos.service;


import com.gaslac.arrendamientos.exception.ConflictoException;
import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import com.gaslac.arrendamientos.exception.ReglaNegocioException;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.gaslac.arrendamientos.dto.PropietarioRequestDTO;
import com.gaslac.arrendamientos.dto.PropietarioResponseDTO;
import com.gaslac.arrendamientos.entity.Ciudad;
import com.gaslac.arrendamientos.entity.Planes;
import com.gaslac.arrendamientos.entity.Usuarios;
import com.gaslac.arrendamientos.entity.Usuarios.EstadoCuenta;
import com.gaslac.arrendamientos.entity.Usuarios.EstadoPagoPlan;
import com.gaslac.arrendamientos.repository.CiudadRepository;
import com.gaslac.arrendamientos.repository.PagosPlataformaRepository;
import com.gaslac.arrendamientos.repository.PlanesRepository;
import com.gaslac.arrendamientos.repository.TicketsSoporteRepository;
import com.gaslac.arrendamientos.repository.PropiedadesRepository;
import com.gaslac.arrendamientos.repository.UsuariosRepository;
import com.gaslac.arrendamientos.security.Rol;

import lombok.RequiredArgsConstructor;


/**
 * Gestiona las cuentas de los propietarios: son filas de la tabla usuarios
 * con rol ADMINISTRADOR. El SUPERADMIN nunca aparece en estos endpoints.
 */
@Service
@RequiredArgsConstructor
public class PropietariosService {



    private final UsuariosRepository repository;

    private final CiudadRepository ciudadRepository;

    private final PlanesRepository planesRepository;

    private final PropiedadesRepository propiedadesRepository;

    private final PagosPlataformaRepository pagosPlataformaRepository;

    private final TicketsSoporteRepository ticketsSoporteRepository;

    private final PasswordEncoder passwordEncoder;






    @Transactional(readOnly = true)
    public List<PropietarioResponseDTO> listar(){


        List<PropietarioResponseDTO> propietarios =
                repository.findAllByRol(Rol.ADMINISTRADOR)
                        .stream()
                        .map(this::toResponseDTO)
                        .toList();


        return propietarios;

    }





    @Transactional(readOnly = true)
    public PropietarioResponseDTO obtener(Long id){


        return repository.findByIdAndRol(id, Rol.ADMINISTRADOR)
                .map(this::toResponseDTO)
                .orElseThrow(() -> new RecursoNoEncontradoException("Propietario no encontrado."));

    }






    @Transactional
    public PropietarioResponseDTO guardar(
            PropietarioRequestDTO dto
    ){


        validarObligatorios(dto, true);


        String usuario = dto.getUsuario().trim();

        String email = dto.getEmail().trim();

        String telefono = dto.getTelefono().trim();


        // usuario, email y teléfono son únicos en TODA la tabla usuarios
        // (incluido el SUPERADMIN), así el login nunca es ambiguo.
        if(repository.existsByUsuarioIgnoreCase(usuario)){

            throw new ReglaNegocioException("El usuario ya existe.");

        }


        if(repository.existsByEmailIgnoreCase(email)){

            throw new ReglaNegocioException("El email ya está registrado.");

        }


        if(repository.existsByTelefono(telefono)){

            throw new ReglaNegocioException("El teléfono ya está registrado.");

        }




        Ciudad ciudad = ciudadRepository.findById(dto.getCiudadId())
                .orElse(null);


        if(ciudad == null){

            throw new ReglaNegocioException("La ciudad no existe.");

        }



        Planes plan = planesRepository.findById(dto.getPlanId())
                .orElse(null);


        if(plan == null){

            throw new ReglaNegocioException("El plan no existe.");

        }


        EstadoCuenta estadoCuenta;
        EstadoPagoPlan estadoPagoPlan;

        try {

            estadoCuenta = parseEstadoCuenta(dto.getEstadoCuenta());
            estadoPagoPlan = parseEstadoPagoPlan(dto.getEstadoPagoPlan());

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }




        Usuarios propietario = new Usuarios();

        propietario.setRol(Rol.ADMINISTRADOR);

        propietario.setNombre(dto.getNombre().trim());

        propietario.setUsuario(usuario);

        propietario.setEmail(email);

        propietario.setTelefono(telefono);

        propietario.setCiudad(ciudad);

        propietario.setPlan(plan);

        propietario.setEstadoCuenta(
                estadoCuenta != null ? estadoCuenta : EstadoCuenta.activo
        );

        propietario.setEstadoPagoPlan(
                estadoPagoPlan != null ? estadoPagoPlan : EstadoPagoPlan.EN_PRUEBA
        );


        propietario.setPasswordHash(
                passwordEncoder.encode(dto.getPassword())
        );



        Usuarios guardado =
                repository.save(propietario);



        return toResponseDTO(guardado);


    }










    @Transactional
    public PropietarioResponseDTO actualizar(
            Long id,
            PropietarioRequestDTO dto
    ){



        Usuarios propietario =
                repository.findByIdAndRol(id, Rol.ADMINISTRADOR)
                .orElse(null);



        if(propietario == null){

            throw new RecursoNoEncontradoException("Propietario no encontrado.");

        }



        validarObligatorios(dto, false);


        String usuario = dto.getUsuario().trim();

        String email = dto.getEmail().trim();

        String telefono = dto.getTelefono().trim();



        if(repository.existsByUsuarioIgnoreCaseAndIdNot(usuario, id)){

            throw new ReglaNegocioException("El usuario ya existe.");

        }


        if(repository.existsByEmailIgnoreCaseAndIdNot(email, id)){

            throw new ReglaNegocioException("El email ya existe.");

        }


        if(repository.existsByTelefonoAndIdNot(telefono, id)){

            throw new ReglaNegocioException("El teléfono ya está registrado.");

        }




        Ciudad ciudad =
                ciudadRepository.findById(dto.getCiudadId())
                .orElse(null);


        Planes plan =
                planesRepository.findById(dto.getPlanId())
                .orElse(null);


        if(ciudad == null){

            throw new ReglaNegocioException("Ciudad no encontrada.");

        }


        if(plan == null){

            throw new ReglaNegocioException("Plan no encontrado.");

        }


        EstadoCuenta estadoCuenta;
        EstadoPagoPlan estadoPagoPlan;

        try {

            estadoCuenta = parseEstadoCuenta(dto.getEstadoCuenta());
            estadoPagoPlan = parseEstadoPagoPlan(dto.getEstadoPagoPlan());

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }




        propietario.setNombre(dto.getNombre().trim());

        propietario.setUsuario(usuario);

        propietario.setEmail(email);

        propietario.setTelefono(telefono);

        propietario.setCiudad(ciudad);

        propietario.setPlan(plan);


        // Si no se envían, se conserva el estado actual.
        if(estadoCuenta != null){
            propietario.setEstadoCuenta(estadoCuenta);
        }

        if(estadoPagoPlan != null){
            propietario.setEstadoPagoPlan(estadoPagoPlan);
        }



        if(dto.getPassword()!=null &&
                !dto.getPassword().isBlank()){


            propietario.setPasswordHash(
                    passwordEncoder.encode(dto.getPassword())
            );

        }




        Usuarios guardado =
                repository.save(propietario);



        return toResponseDTO(guardado);

    }









    @Transactional
    public void eliminar(Long id){


        if(!repository.existsByIdAndRol(id, Rol.ADMINISTRADOR)){


            throw new RecursoNoEncontradoException("Propietario no encontrado.");

        }



        if(propiedadesRepository.existsByPropietarioId(id)){

            throw new ConflictoException("No se puede eliminar: el propietario tiene propiedades registradas. Inactiva su cuenta en su lugar.");

        }



        if(pagosPlataformaRepository.existsByPropietarioId(id)){

            throw new ConflictoException("No se puede eliminar: el propietario tiene cobros de suscripción registrados. Inactiva su cuenta en su lugar.");

        }

        if(ticketsSoporteRepository.existsByPropietarioId(id)){

            throw new ConflictoException("No se puede eliminar: el propietario tiene tickets de soporte registrados. Inactiva su cuenta en su lugar.");

        }



        repository.deleteById(id);



    }






    /**
     * Campos obligatorios. La contraseña solo lo es al crear.
     * Devuelve un error 400, o null si todo está bien.
     */
    private void validarObligatorios(
            PropietarioRequestDTO dto,
            boolean esNuevo
    ){

        if(vacio(dto.getNombre())){
            throw new ReglaNegocioException("El nombre del propietario es obligatorio.");
        }

        if(vacio(dto.getUsuario())){
            throw new ReglaNegocioException("El usuario de ingreso es obligatorio.");
        }

        if(vacio(dto.getEmail())){
            throw new ReglaNegocioException("El correo electrónico es obligatorio.");
        }

        if(vacio(dto.getTelefono())){
            throw new ReglaNegocioException("El teléfono es obligatorio.");
        }

        if(esNuevo && vacio(dto.getPassword())){
            throw new ReglaNegocioException("La contraseña inicial es obligatoria.");
        }

        if(dto.getCiudadId() == null){
            throw new ReglaNegocioException("La ciudad es obligatoria.");
        }

        if(dto.getPlanId() == null){
            throw new ReglaNegocioException("El plan es obligatorio.");
        }

    }



    private boolean vacio(String texto){

        return texto == null || texto.trim().isEmpty();

    }



    /** null si no se envió; IllegalArgumentException si el valor no es válido. */
    private EstadoCuenta parseEstadoCuenta(String valor){

        if(vacio(valor)){
            return null;
        }

        try {
            return EstadoCuenta.valueOf(valor.trim().toLowerCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "El estado de la cuenta debe ser \"activo\" o \"inactivo\".");
        }

    }



    /** null si no se envió; IllegalArgumentException si el valor no es válido. */
    private EstadoPagoPlan parseEstadoPagoPlan(String valor){

        if(vacio(valor)){
            return null;
        }

        try {
            return EstadoPagoPlan.valueOf(valor.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "El estado de pago debe ser \"AL_DIA\", \"VENCIDO\" o \"EN_PRUEBA\".");
        }

    }






    private PropietarioResponseDTO toResponseDTO(Usuarios p){

        return PropietarioResponseDTO.builder()
                .id(p.getId())
                .nombre(p.getNombre())
                .usuario(p.getUsuario())
                .email(p.getEmail())
                .telefono(p.getTelefono())
                .ciudadId(p.getCiudad() != null ? p.getCiudad().getId() : null)
                .ciudadNombre(p.getCiudad() != null ? p.getCiudad().getNombre() : null)
                .planId(p.getPlan() != null ? p.getPlan().getId() : null)
                .planNombre(p.getPlan() != null ? p.getPlan().getNombre() : null)
                .estadoCuenta(p.getEstadoCuenta().name())
                .estadoPagoPlan(p.getEstadoPagoPlan() != null ? p.getEstadoPagoPlan().name() : null)
                .fechaRegistro(p.getFechaRegistro())
                .build();

    }


}
