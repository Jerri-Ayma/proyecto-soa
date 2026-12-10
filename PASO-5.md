# Paso 5 · Atención médica e historia clínica

El rol **Médico** busca un paciente por DNI, revisa sus citas programadas y registra una consulta. Al guardarla, la cita pasa a **Atendida** y la consulta queda en la historia clínica. La historia contiene el motivo, el diagnóstico, los síntomas y las observaciones introducidos por el médico, además de su usuario y la fecha de registro.

## Arranque en IntelliJ

1. Importa `servicios/clinica/pom.xml` con **Maven → +** y recarga los proyectos Maven.
2. Detén y vuelve a iniciar **PacientesApplication**, **AutenticacionApplication**, **CitasApplication** y **GatewayApplication** con sus configuraciones habituales. Confirma que Flyway aplique la versión **V2** en autenticación y citas.
3. Abre `ClinicaApplication.java` y configura una ejecución **Application** para la clase `pe.edu.solidaridad.clinica.ClinicaApplication` en el módulo `clinica`. En **Environment variables**, agrega `DB_PASSWORD` con la contraseña de PostgreSQL que ya usas. Si personalizaste la conexión, copia también `DB_URL` y `DB_USER` de CitasApplication. Ejecuta el servicio y comprueba que la consola muestre `Started ClinicaApplication` en el puerto **8083**.
4. Deja el frontend abierto en `http://127.0.0.1:5173/`. Si está detenido, abre PowerShell en `frontend` y ejecuta `npm.cmd run dev`. Si estás arrancando desde una copia nueva, ejecuta `npm.cmd ci` primero.

La base predeterminada es `solidaridad` en `127.0.0.1:5432`. La aplicación clínica debe usar la misma base que citas y pacientes. El Gateway usa por defecto `http://127.0.0.1:8083` y admite `CLINICA_URL` si cambias el puerto.

## Prueba con datos ficticios

1. Entra como **admin**, ve a **Usuarios → Nueva cuenta** y crea una cuenta con rol **Médico**. Elige un nombre sin tildes y una contraseña de al menos 12 caracteres.
2. Con tu cuenta de **Recepción**, busca a Ana Demo por DNI `01234567`. Reserva un turno de práctica y anota su código. Si ya existe una cita programada para esa paciente, puedes usarla.
3. Cierra sesión e ingresa con la cuenta de **Médico**. En **Atención médica**, busca a Ana Demo, elige la cita y pulsa **Registrar consulta**. Ingresa un motivo y diagnóstico ficticios. Puedes añadir síntomas u observaciones de prueba.
4. Pulsa **Guardar y marcar atendida**. Comprueba que la consulta aparezca en **Historia clínica** y que la cita salga de **Citas programadas**. Abre la consulta para ver el diagnóstico y el usuario que la registró.
5. Entra de nuevo como **Recepción**, consulta las citas de Ana Demo y selecciona **Atendidas**. Debe aparecer el mismo código de reserva.

En pgAdmin, esta consulta muestra el estado y el autor sin desplegar el texto clínico. Sustituye el número por el de tu cita:

```sql
SELECT r.id AS cita_id, r.estado, c.medico, c.registrada_en
FROM citas.reservas r
JOIN clinica.consultas c ON c.cita_id = r.id
WHERE r.id = 5;
```

## API y reglas

- `GET /api/v1/historias/paciente/{pacienteId}` devuelve las consultas del paciente. El detalle de una consulta está en `GET /api/v1/historias/paciente/{pacienteId}/consultas/{consultaId}`.
- `POST /api/v1/historias/paciente/{pacienteId}/consultas` registra la atención. Requiere `citaId`, `especialidadId`, `inicioCita`, `motivo` y `diagnostico`. Los campos `sintomas` y `observaciones` son opcionales.
- El Gateway y el servicio clínico comprueban el rol Médico. Recepción conserva el acceso a la agenda y a los estados de las citas. Los médicos tienen acceso de consulta a pacientes y citas.
- El servicio clínico guarda su información en el esquema `clinica`. Usa una función SQL del esquema `citas` para actualizar la reserva dentro de la misma transacción. Rechaza con `409` una cita ya atendida, cancelada o reprogramada desde que se abrió el formulario. El diseño local conserva los servicios HTTP separados y depende de una instancia compartida de PostgreSQL para esta operación.
