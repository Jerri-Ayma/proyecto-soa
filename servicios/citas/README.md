# Servicio de Citas

Gestiona el catálogo de especialidades, los turnos, las reservas y los procesos BPM. Usa hora de Lima y guarda los datos en los esquemas `citas` y `bpm` de PostgreSQL.

Importa el `pom.xml` del módulo y arranca `CitasApplication` en el puerto **8081**, después de Pacientes y Autenticación. Configura `DB_URL`, `DB_USER` y `DB_PASSWORD` como en la [guía de arranque](../../docs/guia-de-arranque.md). Si cambian los puertos de los servicios, ajusta `PACIENTES_URL`, `CLINICA_URL` y `CAJA_URL` en Citas.

- **Recepción → Agenda general** permite consultar por fecha y filtrar por especialidad y estado.
- **Administración → Procesos** muestra el seguimiento con el código de ficha, cita o comprobante.
- Los contratos de [operaciones](../../openapi/openapi-operaciones.yaml), [indicadores](../../openapi/openapi-indicadores.yaml) y [procesos](../../openapi/openapi-procesos.yaml) contienen las rutas.

Para comprobar la reserva, el rechazo por turno ocupado, la reprogramación y la cancelación, ejecuta desde la raíz con el token de Recepción y el ID de una ficha ficticia:

```powershell
.\servicios\citas\probar-citas.ps1 -PacienteId 1 -Token $token
```
