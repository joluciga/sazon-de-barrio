param(
    [ValidatePattern('^sazon_de_barrio_expo(?:_[a-z0-9_]+)?$')]
    [string]$Base = 'sazon_de_barrio_expo',
    [ValidateRange(1024, 65535)]
    [int]$Puerto = 8081,
    [string]$UsuarioMySql = $(if ($env:DB_USER) { $env:DB_USER } else { 'root' })
)

$ErrorActionPreference = 'Stop'
$jar = Get-ChildItem -LiteralPath (Join-Path $PSScriptRoot 'target') -Filter 'sazon-de-barrio-*.jar' -File -ErrorAction SilentlyContinue |
    Sort-Object LastWriteTime -Descending | Select-Object -First 1
if (!$jar) {
    throw 'Primero ejecuta mvn package en la carpeta del proyecto, o usa package desde la ventana Maven de IntelliJ.'
}

$claveMySql = Read-Host "Contrasena de MySQL para $UsuarioMySql" -AsSecureString
$claveAdmin = Read-Host 'Contrasena para admin.expo@example.test (minimo 8 caracteres)' -AsSecureString
$variables = @{
    SPRING_DATASOURCE_USERNAME = $UsuarioMySql
    SPRING_DATASOURCE_PASSWORD = [System.Net.NetworkCredential]::new('', $claveMySql).Password
    SAZON_ADMIN_EMAIL = 'admin.expo@example.test'
    SAZON_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', $claveAdmin).Password
    SAZON_MAIL_ENABLED = 'false'
}
$anteriores = @{}
try {
    foreach ($nombre in $variables.Keys) {
        $anteriores[$nombre] = [Environment]::GetEnvironmentVariable($nombre, 'Process')
        [Environment]::SetEnvironmentVariable($nombre, $variables[$nombre], 'Process')
    }
    $url = "jdbc:mysql://127.0.0.1:3306/${Base}?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Lima"
    Write-Host "Demostracion en http://localhost:$Puerto con la base $Base."
    & java -jar $jar.FullName "--server.port=$Puerto" '--server.address=127.0.0.1' "--spring.datasource.url=$url"
    if ($LASTEXITCODE -ne 0) { throw "La aplicacion termino con el codigo $LASTEXITCODE." }
} finally {
    foreach ($nombre in $anteriores.Keys) {
        [Environment]::SetEnvironmentVariable($nombre, $anteriores[$nombre], 'Process')
    }
}
