# Guía de arranque local

Esta guía inicia el portal completo del Policlínico Solidaridad en Windows con IntelliJ IDEA y una base de demostración. Usa fichas ficticias y direcciones terminadas en `.test` para ver los mensajes en **Correo de prueba**.

## 1. Prepara las herramientas y PostgreSQL

- Abre la carpeta del repositorio en IntelliJ IDEA. Configura el SDK y el ejecutor de Maven con un JDK 21 o compatible. Los módulos compilan para Java 21.
- Para el portal, usa Node.js 22.12 o posterior dentro de la rama 22, o Node.js 24 o posterior. Abre PowerShell y verifica `node --version` y `npm.cmd --version`. Si npm está disponible en la terminal de Windows pero falta en IntelliJ, vuelve a abrir IntelliJ para que reciba el PATH actualizado.
- Inicia PostgreSQL. El entorno del piloto usa PostgreSQL 19 local en el puerto 5432. Reutiliza la base `solidaridad` y el usuario del proyecto si ya los tienes. Para una base nueva, crea desde pgAdmin un rol con inicio de sesión y una base de demostración con ese rol como propietario. Guarda la contraseña del rol para configurar los servicios.
- Puedes usar el PostgreSQL 17 de `compose.yaml` como alternativa local. Desde la raíz ejecuta `docker compose up -d db` y configura los servicios para el puerto **5433** del equipo.

## 2. Importa los módulos Maven

Importa el `pom.xml` de la raíz y vincula los siete POM de `servicios`. En la ventana **Maven** de IntelliJ puedes usar **Add Maven Projects** y seleccionar cada POM de la tabla. Después recarga los proyectos Maven.

| Aplicación | POM | Puerto HTTP |
| --- | --- | ---: |
| PacientesApplication | `pom.xml` | 8080 |
| AutenticacionApplication | `servicios/autenticacion/pom.xml` | 8082 |
| CitasApplication | `servicios/citas/pom.xml` | 8081 |
| ClinicaApplication | `servicios/clinica/pom.xml` | 8083 |
| FarmaciaApplication | `servicios/farmacia/pom.xml` | 8084 |
| CajaApplication | `servicios/caja/pom.xml` | 8085 |
| NotificacionesApplication | `servicios/notificaciones/pom.xml` | 8086 |
| GatewayApplication | `servicios/gateway/pom.xml` | 8090 |

Laboratorio forma parte de Clínica y usa el puerto 8083.

## 3. Configura y ejecuta las aplicaciones

1. Abre la clase principal de cada módulo. El triángulo junto a la clase crea su configuración de ejecución. En **Run → Edit Configurations**, revisa que cada configuración use el módulo de su propia aplicación.
2. En **Environment variables** de los siete servicios con base de datos, agrega `DB_URL`, `DB_USER` y `DB_PASSWORD`. Usa los mismos valores para todos. Para PostgreSQL local, la URL habitual es `jdbc:postgresql://127.0.0.1:5432/solidaridad`. Es importante configurarla también para Pacientes, cuyo valor predeterminado apunta al puerto 5433. Gateway usa su configuración HTTP y JWT.
3. Si la base es nueva, agrega **solo a AutenticacionApplication** `AUTH_ADMIN_PASSWORD` con una clave de 12 a 128 caracteres. La cuenta inicial se llama `admin` salvo que configures `AUTH_ADMIN_USERNAME`. En una base existente, usa la cuenta ya creada. Conserva las contraseñas en tus configuraciones locales de IntelliJ.
4. Inicia las aplicaciones en el **orden de la tabla**, de arriba abajo. Espera el mensaje `Started` de cada una antes de seguir. Pacientes prepara las tablas de Pacientes y Notificaciones. Citas debe aplicar sus migraciones antes de los módulos que usan sus tablas y procesos.

## 4. Abre el portal y comprueba el arranque

En una terminal PowerShell situada en la raíz del repositorio:

```powershell
Set-Location .\frontend
npm.cmd ci
npm.cmd run dev
```

Abre [el portal local](http://127.0.0.1:5173/). Inicia sesión como Administración. Desde **Usuarios → Nueva cuenta** puedes crear las cuentas de Recepción, Caja, Médico, Laboratorio y Farmacia para recorrer la demostración.

En otra terminal situada en la raíz del repositorio, ejecuta el comprobador de los ocho servicios, PostgreSQL y el portal:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\comprobar-arranque.ps1 -Etapa Farmacia
```

Si usas Docker Compose en 5433, agrega `-PuertoPostgres 5433`. Un 401 en una ruta protegida es el resultado esperado del comprobador sin sesión. Para probar el recorrido completo con datos ficticios, sigue la [prueba integral](cierre-academico.md#pruebas-y-contratos) y la [demostración por roles](cierre-academico.md#demostración-por-roles).

| Si ves esto | Revisa esto |
| --- | --- |
| `28P01` al arrancar | Que `DB_USER` y `DB_PASSWORD` correspondan al rol de PostgreSQL en la instancia indicada por `DB_URL`. |
| Flyway indica un checksum distinto | Comprueba si hay cambios locales en las migraciones aplicadas. Conserva su versión publicada y usa una migración nueva para futuros cambios de esquema. |
| Vite abre el portal, pero falla el inicio de sesión | Comprueba que Autenticación y Gateway estén activos. En desarrollo, Vite reenvía `/api/v1` al puerto 8090. Si configuraste otro puerto de Gateway, define `GATEWAY_URL` en la terminal de Vite antes de arrancarlo. |
| Abre Recepción, pero falla otro módulo | Inicia la aplicación del módulo y revisa el comprobador de la etapa completa. |

## Arranque por etapas

Para revisar una puesta en marcha local por módulo, ejecuta el comprobador desde la raíz con `-Etapa Admision`, `-Etapa Atencion` y `-Etapa Farmacia`. Mantén encendidos los servicios de las etapas anteriores.

| Etapa | Servicios que intervienen | Evidencia |
| --- | --- | --- |
| Admisión | PostgreSQL, Pacientes, Autenticación, Citas, Gateway y portal | Iniciar sesión, crear una ficha ficticia y reservar una cita. |
| Atención | Añade Caja y Clínica | Cobrar la cita, guardar la consulta y emitir una receta. |
| Farmacia | Añade Notificaciones y Farmacia | Abrir la receta desde Avisos y comprobar la entrega y el saldo. |

Para observar el arranque en varias rondas, agrega `-Rondas 5 -IntervaloSegundos 10`. Registra la hora y el servicio de cada incidencia y vuelve a comprobar la etapa después de recuperarlo. El [acta de jornada simulada](acta-de-jornada-simulada.md) documenta una ejecución completa.
