-- Tareas automáticas: registro de lo ya hecho, para no repetirlo.

-- Un renglón por cada (inquilino, mes) cuyo pago ya generó el sistema. Si el propietario borra
-- ese pago, no se vuelve a crear.
create table cargos_generados (
    id           bigint      not null auto_increment primary key,
    inquilino_id bigint      not null,
    periodo      date        not null,
    generado_en  datetime(6) not null,
    constraint uk_cargo_inquilino_periodo unique (inquilino_id, periodo),
    constraint fk_cargo_inquilino foreign key (inquilino_id) references inquilinos (id) on delete cascade
);

-- Un recordatorio de cada tipo por pago, como máximo.
create table recordatorios_enviados (
    id         bigint      not null auto_increment primary key,
    pago_id    bigint      not null,
    tipo       varchar(20) not null,
    canal      varchar(20) not null,
    enviado_en datetime(6) not null,
    constraint uk_recordatorio_pago_tipo unique (pago_id, tipo),
    constraint fk_recordatorio_pago foreign key (pago_id) references pagos (id) on delete cascade
);

create index idx_pagos_estado_vencimiento on pagos (estado, fecha_vencimiento);
