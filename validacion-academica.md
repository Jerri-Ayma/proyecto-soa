# Validación académica del Policlínico Solidaridad

El recorrido del portal mantiene la reserva en Recepción, el cobro en Caja, la atención en Clínica y la dispensación en Farmacia. La agenda general permanece como una consulta del día. El reenvío de la confirmación es opcional y convive con los estados de cita y pago actuales.

| Entrega | Cobertura y comprobación |
| --- | --- |
| Agenda y fichas | Recepción filtra las citas por fecha, especialidad y estado. La prueba verifica los filtros y que la edición se pueda volver a leer en la ficha original. |
| Perfil, permisos y contratos | Las seis cuentas de prueba consultan su propio perfil en `GET /auth/me`. Médico puede listar las recetas del paciente con `GET /historias/paciente/{pacienteId}/recetas`. La lectura queda auditada como `RECETAS`. Una solicitud sin sesión recibe `401` y los demás roles reciben `403` en el listado clínico. |
| Confirmaciones y BPM | El correo de alta lleva el código `PAC-…`. Una reserva con correo `.test` encola su confirmación con código, especialidad, fecha y hora. Recepción puede reenviarla mientras la cita sea futura y programada. El segundo mensaje conserva el identificador de la cita. Flowable ejecuta el alta y el guardado de la consulta, habilita el correo de alta y registra las transiciones de atención y de facturación. |
| Infraestructura y seguridad local | La validación usa los ocho servicios y PostgreSQL 19 en una base aislada. Se comprueban el respaldo, la restauración, las auditorías, los tiempos del Gateway y la alerta por rechazos. |
| Indicadores | El piloto mide el tiempo de alta y reserva en el portal, la correspondencia de los datos de prueba y la disponibilidad de los turnos pedidos. La prueba de API mide tiempos de respuesta en forma separada. |
| Pruebas y evidencia | La prueba integral verifica la agenda, la edición, el perfil, el correo, las recetas, Caja, Clínica, Farmacia, Laboratorio, la encuesta y los permisos. La prueba dirigida de Flowable cubre interrupciones y respuestas perdidas. |

Las rutas vigentes se documentan en los [contratos de operaciones](openapi-operaciones.yaml) y [lecturas clínicas](openapi-clinica.yaml). La creación de la historia se materializa con la primera consulta. La ruta de búsqueda por DNI convive con el padrón paginado. Administración conserva la baja definitiva de fichas sin vínculos. Caja emite el comprobante cuando registra el pago.

Los bloques de confirmación de asistencia, lista de espera y ticket previo al pago quedan aplazados conforme al alcance acordado. El código de reserva sigue sirviendo para localizar el cobro. La confirmación por correo utiliza el buzón local y solo admite direcciones `.test`. HTTPS, las cuentas diferenciadas de PostgreSQL, los proveedores externos y la infraestructura histórica de observabilidad corresponden a una etapa de despliegue.

## Repetir las comprobaciones

Ejecuta la [prueba integral](cierre-academico.md#pruebas-y-contratos), sigue la [comprobación de monitoreo](monitoreo-y-alertas.md) y usa el [procedimiento de respaldo y restauración](auditoria-clinica-y-recuperacion.md). Para el piloto, registra un intento por fila en el formato que admite `medir-piloto.ps1`. Cronometra desde que se inicia cada tarea hasta que aparece la confirmación en pantalla. Usa fichas ficticias y guarda las muestras fuera del repositorio.

## Resultados del 13 de diciembre de 2026

- La prueba integral pasó con los ocho servicios. Verificó los seis roles y el acceso sin sesión. Las compilaciones de los módulos Java modificados y del portal terminaron correctamente. Los dos contratos modificados se pudieron cargar, sin claves duplicadas y con sus referencias locales resueltas.
- La prueba de Flowable reprodujo indisponibilidad y pérdida de respuesta. Confirmó una sola alta y una sola consulta en los casos de resultado incierto. El registro, la atención y la anulación conservaron sus transiciones.
- Tras tres solicitudes prohibidas, el panel mostró la alerta activa. Al detener y reiniciar Farmacia, cambió de disponible a sin respuesta y volvió a disponible. El Gateway registró tráfico y latencia.
- Se restauró un respaldo personalizado de PostgreSQL 19 en otra base. Coincidieron los conteos de siete tablas, incluidas 23 lecturas auditadas de Clínica y 22 instancias históricas de Flowable. Una instancia de Pacientes conectada a la copia recuperó por API la ficha de prueba.
- En tres recorridos automatizados en el navegador, se registró la ficha, se reservó un turno, se reenvió la confirmación y se guardó la consulta después del pago. Las tres fichas coincidieron con los datos de prueba.

| Muestra de navegador | Alta (s) | Reserva (s) |
| --- | ---: | ---: |
| 1 | 0,754 | 0,252 |
| 2 | 0,738 | 0,182 |
| 3 | 0,814 | 0,244 |
| Promedio | 0,77 | 0,23 |

Las tres reservas usaron horarios que el portal ofrecía. Esa muestra demuestra que esos turnos se pudieron reservar. La prueba integral también recibió `409` al pedir de nuevo un turno ocupado. Medir la proporción de horarios solicitados que están disponibles requiere que el horario deseado se elija antes de mirar el calendario. Las cifras de navegación miden acciones automatizadas en un solo equipo. El rendimiento del personal, la exactitud y duplicación de datos reales, la capacidad diaria, el nivel de servicio y el retorno de inversión quedan por acreditar con un piloto operativo.

| Operación API | Muestras secuenciales | P95 (ms) |
| --- | ---: | ---: |
| Inicio de sesión | 10 | 65,16 |
| Búsqueda por DNI | 10 | 6,88 |
| Citas del paciente | 10 | 34,27 |
| Historia clínica | 10 | 6,74 |
| Receta en Farmacia | 10 | 6,59 |

## Verificación final del arranque y el registro BPM

El 13 de diciembre de 2026 se repitió la prueba integral con una base vacía aislada de PostgreSQL 19. Pacientes aplicó sus migraciones, Citas desplegó los modelos y el [comprobador de arranque](guia-de-arranque.md#4-abre-el-portal-y-comprueba-el-arranque) confirmó los ocho servicios, PostgreSQL y Vite. Pasaron de nuevo la prueba funcional y las comprobaciones de permisos de los seis roles. El P95 de inicio de sesión fue **64,73 ms** con diez solicitudes secuenciales. El resultado corresponde al entorno local de prueba.

| Resultado BPM | Comprobación |
| --- | --- |
| `SIN_CORREO_DE_PRUEBA` | La API mostró el desenlace esperado. El historial de Flowable registró el fin y la cola tuvo cero mensajes para esa ficha. |
| `CONFIRMACION_RETIRADA` | Se esperó a que el proceso quedara pendiente de confirmación, con un mensaje habilitado y sin publicar. Recepción recibió `403` al intentar eliminar. Administración eliminó la ficha. La misma instancia terminó, registró `REGISTRADO → RETIRADO` y el mensaje dejó de existir. |
| `CONFIRMACION_PUBLICADA` | Tras iniciar Notificaciones, otra ficha generó un correo con `PAC-…`. El mensaje de la ficha retirada permaneció ausente. |

El [procedimiento de registro BPM](registro-de-pacientes-bpm.md#comprobar-los-cierres-del-registro) permite repetir la comprobación con fichas ficticias. Las migraciones publicadas conservaron su contenido.

## PostgreSQL y Flyway

`compose.yaml` y las pruebas de Pacientes con Testcontainers usan PostgreSQL 17. El piloto académico se realizó en PostgreSQL 19 con Flyway 12.11.0. En la primera comprobación aislada, Flyway aplicó 16 migraciones y validó sus versiones y sumas de verificación al volver a iniciar los seis módulos con migraciones. El arranque final volvió a comprobar las migraciones vigentes en una base nueva. El aviso de versión verificada hasta PostgreSQL 18 se conservó.
