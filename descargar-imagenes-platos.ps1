# Descarga fotografías referenciales de Wikimedia Commons.
# Ejecutar desde la carpeta del proyecto que contiene pom.xml.
# No modifica MySQL ni reemplaza archivos Java o HTML.
$ErrorActionPreference = 'Stop'
if (!(Test-Path -LiteralPath 'pom.xml') -or !(Test-Path -LiteralPath 'src/main/resources')) {
    throw 'Abre la terminal en la carpeta del proyecto que contiene pom.xml y src.'
}
$destino = Join-Path (Get-Location) 'src/main/resources/static/img/platos'
New-Item -ItemType Directory -Force -Path $destino | Out-Null
$ua = 'SazonDeBarrioAcademicPhotoSetup/1.0 (interactive Windows download from Wikimedia Commons)'
$platos = @(
    @{ nombre = 'Causa limeña rellena de pollo'; archivo = 'causa-limena.jpg'; fuente = 'Causa rellena de pollo.jpg' },
    @{ nombre = 'Papa a la huancaína'; archivo = 'papa-huancaina.jpg'; fuente = 'Papa a la huancaina.jpg' },
    @{ nombre = 'Anticuchos de corazón'; archivo = 'anticuchos.jpg'; fuente = 'Anticuchos de Corazon.jpg' },
    @{ nombre = 'Lomo saltado'; archivo = 'lomo-saltado.jpg'; fuente = 'Lomo saltado peruano.jpg' },
    @{ nombre = 'Ají de gallina'; archivo = 'aji-de-gallina.jpg'; fuente = 'Ají de gallina.jpg' },
    @{ nombre = 'Arroz con pato a la chiclayana'; archivo = 'arroz-con-pato.jpg'; fuente = 'Arroz con pato a la chiclayana.JPG' },
    @{ nombre = 'Seco norteño'; archivo = 'seco-norteno.jpg'; fuente = 'Seco de carne.jpg' },
    @{ nombre = 'Suspiro a la limeña'; archivo = 'suspiro-limena.jpg'; fuente = 'Suspiro limeño.jpg' },
    @{ nombre = 'Mazamorra morada'; archivo = 'mazamorra-morada.jpg'; fuente = 'Mazamorra morada.JPG' },
    @{ nombre = 'Chicha morada'; archivo = 'chicha-morada.jpg'; fuente = 'Chicha morada.jpg' },
    @{ nombre = 'Limonada frozen'; archivo = 'limonada-frozen.jpg'; fuente = 'Lemon-Lime Slush.jpg' },
    @{ nombre = 'Maracuyá'; archivo = 'maracuya.jpg'; fuente = 'Maracuyá (jugo de fruta tropical).jpg' }
)
$sql = @('USE sazon_de_barrio;', '', 'SET NAMES utf8mb4;', '', '-- Solo asigna imagen a registros sin imagen previa.')
$creditos = @('<!doctype html><html lang="es"><meta charset="utf-8"><title>Créditos de imágenes</title><h1>Fotografías referenciales de Sazón de Barrio</h1><p>Fotografías obtenidas de Wikimedia Commons; no representan necesariamente los platos reales del restaurante.</p><ul>')
$ok = 0
function H([string]$s) { return [System.Net.WebUtility]::HtmlEncode($s) }
function Texto([string]$s) { return [System.Net.WebUtility]::HtmlDecode(($s -replace '<[^>]*>', '')) }
foreach ($p in $platos) {
    $archivo = Join-Path $destino $p.archivo
    $tmp = "$archivo.part"
    try {
        $titulo = 'File:' + $p.fuente
        $api = 'https://commons.wikimedia.org/w/api.php?action=query&format=json&redirects=1&prop=imageinfo&iiprop=url%7Cmime%7Cextmetadata&titles=' + [uri]::EscapeDataString($titulo)
        $r = Invoke-RestMethod -Uri $api -UserAgent $ua -TimeoutSec 30
        $pagina = $r.query.pages.PSObject.Properties.Value | Select-Object -First 1
        $info = $pagina.imageinfo | Select-Object -First 1
        if (!$info -or $info.mime -ne 'image/jpeg' -or !$info.url) { throw 'No se encontró un JPEG válido.' }
        if (!$info.url.StartsWith('https://upload.wikimedia.org/')) { throw 'URL de imagen no esperada.' }
        if (!$info.extmetadata.Artist.Value -or !$info.extmetadata.LicenseShortName.Value) { throw 'No se encontró la información de créditos.' }
        if (Test-Path -LiteralPath $archivo) { throw 'El archivo ya existe; no se reemplazará ni se cambiarán sus créditos.' }
        Invoke-WebRequest -Uri $info.url -UserAgent $ua -UseBasicParsing -TimeoutSec 60 -OutFile $tmp
        $bytes = [System.IO.File]::ReadAllBytes($tmp)
        if ($bytes.Length -lt 3 -or $bytes[0] -ne 255 -or $bytes[1] -ne 216 -or $bytes[2] -ne 255) { throw 'El archivo descargado no es JPEG.' }
        Move-Item -LiteralPath $tmp -Destination $archivo
        $nombreSQL = $p.nombre.Replace("'", "''")
        $sql += "UPDATE plato SET imagen = '$($p.archivo)' WHERE nombre = '$nombreSQL' AND (imagen IS NULL OR imagen = '');"
        $autor = Texto $info.extmetadata.Artist.Value
        $licencia = Texto $info.extmetadata.LicenseShortName.Value
        $urlLicencia = $info.extmetadata.LicenseUrl.Value
        $fuente = $info.descriptionurl
        if (!$fuente) { $fuente = 'https://commons.wikimedia.org/wiki/' + [uri]::EscapeDataString($titulo.Replace(' ', '_')) }
        $creditos += '<li><strong>' + (H $p.nombre) + '</strong> (' + (H $p.archivo) + '): ' + (H $autor) + ' — <a href="' + (H $fuente) + '">Wikimedia Commons / ficha original</a> — <a href="' + (H $urlLicencia) + '">' + (H $licencia) + '</a>. Sin modificaciones al archivo.</li>'
        $ok++
        Write-Host "OK: $($p.nombre)" -ForegroundColor Green
    } catch {
        Write-Warning "$($p.nombre): $($_.Exception.Message)"
        if (Test-Path -LiteralPath $tmp) { Remove-Item -LiteralPath $tmp -Force }
    }
    Start-Sleep -Seconds 1
}
$sql += '', 'SELECT id, nombre, imagen FROM plato ORDER BY id;'
$creditos += '</ul></html>'
# Guardar créditos con un nombre nuevo si se vuelve a ejecutar para no perder los anteriores.
$creditPath = Join-Path $destino 'creditos.html'
if ($ok -gt 0) {
    $sql | Set-Content -LiteralPath 'asignar-imagenes-descargadas.sql' -Encoding UTF8
    if (Test-Path -LiteralPath $creditPath) { $creditPath = Join-Path $destino ('creditos-' + (Get-Date -Format 'yyyyMMdd-HHmmss') + '.html') }
    $creditos | Set-Content -LiteralPath $creditPath -Encoding UTF8
}
Write-Host "Descargas completadas: $ok de $($platos.Count)"
if ($ok -gt 0) {
    Write-Host 'Ejecuta asignar-imagenes-descargadas.sql en MySQL Workbench si quieres vincular las fotos descargadas.'
}
