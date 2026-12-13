# Auditoría y recuperación

En pgAdmin, abre **Query Tool** sobre `solidaridad`. Estas consultas muestran quién hizo cada acción y cuándo:

```sql
SELECT paciente_id, accion, usuario, registrada_en
FROM public.pacientes_auditoria
ORDER BY registrada_en DESC LIMIT 20;

SELECT paciente_id, consulta_id, accion, usuario, registrada_en
FROM clinica.accesos_auditoria
ORDER BY registrada_en DESC LIMIT 20;

SELECT comprobante_id, cita_id, accion, usuario, registrada_en, motivo
FROM caja.comprobantes_auditoria
ORDER BY registrada_en DESC LIMIT 20;
```

La primera consulta muestra cambios de fichas. La segunda muestra lecturas clínicas efectuadas por Médico. La tercera muestra la emisión y anulación de comprobantes.

## Respaldar y restaurar

Usa un rol PostgreSQL con permiso para leer la base de origen y crear una nueva. Desde PowerShell en la raíz:

```powershell
$archivo = Join-Path $env:USERPROFILE 'solidaridad-auditoria-demo.backup'
.\scripts\respaldar-y-restaurar.ps1 -BaseOrigen solidaridad -BaseRestaurada solidaridad_auditoria_demo -Usuario postgres -Archivo $archivo
```

Si PostgreSQL usa otro puerto, indica `-Puerto`. El archivo y el nombre de la base de destino deben estar disponibles. Guarda el respaldo fuera del repositorio.

Tras restaurar, abre la base nueva en pgAdmin y compara los registros. Para comprobarla desde el portal, configura **todos los servicios con base de datos** con el mismo `DB_URL` de la copia y credenciales válidas. Sigue el [orden de arranque](guia-de-arranque.md#iniciar-los-servicios).
