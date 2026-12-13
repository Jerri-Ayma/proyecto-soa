# Rutas, permisos y contratos del portal

Corte revisado: commit `f426c9e`. En las tablas se cuentan **60 operaciones del Gateway y 2 operaciones directas de uso interno**. Se cotejaron método y ruta en los controladores, las reglas de seguridad del Gateway y del servicio, el destino configurado y su contrato público. Las dos escrituras orquestadas tienen dos controladores y se cuentan una vez cada una.

Los roles enumeran los accesos que permite la configuración. En las rutas protegidas la sesión ausente o inválida produce `401` y un rol autenticado sin permiso produce `403`. El perfil usa el titular del JWT y devuelve `403` si su cuenta está inactiva. Login, renovación y encuesta aplican sus propias validaciones. El inventario es una comprobación estática de todas las operaciones. La prueba integral ejecuta una selección representativa con los seis roles, incluida la lectura de recetas, y el piloto comprueba disponibilidad y reserva.

| Método y ruta | Destino | Permisos efectivos | Contrato |
| --- | --- | --- | --- |
| `GET /.well-known/jwks.json` | Autenticación directa | Pública local | Fuera de OpenAPI del portal |
| `POST /api/v1/auth/login` | Autenticación | Pública para iniciar o renovar con credencial válida | `openapi-operaciones.yaml` |
| `POST /api/v1/auth/logout` | Autenticación | Cuenta autenticada de cualquier rol | `openapi-operaciones.yaml` |
| `GET /api/v1/auth/me` | Autenticación | Cuenta autenticada de cualquier rol | `openapi-operaciones.yaml` |
| `POST /api/v1/auth/refresh` | Autenticación | Pública para iniciar o renovar con credencial válida | `openapi-operaciones.yaml` |
| `GET /api/v1/caja/citas/{id}` | Caja | Caja | `openapi-operaciones.yaml` |
| `POST /api/v1/caja/citas/{id}/pagos` | Caja | Caja | `openapi-operaciones.yaml` |
| `GET /api/v1/caja/comprobantes` | Caja | Caja | `openapi-operaciones.yaml` |
| `GET /api/v1/caja/comprobantes/{id}` | Caja | Caja | `openapi-operaciones.yaml` |
| `PATCH /api/v1/caja/comprobantes/{id}/anulacion` | Caja | Caja | `openapi-facturacion.yaml` |
| `GET /api/v1/caja/comprobantes/{id}/pdf` | Caja | Caja | `openapi-operaciones.yaml` |
| `GET /api/v1/citas` | Citas | Recepción | `openapi-operaciones.yaml` |
| `POST /api/v1/citas` | Citas | Recepción | `openapi-operaciones.yaml` |
| `GET /api/v1/citas/disponibilidad` | Citas | Recepción, Médico | `openapi-operaciones.yaml` |
| `GET /api/v1/citas/paciente/{pacienteId}` | Citas | Recepción, Médico | `openapi-operaciones.yaml` |
| `DELETE /api/v1/citas/{id}` | Citas | Recepción | `openapi-operaciones.yaml` |
| `GET /api/v1/citas/{id}` | Citas | Recepción, Médico | `openapi-operaciones.yaml` |
| `PUT /api/v1/citas/{id}` | Citas | Recepción | `openapi-operaciones.yaml` |
| `POST /api/v1/citas/{id}/confirmacion/reenviar` | Citas | Recepción | `openapi-operaciones.yaml` |
| `PATCH /api/v1/citas/{id}/inasistencia` | Citas | Recepción | `openapi-indicadores.yaml` |
| `POST /api/v1/encuestas/satisfaccion` | Citas | Pública con enlace válido de un uso | `openapi-indicadores.yaml` |
| `GET /api/v1/especialidades` | Citas | Recepción, Médico | `openapi-operaciones.yaml` |
| `GET /api/v1/farmacia/dispensaciones` | Farmacia | Farmacia | `openapi-operaciones.yaml` |
| `GET /api/v1/farmacia/inventario` | Farmacia | Farmacia | `openapi-operaciones.yaml` |
| `POST /api/v1/farmacia/inventario` | Farmacia | Farmacia | `openapi-operaciones.yaml` |
| `POST /api/v1/farmacia/inventario/{id}/entradas` | Farmacia | Farmacia | `openapi-operaciones.yaml` |
| `GET /api/v1/farmacia/recetas/{id}` | Farmacia | Farmacia | `openapi-operaciones.yaml` |
| `POST /api/v1/farmacia/recetas/{id}/dispensacion` | Farmacia | Farmacia | `openapi-operaciones.yaml` |
| `GET /api/v1/historias/consultas/buscar` | Clínica | Médico | `openapi-clinica.yaml` |
| `GET /api/v1/historias/paciente/{pacienteId}` | Clínica | Médico | `openapi-clinica.yaml` |
| `POST /api/v1/historias/paciente/{pacienteId}/consultas` | Citas → Clínica | Médico | `openapi-operaciones.yaml` |
| `GET /api/v1/historias/paciente/{pacienteId}/consultas/{consultaId}` | Clínica | Médico | `openapi-clinica.yaml` |
| `GET /api/v1/historias/paciente/{pacienteId}/consultas/{consultaId}/derivaciones` | Clínica | Médico | `openapi-operaciones.yaml` |
| `POST /api/v1/historias/paciente/{pacienteId}/consultas/{consultaId}/derivaciones` | Clínica | Médico | `openapi-operaciones.yaml` |
| `GET /api/v1/historias/paciente/{pacienteId}/consultas/{consultaId}/examenes` | Clínica | Médico | `openapi-clinica.yaml` |
| `POST /api/v1/historias/paciente/{pacienteId}/consultas/{consultaId}/examenes` | Clínica | Médico | `openapi-operaciones.yaml` |
| `GET /api/v1/historias/paciente/{pacienteId}/consultas/{consultaId}/receta` | Clínica | Médico | `openapi-clinica.yaml` |
| `POST /api/v1/historias/paciente/{pacienteId}/consultas/{consultaId}/receta` | Clínica | Médico | `openapi-operaciones.yaml` |
| `GET /api/v1/historias/paciente/{pacienteId}/recetas` | Clínica | Médico | `openapi-clinica.yaml` |
| `GET /api/v1/laboratorio/examenes` | Clínica | Laboratorio | `openapi-operaciones.yaml` |
| `POST /api/v1/laboratorio/examenes/{id}/resultado` | Clínica | Laboratorio | `openapi-operaciones.yaml` |
| `GET /api/v1/monitoreo` | Gateway | Administración | `openapi-operaciones.yaml` |
| `GET /api/v1/notificaciones/correos` | Notificaciones | Administración | `openapi-operaciones.yaml` |
| `GET /api/v1/notificaciones/farmacia` | Notificaciones | Farmacia | `openapi-operaciones.yaml` |
| `GET /api/v1/pacientes` | Pacientes | Administración, Recepción | `openapi.yaml` |
| `POST /api/v1/pacientes` | Citas → Pacientes | Recepción | `openapi.yaml` |
| `GET /api/v1/pacientes/buscar` | Pacientes | Administración, Recepción, Médico | `openapi.yaml` |
| `DELETE /api/v1/pacientes/{id}` | Pacientes | Administración | `openapi.yaml` |
| `GET /api/v1/pacientes/{id}` | Pacientes | Administración, Recepción, Médico | `openapi.yaml` |
| `PUT /api/v1/pacientes/{id}` | Pacientes | Recepción | `openapi.yaml` |
| `PATCH /api/v1/pacientes/{id}/baja` | Pacientes | Recepción | `openapi.yaml` |
| `GET /api/v1/procesos/citas/{id}` | Citas | Administración | `openapi-procesos.yaml` |
| `GET /api/v1/procesos/comprobantes/{id}` | Citas | Administración | `openapi-facturacion.yaml` |
| `GET /api/v1/procesos/pacientes/{id}` | Citas | Administración | `openapi-procesos.yaml` |
| `GET /api/v1/reportes/admision` | Citas | Administración | `openapi-procesos.yaml` |
| `GET /api/v1/reportes/citas` | Citas | Administración | `openapi-indicadores.yaml` |
| `GET /api/v1/reportes/citas/desglose` | Citas | Administración | `openapi-indicadores.yaml` |
| `GET /api/v1/usuarios` | Autenticación | Administración | `openapi-operaciones.yaml` |
| `POST /api/v1/usuarios` | Autenticación | Administración | `openapi-operaciones.yaml` |
| `GET /api/v1/usuarios/{id}` | Autenticación | Administración | `openapi-operaciones.yaml` |
| `PATCH /api/v1/usuarios/{id}/estado` | Autenticación | Administración | `openapi-operaciones.yaml` |
| `POST /interno/bpm/anulaciones/{evento}` | Caja directa | Clave de confirmación por evento, JWT no aplicable | Fuera de OpenAPI del portal |

## Equivalencias con el anexo del PDF

Las páginas indicadas siguen la numeración física del archivo. El prefijo `/api/v1` se aplica a las rutas del Gateway.

| Referencia del PDF | Correspondencia actual |
| --- | --- |
| Anexo p. 52, login, refresh, logout y perfil | Coinciden los cuatro métodos y rutas. El ejemplo de login de pp. 47–48 usa `username` y `password`, y espera `token`. El contrato vigente usa `usuario`, `clave`, `accessToken`, `refreshToken`, `tokenType`, `expiresIn` y `rol`. |
| Pp. 52–53, alta, lista, ID y actualización de pacientes | Se mantienen `POST /pacientes`, `GET /pacientes`, `GET /pacientes/{id}` y `PUT /pacientes/{id}`. El padrón usa paginación. El alta pasa por Flowable y Pacientes conserva la validación y auditoría. |
| P. 52, búsqueda dedicada, y p. 53, búsqueda por parámetro en la raíz | La búsqueda exacta usa `GET /pacientes/buscar?dni=…`. La raíz queda para el padrón. |
| P. 52, `DELETE` lógico, y p. 53, borrado Administración | Recepción usa `PATCH /pacientes/{id}/baja`. Administración usa `DELETE /pacientes/{id}` para la baja definitiva de fichas sin vínculos. |
| P. 52, `GET /pacientes/{id}/historial`, y p. 53, historia por paciente | La lectura clínica usa `GET /historias/paciente/{pacienteId}` y el rol Médico. |
| Pp. 52–53, agenda, alta, detalle, modificación, cancelación y citas por paciente | Se corresponden con las operaciones de Citas del inventario. La agenda general requiere fecha, permite filtrar por especialidad y estado y es de Recepción. La disponibilidad se consulta con `GET /citas/disponibilidad`. |
| P. 52, `POST /citas/{id}/confirmar` | Confirmación de asistencia aplazada. El reenvío de correo de reserva es una operación aparte. |
| P. 53, `POST /historias` | La primera consulta guardada alimenta la historia. La historia se lee por paciente, sin una creación manual previa. |
| P. 53, `POST /historias/{id}/consultas` | `POST /historias/paciente/{pacienteId}/consultas` con rol Médico. Gateway dirige la escritura a Citas para ejecutarla mediante Flowable en Clínica. |
| P. 53, `POST /historias/{id}/recetas` y p. 30, consultar recetas por paciente | La receta se emite en `POST /historias/paciente/{pacienteId}/consultas/{consultaId}/receta`. El listado usa `GET /historias/paciente/{pacienteId}/recetas`. Médico dispone de ambas. |
| P. 31, citas por paciente o por médico | La consulta por paciente y agenda por fecha, especialidad y estado están cubiertas. El filtro por profesional específico requeriría asignación de médico a la reserva. Queda como diferencia del diseño. |
| P. 31, reenviar notificación | Recepción puede reenviar la confirmación de una cita futura a una dirección `.test`. El correo de alta, de reserva y de receta se publica en el buzón de prueba. |
| P. 43, JWT en servicios | Las operaciones de negocio protegidas reciben JWT en Gateway y destino. La publicación de claves y la confirmación de anulación son operaciones directas. La confirmación de anulación exige la clave del evento y no se enruta desde el Gateway. |

Fuentes del repositorio: controladores Spring, clases `Seguridad*`, configuración del Gateway, archivos `openapi*.yaml`, `probar-integracion.ps1` y `validacion-academica.md`.
