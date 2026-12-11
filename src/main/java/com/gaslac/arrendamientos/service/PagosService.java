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

import com.gaslac.arrendamientos.dto.PagoRequestDTO;
import com.gaslac.arrendamientos.dto.PagoResponseDTO;
import com.gaslac.arrendamientos.entity.Inquilinos;
import com.gaslac.arrendamientos.entity.Pagos;
import com.gaslac.arrendamientos.entity.Pagos.EstadoPago;
import com.gaslac.arrendamientos.entity.Pagos.MetodoPago;
import com.gaslac.arrendamientos.repository.InquilinosRepository;
import com.gaslac.arrendamientos.repository.PagosRepository;
import com.gaslac.arrendamientos.security.AuthenticatedUser;
import com.gaslac.arrendamientos.security.Rol;
import com.gaslac.arrendamientos.security.SecurityUtils;

import lombok.RequiredArgsConstructor;

/**
 * CRUD de pagos de renta. El SUPERADMIN gestiona todos; un ADMINISTRADOR
 * (propietario) solo los de los inquilinos de sus propias propiedades.
 */
@Service
@RequiredArgsConstructor
public class PagosService {

    private static final BigDecimal MONTO_MAXIMO = new BigDecimal("999999.99");

    private final PagosRepository repository;

    private final InquilinosRepository inquilinosRepository;


    /** Datos ya limpios y validados. Los null son "no enviado". */
    private record Datos(
            LocalDate periodo,
            BigDecimal monto,
            LocalDate fechaVencimiento,
            EstadoPago estado,
            LocalDate fechaPago,
            MetodoPago metodo,
            String notas
    ) {}





    @Transactional(readOnly = true)
    public Listado<PagoResponseDTO> listar(
            Long propiedadId,
            Long inquilinoId,
            String estado,
            Integer page,
            Integer size
    ){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();
        Long dueno = current.getRol() == Rol.SUPERADMIN ? null : current.getId();
        EstadoPago filtroEstado = null;

        if(estado != null && !estado.isBlank()){

            try {
                filtroEstado = EstadoPago.valueOf(estado.trim().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new ReglaNegocioException("El estado debe ser PENDIENTE o PAGADO.");
            }

        }

        Specification<Pagos> filtro = Consultas.<Pagos>igual("inquilino.habitacion.propiedad.propietario.id", dueno)
                .and(Consultas.igual("inquilino.habitacion.propiedad.id", propiedadId))
                .and(Consultas.igual("inquilino.id", inquilinoId))
                .and(Consultas.igual("estado", filtroEstado));

        return Consultas.listar(repository, filtro, Sort.by(Sort.Order.desc("periodo"), Sort.Order.desc("id")), page, size,
                lista -> lista.stream().map(this::toDTO).toList());

    }





    @Transactional(readOnly = true)
    public PagoResponseDTO obtener(Long id){

        Optional<Pagos> pago = buscar(id);

        if(pago.isEmpty()){

            throw new RecursoNoEncontradoException("Pago no encontrado.");

        }

        return toDTO(pago.get());

    }





    @Transactional
    public PagoResponseDTO guardar(PagoRequestDTO dto){

        if(dto.getInquilinoId() == null){

            throw new ReglaNegocioException("El inquilino es obligatorio.");

        }

        Datos datos;

        try {

            datos = normalizar(dto);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }


        Optional<Inquilinos> inquilino = buscarInquilino(dto.getInquilinoId());

        if(inquilino.isEmpty()){

            throw new ReglaNegocioException("El inquilino no existe.");

        }

        if(repository.existsByInquilinoIdAndPeriodo(inquilino.get().getId(), datos.periodo())){

            throw new ReglaNegocioException("Ese inquilino ya tiene un pago registrado para ese mes.");

        }


        Pagos pago = new Pagos();

        aplicar(pago, inquilino.get(), datos);


        return toDTO(repository.save(pago));

    }





    @Transactional
    public PagoResponseDTO actualizar(Long id, PagoRequestDTO dto){

        Optional<Pagos> optional = buscar(id);

        if(optional.isEmpty()){

            throw new RecursoNoEncontradoException("Pago no encontrado.");

        }

        Pagos pago = optional.get();


        Datos datos;

        try {

            datos = normalizar(dto);

        } catch (IllegalArgumentException e) {

            throw new ReglaNegocioException(e.getMessage());

        }


        // Si no se envía, se queda en el inquilino actual.
        Inquilinos inquilino = pago.getInquilino();

        if(dto.getInquilinoId() != null && !dto.getInquilinoId().equals(inquilino.getId())){

            Optional<Inquilinos> nuevo = buscarInquilino(dto.getInquilinoId());

            if(nuevo.isEmpty()){

                throw new ReglaNegocioException("El inquilino no existe.");

            }

            inquilino = nuevo.get();

        }

        if(repository.existsByInquilinoIdAndPeriodoAndIdNot(inquilino.getId(), datos.periodo(), id)){

            throw new ReglaNegocioException("Ese inquilino ya tiene un pago registrado para ese mes.");

        }


        aplicar(pago, inquilino, datos);


        return toDTO(repository.save(pago));

    }





    @Transactional
    public void eliminar(Long id){

        Optional<Pagos> pago = buscar(id);

        if(pago.isEmpty()){

            throw new RecursoNoEncontradoException("Pago no encontrado.");

        }

        repository.deleteById(id);

    }





    // ==================================================================
    // Auxiliares
    // ==================================================================

    private Optional<Pagos> buscar(Long id){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        return current.getRol() == Rol.SUPERADMIN
                ? repository.findById(id)
                : repository.findByIdAndInquilinoHabitacionPropiedadPropietarioId(id, current.getId());

    }



    private Optional<Inquilinos> buscarInquilino(Long id){

        AuthenticatedUser current = SecurityUtils.getCurrentUser();

        return current.getRol() == Rol.SUPERADMIN
                ? inquilinosRepository.findById(id)
                : inquilinosRepository.findByIdAndHabitacionPropiedadPropietarioId(id, current.getId());

    }



    /**
     * Pasa los datos validados al pago. PENDIENTE no lleva fecha ni método de
     * pago; PAGADO los completa con hoy y EFECTIVO si no se enviaron.
     */
    private void aplicar(Pagos pago, Inquilinos inquilino, Datos datos){

        pago.setInquilino(inquilino);
        pago.setPeriodo(datos.periodo());
        pago.setMonto(datos.monto());
        pago.setNotas(datos.notas());

        pago.setFechaVencimiento(
                datos.fechaVencimiento() != null
                        ? datos.fechaVencimiento()
                        : vencimientoPorDefecto(datos.periodo(), inquilino.getDiaPago())
        );

        // Si no se envía, se conserva el estado actual (PENDIENTE en un pago nuevo).
        if(datos.estado() != null){
            pago.setEstado(datos.estado());
        }

        if(pago.getEstado() == EstadoPago.PAGADO){

            pago.setFechaPago(
                    datos.fechaPago() != null ? datos.fechaPago()
                            : (pago.getFechaPago() != null ? pago.getFechaPago() : LocalDate.now())
            );

            pago.setMetodo(
                    datos.metodo() != null ? datos.metodo()
                            : (pago.getMetodo() != null ? pago.getMetodo() : MetodoPago.EFECTIVO)
            );

        } else {

            pago.setFechaPago(null);
            pago.setMetodo(null);

        }

    }



    /** Día de pago del inquilino dentro del mes (ajustado si el mes es más corto). */
    private LocalDate vencimientoPorDefecto(LocalDate periodo, Integer diaPago){

        int dia = diaPago == null ? 1 : diaPago;

        return periodo.withDayOfMonth(Math.min(dia, periodo.lengthOfMonth()));

    }



    /**
     * Limpia y valida los campos. Lanza IllegalArgumentException con el
     * mensaje para el usuario si algo no es válido. Periodo y monto son
     * siempre obligatorios.
     */
    private Datos normalizar(PagoRequestDTO dto){

        if(dto.getPeriodo() == null){
            throw new IllegalArgumentException("El mes a cobrar es obligatorio.");
        }

        LocalDate periodo = dto.getPeriodo().withDayOfMonth(1);


        BigDecimal monto = dto.getMonto();

        if(monto == null || monto.signum() <= 0){
            throw new IllegalArgumentException("El monto debe ser mayor a 0.");
        }

        if(monto.compareTo(MONTO_MAXIMO) > 0){
            throw new IllegalArgumentException("El monto no puede superar S/ 999,999.99.");
        }

        monto = monto.setScale(2, RoundingMode.HALF_UP);


        EstadoPago estado = null;

        if(texto(dto.getEstado()) != null){

            try {

                estado = EstadoPago.valueOf(dto.getEstado().trim().toUpperCase());

            } catch (IllegalArgumentException e) {

                throw new IllegalArgumentException("El estado debe ser PENDIENTE o PAGADO.");

            }

        }


        MetodoPago metodo = null;

        if(texto(dto.getMetodo()) != null){

            try {

                metodo = MetodoPago.valueOf(dto.getMetodo().trim().toUpperCase());

            } catch (IllegalArgumentException e) {

                throw new IllegalArgumentException("El método debe ser EFECTIVO, TRANSFERENCIA, YAPE o PLIN.");

            }

        }


        String notas = texto(dto.getNotas());

        if(notas != null && notas.length() > 300){
            throw new IllegalArgumentException("Las notas no pueden superar los 300 caracteres.");
        }


        return new Datos(periodo, monto, dto.getFechaVencimiento(), estado, dto.getFechaPago(), metodo, notas);

    }



    /** Texto sin espacios en los extremos; null si está vacío. */
    private String texto(String valor){

        if(valor == null){
            return null;
        }

        String limpio = valor.trim();

        return limpio.isEmpty() ? null : limpio;

    }



    private PagoResponseDTO toDTO(Pagos p){

        Inquilinos i = p.getInquilino();

        return PagoResponseDTO.builder()
                .id(p.getId())
                .inquilinoId(i.getId())
                .inquilinoNombre(i.getNombre())
                .habitacionId(i.getHabitacion().getId())
                .habitacionNumero(i.getHabitacion().getNumero())
                .propiedadId(i.getHabitacion().getPropiedad().getId())
                .propiedadNombre(i.getHabitacion().getPropiedad().getNombre())
                .periodo(p.getPeriodo())
                .monto(p.getMonto())
                .fechaVencimiento(p.getFechaVencimiento())
                .fechaPago(p.getFechaPago())
                .metodo(p.getMetodo() != null ? p.getMetodo().name() : null)
                .estado(p.getEstado().name())
                .vencido(p.getEstado() == EstadoPago.PENDIENTE
                        && p.getFechaVencimiento().isBefore(LocalDate.now()))
                .notas(p.getNotas())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();

    }


}
