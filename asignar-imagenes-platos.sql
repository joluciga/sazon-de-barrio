-- Reasignación manual opcional de las imágenes incluidas.
USE sazon_de_barrio;
SET NAMES utf8mb4;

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
  );
