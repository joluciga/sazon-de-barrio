# Sazón de Barrio

Sitio del restaurante criollo con carta, registro de clientes y reservas. Proyecto del curso Marcos de Desarrollo Web de la UTP, desarrollado con Spring Boot, Thymeleaf, Bootstrap, Spring Security y MySQL.

## Ejecutar en Windows

Requiere JDK 17 o superior, Maven 3.9 y MySQL 8.0.19 o superior. Si Maven está configurado en IntelliJ, puedes ejecutar el objetivo `spring-boot:run` desde el IDE con las mismas variables de entorno.

```powershell
$env:DB_USER = 'root'
$env:DB_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Contraseña de MySQL' -AsSecureString)).Password
mvn spring-boot:run
```

El sitio abre en <http://localhost:8080>. La aplicación usa MySQL en `localhost:3306` y la base `sazon_de_barrio`. Para cambiarlos, configura `DB_HOST`, `DB_PORT` o `DB_NAME`.

Si ejecutas `SazonDeBarrioApplication` con el botón **Run** de IntelliJ, abre **Run > Edit Configurations**, selecciona esa aplicación y abre **Modify options > Environment variables**. Añade `DB_PASSWORD` con la contraseña de MySQL y, si usas una cuenta distinta de `root`, añade también `DB_USER`. Guarda la configuración como local. Si el arranque falla con `Access denied for user ... (using password: NO)`, revisa que la variable esté definida en esa configuración y vuelve a ejecutar.

Al arrancar se crean las tablas, se actualiza el esquema del avance anterior y se carga la carta inicial en una base sin menú. Si el usuario de la aplicación no administra el esquema, ejecuta `database/sazon_de_barrio.sql` con una cuenta autorizada y configura `SPRING_SQL_INIT_MODE=never`.

## Primera cuenta administradora

Define estas variables antes de iniciar. Usa un correo distinto al de una cuenta de cliente existente.

```powershell
$env:SAZON_ADMIN_EMAIL = 'admin@ejemplo.com'
$env:SAZON_ADMIN_PASSWORD = [System.Net.NetworkCredential]::new('', (Read-Host 'Contraseña del administrador' -AsSecureString)).Password
mvn spring-boot:run
```

La contraseña debe tener al menos ocho caracteres y un máximo de 72 bytes. La cuenta se crea cuando no hay otro administrador activo. Después de iniciar sesión, abre **Panel administrativo** y registra las mesas del restaurante para habilitar las consultas de capacidad y las confirmaciones. Retira las variables del administrador inicial después de crear la cuenta.

## Flujos principales

- La carta muestra los platos disponibles. Las fotos incluidas son imágenes generadas y referenciales.
- Un cliente puede registrarse, consultar disponibilidad, solicitar una mesa y cancelar sus propias solicitudes pendientes desde **Mis reservas**.
- Las solicitudes quedan pendientes hasta que un administrador las confirma. Al confirmar, se asignan las mesas disponibles por dos horas.
- El restaurante acepta reservas de martes a domingo, de 12:00 a 20:00, en el horario de Lima.
- El panel permite gestionar reservas, usuarios, categorías, platos y mesas. En **Platos** puedes elegir o quitar la foto. Para incluir más opciones, coloca los archivos JPG, PNG o WebP en `src/main/resources/static/img/platos`, vuelve a empaquetar si ejecutas un JAR y reinicia la aplicación.
- En **Ver reservas** puedes buscar por código, nombre, correo o teléfono y filtrar por estado y fecha. **Descargar CSV** desde esa lista aplica los filtros activos. El botón del panel descarga todas las reservas. Ambos generan un archivo UTF-8 separado por punto y coma, compatible con Excel.
- Los gráficos del panel enlazan a las reservas de cada estado y a las confirmadas de cada uno de los próximos siete días, incluido hoy.
- `asignar-imagenes-platos.sql` vuelve a asignar manualmente las fotos iniciales a los platos que estén sin imagen.

## Avisos por correo

Los avisos SMTP están desactivados por defecto. Para habilitarlos, configura `SAZON_MAIL_ENABLED=true`, `SAZON_MAIL_FROM`, `SAZON_SMTP_HOST`, `SAZON_SMTP_USER` y `SAZON_SMTP_PASSWORD` con los datos del proveedor. El puerto predeterminado es 587 con autenticación y STARTTLS. Puedes ajustarlos con `SAZON_SMTP_PORT`, `SAZON_SMTP_AUTH` y `SAZON_SMTP_STARTTLS`.

Se envían avisos de solicitud recibida, confirmación y cancelación al correo de la cuenta titular después de guardar el cambio. Los fallos del proveedor quedan registrados en el servidor y la reserva conserva el estado guardado.

## Demostración para una exposición

Con MySQL activo y el JAR generado mediante `mvn package`, ejecuta `./iniciar-exposicion.ps1` en PowerShell. La aplicación de demostración se abre en <http://localhost:8081> y usa `sazon_de_barrio_expo`. El primer arranque crea la carta inicial y el administrador `admin.expo@example.test` con la contraseña que indiques. Los avisos por SMTP quedan desactivados durante el ensayo.

Para repetir el recorrido desde cero, agrega un sufijo nuevo. Por ejemplo, `./iniciar-exposicion.ps1 -Base sazon_de_barrio_expo_2`. Usa un sufijo distinto en cada ensayo que quieras conservar.

## Pruebas

```sh
mvn test
```

Las pruebas unitarias comprueban las reglas de horario y las operaciones del servicio de reservas.
