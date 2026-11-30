-- Instalación y actualización manual con MySQL 8.
CREATE DATABASE IF NOT EXISTS sazon_de_barrio CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE sazon_de_barrio;
SET NAMES utf8mb4;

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

-- Datos iniciales. La carta se crea una sola vez en una base sin menú.
START TRANSACTION;
INSERT IGNORE INTO migracion_sazon (codigo) VALUES ('menu-inicial');
SET @sazon_sembrar_menu = ROW_COUNT() = 1
    AND NOT EXISTS (SELECT 1 FROM categoria)
    AND NOT EXISTS (SELECT 1 FROM plato);

INSERT INTO categoria (codigo, etiqueta)
SELECT inicial.codigo, inicial.etiqueta
FROM (VALUES
    ROW('ENTRADAS', 'Entradas'),
    ROW('FONDO', 'Platos de fondo'),
    ROW('POSTRES', 'Postres'),
    ROW('BEBIDAS', 'Bebidas')
) AS inicial(codigo, etiqueta)
WHERE @sazon_sembrar_menu;

INSERT INTO plato (nombre, descripcion, precio, destacado, imagen, categoria_id)
SELECT inicial.nombre, inicial.descripcion, inicial.precio, inicial.destacado, inicial.imagen, categoria.id
FROM (VALUES
    ROW('Causa limeña rellena de pollo', 'Papa amarilla sazonada con ají, relleno de pollo y palta.', 18, TRUE, 'causa-limena.jpg', 'ENTRADAS'),
    ROW('Papa a la huancaína', 'Papas amarillas bañadas en crema de ají amarillo y queso.', 16, FALSE, 'papa-huancaina.jpg', 'ENTRADAS'),
    ROW('Anticuchos de corazón', 'Marinados en ají panca, a la parrilla, con papa y choclo.', 22, FALSE, 'anticuchos.jpg', 'ENTRADAS'),
    ROW('Lomo saltado', 'Lomo fino salteado al wok con cebolla, tomate, ají amarillo y papas fritas.', 32, TRUE, 'lomo-saltado.jpg', 'FONDO'),
    ROW('Ají de gallina', 'Pechuga deshilachada en crema de ají amarillo, con arroz y papa.', 28, TRUE, 'aji-de-gallina.jpg', 'FONDO'),
    ROW('Arroz con pato a la chiclayana', 'Pato macerado en chicha y culantro, con arroz verde y zarza criolla.', 35, FALSE, 'arroz-con-pato.jpg', 'FONDO'),
    ROW('Seco norteño', 'Guiso de res al culantro con frejoles y arroz blanco.', 30, FALSE, 'seco-norteno.jpg', 'FONDO'),
    ROW('Suspiro a la limeña', 'Manjar blanco con merengue al oporto.', 14, TRUE, 'suspiro-limena.jpg', 'POSTRES'),
    ROW('Mazamorra morada', 'Maíz morado con frutas y especias, servida tibia.', 10, FALSE, 'mazamorra-morada.jpg', 'POSTRES'),
    ROW('Chicha morada', 'Jarra de chicha morada casera con piña y canela.', 12, FALSE, 'chicha-morada.jpg', 'BEBIDAS'),
    ROW('Limonada frozen', 'Limón fresco licuado con hielo.', 9, FALSE, 'limonada-frozen.jpg', 'BEBIDAS'),
    ROW('Maracuyá', 'Refresco natural de maracuyá.', 9, FALSE, 'maracuya.jpg', 'BEBIDAS')
) AS inicial(nombre, descripcion, precio, destacado, imagen, codigo)
JOIN categoria ON categoria.codigo = inicial.codigo
WHERE @sazon_sembrar_menu;
COMMIT;

-- Roles predeterminados del sistema
INSERT IGNORE INTO rol (nombre)
VALUES ('ROLE_ADMIN'), ('ROLE_CLIENTE');

-- Completa por única vez las fotos del menú inicial y conserva las fotos personalizadas.
START TRANSACTION;
INSERT IGNORE INTO migracion_sazon (codigo) VALUES ('fotos-menu-inicial');
SET @sazon_asignar_fotos = ROW_COUNT();
UPDATE plato
SET imagen = CASE nombre
    WHEN 'Causa limeña rellena de pollo' THEN 'causa-limena.jpg'
    WHEN 'Papa a la huancaína' THEN 'papa-huancaina.jpg'
    WHEN 'Anticuchos de corazón' THEN 'anticuchos.jpg'
    WHEN 'Lomo saltado' THEN 'lomo-saltado.jpg'
    WHEN 'Ají de gallina' THEN 'aji-de-gallina.jpg'
    WHEN 'Arroz con pato a la chiclayana' THEN 'arroz-con-pato.jpg'
    WHEN 'Seco norteño' THEN 'seco-norteno.jpg'
    WHEN 'Suspiro a la limeña' THEN 'suspiro-limena.jpg'
    WHEN 'Mazamorra morada' THEN 'mazamorra-morada.jpg'
    WHEN 'Chicha morada' THEN 'chicha-morada.jpg'
    WHEN 'Limonada frozen' THEN 'limonada-frozen.jpg'
    WHEN 'Maracuyá' THEN 'maracuya.jpg'
END
WHERE (imagen IS NULL OR imagen = '')
  AND nombre IN (
    'Causa limeña rellena de pollo',
    'Papa a la huancaína',
    'Anticuchos de corazón',
    'Lomo saltado',
    'Ají de gallina',
    'Arroz con pato a la chiclayana',
    'Seco norteño',
    'Suspiro a la limeña',
    'Mazamorra morada',
    'Chicha morada',
    'Limonada frozen',
    'Maracuyá'
  )
  AND @sazon_asignar_fotos = 1;
COMMIT;
