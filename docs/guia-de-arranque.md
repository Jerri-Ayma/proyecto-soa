# Guía de arranque local

Usa IntelliJ IDEA, un JDK compatible con Java 21 y Node.js 22.12 o posterior dentro de la rama 22, o Node.js 24 o posterior. Para las pruebas del portal, usa datos ficticios y correos terminados en `.test`.

## Preparar PostgreSQL

Inicia PostgreSQL y usa una base de demostración `solidaridad` con un rol propietario que pueda iniciar sesión. El PostgreSQL local del piloto usó el puerto **5432**. Como alternativa, `docker compose up -d db` inicia PostgreSQL 17 con el puerto **5433** de tu equipo. La [configuración de Compose](../compose.yaml) define su base y usuario.

## Iniciar los servicios

En IntelliJ, importa el `pom.xml` de la raíz y vincula los siete POM de `servicios/` desde **Maven → Add Maven Projects**. En **Run → Edit Configurations**, asigna el módulo correspondiente a cada clase principal.

En los siete servicios que usan PostgreSQL, configura `DB_URL`, `DB_USER` y `DB_PASSWORD` con los mismos valores. Para el puerto 5432, usa `jdbc:postgresql://127.0.0.1:5432/solidaridad`. Configura la URL también en Pacientes, cuyo valor predeterminado usa 5433. Gateway usa configuración HTTP y JWT.

Si la base es nueva, configura `AUTH_ADMIN_PASSWORD` en Autenticación (12 a 128 caracteres). La cuenta inicial es `admin` y se puede elegir otra con `AUTH_ADMIN_USERNAME`. En una base existente, usa una cuenta activa de Administración.

Inicia las aplicaciones en este orden. Espera a que cada una muestre `Started`.

| Aplicación | POM | Puerto |
| --- | --- | ---: |
| PacientesApplication | `pom.xml` | 8080 |
| AutenticacionApplication | `servicios/autenticacion/pom.xml` | 8082 |
| CitasApplication | `servicios/citas/pom.xml` | 8081 |
| ClinicaApplication | `servicios/clinica/pom.xml` | 8083 |
| FarmaciaApplication | `servicios/farmacia/pom.xml` | 8084 |
| CajaApplication | `servicios/caja/pom.xml` | 8085 |
| NotificacionesApplication | `servicios/notificaciones/pom.xml` | 8086 |
| GatewayApplication | `servicios/gateway/pom.xml` | 8090 |

Laboratorio se ejecuta dentro de Clínica. Pacientes y Citas aplican las migraciones que usan los módulos siguientes. Si cambias sus puertos, ajusta las URL de Gateway y las conexiones directas de Citas a Pacientes, Clínica y Caja.

## Abrir y usar el portal

Desde la raíz del repositorio, abre PowerShell y ejecuta:

```powershell
Set-Location .\frontend
npm.cmd ci
npm.cmd run dev
```

Entra al [portal local](http://127.0.0.1:5173/). Si falta `npm.cmd` en IntelliJ, prueba desde PowerShell de Windows o vuelve a abrir el editor. Vite reenvía `/api/v1` a Gateway en el puerto 8090. Si lo cambiaste, define `GATEWAY_URL` antes de iniciar Vite.

| Rol | Recorrido |
| --- | --- |
| Administración | Crea cuentas desde **Usuarios**. Consulta **Procesos**, **Correo de prueba**, **Reportes** y **Monitoreo**. |
| Recepción | Busca o registra una ficha por DNI, reserva un turno y comunica el código `CITA-…` a Caja. |
| Caja | Busca la cita, registra el pago y abre el comprobante de demostración. |
| Médico | Busca al paciente, actualiza las citas después del pago, guarda la consulta y emite la receta. También puede solicitar un examen o registrar una derivación. |
| Laboratorio | Abre la solicitud pendiente y guarda el resultado ficticio. Médico lo consulta en la historia. |
| Farmacia | Abre la receta desde **Avisos**, revisa el inventario y registra la dispensación. |
| Paciente ficticio | Abre el enlace de encuesta desde **Correo de prueba**. La respuesta se registra una sola vez. |

En **Procesos**, usa `PAC-…` para seguir el alta, `CITA-…` para seguir la atención y `BOL-…` o `FAC-…` para seguir el comprobante. Caja puede anular un comprobante vigente mientras la cita siga programada. Tras la compensación BPM, actualiza la cita y confirma que volvió a **Pendiente de pago** antes de registrar otro cobro.

## Comprobaciones

Desde la raíz, ejecuta:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\comprobar-arranque.ps1 -Etapa Farmacia
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\scripts\probar-integracion.ps1
```

El comprobador admite `-Etapa Admision` y `-Etapa Atencion` para arranques parciales. Si PostgreSQL usa 5433, agrega `-PuertoPostgres 5433`. Un 401 en una ruta protegida se espera en esa comprobación. La prueba integral pide la cuenta de Administración y crea registros ficticios en la base conectada. Para repetirla, usa una base de prueba.

| Problema | Qué revisar |
| --- | --- |
| PostgreSQL devuelve `28P01` o no conecta | Compara el rol y su clave con `DB_USER` y `DB_PASSWORD`. Verifica el puerto y la base en `DB_URL`. |
| Flyway indica un checksum distinto | Compara las migraciones locales con las publicadas. Para cambios nuevos de esquema, usa una migración nueva. |
| El portal abre y falla el inicio de sesión | Confirma que Autenticación y Gateway estén en ejecución y que Vite apunte al Gateway correcto. |
| Un módulo queda sin responder | Consulta [Monitoreo](monitoreo-y-alertas.md) y la consola de esa aplicación. |
