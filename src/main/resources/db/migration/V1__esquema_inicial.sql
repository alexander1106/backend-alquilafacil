-- Esquema inicial de AlquilaFácil.
-- Usa IF NOT EXISTS a propósito: en una base vacía crea todo y en una base que ya creó Hibernate
-- no toca nada (solo añade las tablas que le falten). Compatible con MariaDB, MySQL y H2.

create table if not exists ciudades (
    id           bigint       not null auto_increment primary key,
    activo       bit          not null,
    created_at   datetime(6),
    departamento varchar(100),
    destacado    bit          not null,
    nombre       varchar(100) not null,
    notas        varchar(250),
    updated_at   datetime(6),
    constraint uk_ciudad_nombre unique (nombre)
);

create table if not exists planes (
    id                 bigint        not null auto_increment primary key,
    activo             bit           not null,
    created_at         datetime(6),
    cuartos_limite     int           not null,
    descripcion        varchar(300),
    destacado          bit           not null,
    nombre             varchar(100)  not null,
    precio_mensual     decimal(8, 2) not null,
    propiedades_limite int           not null default 999,
    updated_at         datetime(6),
    constraint uk_plan_nombre unique (nombre)
);

create table if not exists plan_beneficios (
    plan_id   bigint not null,
    beneficio varchar(200),
    orden     int    not null,
    primary key (plan_id, orden),
    constraint fk_beneficio_plan foreign key (plan_id) references planes (id)
);

create table if not exists usuarios (
    id               bigint       not null auto_increment primary key,
    email            varchar(150) not null,
    estado_cuenta    enum ('activo', 'inactivo') not null default 'activo',
    estado_pago_plan varchar(255),
    fecha_registro   datetime(6),
    nombre           varchar(150) not null,
    password_cifrada varchar(500),
    password_hash    varchar(255) not null,
    rol              enum ('ADMINISTRADOR', 'SUPERADMIN') not null default 'SUPERADMIN',
    telefono         varchar(20),
    updated_at       datetime(6),
    usuario          varchar(50)  not null,
    ciudad_id        bigint,
    plan_id          bigint,
    constraint uk_usuario_email unique (email),
    constraint uk_usuario_usuario unique (usuario),
    constraint uk_usuario_telefono unique (telefono),
    constraint fk_usuario_ciudad foreign key (ciudad_id) references ciudades (id),
    constraint fk_usuario_plan foreign key (plan_id) references planes (id)
);

create table if not exists propiedades (
    id             bigint       not null auto_increment primary key,
    activo         bit          not null,
    created_at     datetime(6),
    direccion      varchar(250) not null,
    nombre         varchar(150) not null,
    numero_pisos   int          not null,
    updated_at     datetime(6),
    ciudad_id      bigint       not null,
    propietario_id bigint       not null,
    constraint fk_propiedad_ciudad foreign key (ciudad_id) references ciudades (id),
    constraint fk_propiedad_propietario foreign key (propietario_id) references usuarios (id)
);

create table if not exists habitaciones (
    id                bigint        not null auto_increment primary key,
    created_at        datetime(6),
    descripcion       varchar(1000),
    estado            enum ('DISPONIBLE', 'MANTENIMIENTO', 'OCUPADA', 'RESERVADA') not null,
    garantia          decimal(8, 2),
    numero            varchar(30)   not null,
    piso              int           not null,
    precio_mensual    decimal(8, 2) not null,
    telefono_contacto varchar(20),
    tipo              varchar(50)   not null,
    updated_at        datetime(6),
    propiedad_id      bigint        not null,
    constraint uk_habitacion_propiedad_numero unique (propiedad_id, numero),
    constraint fk_habitacion_propiedad foreign key (propiedad_id) references propiedades (id)
);

create table if not exists habitacion_fotos (
    habitacion_id bigint not null,
    url           varchar(500),
    orden         int    not null,
    primary key (habitacion_id, orden),
    constraint fk_foto_habitacion foreign key (habitacion_id) references habitaciones (id)
);

create table if not exists habitacion_servicios (
    habitacion_id bigint not null,
    servicio      varchar(60),
    orden         int    not null,
    primary key (habitacion_id, orden),
    constraint fk_servicio_habitacion foreign key (habitacion_id) references habitaciones (id)
);

create table if not exists inquilinos (
    id            bigint       not null auto_increment primary key,
    created_at    datetime(6),
    dia_pago      int          not null,
    dni           varchar(12)  not null,
    email         varchar(150),
    estado        enum ('ACTIVO', 'RETIRADO') not null,
    fecha_ingreso date         not null,
    fecha_salida  date,
    nombre        varchar(150) not null,
    telefono      varchar(20)  not null,
    updated_at    datetime(6),
    habitacion_id bigint       not null,
    constraint fk_inquilino_habitacion foreign key (habitacion_id) references habitaciones (id)
);

create table if not exists contratos (
    id                               bigint        not null auto_increment primary key,
    clausula_allanamiento_futuro     bit           not null default true,
    clausula_normas_convivencia      bit           not null default true,
    clausula_prohibicion_subarriendo bit           not null default true,
    clausula_servicios_basicos       bit           not null default true,
    condiciones_adicionales          varchar(1000),
    created_at                       datetime(6),
    deposito_garantia                decimal(8, 2) not null default 0,
    estado                           enum ('ACTIVO', 'FINALIZADO', 'RESCINDIDO') not null default 'ACTIVO',
    fecha_fin                        date          not null,
    fecha_finalizacion               date,
    fecha_inicio                     date          not null,
    plazo                            enum ('PERSONALIZADO', 'SEIS_MESES', 'TRES_MESES', 'UN_ANIO') not null,
    renta_mensual                    decimal(8, 2) not null,
    updated_at                       datetime(6),
    habitacion_id                    bigint        not null,
    inquilino_id                     bigint        not null,
    constraint fk_contrato_habitacion foreign key (habitacion_id) references habitaciones (id),
    constraint fk_contrato_inquilino foreign key (inquilino_id) references inquilinos (id)
);

create table if not exists mantenimiento_tickets (
    id            bigint       not null auto_increment primary key,
    created_at    datetime(6),
    detalles      varchar(1000),
    estado        enum ('ABIERTO', 'CANCELADO', 'EN_PROCESO', 'RESUELTO') not null,
    prioridad     enum ('ALTA', 'BAJA', 'MEDIA', 'URGENTE') not null,
    problema      varchar(200) not null,
    resuelto_en   datetime(6),
    updated_at    datetime(6),
    habitacion_id bigint       not null,
    propiedad_id  bigint       not null,
    constraint fk_mantenimiento_habitacion foreign key (habitacion_id) references habitaciones (id),
    constraint fk_mantenimiento_propiedad foreign key (propiedad_id) references propiedades (id)
);

create table if not exists pagos (
    id                bigint        not null auto_increment primary key,
    created_at        datetime(6),
    estado            enum ('PAGADO', 'PENDIENTE') not null,
    fecha_pago        date,
    fecha_vencimiento date          not null,
    metodo            enum ('EFECTIVO', 'PLIN', 'TRANSFERENCIA', 'YAPE'),
    monto             decimal(8, 2) not null,
    notas             varchar(300),
    periodo           date          not null,
    updated_at        datetime(6),
    inquilino_id      bigint        not null,
    constraint uk_pago_inquilino_periodo unique (inquilino_id, periodo),
    constraint fk_pago_inquilino foreign key (inquilino_id) references inquilinos (id)
);

create table if not exists gastos (
    id           bigint        not null auto_increment primary key,
    categoria    enum ('AGUA', 'IMPUESTOS', 'INTERNET', 'LIMPIEZA', 'LUZ', 'MANTENIMIENTO', 'OTROS') not null,
    created_at   datetime(6),
    descripcion  varchar(200)  not null,
    fecha        date          not null,
    monto        decimal(8, 2) not null,
    updated_at   datetime(6),
    propiedad_id bigint        not null,
    constraint fk_gasto_propiedad foreign key (propiedad_id) references propiedades (id)
);

create table if not exists pagos_plataforma (
    id                bigint        not null auto_increment primary key,
    created_at        datetime(6),
    estado            enum ('PAGADO', 'PENDIENTE') not null,
    fecha_pago        date,
    fecha_vencimiento date          not null,
    metodo            enum ('EFECTIVO', 'PLIN', 'TRANSFERENCIA', 'YAPE'),
    monto             decimal(8, 2) not null,
    notas             varchar(300),
    periodo           date          not null,
    updated_at        datetime(6),
    propietario_id    bigint        not null,
    constraint uk_pago_plataforma_propietario_periodo unique (propietario_id, periodo),
    constraint fk_pago_plataforma_propietario foreign key (propietario_id) references usuarios (id)
);

create table if not exists tickets_soporte (
    id             bigint        not null auto_increment primary key,
    asunto         varchar(200)  not null,
    created_at     datetime(6),
    estado         enum ('ABIERTO', 'RESUELTO') not null,
    mensaje        varchar(2000) not null,
    prioridad      enum ('ALTA', 'BAJA', 'MEDIA') not null,
    respondido_en  datetime(6),
    respuesta      varchar(2000),
    updated_at     datetime(6),
    propietario_id bigint        not null,
    constraint fk_soporte_propietario foreign key (propietario_id) references usuarios (id)
);
