# AlquilaFácil · Backend

API REST de una plataforma SaaS para administrar el alquiler de cuartos: propiedades, habitaciones, inquilinos, contratos, cobro de rentas, gastos, mantenimiento y reportes.

Frontend: [frontend-alquilafacil](https://github.com/alexander1106/frontend-alquilafacil)

**Stack:** Java 17 · Spring Boot 4.1 · Spring Security + JWT · Spring Data JPA · Flyway · MySQL / MariaDB · Maven · H2 para tests

## Qué hace

- **Dos roles.** `ADMINISTRADOR` (propietario) ve solo lo suyo; `SUPERADMIN` gestiona propietarios, planes, ciudades, cobros de suscripción y soporte.
- **Aislamiento entre propietarios** aplicado en la capa de servicio y cubierto por tests.
- **Cobranza automática:** genera el pago del mes de cada inquilino activo y envía recordatorios por correo, sin repetirlos.
- **Catálogo público** de habitaciones disponibles.
- **Cuentas demo** para recorrer el sistema sin registrarse (la de Super Admin es de solo lectura).

## Cómo ejecutarlo

Necesitas Java 17 y MySQL 8 (o MariaDB) en `localhost:3306` con una base `alquilafacil`. Las tablas las crea Flyway.

```bash
cp application-local.properties.example application-local.properties   # completa tus claves
./mvnw spring-boot:run
```

- API: `http://localhost:7000`
- Swagger: `http://localhost:7000/swagger-ui.html`

El superadmin (usuario `superadmin`) se crea en el primer arranque con la contraseña que pongas en `app.superadmin.password`.

## Tests

```bash
./mvnw test
```

Pruebas de integración que levantan la aplicación completa sobre H2 en memoria (no necesitan MySQL): autenticación, aislamiento entre propietarios, pagos, paginación, errores, CORS y freno de fuerza bruta.

## Variables de entorno (perfil `prod`)

| Variable | Obligatoria | Para qué |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | sí | Conexión a la base |
| `APP_JWT_SECRET` | sí | Firma de los tokens (32 caracteres o más) |
| `APP_SUPERADMIN_PASSWORD` | sí | Contraseña del superadmin inicial |
| `APP_CORS_ALLOWED_ORIGINS` | sí | Dominio del frontend |
| `APP_DEMO_ENABLED` | no (`false`) | Demo de propietario sin contraseña |
| `APP_DEMO_SUPERADMIN` | no (`false`) | Demo de Super Admin en solo lectura. Muestra a todos los propietarios: no usarla con clientes reales |
| `SPRING_MAIL_*` | no | SMTP para los recordatorios |

También hay un `Dockerfile` para construir la imagen.

## Estructura

```
controller/  → HTTP y respuestas (ApiResponse)
service/     → reglas de negocio y aislamiento por propietario
repository/  → consultas (Specification, EntityGraph)
security/    → JWT, roles, límite de intentos de login
tareas/      → cobranza programada
resources/db/migration → migraciones Flyway
```

## Decisiones de diseño

- Los servicios lanzan excepciones de negocio y un manejador global las convierte al mismo formato de respuesta, sin detalles internos.
- Los listados filtran y paginan en la base (`?page=0&size=20`) sin consultas N+1.
- Las contraseñas solo se guardan como hash.

## Limitaciones conocidas

El freno de login es en memoria y la cobranza no usa bloqueo distribuido: está pensado para una sola instancia. El cobro automático con Yape/Plin y el envío por WhatsApp no están integrados.
