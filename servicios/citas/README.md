# Paso 2 · Servicio de citas

El módulo Maven `citas` se ejecuta como una aplicación Spring Boot independiente en `127.0.0.1:8081`. Consulta al servicio de pacientes del paso 1 en `127.0.0.1:8080` para verificar el ID. Usa PostgreSQL local y Flyway crea el esquema `citas` dentro de `solidaridad`.

La agenda de demostración usa hora de Lima y tres especialidades, con un cupo por especialidad cada media hora de lunes a viernes. Los horarios se definen como datos en la migración inicial. La confirmación de reserva usa el buzón de prueba. La asignación de un médico y el calendario de feriados corresponden a ampliaciones.

## Abrir y ejecutar en IntelliJ

1. Mantén PostgreSQL y `PacientesApplication` activos.
2. En IntelliJ, abre **Maven → Add Maven Projects** (el botón **+**) y elige `servicios/citas/pom.xml`.
3. En **Run → Edit Configurations**, crea una configuración **Application** con la clase `pe.edu.solidaridad.citas.CitasApplication`, el módulo `citas` y el mismo JDK que ya usas. Maven sigue compilando con objetivo Java 21.
4. Agrega `DB_PASSWORD` con la contraseña del usuario PostgreSQL `solidaridad`. Si ejecutas pacientes con otro puerto, configura `PACIENTES_URL` con su dirección base. Por defecto se conecta a `jdbc:postgresql://127.0.0.1:5432/solidaridad` con el usuario `solidaridad`. Puedes sobrescribirlo con `DB_URL` y `DB_USER`.
5. Arranca **CitasApplication** y espera el mensaje `Started CitasApplication`.

## Prueba en PowerShell

Inicia los servicios con la [guía de arranque](../../guia-de-arranque.md) y autentícate como Recepción según el [contrato de operaciones](../../openapi-operaciones.yaml). Si ya tienes el token en `$token`, puedes probar Citas desde la raíz con un paciente ficticio ya registrado.

```powershell
& .\servicios\citas\probar-citas.ps1 -PacienteId 1 -Token $token
```

La prueba consulta horarios, crea una cita de práctica, confirma el `409` al pedir el mismo turno, consulta por ID y paciente, reprograma y cancela la cita de práctica. La cancelación libera el turno y mantiene el historial.

Puedes ver el registro final desde pgAdmin, en la base `solidaridad`:

```sql
SELECT id, paciente_id, especialidad_id, inicio, estado
FROM citas.reservas
ORDER BY id DESC;
```

## Rutas

| Método | Ruta bajo `/api/v1` | Resultado |
| --- | --- | --- |
| GET | `/especialidades` | Catálogo |
| GET | `/citas/disponibilidad?especialidadId=1&fecha=2026-12-11` | Lista de horas libres |
| POST | `/citas` | Crea una reserva y devuelve su código |
| GET | `/citas/{id}` | Consulta el detalle |
| GET | `/citas/paciente/{pacienteId}` | Consulta el historial de citas |
| PUT | `/citas/{id}` | Reprograma una cita futura |
| DELETE | `/citas/{id}` | Cancela una cita futura |

El cuerpo de `POST /citas` tiene esta estructura. Usa una fecha futura y un turno devuelto por disponibilidad.

```json
{
  "pacienteId": 1,
  "turno": {
    "especialidadId": 1,
    "fecha": "2026-12-11",
    "hora": "08:00"
  }
}
```

El cuerpo de `PUT /citas/{id}` contiene directamente `especialidadId`, `fecha` y `hora`. Un turno ocupado devuelve `409`. Una cita cancelada sigue visible en el historial. Un paciente desconocido devuelve `404` y una caída del servicio de pacientes devuelve `503`.

## Qué hace el código

- `AgendaController` expone las rutas HTTP y valida las entradas.
- `AgendaService` aplica las reglas de reserva, reprogramación y cancelación.
- `AgendaRepository` realiza las consultas SQL y las escrituras atómicas con Spring JDBC.
- `PacienteClient` verifica por HTTP que el paciente exista en el servicio del paso 1.
- `V1__crear_agenda.sql` crea las tablas, los horarios de demostración y el índice único que protege el turno incluso con solicitudes simultáneas.

## Agenda general de Recepción

Abre **Agenda general** en el menú de Recepción. El portal empieza con la fecha de hoy en Lima. Puedes consultar otro día y filtrar por especialidad o por estado. Las filas se ordenan por hora y muestran el código de reserva, el paciente, la especialidad y el estado.

La consulta de solo lectura usa GET /api/v1/citas con fecha obligatoria y filtros opcionales especialidadId y estado. El detalle y las acciones de cada paciente siguen disponibles en **Citas**. La prueba integral verifica los filtros, el rol y el estado después de atender la cita.
