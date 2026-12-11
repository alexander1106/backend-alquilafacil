package com.gaslac.arrendamientos.service;

import com.gaslac.arrendamientos.exception.AccesoDenegadoException;
import com.gaslac.arrendamientos.exception.ApiException;
import com.gaslac.arrendamientos.exception.ConflictoException;
import com.gaslac.arrendamientos.exception.RecursoNoEncontradoException;
import com.gaslac.arrendamientos.exception.ReglaNegocioException;
import org.springframework.transaction.annotation.Transactional;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.gaslac.arrendamientos.dto.HabitacionRequestDTO;
import com.gaslac.arrendamientos.dto.HabitacionResponseDTO;
import com.gaslac.arrendamientos.entity.Habitaciones;
import com.gaslac.arrendamientos.entity.Habitaciones.EstadoHabitacion;
import com.gaslac.arrendamientos.entity.Inquilinos.EstadoInquilino;
import com.gaslac.arrendamientos.entity.Propiedades;
import com.gaslac.arrendamientos.repository.HabitacionesRepository;
import com.gaslac.arrendamientos.repository.InquilinosRepository;
import com.gaslac.arrendamientos.repository.MantenimientoRepository;
import com.gaslac.arrendamientos.repository.PropiedadesRepository;
import com.gaslac.arrendamientos.security.AuthenticatedUser;
import com.gaslac.arrendamientos.security.Rol;
import com.gaslac.arrendamientos.security.SecurityUtils;

import lombok.RequiredArgsConstructor;

/**
 * CRUD de habitaciones. El SUPERADMIN gestiona todas; un ADMINISTRADOR
 * (propietario) solo las de sus propias propiedades.
 */
@Service
@RequiredArgsConstructor
public class HabitacionesService {

    private static final int MAX_FOTOS = 10;

    private static final int MAX_SERVICIOS = 20;

    private static final Pattern TELEFONO = Pattern.compile("^[0-9+()\\-\\s]{6,20}$");

    private final HabitacionesRepository repository;

    private final PropiedadesRepository propiedadesRepository;

    private final InquilinosRepository inquilinosRepository;

    private final MantenimientoRepository mantenimientoRepository;

    private final CuentaService cuentaService;

    private final FotoStorageService fotoStorage;


    /** Datos ya limpios y validados. null en estado/fotos/servicios = no enviado. */
    private record Datos(
            String numero,
            String tipo,
            Integer piso,
            BigDecimal precioMensual,
            BigDecimal garantia,
            EstadoHabitacion estado,
            String telefonoContacto,
            String descripcion,
            List<String> fotos,
            List<String> servicios
    ) {}





    @Transactional(readOnly = true)
    public List<HabitacionResponseDTO> listar(Long propiedadId){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        List<Habitaciones> habitaciones;

        if(current.getRol() == Rol.SUPERADMIN){

            habitaciones = propiedadId == null
                    ? repository.findAll()
                    : repository.findAllByPropiedadId(propiedadId);

        } else {

            habitaciones = propiedadId == null
                    ? repository.findAllByPropiedadPropietarioId(current.getId())
                    : repository.findAllByPropiedadIdAndPropiedadPropietarioId(
                            propiedadId, current.getId());

        }

        return habitaciones.stream().map(this::toDTO).toList();

    }





    @Transactional(readOnly = true)
    public HabitacionResponseDTO obtener(Long id){

        Optional<Habitaciones> habitacion = buscar(id);

        if(habitacion.isEmpty()){

            throw new RecursoNoEncontradoException("Habitación no encontrada.");

        }

        return toDTO(habitacion.get());

    }





    @Transactional
    public HabitacionResponseDTO guardar(HabitacionRequestDTO dto){

        if(dto.getPropiedadId() == null){

            throw new ReglaNegocioException("La propiedad es obligatoria.");

        }

        Datos datos;

        try {

            datos = normalizar(dto);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }


        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        Optional<Propiedades> propiedad = buscarPropiedad(dto.getPropiedadId(), current);

        if(propiedad.isEmpty()){

            throw new ReglaNegocioException("La propiedad no existe.");

        }


        validarPiso(datos.piso(), propiedad.get());


        // Límite de habitaciones del plan: solo aplica a los propietarios
        // (ADMINISTRADOR). El SUPERADMIN puede registrar sin tope.
        if(current.getRol() == Rol.ADMINISTRADOR){

            Integer permitidas =
                    cuentaService.habitacionesPermitidas(propiedad.get().getPropietario());

            if(permitidas != null
                    && repository.countByPropiedadPropietarioId(current.getId()) >= permitidas){

                throw new AccesoDenegadoException("Alcanzaste el límite de " + permitidas
                        + " habitación(es) de tu plan. "
                        + "Contacta al administrador para ampliarlo.");

            }

        }


        if(repository.existsByPropiedadIdAndNumeroIgnoreCase(
                propiedad.get().getId(), datos.numero())){

            throw new ConflictoException("Ya existe una habitación con ese número en la propiedad.");

        }


        Habitaciones habitacion = new Habitaciones();

        habitacion.setPropiedad(propiedad.get());
        habitacion.setNumero(datos.numero());
        habitacion.setTipo(datos.tipo());
        habitacion.setPiso(datos.piso());
        habitacion.setPrecioMensual(datos.precioMensual());
        habitacion.setGarantia(datos.garantia());
        habitacion.setEstado(
                datos.estado() != null ? datos.estado() : EstadoHabitacion.DISPONIBLE);
        habitacion.setTelefonoContacto(datos.telefonoContacto());
        habitacion.setDescripcion(datos.descripcion());
        habitacion.setFotos(datos.fotos() != null ? datos.fotos() : new ArrayList<>());
        habitacion.setServicios(datos.servicios() != null ? datos.servicios() : new ArrayList<>());


        return toDTO(repository.save(habitacion));

    }





    @Transactional
    public HabitacionResponseDTO actualizar(Long id, HabitacionRequestDTO dto){

        Optional<Habitaciones> optional = buscar(id);

        if(optional.isEmpty()){

            throw new RecursoNoEncontradoException("Habitación no encontrada.");

        }

        Habitaciones habitacion = optional.get();


        Datos datos;

        try {

            datos = normalizar(dto);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }


        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        // Una habitación con inquilino activo debe seguir ocupada: para
        // liberarla hay que retirar al inquilino.
        if(datos.estado() != null
                && datos.estado() != EstadoHabitacion.OCUPADA
                && inquilinosRepository.existsByHabitacionIdAndEstado(id, EstadoInquilino.ACTIVO)){

            throw new ConflictoException("La habitación tiene un inquilino activo. Retira al inquilino para liberarla.");

        }


        // Si no se envía propiedadId, se queda en la misma propiedad.
        Propiedades propiedad = habitacion.getPropiedad();

        if(dto.getPropiedadId() != null
                && !dto.getPropiedadId().equals(propiedad.getId())){

            Optional<Propiedades> nueva = buscarPropiedad(dto.getPropiedadId(), current);

            if(nueva.isEmpty()){

                throw new ReglaNegocioException("La propiedad no existe.");

            }

            propiedad = nueva.get();

        }


        validarPiso(datos.piso(), propiedad);


        if(repository.existsByPropiedadIdAndNumeroIgnoreCaseAndIdNot(
                propiedad.getId(), datos.numero(), id)){

            throw new ConflictoException("Ya existe otra habitación con ese número en la propiedad.");

        }


        // Fotos que el usuario quitó: se borran del disco después de guardar.
        List<String> fotosQuitadas = new ArrayList<>();

        if(datos.fotos() != null){

            for(String anterior : habitacion.getFotos()){

                if(!datos.fotos().contains(anterior)){
                    fotosQuitadas.add(anterior);
                }

            }

        }


        habitacion.setPropiedad(propiedad);
        habitacion.setNumero(datos.numero());
        habitacion.setTipo(datos.tipo());
        habitacion.setPiso(datos.piso());
        habitacion.setPrecioMensual(datos.precioMensual());
        habitacion.setGarantia(datos.garantia());
        habitacion.setTelefonoContacto(datos.telefonoContacto());
        habitacion.setDescripcion(datos.descripcion());

        // Si no se envían, se conserva el valor actual.
        if(datos.estado() != null){
            habitacion.setEstado(datos.estado());
        }

        if(datos.fotos() != null){
            habitacion.getFotos().clear();
            habitacion.getFotos().addAll(datos.fotos());
        }

        if(datos.servicios() != null){
            habitacion.getServicios().clear();
            habitacion.getServicios().addAll(datos.servicios());
        }


        Habitaciones guardada = repository.save(habitacion);

        fotosQuitadas.forEach(fotoStorage::eliminarSiEsLocal);


        return toDTO(guardada);

    }





    @Transactional
    public void eliminar(Long id){

        Optional<Habitaciones> habitacion = buscar(id);

        if(habitacion.isEmpty()){

            throw new RecursoNoEncontradoException("Habitación no encontrada.");

        }


        if(habitacion.get().getEstado() == EstadoHabitacion.OCUPADA){

            throw new ConflictoException("No se puede eliminar una habitación ocupada. Cambia su estado primero.");

        }


        if(inquilinosRepository.existsByHabitacionId(id)){

            throw new ConflictoException("No se puede eliminar: la habitación tiene inquilinos registrados (historial). Elimina primero esos registros.");

        }


        if(mantenimientoRepository.existsByHabitacionId(id)){

            throw new ConflictoException("No se puede eliminar: la habitación tiene tickets de mantenimiento registrados. Elimina primero esos tickets.");

        }


        List<String> fotos = new ArrayList<>(habitacion.get().getFotos());

        repository.deleteById(id);

        fotos.forEach(fotoStorage::eliminarSiEsLocal);


    }





    /** Sube una foto desde el PC o celular y devuelve su URL. */
    @Transactional
    public Map<String, String> subirFoto(MultipartFile archivo){

        try {

            String url = fotoStorage.guardar(archivo);

            return Map.of("url", url);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        } catch (IOException e) {

            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar la foto. Intenta nuevamente.");

        }

    }





    // ==================================================================
    // Auxiliares
    // ==================================================================

    private Optional<Habitaciones> buscar(Long id){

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



    private void validarPiso(Integer piso, Propiedades propiedad){

        if(propiedad.getNumeroPisos() != null && piso > propiedad.getNumeroPisos()){

            throw new ReglaNegocioException("La propiedad tiene " + propiedad.getNumeroPisos()
                    + " piso(s); el piso de la habitación no puede ser mayor.");

        }

    }



    /**
     * Limpia y valida los campos. Lanza IllegalArgumentException con el
     * mensaje para el usuario si algo no es válido.
     */
    private Datos normalizar(HabitacionRequestDTO dto){

        String numero = texto(dto.getNumero());

        if(numero == null){
            throw new IllegalArgumentException("El número de habitación es obligatorio.");
        }

        if(numero.length() > 30){
            throw new IllegalArgumentException("El número de habitación no puede superar los 30 caracteres.");
        }


        String tipo = texto(dto.getTipo());

        if(tipo == null){
            throw new IllegalArgumentException("El tipo de habitación es obligatorio.");
        }

        if(tipo.length() > 50){
            throw new IllegalArgumentException("El tipo de habitación no puede superar los 50 caracteres.");
        }


        if(dto.getPiso() == null || dto.getPiso() < 1){
            throw new IllegalArgumentException("El piso debe ser 1 o mayor.");
        }


        if(dto.getPrecioMensual() == null
                || dto.getPrecioMensual().compareTo(BigDecimal.ZERO) <= 0){
            throw new IllegalArgumentException("El precio mensual debe ser mayor a cero.");
        }

        BigDecimal precio = dto.getPrecioMensual().setScale(2, RoundingMode.HALF_UP);

        if(precio.compareTo(new BigDecimal("999999.99")) > 0){
            throw new IllegalArgumentException("El precio mensual es demasiado alto.");
        }


        BigDecimal garantia = null;

        if(dto.getGarantia() != null){

            if(dto.getGarantia().compareTo(BigDecimal.ZERO) < 0){
                throw new IllegalArgumentException("La garantía no puede ser negativa.");
            }

            garantia = dto.getGarantia().setScale(2, RoundingMode.HALF_UP);

            if(garantia.compareTo(new BigDecimal("999999.99")) > 0){
                throw new IllegalArgumentException("La garantía es demasiado alta.");
            }

        }


        EstadoHabitacion estado = null;

        if(texto(dto.getEstado()) != null){

            try {

                estado = EstadoHabitacion.valueOf(dto.getEstado().trim().toUpperCase());

            } catch (IllegalArgumentException e) {

                throw new IllegalArgumentException(
                        "El estado debe ser DISPONIBLE, OCUPADA, RESERVADA o MANTENIMIENTO.");

            }

        }


        String telefono = texto(dto.getTelefonoContacto());

        if(telefono != null && !TELEFONO.matcher(telefono).matches()){
            throw new IllegalArgumentException("El teléfono de contacto no es válido.");
        }


        String descripcion = texto(dto.getDescripcion());

        if(descripcion != null && descripcion.length() > 1000){
            throw new IllegalArgumentException("La descripción no puede superar los 1000 caracteres.");
        }


        return new Datos(
                numero,
                tipo,
                dto.getPiso(),
                precio,
                garantia,
                estado,
                telefono,
                descripcion,
                normalizarFotos(dto.getFotos()),
                normalizarServicios(dto.getServicios())
        );

    }



    /** null si no se envió la lista (= no cambiar). */
    private List<String> normalizarFotos(List<String> fotos){

        if(fotos == null){
            return null;
        }

        List<String> limpias = new ArrayList<>();

        for(int i = 0; i < fotos.size(); i++){

            String url = texto(fotos.get(i));

            if(url == null){
                continue;
            }

            if(!urlFotoValida(url)){
                throw new IllegalArgumentException(
                        "La foto " + (i + 1) + " no es una URL válida (usa un enlace http/https o sube la imagen).");
            }

            if(!limpias.contains(url)){
                limpias.add(url);
            }

        }

        if(limpias.size() > MAX_FOTOS){
            throw new IllegalArgumentException("Solo puedes agregar hasta " + MAX_FOTOS + " fotos.");
        }

        return limpias;

    }



    /** Acepta las fotos subidas al servidor o enlaces http/https. */
    private boolean urlFotoValida(String url){

        if(FotoStorageService.esUrlLocal(url)){
            return true;
        }

        if(url.length() > 500){
            return false;
        }

        try {

            URI uri = URI.create(url);

            String esquema = uri.getScheme();

            return esquema != null
                    && (esquema.equalsIgnoreCase("http") || esquema.equalsIgnoreCase("https"))
                    && uri.getHost() != null;

        } catch (IllegalArgumentException e) {

            return false;

        }

    }



    /** null si no se envió la lista (= no cambiar). */
    private List<String> normalizarServicios(List<String> servicios){

        if(servicios == null){
            return null;
        }

        LinkedHashSet<String> limpios = new LinkedHashSet<>();

        for(String servicio : servicios){

            String s = texto(servicio);

            if(s == null){
                continue;
            }

            if(s.length() > 60){
                throw new IllegalArgumentException("Cada servicio no puede superar los 60 caracteres.");
            }

            limpios.add(s);

        }

        if(limpios.size() > MAX_SERVICIOS){
            throw new IllegalArgumentException("Solo puedes agregar hasta " + MAX_SERVICIOS + " servicios.");
        }

        return new ArrayList<>(limpios);

    }



    /** Texto sin espacios en los extremos; null si está vacío. */
    private String texto(String valor){

        if(valor == null){
            return null;
        }

        String limpio = valor.trim();

        return limpio.isEmpty() ? null : limpio;

    }



    private HabitacionResponseDTO toDTO(Habitaciones h){

        Propiedades p = h.getPropiedad();

        List<String> fotos = new ArrayList<>(h.getFotos());

        return HabitacionResponseDTO.builder()
                .id(h.getId())
                .propiedadId(p.getId())
                .propiedadNombre(p.getNombre())
                .ciudadNombre(p.getCiudad() != null ? p.getCiudad().getNombre() : null)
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
                .updatedAt(h.getUpdatedAt())
                .build();

    }


}
