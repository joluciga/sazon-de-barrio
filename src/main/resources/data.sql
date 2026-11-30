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
