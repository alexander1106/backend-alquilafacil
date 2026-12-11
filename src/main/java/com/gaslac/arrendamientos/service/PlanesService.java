package com.gaslac.arrendamientos.service;

import com.gaslac.arrendamientos.exception.ConflictoException;
import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import com.gaslac.arrendamientos.exception.ReglaNegocioException;
import org.springframework.transaction.annotation.Transactional;
import com.gaslac.arrendamientos.dto.ApiResponse;
import com.gaslac.arrendamientos.dto.PlanRequestDTO;
import com.gaslac.arrendamientos.entity.Planes;
import com.gaslac.arrendamientos.repository.PlanesRepository;
import com.gaslac.arrendamientos.repository.UsuariosRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


@Service
@RequiredArgsConstructor
public class PlanesService {

    private final PlanesRepository repository;
    private final UsuariosRepository usuariosRepository;

    @Transactional(readOnly = true)
    public List<Planes> listar() {
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Planes obtener(Long id) {
        Optional<Planes> plan = repository.findById(id);
        if(plan.isEmpty()){
            throw new RecursoNoEncontradoException("Plan no encontrado.");
        }
        return plan.get();
    }

    @Transactional
    public Planes guardar(PlanRequestDTO plan){

        validar(plan, null);

        // Se crea una entidad nueva: el cliente no puede fijar id
        // (evita sobrescribir un plan existente vía POST).
        Planes nuevo = new Planes();
        nuevo.setNombre(plan.getNombre().trim());
        nuevo.setPrecioMensual(plan.getPrecioMensual());
        nuevo.setCuartosLimite(plan.getCuartosLimite());
        nuevo.setPropiedadesLimite(plan.getPropiedadesLimite());
        nuevo.setDescripcion(plan.getDescripcion());
        nuevo.setDestacado(plan.getDestacado() != null ? plan.getDestacado() : false);
        nuevo.setBeneficios(plan.getBeneficios() != null ? plan.getBeneficios() : new ArrayList<>());
        nuevo.setActivo(plan.getActivo() != null ? plan.getActivo() : true);

        Planes guardado = repository.save(nuevo);
        return guardado;
    }


    @Transactional
    public Planes actualizar(Long id, PlanRequestDTO nuevo){
        Optional<Planes> optional = repository.findById(id);
        if(optional.isEmpty()){
            throw new RecursoNoEncontradoException("Plan no encontrado.");
        }

        validar(nuevo, id);

        Planes plan = optional.get();
        plan.setNombre(nuevo.getNombre().trim());
        plan.setPrecioMensual(nuevo.getPrecioMensual());
        plan.setCuartosLimite(nuevo.getCuartosLimite());

        // Si no se envía, se conserva el límite de propiedades actual.
        if(nuevo.getPropiedadesLimite() != null){
            plan.setPropiedadesLimite(nuevo.getPropiedadesLimite());
        }
        plan.setDescripcion(nuevo.getDescripcion());

        // Si no se envían, se conserva el valor actual.
        if(nuevo.getDestacado() != null){
            plan.setDestacado(nuevo.getDestacado());
        }
        if(nuevo.getActivo() != null){
            plan.setActivo(nuevo.getActivo());
        }
        if(nuevo.getBeneficios() != null){
            plan.getBeneficios().clear();
            plan.getBeneficios().addAll(nuevo.getBeneficios());
        }

        repository.save(plan);
        return plan;
    }

    @Transactional
    public void eliminar(Long id){
        if(!repository.existsById(id)){
            throw new RecursoNoEncontradoException("Plan no encontrado.");

        }
        if(usuariosRepository.existsByPlanId(id)){
            throw new ConflictoException("No se puede eliminar: el plan está asignado a uno o más propietarios. Desactívalo en su lugar.");
        }

        repository.deleteById(id);
        return;

    }

    /**
     * Lanza ReglaNegocioException si algo no es válido.
     */
    private void validar(PlanRequestDTO plan, Long idActual){

        if(plan.getNombre() == null || plan.getNombre().trim().isEmpty()){
            throw new ReglaNegocioException("El nombre del plan es obligatorio.");
        }

        String nombre = plan.getNombre().trim();

        boolean nombreDuplicado = idActual == null
                ? repository.existsByNombreIgnoreCase(nombre)
                : repository.existsByNombreIgnoreCaseAndIdNot(nombre, idActual);

        if(nombreDuplicado){
            throw new ReglaNegocioException("Ya existe un plan con ese nombre.");
        }

        // 0 es válido: el plan gratuito cuesta S/ 0.
        if(plan.getPrecioMensual() == null || plan.getPrecioMensual().compareTo(BigDecimal.ZERO) < 0){
            throw new ReglaNegocioException("El precio mensual es obligatorio y no puede ser negativo (usa 0 para un plan gratuito).");
        }

        if(plan.getCuartosLimite() == null || plan.getCuartosLimite() <= 0){
            throw new ReglaNegocioException("El límite de habitaciones debe ser mayor a cero (usa 999 para ilimitadas).");
        }

        // Al crear es obligatorio; al editar, si no se envía se conserva el actual.
        boolean faltaPropiedades = idActual == null && plan.getPropiedadesLimite() == null;

        if(faltaPropiedades
                || (plan.getPropiedadesLimite() != null && plan.getPropiedadesLimite() <= 0)){
            throw new ReglaNegocioException("El límite de propiedades debe ser mayor a cero (usa 999 para ilimitadas).");
        }

        return;
    }
}
