# Cierre académico del Policlínico Solidaridad

Para preparar PostgreSQL, configurar los servicios y verificar el portal desde Windows, usa la [guía de arranque local](guia-de-arranque.md).

## Demostración por roles

| Rol | Evidencia que puedes mostrar |
| --- | --- |
| Recepción | Registra una ficha ficticia con correo `.test`, edítala, reserva una cita y anota los códigos PAC y CITA. |
| Caja | Cobra la cita, abre el comprobante y descárgalo en PDF. Mientras la cita siga Programada, anula el comprobante indicando un motivo y cobra otra vez. Guarda ambos códigos. |
| Médico | Abre la cita pagada, registra una consulta y emite una receta. Solicita un examen y registra una derivación desde la consulta. Si la cita usa modalidad Teleconsulta, abre la sala local antes de atender. |
| Laboratorio | Registra un resultado ficticio y comprueba con la cuenta de Médico que aparezca en la consulta. |
| Farmacia | Abre la receta desde Avisos, registra stock ficticio y completa la dispensación. |
| Administración | Consulta los tres procesos BPM, el padrón paginado, los informes por fecha y el panel de monitoreo. Comprueba que puedes eliminar una ficha sin vínculos. |
| Paciente ficticio | Abre la invitación desde Correo de prueba y responde la encuesta. En Reportes, verifica que se contabilice una sola respuesta. |

## Pruebas y contratos

Con los ocho servicios en ejecución, inicia la prueba integral desde la raíz. Pide la cuenta de Administración y su contraseña. Para guardar una medición de 10 a 50 solicitudes por operación, puedes pasar `-Muestras 20 -ReporteCsv .\rendimiento-local.csv` y conservar el CSV fuera del commit.

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\probar-integracion.ps1
```

Cada ejecución crea registros ficticios y desactiva sus cuentas temporales. Comprueba la rotación del token de renovación, el cierre de sesión, los permisos por rol, el padrón, el PDF, Laboratorio, derivaciones, la encuesta y las transiciones de Caja y BPM. Para revisar el respaldo y la auditoría, sigue la [guía de recuperación](auditoria-clinica-y-recuperacion.md) y la [consulta de auditoría de Caja](facturacion-y-auditoria-de-caja.md).

La [validación académica](validacion-academica.md) contiene la evidencia con los ocho servicios y PostgreSQL 19 aislado, incluidos los resultados de permisos y latencia. El [registro en BPM](registro-de-pacientes-bpm.md#comprobar-los-cierres-del-registro) documenta los tres desenlaces y cómo volver a comprobarlos.

Para probar un JWT de acceso vencido, ejecuta `JwtVencidoTest.java` en el módulo Gateway desde IntelliJ. Desde Maven puedes usar `mvn -f servicios/gateway/pom.xml "-Dtest=JwtVencidoTest" test`. La prueba monta su propio emisor local y comprueba que solo el JWT vigente llegue al servicio simulado.

El token de renovación se almacena como hash, se rota en cada uso y vence ocho horas después del inicio de sesión. Cerrar sesión por API revoca la renovación. El JWT de acceso ya emitido conserva su vigencia restante de hasta 15 minutos. El portal conserva los tokens en memoria y limpia la sesión al salir.

| Contrato OpenAPI | Rutas |
| --- | --- |
| [Pacientes](openapi.yaml) | Alta, consultas, padrón paginado, edición, desactivación y baja definitiva. |
| [Operaciones del portal](openapi-operaciones.yaml) | Autenticación, usuarios, citas, escrituras clínicas, Laboratorio, Farmacia, Caja, PDF, notificaciones y monitoreo. |
| [Clínica](openapi-clinica.yaml) | Búsqueda, historia y lecturas auditadas de consulta, receta y exámenes. |
| [Indicadores](openapi-indicadores.yaml) | Reportes por fechas, inasistencias y encuesta de uso único. |
| [Procesos](openapi-procesos.yaml) | Registro, atención y tiempos de admisión. |
| [Facturación](openapi-facturacion.yaml) | Anulación y seguimiento BPM del comprobante. |

## Medir el piloto

El panel mide latencia técnica. Para comparar con las metas operativas del PDF, cronometra también cuánto tarda una persona desde que inicia la tarea hasta que confirma la ficha o la reserva. Usa un CSV sin nombres, DNI ni otros identificadores.

```csv
Fecha,Operacion,Segundos,Resultado,Coincide
2026-12-12,Registro,80,Creado,Si
2026-12-12,Registro,40,Duplicado,
2026-12-12,Agendamiento,45,Reservado,
2026-12-12,Agendamiento,25,NoDisponible,
```

```powershell
.\medir-piloto.ps1 -MuestrasCsv .\muestras-piloto.csv | Format-Table -AutoSize
```

Usa una fila por intento. En un registro exitoso, compara todos los datos guardados con la ficha ficticia original. Para la disponibilidad, registra el resultado del horario inicialmente solicitado. El indicador de duplicados cuenta intentos rechazados. La restricción de DNI único impide guardar dos fichas con el mismo DNI. Las altas diarias describen las observadas durante la medición. Las cifras del CSV de ejemplo ilustran el cálculo.

## Alcance frente al PDF

| Entrega | Evidencia |
| --- | --- |
| Funciones y decisiones académicas | [Matriz de requisitos y funciones](cobertura-del-proyecto.md) |
| Flujo, permisos y contratos | [Inventario y equivalencias con el anexo](rutas-permisos-y-contratos.md) |
| Orquestación | [Tareas, transiciones y evidencia BPM](trazabilidad-bpm.md) |
| Seguridad, infraestructura y recuperación | [Auditoría y respaldo](auditoria-clinica-y-recuperacion.md) y [monitoreo y alertas](monitoreo-y-alertas.md) |
| Indicadores | [Piloto de disponibilidad](disponibilidad-de-horarios.md) y [muestras anónimas](disponibilidad-de-horarios.csv) |
| Pruebas y arranque reproducible | [Validación académica](validacion-academica.md), [prueba integral](#pruebas-y-contratos), [guía de arranque](guia-de-arranque.md) y [acta de simulación](acta-de-jornada-simulada.md) |

El portal mantiene el recorrido Recepción → Caja → Médico → Farmacia. Laboratorio, la sala de teleconsulta, el buzón y los comprobantes se demuestran en local. El piloto académico proporciona evidencia controlada. Las metas de disponibilidad con solicitudes reales, capacidad diaria, nivel de servicio y retorno de inversión requieren datos operativos del policlínico.

## Plan de evolución

| Etapa | Trabajo y condición para iniciarlo |
| --- | --- |
| Mejoras al flujo académico | Evaluar confirmación de asistencia, lista de espera, filtro por profesional, ticket previo y reenvío de otros correos cuando exista una necesidad concreta. Cada cambio requiere validar su efecto sobre los roles y el orden de atención. |
| Piloto operativo | Acordar con el policlínico quién registra el horario originalmente solicitado, cómo se miden los tiempos de atención y qué indicadores se compararán con su línea base. Ejecutar la capacitación y registrar incidencias con datos autorizados. |
| Seguridad e infraestructura de despliegue | Configurar HTTPS y cifrado interno donde aplique, cuentas diferenciadas de PostgreSQL, custodia de secretos, límites de solicitudes, respaldo periódico y observabilidad histórica. Validar los controles antes de abrir el acceso fuera del equipo. |
| Integraciones externas | Evaluar correo y SMS, teleconsulta, RENIEC, historias clínicas externas por SOAP/XML/HL7, pasarela de pagos y comprobantes fiscales reales. Empezar por el caso priorizado en la [evaluación de integraciones externas](#evaluación-de-integraciones-externas). |
| Canales y ampliaciones | Evaluar el portal del paciente, la app móvil y diagnóstico por imágenes según prioridades, usuarios y requisitos definidos de acceso y privacidad. |

El plano de arquitectura de la página 30 del PDF contempla portal del paciente, aplicación móvil, limitación de solicitudes, SMS, HCE externa y pasarela de pagos. Esas capacidades pertenecen al diseño de despliegue. El plan de evolución de la página 51 queda recogido arriba con condiciones para iniciar cada etapa.

## Evaluación de integraciones externas

| Integración | Requisitos y esfuerzo | Utilidad |
| --- | --- | --- |
| Correo | Remitente verificado, credenciales de prueba y gestión de entregas. Esfuerzo bajo a medio al reutilizar la cola. | Comprobar la entrega de confirmaciones y avisos a un buzón externo. |
| Teleconsulta | Salas por cita, acceso del médico e invitación temporal para el paciente. Esfuerzo medio. | Realizar una videollamada y conservar la atención en la historia. |
| Caja | Datos fiscales, formato y firma del comprobante y respuesta del sistema de emisión. Esfuerzo alto. | Vincular el cobro con la emisión electrónica y consultar su estado. |

Para una ampliación académica posterior, el correo es el primer candidato por su menor esfuerzo y el aprovechamiento de la cola existente.
