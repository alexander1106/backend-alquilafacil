package com.gaslac.arrendamientos.service;

import com.gaslac.arrendamientos.exception.ConflictoException;
import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import com.gaslac.arrendamientos.exception.ReglaNegocioException;
import org.springframework.transaction.annotation.Transactional;
import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.dto.CiudadRequestDTO;
import com.gaslac.arrendamientos.entity.Ciudad;
import com.gaslac.arrendamientos.repository.CiudadRepository;
import com.gaslac.arrendamientos.repository.PropiedadesRepository;
import com.gaslac.arrendamientos.repository.UsuariosRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;


@Service
@RequiredArgsConstructor
public class CiudadService {


    private final CiudadRepository repository;
    private final UsuariosRepository usuariosRepository;
    private final PropiedadesRepository propiedadesRepository;



    @Transactional(readOnly = true)
    public List<Ciudad> listar(){

        return repository.findAll();
    }




    @Transactional(readOnly = true)
    public Ciudad obtener(Long id){

        Optional<Ciudad> ciudad = repository.findById(id);


        if(ciudad.isEmpty()){

            throw new RecursoNoEncontradoException("Ciudad no encontrada.");
        }



        return ciudad.get();

    }





    @Transactional
    public Ciudad guardar(CiudadRequestDTO ciudad){


        if(ciudad.getNombre() == null || ciudad.getNombre().trim().isEmpty()){

            throw new ReglaNegocioException("El nombre de la ciudad es obligatorio.");

        }



        String nombre = ciudad.getNombre().trim();


        validarCampos(nombre, ciudad);


        if(repository.existsByNombreIgnoreCase(nombre)){


            throw new ConflictoException("La ciudad ya existe.");

        }


        // Se crea una entidad nueva: el cliente no puede fijar id
        // (evita sobrescribir una ciudad existente vía POST).
        Ciudad nueva = new Ciudad();
        nueva.setNombre(nombre);
        nueva.setDepartamento(ciudad.getDepartamento().trim());
        nueva.setNotas(limpiarNotas(ciudad.getNotas()));
        nueva.setActivo(ciudad.getActivo() == null || ciudad.getActivo());
        nueva.setDestacado(ciudad.getDestacado() != null && ciudad.getDestacado());


        Ciudad guardada = repository.save(nueva);



        return guardada;

    }





    @Transactional
    public Ciudad actualizar(Long id, CiudadRequestDTO request){


        Optional<Ciudad> optional = repository.findById(id);



        if(optional.isEmpty()){

            throw new RecursoNoEncontradoException("Ciudad no encontrada.");
        }



        if(request.getNombre()==null || request.getNombre().trim().isEmpty()){

            throw new ReglaNegocioException("El nombre es obligatorio.");
        }




        String nombre = request.getNombre().trim();


        validarCampos(nombre, request);


        if(repository.existsByNombreIgnoreCaseAndIdNot(
                nombre,
                id
        )){


            throw new ConflictoException("Ya existe otra ciudad con ese nombre.");

        }



        Ciudad ciudad = optional.get();


        ciudad.setNombre(nombre);
        ciudad.setDepartamento(request.getDepartamento().trim());
        ciudad.setNotas(limpiarNotas(request.getNotas()));

        // Si no se envían "activo" o "destacado" se conserva el valor actual
        // (las columnas son NOT NULL y un null provocaría un error 500).
        if(request.getActivo() != null){
            ciudad.setActivo(request.getActivo());
        }

        if(request.getDestacado() != null){
            ciudad.setDestacado(request.getDestacado());
        }



        repository.save(ciudad);



        return ciudad;

    }






    @Transactional
    public void eliminar(Long id){


        Optional<Ciudad> ciudad = repository.findById(id);



        if(ciudad.isEmpty()){

            throw new RecursoNoEncontradoException("Ciudad no encontrada.");

        }



        if(usuariosRepository.existsByCiudadId(id)
                || propiedadesRepository.existsByCiudadId(id)){

            throw new ConflictoException("No se puede eliminar: la ciudad está en uso por propietarios o propiedades. Desactívala en su lugar.");

        }



        repository.deleteById(id);



    }




    /**
     * Valida departamento (obligatorio) y longitudes máximas.
     * Lanza ReglaNegocioException si algo no es válido.
     */
    private void validarCampos(String nombre, CiudadRequestDTO datos){

        String mensaje = null;

        if(datos.getDepartamento() == null || datos.getDepartamento().trim().isEmpty()){
            mensaje = "El departamento o región es obligatorio.";
        }
        else if(nombre.length() > 100){
            mensaje = "El nombre no puede superar los 100 caracteres.";
        }
        else if(datos.getDepartamento().trim().length() > 100){
            mensaje = "El departamento no puede superar los 100 caracteres.";
        }
        else if(datos.getNotas() != null && datos.getNotas().trim().length() > 250){
            mensaje = "Las notas no pueden superar los 250 caracteres.";
        }

        if(mensaje == null){
            return;
        }

        throw new ReglaNegocioException(mensaje);

    }



    /** Notas vacías o en blanco se guardan como null. */
    private String limpiarNotas(String notas){

        if(notas == null || notas.trim().isEmpty()){
            return null;
        }

        return notas.trim();

    }


}