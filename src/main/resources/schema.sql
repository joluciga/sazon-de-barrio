-- Sazón de Barrio - Avance 3: esquema de la base de datos (MySQL 8)
-- Se ejecuta automáticamente al iniciar la aplicación (CREATE ... IF NOT EXISTS).

CREATE TABLE IF NOT EXISTS categoria (
    id       BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo   VARCHAR(20) NOT NULL UNIQUE,
    etiqueta VARCHAR(40) NOT NULL
);

CREATE TABLE IF NOT EXISTS plato (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre       VARCHAR(80)  NOT NULL UNIQUE,
    descripcion  VARCHAR(255) NOT NULL,
    precio       INT NOT NULL CHECK (precio > 0),
    destacado    BOOLEAN NOT NULL DEFAULT FALSE,
    disponible BOOLEAN NOT NULL DEFAULT TRUE,
    imagen VARCHAR(120) NULL,
    categoria_id BIGINT NOT NULL,
    CONSTRAINT fk_plato_categoria FOREIGN KEY (categoria_id) REFERENCES categoria (id)
);


-- Tabla de roles del sistema
CREATE TABLE IF NOT EXISTS rol (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(30) NOT NULL UNIQUE
    );

-- Tabla de usuarios del sistema
CREATE TABLE IF NOT EXISTS usuario (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    nombre VARCHAR(100) NOT NULL,
    correo VARCHAR(150) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    rol_id BIGINT NOT NULL,
    CONSTRAINT fk_usuario_rol
    FOREIGN KEY (rol_id) REFERENCES rol(id)
    );


-- Tabla de reservas del restaurante

CREATE TABLE IF NOT EXISTS reserva (
                                       id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                       nombre VARCHAR(60) NOT NULL,
    correo VARCHAR(100),
    telefono VARCHAR(9) NOT NULL,
    fecha DATE NOT NULL,
    hora TIME NOT NULL,
    personas INT NOT NULL CHECK (personas BETWEEN 1 AND 12),
    comentarios VARCHAR(200),
    creada_en DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

    usuario_id BIGINT NULL,

    estado VARCHAR(20) NOT NULL DEFAULT 'PENDIENTE',

    CONSTRAINT fk_reserva_usuario
    FOREIGN KEY (usuario_id)
    REFERENCES usuario(id),

    CONSTRAINT chk_reserva_estado
    CHECK (estado IN (
           'PENDIENTE',
           'CONFIRMADA',
           'CANCELADA',
           'FINALIZADA'
                     ))
    );


CREATE TABLE IF NOT EXISTS mesa (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    numero INT NOT NULL UNIQUE,
    capacidad INT NOT NULL,
    activa BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT chk_mesa_numero
    CHECK (numero > 0),
    CONSTRAINT chk_mesa_capacidad
    CHECK (capacidad BETWEEN 1 AND 12)
    );

CREATE TABLE IF NOT EXISTS reserva_mesa (

    reserva_id BIGINT NOT NULL,
    mesa_id BIGINT NOT NULL,
    PRIMARY KEY (reserva_id, mesa_id),
    CONSTRAINT fk_rm_reserva
    FOREIGN KEY (reserva_id)
    REFERENCES reserva(id)
    ON DELETE CASCADE,

    CONSTRAINT fk_rm_mesa
    FOREIGN KEY (mesa_id)
    REFERENCES mesa(id)
    ON DELETE RESTRICT,

    INDEX idx_rm_mesa (mesa_id)
    );

-- Columnas que faltan en instalaciones creadas con el SQL original del avance.
SET @sazon_ddl = IF(EXISTS(
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'plato' AND column_name = 'disponible'
), 'DO 0', 'ALTER TABLE plato ADD COLUMN disponible BOOLEAN NOT NULL DEFAULT TRUE');
PREPARE sazon_migracion FROM @sazon_ddl;
EXECUTE sazon_migracion;
DEALLOCATE PREPARE sazon_migracion;

SET @sazon_ddl = IF(EXISTS(
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'plato' AND column_name = 'imagen'
), 'DO 0', 'ALTER TABLE plato ADD COLUMN imagen VARCHAR(120) NULL');
PREPARE sazon_migracion FROM @sazon_ddl;
EXECUTE sazon_migracion;
DEALLOCATE PREPARE sazon_migracion;

SET @sazon_ddl = IF(EXISTS(
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'reserva' AND column_name = 'usuario_id'
), 'DO 0', 'ALTER TABLE reserva ADD COLUMN usuario_id BIGINT NULL, ADD CONSTRAINT fk_reserva_usuario FOREIGN KEY (usuario_id) REFERENCES usuario(id)');
PREPARE sazon_migracion FROM @sazon_ddl;
EXECUTE sazon_migracion;
DEALLOCATE PREPARE sazon_migracion;

SET @sazon_ddl = IF(EXISTS(
    SELECT 1 FROM information_schema.columns
    WHERE table_schema = DATABASE() AND table_name = 'reserva' AND column_name = 'estado'
), 'DO 0', 'ALTER TABLE reserva ADD COLUMN estado VARCHAR(20) NOT NULL DEFAULT ''PENDIENTE'', ADD CONSTRAINT chk_reserva_estado CHECK (estado IN (''PENDIENTE'', ''CONFIRMADA'', ''CANCELADA'', ''FINALIZADA''))');
PREPARE sazon_migracion FROM @sazon_ddl;
EXECUTE sazon_migracion;
DEALLOCATE PREPARE sazon_migracion;

CREATE TABLE IF NOT EXISTS migracion_sazon (
    codigo VARCHAR(80) PRIMARY KEY
);
