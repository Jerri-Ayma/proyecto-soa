# Policlínico Solidaridad · Proyecto SOA

Consulta la [guía de arranque local](guia-de-arranque.md) para iniciar los ocho servicios y el portal. El [cierre académico](cierre-academico.md) enlaza la demostración por roles, los contratos, las pruebas y el plan de evolución.

## Guía original del servicio de Pacientes

Este módulo del proyecto SOA del Policlínico Solidaridad permite registrar, consultar, editar y dar de baja a pacientes. El proyecto incluye [citas](servicios/citas/README.md), [autenticación con API Gateway](PASO-3.md), el [portal de admisión](frontend/README.md), [atención médica e historia clínica](PASO-5.md), [receta médica digital](PASO-6.md), [farmacia y dispensación](PASO-7.md), [caja, pagos y comprobantes](PASO-8.md), [notificaciones](PASO-9.md), la [integración del flujo de atención](PASO-10.md), las [pruebas integrales](PASO-11.md), la [guía de capacitación](PASO-12.md), el [piloto de puesta en marcha](PASO-13.md), la [revisión de Flyway con PostgreSQL 19](PASO-14.md), el [reporte de citas](PASO-15.md), [laboratorio](PASO-16.md), [teleconsulta](PASO-17.md), el [desglose del reporte de citas](PASO-18.md), la [evaluación de integraciones externas](PASO-19-evaluacion-integraciones-externas.md), la [gestión y auditoría de fichas](PASO-20-gestion-de-pacientes.md), la [búsqueda de consultas médicas](PASO-21-busqueda-de-consultas.md), los [indicadores operativos de citas](PASO-22-indicadores-de-citas.md), la [satisfacción del paciente](PASO-23-satisfaccion-del-paciente.md), la [encuesta del paciente](PASO-24-encuesta-del-paciente.md), la [auditoría clínica con respaldo y restauración](auditoria-clinica-y-recuperacion.md), el [flujo BPM de atención](flujo-de-atencion-bpm.md), el [registro de pacientes en BPM](registro-de-pacientes-bpm.md), el [monitoreo y las alertas de acceso](monitoreo-y-alertas.md) y la [facturación y auditoría de Caja](facturacion-y-auditoria-de-caja.md).

## 1. Abrir el proyecto en IntelliJ IDEA

1. Extrae el ZIP. En IntelliJ abre el archivo `pom.xml` con **File → Open** y elige abrirlo como proyecto si aparece esa opción.
2. Ve a **File → Project Structure → Project** y selecciona **JDK 21** como SDK. Si hace falta, usa la opción **Download JDK**.
3. En **Settings → Build, Execution, Deployment → Build Tools → Maven**, usa el Maven incluido en IntelliJ. En **Maven → Runner** usa el JDK del proyecto. Carga o recarga el proyecto desde la ventana **Maven** para descargar las dependencias la primera vez.
4. Si quieres escribir el código a mano, crea un proyecto Java con Maven y JDK 21 en IntelliJ. Reproduce las rutas y el contenido de los archivos del ZIP. Crea primero `pom.xml`, luego la configuración y la migración, después las clases de `src/main/java` y al final la clase de prueba.

El proyecto usa Spring Boot 4.2.0, que gestiona Flyway 12.11.0. PostgreSQL 17 es la referencia de `compose.yaml` y de las pruebas de Pacientes con Testcontainers. El piloto local sobre PostgreSQL 19 se documenta en el [paso 14](PASO-14.md). [Requisitos de Spring Boot](https://docs.spring.io/spring-boot/system-requirements.html) · [Abrir proyectos Maven en IntelliJ](https://www.jetbrains.com/help/idea/maven-support.html)

## 2. Levantar PostgreSQL

Abre Docker Desktop y espera a que el motor esté activo. En la terminal de IntelliJ, desde la carpeta que contiene `compose.yaml`, ejecuta:

```powershell
docker compose up -d --wait
docker compose ps
```

El servicio `db` debe aparecer como `healthy`. La configuración del proyecto apunta por defecto a la base `solidaridad` en `127.0.0.1:5433`, con usuario `solidaridad` y contraseña local `solidaridad_local`. El puerto dentro del contenedor es `5432`. [Docker Compose](https://docs.docker.com/compose/) · [Imagen de PostgreSQL](https://hub.docker.com/_/postgres)

Si ya tienes PostgreSQL, puedes usar una base vacía creada para esta práctica. En **Run → Edit Configurations → Environment variables** configura `DB_URL` (por ejemplo, `jdbc:postgresql://127.0.0.1:5432/solidaridad`), `DB_USER` y `DB_PASSWORD`. Las pruebas automáticas de este paso usan Docker con una base temporal.

## 3. Ejecutar la API

Abre `PacientesApplication.java` en `src/main/java/pe/edu/solidaridad/pacientes` y pulsa el triángulo verde junto a `main`. Usa **Run 'PacientesApplication.main()'**. Flyway aplicará la migración `V1` al iniciar por primera vez. La consola debería indicar que la aplicación arrancó en `127.0.0.1:8080`.

## 4. Probar desde PowerShell y comprobar la fila en SQL

Con la API y el gateway en ejecución, inicia sesión con una cuenta de recepción y asigna su token de acceso a `$token` en PowerShell. El DNI ficticio empieza con cero para verificar que el sistema lo conserva. Si vuelves a ejecutar el bloque completo, cambia el DNI a otro ficticio de ocho dígitos. Consulta la [guía de autenticación](PASO-3.md) para ver las rutas de inicio de sesión y usuarios.

```powershell
$base = 'http://127.0.0.1:8090/api/v1/pacientes'
$autorizacion = "Authorization: Bearer $token"
$dni = '01234567'
$paciente = @{
    dni = $dni
    nombres = 'Ana'
    apellidos = 'Demo'
    correo = 'ana@example.test'
} | ConvertTo-Json -Compress
$paciente | curl.exe -i -X POST $base -H $autorizacion -H 'Content-Type: application/json' --data-binary '@-'
curl.exe -i "$base/buscar?dni=$dni" -H $autorizacion
$paciente | curl.exe -i -X POST $base -H $autorizacion -H 'Content-Type: application/json' --data-binary '@-'
curl.exe -i "$base/buscar?dni=123" -H $autorizacion
curl.exe -i "$base/buscar?dni=99999999" -H $autorizacion
```

Los códigos esperados son **201**, **200**, **409**, **400** y **404**, en ese orden. En el `201` aparece una cabecera `Location`. Haz otro `GET` con la ruta devuelta para comprobar la búsqueda por ID.

Para ver en PostgreSQL la fila realmente guardada, ejecuta:

```powershell
docker compose exec -T db psql -U solidaridad -d solidaridad -c "SELECT id, dni, nombres, apellidos FROM pacientes WHERE dni = '$dni';"
```

Debería aparecer una sola fila. Si usas tu propia instancia, ejecuta ese mismo `SELECT` en su cliente SQL.

## 5. Ejecutar las pruebas automáticas

Con Docker Desktop activo, abre **Maven → Lifecycle → test** y haz doble clic en `test`. También puedes usar el triángulo verde en `PacientesIntegrationTest.java`. Testcontainers inicia su propia instancia temporal de PostgreSQL y Spring aplica la misma migración. La consola de Maven debería mostrar **4 pruebas, 0 fallos y 0 errores**. Después de practicar, detén la API con el botón rojo en IntelliJ. `docker compose down` detiene la base de práctica y conserva sus datos. [Testcontainers en Spring Boot](https://docs.spring.io/spring-boot/reference/testing/testcontainers.html)

## Para qué sirve cada archivo

| Archivo | Qué hace |
| --- | --- |
| `pom.xml` | Define Java 21 y las dependencias para HTTP, validación, persistencia, migraciones y pruebas. |
| `compose.yaml` | Arranca PostgreSQL y conserva los datos en un volumen. Publica el puerto solo en la máquina local. |
| `application.yml` | Configura la API y la conexión SQL. Hibernate verifica que las tablas coincidan con las entidades. |
| `V1__crear_pacientes.sql` | Crea la tabla y la restricción única que protege el DNI incluso si llegan dos altas simultáneas. |
| `PacientesApplication.java` | Punto de entrada del servicio. |
| `Paciente.java` | Representa una fila de pacientes y se convierte a la respuesta de la API. |
| `NuevoPaciente.java` | Describe los campos de entrada y sus validaciones. El DNI se trata como texto para conservar ceros iniciales. |
| `PacienteRespuesta.java` | Define explícitamente qué campos se devuelven al cliente. |
| `PacienteRepository.java` | Usa Spring Data JPA para guardar y consultar registros. |
| `PacienteService.java` | Coordina las operaciones y traduce el DNI duplicado y el paciente ausente a respuestas HTTP. |
| `PacienteController.java` | Expone las rutas REST de consulta y gestión de fichas y valida los parámetros de entrada. |
| `PacientesIntegrationTest.java` | Prueba las rutas, el rechazo de duplicados, el formato del DNI y la persistencia en PostgreSQL. |
| `openapi.yaml` | Documenta las rutas y los datos de esta entrega en un contrato reutilizable. |
| `.gitignore` | Excluye compilados, configuración local del editor y archivos de entorno del control de versiones. |

## Correcciones aplicadas a la especificación

- **Páginas 52 y 53.** La búsqueda exacta por DNI queda en `GET /api/v1/pacientes/buscar?dni=01234567`. Se conserva `GET /api/v1/pacientes/{id}` para el ID interno y la raíz `/pacientes` ofrece el listado paginado con `page` y `size`.
- **Requisito RF01.** La consulta por ID y la búsqueda de admisión por DNI son operaciones distintas. El contrato fija `200` cuando existe el paciente, `404` cuando no se encuentra y `400` para entradas inválidas.
- **Registro.** La API responde `201` con la ruta del recurso creado y `409` si el DNI ya existe. PostgreSQL aplica la unicidad.
