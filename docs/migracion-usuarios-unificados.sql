-- =====================================================================
-- MIGRACIÓN: propietarios  ->  usuarios (una sola tabla con "rol")
-- Base de datos: alquilafacil
--
-- CUÁNDO EJECUTARLO
--   UNA sola vez, DESPUÉS de arrancar el backend con el código nuevo
--   (al arrancar, Hibernate agrega a "usuarios" las columnas nuevas:
--   rol, ciudad_id, plan_id, etc.).
--   Después de correrlo, REINICIA el backend.
--
-- QUÉ HACE
--   0. Crea copias de respaldo (respaldo_*).
--   1. Verifica que no haya usuario/email/teléfono repetidos entre tablas.
--   2. Quita la clave foránea propiedades -> propietarios.
--   3. Copia cada propietario a "usuarios" con rol ADMINISTRADOR.
--   4. Re-apunta propiedades.propietario_id al nuevo id en "usuarios".
--   5. Deja consultas de verificación.
--   6. (Manual) Elimina la tabla vieja "propietarios".
-- =====================================================================

USE alquilafacil;

SET SQL_SAFE_UPDATES = 0;


-- ---------------------------------------------------------------------
-- 0) RESPALDOS (sin claves foráneas; puedes borrarlos cuando todo esté OK)
-- ---------------------------------------------------------------------
CREATE TABLE respaldo_propietarios AS SELECT * FROM propietarios;
CREATE TABLE respaldo_usuarios     AS SELECT * FROM usuarios;
CREATE TABLE respaldo_propiedades  AS SELECT * FROM propiedades;


-- ---------------------------------------------------------------------
-- 1) CONFLICTOS  ->  esta consulta debe devolver 0 filas.
--    Si devuelve filas, cambia el usuario/email/teléfono repetido en la
--    tabla propietarios ANTES de continuar.
-- ---------------------------------------------------------------------
SELECT p.id, p.usuario, p.email, p.telefono
FROM propietarios p
JOIN usuarios u
  ON LOWER(u.usuario) = LOWER(p.usuario)
  OR LOWER(u.email)   = LOWER(p.email)
  OR (u.telefono IS NOT NULL AND u.telefono = p.telefono);


-- ---------------------------------------------------------------------
-- 2) QUITAR la clave foránea propiedades.propietario_id -> propietarios
--    (se busca por nombre porque MySQL le puso uno automático)
-- ---------------------------------------------------------------------
SET @fk := (
    SELECT CONSTRAINT_NAME
    FROM information_schema.KEY_COLUMN_USAGE
    WHERE TABLE_SCHEMA = 'alquilafacil'
      AND TABLE_NAME = 'propiedades'
      AND COLUMN_NAME = 'propietario_id'
      AND REFERENCED_TABLE_NAME = 'propietarios'
    LIMIT 1
);

SET @sql := IF(@fk IS NULL,
    'SELECT ''No había FK hacia propietarios'' AS info',
    CONCAT('ALTER TABLE propiedades DROP FOREIGN KEY ', @fk));

PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;


-- ---------------------------------------------------------------------
-- 3) COPIAR propietarios -> usuarios (rol ADMINISTRADOR)
--    Los usuarios que ya existían (el superadmin) quedan con rol SUPERADMIN
--    por el valor por defecto de la columna.
-- ---------------------------------------------------------------------
--    Nota: numero_sedes y total_cuartos_estimado ya NO se copian; los límites
--    de propiedades y cuartos salen ahora del plan (planes.propiedades_limite
--    y planes.cuartos_limite). Esos datos quedan en respaldo_propietarios.
INSERT INTO usuarios (
    nombre, usuario, email, password_hash, password_cifrada, telefono,
    rol, ciudad_id, plan_id,
    estado_cuenta, estado_pago_plan, fecha_registro, updated_at
)
SELECT
    p.nombre, p.usuario, p.email, p.password_hash, p.password_cifrada, p.telefono,
    'ADMINISTRADOR', p.ciudad_id, p.plan_id,
    p.estado_cuenta, p.estado_pago_plan, p.fecha_registro, p.updated_at
FROM propietarios p
WHERE NOT EXISTS (
    SELECT 1 FROM usuarios u WHERE LOWER(u.usuario) = LOWER(p.usuario)
);


-- ---------------------------------------------------------------------
-- 3b) Quitar de "usuarios" las columnas huérfanas que Hibernate creó en
--     arranques anteriores y que ya no se usan (cada una solo si existe):
--     numero_sedes, numero_propiedades y total_cuartos_estimado.
-- ---------------------------------------------------------------------
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = 'alquilafacil' AND TABLE_NAME = 'usuarios'
               AND COLUMN_NAME = 'numero_sedes');
SET @sql := IF(@col = 0, 'SELECT 1', 'ALTER TABLE usuarios DROP COLUMN numero_sedes');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = 'alquilafacil' AND TABLE_NAME = 'usuarios'
               AND COLUMN_NAME = 'numero_propiedades');
SET @sql := IF(@col = 0, 'SELECT 1', 'ALTER TABLE usuarios DROP COLUMN numero_propiedades');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS
             WHERE TABLE_SCHEMA = 'alquilafacil' AND TABLE_NAME = 'usuarios'
               AND COLUMN_NAME = 'total_cuartos_estimado');
SET @sql := IF(@col = 0, 'SELECT 1', 'ALTER TABLE usuarios DROP COLUMN total_cuartos_estimado');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;


-- ---------------------------------------------------------------------
-- 4) RE-APUNTAR propiedades al nuevo id (se enlaza por el "usuario")
-- ---------------------------------------------------------------------
UPDATE propiedades pr
JOIN propietarios p ON p.id = pr.propietario_id
JOIN usuarios u     ON LOWER(u.usuario) = LOWER(p.usuario)
SET pr.propietario_id = u.id;


-- ---------------------------------------------------------------------
-- 5) VERIFICACIÓN
-- ---------------------------------------------------------------------
-- 5a) Todas las cuentas y su rol
SELECT id, usuario, email, rol, estado_cuenta, ciudad_id, plan_id
FROM usuarios
ORDER BY id;

-- 5b) Propiedades huérfanas (su dueño no es un ADMINISTRADOR)  -> 0 filas
SELECT pr.id, pr.nombre, pr.propietario_id
FROM propiedades pr
LEFT JOIN usuarios u ON u.id = pr.propietario_id AND u.rol = 'ADMINISTRADOR'
WHERE u.id IS NULL;


-- ---------------------------------------------------------------------
-- 6) ELIMINAR la tabla vieja (ejecuta SOLO si 5a y 5b se ven bien).
--    Los datos siguen en respaldo_propietarios.
-- ---------------------------------------------------------------------
-- DROP TABLE propietarios;

SET SQL_SAFE_UPDATES = 1;
