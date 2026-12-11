package com.gaslac.arrendamientos.service;

import com.gaslac.arrendamientos.exception.AccesoDenegadoException;
import com.gaslac.arrendamientos.exception.ConflictoException;
import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import com.gaslac.arrendamientos.exception.ReglaNegocioException;
import org.springframework.transaction.annotation.Transactional;
import com.gaslac.arrendamientos.dto.PropiedadRequestDTO;
import com.gaslac.arrendamientos.entity.Ciudad;
import com.gaslac.arrendamientos.entity.Propiedades;
import com.gaslac.arrendamientos.entity.Usuarios;
import com.gaslac.arrendamientos.repository.CiudadRepository;
import com.gaslac.arrendamientos.repository.GastosRepository;
import com.gaslac.arrendamientos.repository.HabitacionesRepository;
import com.gaslac.arrendamientos.repository.PropiedadesRepository;
import com.gaslac.arrendamientos.repository.UsuariosRepository;
import com.gaslac.arrendamientos.security.AuthenticatedUser;
import com.gaslac.arrendamientos.security.Rol;
import com.gaslac.arrendamientos.security.SecurityUtils;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;


@Service
@RequiredArgsConstructor
public class PropiedadesService {


    private final PropiedadesRepository repository;

    private final CiudadRepository ciudadRepository;

    private final UsuariosRepository usuariosRepository;

    private final CuentaService cuentaService;

    private final HabitacionesRepository habitacionesRepository;

    private final GastosRepository gastosRepository;



    @Transactional(readOnly = true)
    public List<Propiedades> listar(){


        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        List<Propiedades> propiedades =
                current.getRol() == Rol.SUPERADMIN
                        ? repository.findAll()
                        : repository.findAllByPropietarioId(current.getId());


        return propiedades;

    }





    @Transactional(readOnly = true)
    public Propiedades obtener(Long id){


        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        Optional<Propiedades> propiedad =
                current.getRol() == Rol.SUPERADMIN
                        ? repository.findById(id)
                        : repository.findByIdAndPropietarioId(id, current.getId());



        if(propiedad.isEmpty()){

            throw new ReglaNegocioException("Propiedad no encontrada.");

        }



        return propiedad.get();

    }








    @Transactional
    public Propiedades guardar(
            PropiedadRequestDTO request
    ){



        if(request.getNombre() == null ||
                request.getNombre().trim().isEmpty()){

            throw new ReglaNegocioException("El nombre es obligatorio.");

        }



        if(request.getDireccion() == null ||
                request.getDireccion().trim().isEmpty()){

            throw new ReglaNegocioException("La dirección es obligatoria.");

        }



        if(request.getNumeroPisos() == null ||
                request.getNumeroPisos() <= 0){

            throw new ReglaNegocioException("El número de pisos debe ser mayor a 0.");

        }




        Optional<Ciudad> ciudad =
                ciudadRepository.findById(request.getCiudadId());



        if(ciudad.isEmpty()){

            throw new ReglaNegocioException("La ciudad no existe.");

        }



        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        Long propietarioId =
                current.getRol() == Rol.SUPERADMIN
                        ? request.getPropietarioId()
                        : current.getId();

        if(propietarioId == null){

            throw new ReglaNegocioException("El propietario es obligatorio.");

        }



        Optional<Usuarios> propietario =
                usuariosRepository.findByIdAndRol(propietarioId, Rol.ADMINISTRADOR);



        if(propietario.isEmpty()){

            throw new ReglaNegocioException("El propietario no existe.");

        }



        // Límite de propiedades de la cuenta: solo aplica a los propietarios
        // (ADMINISTRADOR). El SUPERADMIN puede registrar sin tope; para dar
        // más capacidad a un propietario basta con cambiarle de plan o subir
        // el propiedadesLimite de su plan.
        if(current.getRol() == Rol.ADMINISTRADOR){

            Integer permitidas = cuentaService.propiedadesPermitidas(propietario.get());

            if(permitidas != null
                    && repository.countByPropietarioId(propietarioId) >= permitidas){

                throw new AccesoDenegadoException("Alcanzaste el límite de " + permitidas
                        + " propiedad(es) de tu plan. "
                        + "Contacta al administrador para ampliarlo.");

            }

        }





        if(repository.existsByNombreIgnoreCaseAndPropietarioId(
                request.getNombre(),
                propietarioId
        )){

            throw new ReglaNegocioException("El propietario ya tiene una propiedad con ese nombre.");

        }





        Propiedades propiedad = new Propiedades();


        propiedad.setNombre(
                request.getNombre()
        );


        propiedad.setDireccion(
                request.getDireccion()
        );


        propiedad.setNumeroPisos(
                request.getNumeroPisos()
        );


        propiedad.setCiudad(
                ciudad.get()
        );


        propiedad.setPropietario(
                propietario.get()
        );



        return repository.save(propiedad);


    }









    @Transactional
    public Propiedades actualizar(
            Long id,
            PropiedadRequestDTO request
    ){



        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        Optional<Propiedades> optional =
                current.getRol() == Rol.SUPERADMIN
                        ? repository.findById(id)
                        : repository.findByIdAndPropietarioId(id, current.getId());



        if(optional.isEmpty()){

            throw new ReglaNegocioException("Propiedad no encontrada.");

        }



        Optional<Ciudad> ciudad =
                ciudadRepository.findById(request.getCiudadId());



        if(ciudad.isEmpty()){

            throw new ReglaNegocioException("La ciudad no existe.");

        }



        Long propietarioId =
                current.getRol() == Rol.SUPERADMIN
                        ? request.getPropietarioId()
                        : current.getId();

        if(propietarioId == null){

            throw new ReglaNegocioException("El propietario es obligatorio.");

        }



        Optional<Usuarios> propietario =
                usuariosRepository.findByIdAndRol(propietarioId, Rol.ADMINISTRADOR);



        if(propietario.isEmpty()){

            throw new ReglaNegocioException("El propietario no existe.");

        }





        if(repository.existsByNombreIgnoreCaseAndPropietarioIdAndIdNot(
                request.getNombre(),
                propietarioId,
                id
        )){

            throw new ReglaNegocioException("Ya existe una propiedad con ese nombre para el propietario.");

        }




        Propiedades propiedad = optional.get();



        propiedad.setNombre(
                request.getNombre()
        );


        propiedad.setDireccion(
                request.getDireccion()
        );


        propiedad.setNumeroPisos(
                request.getNumeroPisos()
        );


        propiedad.setCiudad(
                ciudad.get()
        );


        propiedad.setPropietario(
                propietario.get()
        );



        return repository.save(propiedad);


    }









    @Transactional
    public void eliminar(Long id){



        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        Optional<Propiedades> propiedad =
                current.getRol() == Rol.SUPERADMIN
                        ? repository.findById(id)
                        : repository.findByIdAndPropietarioId(id, current.getId());


        if(propiedad.isEmpty()){


            throw new RecursoNoEncontradoException("Propiedad no encontrada.");

        }



        if(habitacionesRepository.existsByPropiedadId(id)){

            throw new ConflictoException("No se puede eliminar: la propiedad tiene habitaciones registradas. Elimina primero sus habitaciones.");

        }



        if(gastosRepository.existsByPropiedadId(id)){

            throw new ConflictoException("No se puede eliminar: la propiedad tiene gastos registrados. Elimina primero sus gastos.");

        }



        repository.deleteById(id);



        return;


    }







}