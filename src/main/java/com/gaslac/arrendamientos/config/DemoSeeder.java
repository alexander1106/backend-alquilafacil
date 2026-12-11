package com.gaslac.arrendamientos.config;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.gaslac.arrendamientos.entity.Ciudad;
import com.gaslac.arrendamientos.entity.Contratos;
import com.gaslac.arrendamientos.entity.Contratos.EstadoContrato;
import com.gaslac.arrendamientos.entity.Contratos.Plazo;
import com.gaslac.arrendamientos.entity.Gastos;
import com.gaslac.arrendamientos.entity.Gastos.CategoriaGasto;
import com.gaslac.arrendamientos.entity.Habitaciones;
import com.gaslac.arrendamientos.entity.Habitaciones.EstadoHabitacion;
import com.gaslac.arrendamientos.entity.Inquilinos;
import com.gaslac.arrendamientos.entity.Inquilinos.EstadoInquilino;
import com.gaslac.arrendamientos.entity.MantenimientoTickets;
import com.gaslac.arrendamientos.entity.MantenimientoTickets.EstadoTicket;
import com.gaslac.arrendamientos.entity.MantenimientoTickets.Prioridad;
import com.gaslac.arrendamientos.entity.Pagos;
import com.gaslac.arrendamientos.entity.Pagos.EstadoPago;
import com.gaslac.arrendamientos.entity.Pagos.MetodoPago;
import com.gaslac.arrendamientos.entity.PagosPlataforma;
import com.gaslac.arrendamientos.entity.Planes;
import com.gaslac.arrendamientos.entity.Propiedades;
import com.gaslac.arrendamientos.entity.TicketsSoporte;
import com.gaslac.arrendamientos.entity.TicketsSoporte.EstadoSoporte;
import com.gaslac.arrendamientos.entity.Usuarios;
import com.gaslac.arrendamientos.entity.Usuarios.EstadoCuenta;
import com.gaslac.arrendamientos.entity.Usuarios.EstadoPagoPlan;
import com.gaslac.arrendamientos.repository.CiudadRepository;
import com.gaslac.arrendamientos.repository.ContratosRepository;
import com.gaslac.arrendamientos.repository.GastosRepository;
import com.gaslac.arrendamientos.repository.HabitacionesRepository;
import com.gaslac.arrendamientos.repository.InquilinosRepository;
import com.gaslac.arrendamientos.repository.MantenimientoRepository;
import com.gaslac.arrendamientos.repository.PagosPlataformaRepository;
import com.gaslac.arrendamientos.repository.PagosRepository;
import com.gaslac.arrendamientos.repository.PlanesRepository;
import com.gaslac.arrendamientos.repository.PropiedadesRepository;
import com.gaslac.arrendamientos.repository.TicketsSoporteRepository;
import com.gaslac.arrendamientos.repository.UsuariosRepository;
import com.gaslac.arrendamientos.security.Rol;

import lombok.RequiredArgsConstructor;

/**
 * Crea al arrancar el propietario de demostración (rol ADMINISTRADOR) con una
 * propiedad, habitaciones, inquilinos, contratos y tickets de mantenimiento de
 * ejemplo, para el botón "Demo Directa" de la landing. Se desactiva con
 * app.demo.enabled=false.
 *
 * Es idempotente: si el usuario demo ya existe lo reutiliza, y los datos de
 * ejemplo solo se cargan mientras la cuenta no tenga ningún inquilino.
 *
 * La contraseña es aleatoria: a la cuenta solo se entra por /api/auth/demo.
 * Ninguna habitación de esta cuenta queda DISPONIBLE: lo que muestra el catálogo
 * público lo crea CatalogoDemoSeeder en otra cuenta.
 *
 * Corre después del SuperAdminSeeder (que solo actúa con la tabla vacía) y
 * nunca impide el arranque de la app si algo falla.
 */
@Component
@Order(2)
@RequiredArgsConstructor
public class DemoSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoSeeder.class);

    /** Habitaciones que crea la demo: el plan de la cuenta tiene que permitirlas. */
    private static final int HABITACIONES_DEMO = 6;

    /** Nombre del plan que creaban las versiones anteriores solo para la demo. */
    private static final String PLAN_ANTIGUO = "Plan Demo";

    private final UsuariosRepository usuariosRepository;
    private final CiudadRepository ciudadRepository;
    private final PlanesRepository planesRepository;
    private final PropiedadesRepository propiedadesRepository;
    private final HabitacionesRepository habitacionesRepository;
    private final InquilinosRepository inquilinosRepository;
    private final ContratosRepository contratosRepository;
    private final MantenimientoRepository mantenimientoRepository;
    private final PagosRepository pagosRepository;
    private final GastosRepository gastosRepository;
    private final TicketsSoporteRepository ticketsSoporteRepository;
    private final PagosPlataformaRepository pagosPlataformaRepository;
    private final PasswordEncoder passwordEncoder;
    private final PlatformTransactionManager transactionManager;

    @Value("${app.demo.enabled}")
    private boolean enabled;

    @Value("${app.demo.nombre}")
    private String nombre;

    @Value("${app.demo.usuario}")
    private String usuario;

    @Value("${app.demo.email}")
    private String email;

    @Override
    public void run(String... args) {

        if (!enabled) {
            return;
        }

        try {

            // Una sola transacción: las relaciones LAZY se leen sin error y,
            // si algo falla, no queda la demo a medias.
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> {

                Usuarios demo = obtenerOCrearDemo();

                if (demo != null) {
                    cargarDatosEjemplo(demo);
                    cargarPagos(demo);
                    cargarGastos(demo);
                    cargarSoporte(demo);
                    cargarCobrosPlataforma(demo);
                }

            });

        } catch (Exception e) {

            log.warn("No se pudo preparar la cuenta demo: {}", e.getMessage());

        }
    }


    private Usuarios obtenerOCrearDemo() {

        Usuarios existente = usuariosRepository.findByUsuarioIgnoreCase(usuario).orElse(null);

        if (existente != null) {

            Planes anterior = existente.getPlan();

            // Sin plan, con uno más chico que sus datos o con el antiguo "Plan Demo": pasa al Pro.
            if (anterior == null || !alcanzaParaDemo(anterior) || PLAN_ANTIGUO.equals(anterior.getNombre())) {
                existente.setPlan(planParaDemo());
                existente.setEstadoPagoPlan(EstadoPagoPlan.AL_DIA);
                existente = usuariosRepository.saveAndFlush(existente);

                if (anterior != null && PLAN_ANTIGUO.equals(anterior.getNombre())
                        && !usuariosRepository.existsByPlanId(anterior.getId())) {
                    planesRepository.delete(anterior);
                }
            } else {
                planParaDemo();
            }

            return existente;
        }

        if (usuariosRepository.existsByEmailIgnoreCase(email)) {
            log.warn("No se creó la cuenta demo: el email '{}' ya lo usa otra cuenta.", email);
            return null;
        }


        Ciudad ciudad = ciudadDemo();

        Planes plan = planParaDemo();


        String password = UUID.randomUUID().toString();

        Usuarios demo = new Usuarios();
        demo.setRol(Rol.ADMINISTRADOR);
        demo.setNombre(nombre);
        demo.setUsuario(usuario);
        demo.setEmail(email);
        demo.setTelefono("900000000");
        demo.setCiudad(ciudad);
        demo.setPlan(plan);
        demo.setEstadoCuenta(EstadoCuenta.activo);
        demo.setEstadoPagoPlan(EstadoPagoPlan.AL_DIA);
        demo.setPasswordHash(passwordEncoder.encode(password));

        log.info("Se creó la cuenta demo (usuario='{}').", usuario);

        return usuariosRepository.save(demo);

    }


    private void cargarDatosEjemplo(Usuarios demo) {

        if (!inquilinosRepository.findAllByHabitacionPropiedadPropietarioId(demo.getId()).isEmpty()) {
            return;
        }


        Propiedades propiedad = propiedadesRepository.findAllByPropietarioId(demo.getId()).stream()
                .findFirst()
                .orElseGet(() -> crearPropiedad(demo));

        Map<String, Habitaciones> cuartos = new HashMap<>();

        for (Habitaciones h : habitacionesRepository.findAllByPropiedadId(propiedad.getId())) {
            cuartos.put(h.getNumero(), h);
        }


        Habitaciones h101 = cuarto(cuartos, propiedad, "101", "Individual", 1, "350.00");
        Habitaciones h102 = cuarto(cuartos, propiedad, "102", "Doble", 1, "480.00");
        Habitaciones h103 = cuarto(cuartos, propiedad, "103", "Individual", 1, "360.00");
        Habitaciones h201 = cuarto(cuartos, propiedad, "201", "Suite", 2, "650.00");
        Habitaciones h202 = cuarto(cuartos, propiedad, "202", "Individual", 2, "380.00");
        Habitaciones h203 = cuarto(cuartos, propiedad, "203", "Doble", 2, "500.00");


        LocalDate hoy = LocalDate.now();

        // Inquilinos activos: ocupan su habitación.
        alquilar(h101, "Carlos Mendoza Ruiz", "45871236", "987100101", "carlos.mendoza@correo.com",
                5, hoy.minusMonths(8), Plazo.UN_ANIO, 12);

        alquilar(h102, "Lucía Fernández Vargas", "70234518", "987100102", "lucia.fernandez@correo.com",
                10, hoy.minusMonths(4), Plazo.SEIS_MESES, 6);

        // Contrato de 3 meses que vence en pocos días: sirve para ver las alertas.
        alquilar(h103, "Jorge Paredes Salas", "42658791", "987100103", null,
                15, hoy.minusMonths(3).plusDays(12), Plazo.TRES_MESES, 3);

        alquilar(h201, "Ana Torres Quispe", "76543210", "987100201", "ana.torres@correo.com",
                1, hoy.minusMonths(1), Plazo.UN_ANIO, 12);


        // Historial: un inquilino que ya se retiró de la 103.
        retirado(h103, "Miguel Ríos Castillo", "40123987", "987100999",
                hoy.minusMonths(9), hoy.minusMonths(4));


        h202.setEstado(EstadoHabitacion.MANTENIMIENTO);
        h203.setEstado(EstadoHabitacion.RESERVADA);

        habitacionesRepository.saveAll(cuartos.values());


        mantenimientoRepository.save(ticket(propiedad, h102, "Fuga en lavamanos",
                Prioridad.ALTA, EstadoTicket.ABIERTO, "Gotea desde la llave; el inquilino reporta humedad."));

        mantenimientoRepository.save(ticket(propiedad, h202, "Cortocircuito en tomacorriente",
                Prioridad.URGENTE, EstadoTicket.EN_PROCESO, "Se cortó la luz del cuarto. Electricista programado."));

        mantenimientoRepository.save(ticket(propiedad, h101, "Foco del pasillo quemado",
                Prioridad.BAJA, EstadoTicket.RESUELTO, "Reemplazado por foco LED."));

        mantenimientoRepository.save(ticket(propiedad, h201, "La puerta no cierra bien",
                Prioridad.MEDIA, EstadoTicket.ABIERTO, null));

        mantenimientoRepository.save(ticket(propiedad, h103, "Pintura descascarada en la pared",
                Prioridad.BAJA, EstadoTicket.CANCELADO, "Se pintará al cambiar de inquilino."));


        log.info("Se cargaron los datos de ejemplo de la cuenta demo.");

    }


    /**
     * Borra todos los datos de la cuenta demo y la deja como recién creada. Sirve
     * para que lo que un visitante haya cambiado o borrado no se quede para el
     * siguiente. Solo toca la cuenta demo.
     */
    public void reiniciar() {

        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {

            usuariosRepository.findByUsuarioIgnoreCase(usuario).ifPresent(this::borrarDatos);

            Usuarios demo = obtenerOCrearDemo();

            if (demo != null) {
                cargarDatosEjemplo(demo);
                cargarPagos(demo);
                cargarGastos(demo);
                cargarSoporte(demo);
                cargarCobrosPlataforma(demo);
            }

        });

        log.info("Se reinició la cuenta demo.");

    }


    /** Borra en orden de dependencias: lo que apunta a otra cosa, antes que ella. */
    private void borrarDatos(Usuarios demo) {

        Long id = demo.getId();

        pagosRepository.deleteAll(pagosRepository.findAllByInquilinoHabitacionPropiedadPropietarioId(id));
        contratosRepository.deleteAll(contratosRepository.findAllByHabitacionPropiedadPropietarioId(id));
        mantenimientoRepository.deleteAll(mantenimientoRepository.findAllByPropiedadPropietarioId(id));
        inquilinosRepository.deleteAll(inquilinosRepository.findAllByHabitacionPropiedadPropietarioId(id));
        gastosRepository.deleteAll(gastosRepository.findAllByPropiedadPropietarioId(id));
        habitacionesRepository.deleteAll(habitacionesRepository.findAllByPropiedadPropietarioId(id));
        propiedadesRepository.deleteAll(propiedadesRepository.findAllByPropietarioId(id));
        ticketsSoporteRepository.deleteAll(ticketsSoporteRepository.findAllByPropietarioId(id));
        pagosPlataformaRepository.deleteAll(pagosPlataformaRepository.findAllByPropietarioId(id));

        // Que los borrados lleguen a la base antes de volver a insertar los datos de ejemplo.
        habitacionesRepository.flush();

    }


    /** Dos consultas de ejemplo: una abierta y otra ya respondida. */
    private void cargarSoporte(Usuarios demo) {

        if (!ticketsSoporteRepository.findAllByPropietarioId(demo.getId()).isEmpty()) {
            return;
        }

        TicketsSoporte abierto = new TicketsSoporte();
        abierto.setPropietario(demo);
        abierto.setAsunto("¿Cómo agrego un segundo administrador a mi cuenta?");
        abierto.setMensaje("Tengo un encargado que necesita registrar cobros sin ver los reportes generales.");
        abierto.setPrioridad(TicketsSoporte.Prioridad.MEDIA);
        abierto.setEstado(EstadoSoporte.ABIERTO);

        TicketsSoporte resuelto = new TicketsSoporte();
        resuelto.setPropietario(demo);
        resuelto.setAsunto("No me aparece el contrato de un inquilino");
        resuelto.setMensaje("Registré al inquilino de la 101 pero no encuentro su contrato.");
        resuelto.setPrioridad(TicketsSoporte.Prioridad.BAJA);
        resuelto.setEstado(EstadoSoporte.RESUELTO);
        resuelto.setRespuesta("Los contratos se ven en el menú Contratos y se imprimen desde la ficha del inquilino.");
        resuelto.setRespondidoEn(LocalDateTime.now());

        ticketsSoporteRepository.saveAll(List.of(abierto, resuelto));

    }


    /**
     * Historial de renta de los inquilinos activos: los meses anteriores
     * pagados, y el mes actual repartido entre pagado y pendiente. Al tercer
     * inquilino le queda pendiente (vencido) también el mes pasado.
     */
    private void cargarPagos(Usuarios demo) {

        if (!pagosRepository.findAllByInquilinoHabitacionPropiedadPropietarioId(demo.getId()).isEmpty()) {
            return;
        }


        LocalDate hoy = LocalDate.now();

        MetodoPago[] metodos = MetodoPago.values();

        List<Inquilinos> activos = inquilinosRepository
                .findAllByHabitacionPropiedadPropietarioId(demo.getId()).stream()
                .filter(i -> i.getEstado() == EstadoInquilino.ACTIVO)
                .sorted(Comparator.comparing(Inquilinos::getId))
                .toList();

        List<Pagos> pagos = new ArrayList<>();

        for (int n = 0; n < activos.size(); n++) {

            Inquilinos inquilino = activos.get(n);

            LocalDate primerMes = inquilino.getFechaIngreso().withDayOfMonth(1);

            for (int atras = 4; atras >= 0; atras--) {

                LocalDate periodo = hoy.minusMonths(atras).withDayOfMonth(1);

                if (periodo.isBefore(primerMes)) {
                    continue;
                }

                LocalDate vencimiento = periodo.withDayOfMonth(
                        Math.min(inquilino.getDiaPago(), periodo.lengthOfMonth()));

                // Pendientes: el mes actual de los dos últimos inquilinos y el pasado del tercero.
                boolean pendiente = (atras == 0 && n >= 2) || (atras == 1 && n == 2);

                Pagos pago = new Pagos();
                pago.setInquilino(inquilino);
                pago.setPeriodo(periodo);
                pago.setMonto(inquilino.getHabitacion().getPrecioMensual());
                pago.setFechaVencimiento(vencimiento);

                if (pendiente) {

                    pago.setEstado(EstadoPago.PENDIENTE);

                } else {

                    LocalDate pagadoEl = vencimiento.minusDays(n % 3);

                    pago.setEstado(EstadoPago.PAGADO);
                    pago.setFechaPago(pagadoEl.isAfter(hoy) ? hoy : pagadoEl);
                    pago.setMetodo(metodos[(n + atras) % metodos.length]);

                }

                pagos.add(pago);

            }

        }

        pagosRepository.saveAll(pagos);

        log.info("Se cargaron {} pagos de ejemplo en la cuenta demo.", pagos.size());

    }


    /** Gastos de los últimos tres meses y algunos sueltos. */
    private void cargarGastos(Usuarios demo) {

        if (!gastosRepository.findAllByPropiedadPropietarioId(demo.getId()).isEmpty()) {
            return;
        }

        Propiedades propiedad = propiedadesRepository.findAllByPropietarioId(demo.getId()).stream()
                .findFirst()
                .orElse(null);

        if (propiedad == null) {
            return;
        }


        List<Gastos> gastos = new ArrayList<>();

        for (int atras = 2; atras >= 0; atras--) {

            gastos.add(gasto(propiedad, CategoriaGasto.LUZ, "Recibo de luz", 260 + atras * 12 + 0.40, atras, 8));
            gastos.add(gasto(propiedad, CategoriaGasto.AGUA, "Recibo de agua", 95 + atras * 4 + 0.50, atras, 10));
            gastos.add(gasto(propiedad, CategoriaGasto.INTERNET, "Internet de la residencia", 89.90, atras, 12));
            gastos.add(gasto(propiedad, CategoriaGasto.LIMPIEZA, "Servicio de limpieza", 120.00, atras, 28));

        }

        gastos.add(gasto(propiedad, CategoriaGasto.MANTENIMIENTO, "Reparación de tubería del baño", 180.00, 1, 15));
        gastos.add(gasto(propiedad, CategoriaGasto.IMPUESTOS, "Arbitrios municipales", 145.50, 2, 20));
        gastos.add(gasto(propiedad, CategoriaGasto.OTROS, "Compra de extintores", 210.00, 0, 2));

        gastosRepository.saveAll(gastos);

        log.info("Se cargaron {} gastos de ejemplo en la cuenta demo.", gastos.size());

    }


    /** Gasto en el día indicado del mes (hace "atras" meses); nunca queda en el futuro. */
    private Gastos gasto(
            Propiedades propiedad,
            CategoriaGasto categoria,
            String descripcion,
            double monto,
            int atras,
            int dia
    ) {

        LocalDate hoy = LocalDate.now();

        LocalDate mes = hoy.minusMonths(atras);
        LocalDate fecha = mes.withDayOfMonth(Math.min(dia, mes.lengthOfMonth()));

        Gastos g = new Gastos();
        g.setPropiedad(propiedad);
        g.setCategoria(categoria);
        g.setDescripcion(descripcion);
        g.setMonto(BigDecimal.valueOf(monto).setScale(2, RoundingMode.HALF_UP));
        g.setFecha(fecha.isAfter(hoy) ? hoy : fecha);

        return g;

    }


    /** Reutiliza la habitación si ya existe en la propiedad; si no, la crea. */
    private Habitaciones cuarto(
            Map<String, Habitaciones> cuartos,
            Propiedades propiedad,
            String numero,
            String tipo,
            int piso,
            String precio
    ) {

        return cuartos.computeIfAbsent(numero, n -> {

            Habitaciones h = new Habitaciones();
            h.setPropiedad(propiedad);
            h.setNumero(n);
            h.setTipo(tipo);
            h.setPiso(piso);
            h.setPrecioMensual(new BigDecimal(precio));
            h.setGarantia(new BigDecimal(precio));

            return habitacionesRepository.save(h);

        });

    }


    private void alquilar(
            Habitaciones habitacion,
            String nombre,
            String dni,
            String telefono,
            String correo,
            int diaPago,
            LocalDate inicio,
            Plazo plazo,
            int meses
    ) {

        habitacion.setEstado(EstadoHabitacion.OCUPADA);

        Inquilinos inquilino = inquilino(habitacion, nombre, dni, telefono, correo, diaPago, inicio);
        inquilino.setEstado(EstadoInquilino.ACTIVO);

        inquilino = inquilinosRepository.save(inquilino);

        Contratos contrato = contrato(inquilino, habitacion, inicio, plazo, inicio.plusMonths(meses));
        contrato.setEstado(EstadoContrato.ACTIVO);

        contratosRepository.save(contrato);

    }


    private void retirado(
            Habitaciones habitacion,
            String nombre,
            String dni,
            String telefono,
            LocalDate inicio,
            LocalDate salida
    ) {

        Inquilinos inquilino = inquilino(habitacion, nombre, dni, telefono, null, 20, inicio);
        inquilino.setEstado(EstadoInquilino.RETIRADO);
        inquilino.setFechaSalida(salida);

        inquilino = inquilinosRepository.save(inquilino);

        Contratos contrato = contrato(inquilino, habitacion, inicio, Plazo.SEIS_MESES, inicio.plusMonths(6));
        contrato.setEstado(EstadoContrato.FINALIZADO);
        contrato.setFechaFinalizacion(salida);

        contratosRepository.save(contrato);

    }


    private Inquilinos inquilino(
            Habitaciones habitacion,
            String nombre,
            String dni,
            String telefono,
            String correo,
            int diaPago,
            LocalDate ingreso
    ) {

        Inquilinos i = new Inquilinos();
        i.setHabitacion(habitacion);
        i.setNombre(nombre);
        i.setDni(dni);
        i.setTelefono(telefono);
        i.setEmail(correo);
        i.setDiaPago(diaPago);
        i.setFechaIngreso(ingreso);

        return i;

    }


    private Contratos contrato(
            Inquilinos inquilino,
            Habitaciones habitacion,
            LocalDate inicio,
            Plazo plazo,
            LocalDate fin
    ) {

        Contratos c = new Contratos();
        c.setInquilino(inquilino);
        c.setHabitacion(habitacion);
        c.setPlazo(plazo);
        c.setFechaInicio(inicio);
        c.setFechaFin(fin);
        c.setRentaMensual(habitacion.getPrecioMensual());
        c.setDepositoGarantia(habitacion.getPrecioMensual());

        return c;

    }


    private MantenimientoTickets ticket(
            Propiedades propiedad,
            Habitaciones habitacion,
            String problema,
            Prioridad prioridad,
            EstadoTicket estado,
            String detalles
    ) {

        MantenimientoTickets t = new MantenimientoTickets();
        t.setPropiedad(propiedad);
        t.setHabitacion(habitacion);
        t.setProblema(problema);
        t.setPrioridad(prioridad);
        t.setEstado(estado);
        t.setDetalles(detalles);

        if (estado == EstadoTicket.RESUELTO) {
            t.setResueltoEn(LocalDateTime.now());
        }

        return t;

    }


    private Propiedades crearPropiedad(Usuarios demo) {

        Propiedades propiedad = new Propiedades();
        propiedad.setNombre("Residencial Demo");
        propiedad.setDireccion("Jr. Ejemplo 123");
        propiedad.setCiudad(ciudadDemo());
        propiedad.setPropietario(demo);
        propiedad.setNumeroPisos(2);
        propiedad.setActivo(true);

        return propiedadesRepository.save(propiedad);

    }


    private Ciudad ciudadDemo() {

        return ciudadRepository.findAll().stream()
                .filter(c -> Boolean.TRUE.equals(c.getActivo()))
                .findFirst()
                .orElseGet(this::crearCiudad);

    }


    private Ciudad crearCiudad() {

        Ciudad ciudad = new Ciudad();
        ciudad.setNombre("Tarapoto");
        ciudad.setDepartamento("San Martín");

        return ciudadRepository.save(ciudad);

    }


    /** Asegura los planes de pago que se ofrecen y devuelve el que usa la cuenta demo. */
    private Planes planParaDemo() {

        // Si ya hay un plan gratis (con el nombre que sea) no se crea otro.
        boolean hayGratis = planesRepository.findAll().stream()
                .anyMatch(p -> p.getPrecioMensual().signum() == 0 && !PLAN_ANTIGUO.equals(p.getNombre()));

        if (!hayGratis) {
            plan("Plan Gratuito", "0.00", 1, 5, "Para empezar con tus primeros cuartos.");
        }

        plan("Plan Básico", "29.00", 3, 20, "Para el propietario con varias casas.");

        return plan("Plan Pro", "59.00", 10, 100, "Para quien vive de sus alquileres.");

    }


    private Planes plan(String nombrePlan, String precio, int propiedades, int cuartos, String descripcion) {

        return planesRepository.findAll().stream()
                .filter(p -> p.getNombre().equalsIgnoreCase(nombrePlan))
                .findFirst()
                .orElseGet(() -> {
                    Planes plan = new Planes();
                    plan.setNombre(nombrePlan);
                    plan.setPrecioMensual(new BigDecimal(precio));
                    plan.setPropiedadesLimite(propiedades);
                    plan.setCuartosLimite(cuartos);
                    plan.setDescripcion(descripcion);
                    return planesRepository.save(plan);
                });

    }


    /** Suscripción de la demo a la plataforma: los últimos cuatro meses pagados. */
    private void cargarCobrosPlataforma(Usuarios demo) {

        if (!pagosPlataformaRepository.findAllByPropietarioId(demo.getId()).isEmpty()) {
            return;
        }

        LocalDate hoy = LocalDate.now();

        List<PagosPlataforma> cobros = new ArrayList<>();

        for (int atras = 3; atras >= 0; atras--) {

            LocalDate periodo = hoy.minusMonths(atras).withDayOfMonth(1);

            PagosPlataforma cobro = new PagosPlataforma();
            cobro.setPropietario(demo);
            cobro.setPeriodo(periodo);
            cobro.setMonto(demo.getPlan().getPrecioMensual());
            cobro.setFechaVencimiento(periodo.withDayOfMonth(5));
            cobro.setFechaPago(periodo.withDayOfMonth(Math.min(3, atras == 0 ? hoy.getDayOfMonth() : 3)));
            cobro.setMetodo(MetodoPago.values()[atras % MetodoPago.values().length]);
            cobro.setEstado(EstadoPago.PAGADO);
            cobros.add(cobro);

        }

        pagosPlataformaRepository.saveAll(cobros);

    }


    private boolean alcanzaParaDemo(Planes plan) {

        return plan.getCuartosLimite() != null && plan.getCuartosLimite() >= HABITACIONES_DEMO
                && plan.getPropiedadesLimite() != null && plan.getPropiedadesLimite() >= 1;

    }

}
