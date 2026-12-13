# Auditoría clínica y recuperación

Clínica registra cada lectura exitosa de la historia, el detalle de una consulta, la receta, los exámenes o las derivaciones desde las rutas del rol **Médico**. La fila guarda el usuario autenticado, el identificador del paciente, el de la consulta cuando corresponde y la fecha. La búsqueda paginada, los intentos sin permiso y las peticiones a registros inexistentes quedan fuera de esta bitácora de lecturas.

## Comprobar la bitácora

1. En IntelliJ IDEA, mantén activos PostgreSQL, Pacientes, Citas, Autenticación y Gateway. Reinicia **ClinicaApplication** y espera que Flyway aplique `V6__auditoria_de_accesos_clinicos.sql`.
2. En el portal, entra como **Médico**, busca un paciente ficticio y abre una consulta en su historia. El portal lee la historia y, al expandir una consulta, solicita la receta, los exámenes y las derivaciones.
3. En pgAdmin, abre **Query Tool** en la base `solidaridad` y ejecuta la consulta. Si utilizas una cuenta médica con otro nombre, reemplaza `medico`.

```sql
SELECT paciente_id, consulta_id, accion, usuario,
       registrada_en AT TIME ZONE 'America/Lima' AS fecha_lima
FROM clinica.accesos_auditoria
WHERE usuario = 'medico'
ORDER BY registrada_en DESC, id DESC
LIMIT 20;
```

El portal genera filas `HISTORIA`, `RECETA`, `EXAMENES` y `DERIVACIONES`. La acción `CONSULTA` se registra cuando un cliente llama a la ruta de detalle individual, que también cubre la prueba de integración. La consulta de recetas por paciente registra la acción `RECETAS` sin un identificador de consulta. Una historia o una lista de recetas vacía sigue contando como lectura.

## Probar la API

Los contratos describen las [lecturas clínicas](openapi-clinica.yaml) y los [indicadores e inasistencias](openapi-indicadores.yaml). La [prueba integral](cierre-academico.md#pruebas-y-contratos) comprueba el flujo de atención, los permisos del detalle clínico, el estado de inasistencia y que el enlace de encuesta incremente el reporte una sola vez.

## Respaldar y restaurar una base de demostración

Usa un usuario de PostgreSQL que pueda leer la base de origen y crear una base nueva. En una instalación local, por ejemplo, puedes usar `postgres`. PostgreSQL solicitará la contraseña si tu conexión la requiere. Ejecuta en PowerShell desde la raíz del repositorio.

```powershell
$archivo = Join-Path $env:USERPROFILE 'solidaridad-auditoria-demo.backup'
.\respaldar-y-restaurar.ps1 -BaseOrigen solidaridad -BaseRestaurada solidaridad_auditoria_demo -Usuario postgres -Archivo $archivo
```

El script crea un archivo en formato personalizado y restaura en una base nueva. El nombre de la base y el archivo deben estar libres. La restauración de demostración asigna los objetos al usuario que la ejecuta. Conserva el archivo fuera del repositorio.

En pgAdmin, actualiza **Databases**, abre la base de prueba y ejecuta la consulta de auditoría para comprobar los mismos registros. Para probar desde el portal, usa una configuración temporal de **ClinicaApplication** apuntando a la copia con `DB_URL` y un usuario que tenga permisos en ella. La verificación de esta entrega usa una base de origen y una copia con datos ficticios y conserva el archivo de respaldo de la prueba.
