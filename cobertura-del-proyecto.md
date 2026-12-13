# Cobertura académica frente al PDF

Proyecto Policlínico Solidaridad. Corte del repositorio `f426c9e`. Las páginas se cuentan desde la portada del PDF **Transformación Digital para Optimizar los Procesos Clínicos y Administrativos**. La comprobación se refiere al proyecto académico y a los servicios locales. El anexo de API y la figura BPMN se revisaron como imágenes. El [inventario de rutas](rutas-permisos-y-contratos.md), el [cruce BPM](trazabilidad-bpm.md) y el [piloto de disponibilidad](disponibilidad-de-horarios.md) detallan las comprobaciones.

## Requisitos de las tablas 1 a 4

La numeración RF se reinicia en cada proceso. Las tablas de requisitos no funcionales saltan de RNF02 a RNF04.

| Proceso y referencia | Requisito | Implementación y evidencia |
| --- | --- | --- |
| Pacientes RF01, p. 14 | Búsqueda por identificador desde la web | **Cubierto.** La API consulta por ID y por DNI exacto. El portal busca por DNI y abre la ficha. Administración también tiene padrón paginado. La prueba integral verifica las tres capacidades. |
| Pacientes RF02, p. 15 | Alta con datos personales y de contacto | **Cubierto.** Recepción registra DNI, nombres, apellidos, teléfono, dirección y correo. Se validan formato y unicidad, se registra el actor y se entrega `PAC-…`. Evidencia de alta 201, duplicado 409 y confirmación en buzón. |
| Pacientes RF03, p. 15 | Actualizar la ficha desde la web | **Cubierto.** Edición en Recepción con auditoría. La prueba integral lee la misma ficha y comprueba apellidos y teléfono actualizados. |
| Pacientes RF04, p. 15 | Eliminar registros desde la web | **Cubierto con regla de conservación.** Recepción da de baja. Administración elimina definitivamente fichas sin vínculos. Las vinculadas se conservan inactivas. El actor queda auditado. Evidencia en la prueba integral y en la verificación local de auditoría del paso 20. |
| Atención RF01, pp. 15–16 | Buscar consultas por DNI, nombre o fecha | **Cubierto.** Médico dispone de los tres filtros en Atención médica. La comprobación local del paso 21 incluye nombre y fecha y abre la consulta desde el resultado. |
| Atención RF02, p. 16 | Registrar el detalle de una consulta | **Cubierto.** Médico guarda desde una cita pagada. Flowable llama a Clínica y la cita pasa a Atendida con la consulta guardada. La prueba integral rechaza el registro antes del pago y verifica historia y estado después. |
| Atención RF03, p. 16 | Registrar exámenes durante la atención | **Cubierto con roles diferenciados.** Médico solicita desde la consulta. Laboratorio registra el resultado ficticio. Médico lo lee en la historia. Pasó en la prueba integral. |
| Ambos RNF01, pp. 15–16 | Frontend y backend separados | **Cubierto.** Portal React/TypeScript y servicios Spring Boot. Validación de compilación del portal y de los servicios modificados. |
| Ambos RNF02, pp. 15–16 | Comunicación web REST | **Cubierto.** Portal y Gateway bajo `/api/v1`. Se cotejaron todas las operaciones expuestas con OpenAPI. |
| Ambos RNF04, pp. 15–16 | Usuario y contraseña | **Cubierto.** Autenticación local y perfiles del personal. La prueba integral valida credenciales, renovación, cierre y perfil con seis roles. |
| Ambos RNF05, pp. 15–16 | Seguridad JWT | **Cubierto en local.** JWT firmado, vigencia y roles por operación. Pruebas de sesión ausente, acceso prohibido y vencimiento en el historial del proyecto. |
| Ambos RNF06, pp. 15–16 | Arquitectura de microservicios | **Cubierto en local.** Ocho aplicaciones con Gateway, configuración independiente y esquemas PostgreSQL. Prueba integral con los ocho procesos. |

## Servicios, flujos y funciones complementarias

| Referencia | Capacidad | Estado y evidencia |
| --- | --- | --- |
| Tabla 13 n.º 1, pp. 26–27 | Gestión de pacientes | Cubierta mediante Pacientes, formulario, padrón, búsquedas, edición y baja. Véase RF01–RF04. |
| Tabla 13 n.º 2 y ejemplo p. 40 | Validación de identidad | Parcial frente al diseño de despliegue. DNI con formato, búsqueda y unicidad local. La validación externa con RENIEC queda aplazada. |
| Tabla 13 n.º 3, pp. 26 y 30 | Solicitud de atención | Cubierta con la reserva de Recepción, código CITA y consulta del estado. |
| Tabla 13 n.º 4, pp. 26 y 35 | Especialidades | Catálogo compartido y disponibilidad por especialidad. Verificados en la agenda y el piloto. |
| Tabla 13 n.º 5, pp. 27, 31 y 40 | Notificación de registro y reenvío | Buzón local `.test`, alta con `PAC-…`, correo de reserva con fecha/hora y reenvío de la confirmación de cita. El reenvío genérico de todos los tipos y la entrega externa quedan fuera de la demostración actual. |
| Tabla 13 n.º 6 y anexo p. 52 | Gestión de citas | Reservar, consultar por ID o paciente, agenda general, reprogramar, cancelar y registrar inasistencia. La búsqueda por médico específico, la confirmación de asistencia y la lista de espera quedan sin implementar en el alcance actual. Recepción selecciona otra fecha cuando necesita un turno distinto. |
| Tabla 13 n.º 7, pp. 22–25 y 35 | Ticket previo al pago | Aplazado. Caja localiza la cita con `CITA-…` y consulta su tarifa. La emisión ocurre al cobrar. |
| Tabla 13 n.º 8, pp. 27 y 35 | Pagos y comprobantes | Caja registra pago de demostración, emite boleta/factura, consulta PDF y puede anular conforme al estado. Pasó en pruebas de Caja y facturación BPM. |
| Tabla 13 n.º 9, pp. 27, 35 y 53 | Historia clínica | Vista por paciente, primera consulta como origen del historial y lecturas auditadas. La entrega y el archivo manual descriptos en el PDF se sustituyen por persistencia y acceso digital. |
| Tabla 13 n.º 10, pp. 27, 30 y 35 | Receta médica | Emisión digital por consulta, lista por paciente, aviso a Farmacia y correo de prueba. Pasó el recorrido de emisión y dispensación. |
| Tabla 13 n.º 11, pp. 27 y 31 | Usuarios y autenticación | Usuario y clave, JWT, roles, alta/desactivación del personal, perfil propio, rotación y revocación de la renovación. |
| Tabla 13 n.º 12, pp. 27 y 35 | Comunicación REST | Gateway, contratos del portal y llamadas dirigidas por el BPM. El cruce completo está en el inventario. |
| Figura 6 y §8, pp. 28 y 44 | BPM y compensaciones | Registro, atención y facturación ejecutables. Se identificaron las decisiones que quedan en el portal, la entrega simulada y las desviaciones del orden o compensación del PDF. Véase el cruce BPM. |
| Fase 5, p. 45 | Laboratorio y teleconsulta | Resultado ficticio desde Laboratorio y sala de demostración para teleconsulta. El proveedor de video real queda aplazado. |
| Fase 5, pp. 45 y 51 | Analítica, mejora y evaluación de proveedores | Reportes con fechas, especialidad, modalidad e indicadores y encuesta de un uso. [Evaluación de proveedores](cierre-academico.md#evaluación-de-integraciones-externas) documentada. El análisis longitudinal y las integraciones reales corresponden a una operación posterior. |

## Arquitectura, seguridad y entregables

| Referencia | Exigencia o propuesta | Evidencia y alcance |
| --- | --- | --- |
| §§5–6, pp. 34–37 | Capa de integración, REST y E/S asíncrona | Gateway para enrutamiento y control, Flowable para procesos y colas persistentes PostgreSQL. ESB dedicado, Kafka, RabbitMQ y gRPC pertenecen al diseño completo y quedan aplazados. |
| §6, p. 36 | Stack backend y frontend | Java/Spring Boot, Gateway, Spring Security/JWT y JPA/JDBC según módulo. React, TypeScript y Tailwind. Node/Express o FastAPI como servicios, Redux Toolkit y React Query son tecnologías propuestas que no se requieren en la implementación local vigente. |
| §6, pp. 36–37 | PostgreSQL, MongoDB y Redis | PostgreSQL 19 concentra persistencia, colas y estado BPM mediante esquemas. MongoDB y Redis quedan fuera del alcance local. |
| §6, p. 37 | Docker, Kubernetes, Helm | Compose para PostgreSQL local y servicios ejecutados por separado. Kubernetes, Helm y empaquetado completo quedan para despliegue. |
| §§6–7, pp. 37 y 43 | IAM, secretos y TLS | Autenticación y permisos propios en local. Keycloak, Vault, HTTPS entre cliente y Gateway y cifrado interno quedan aplazados. La restauración y las pruebas se realizaron en una base aislada. |
| §7.3, p. 43 | Confidencialidad, respaldo y controles de base | Roles y respuestas acotadas. Se restauró un respaldo de PostgreSQL, se compararon siete tablas y se recuperó una ficha por API. Los usuarios diferenciados de PostgreSQL quedan aplazados. |
| §7.4, p. 43 | Actualización, auditoría y alertas | Revisión de Flyway/PG19, auditoría de ficha, lecturas clínicas y comprobantes. Alerta del Gateway y recuperación de Farmacia comprobadas. El mantenimiento periódico forma parte de la operación posterior. |
| §§6, 8 y 9, pp. 37 y 44–45 | Observabilidad, piloto y capacitación | Panel local, tiempos BPM, guías de piloto y capacitación. Prometheus/Grafana, ELK, Jaeger, retención operativa y capacitación en el policlínico quedan aplazados. |
| §§9 y plan de pruebas, pp. 45–48 y 51 | Pruebas, puesta en marcha y producción | Automatización PowerShell y pruebas del proyecto. Se verificaron REST, roles, vencimiento, integración, rendimiento local y flujos. Postman, RestAssured, JMeter y producción se mantienen como herramientas o etapas propuestas. La [guía de arranque](guia-de-arranque.md) y el [cierre académico](cierre-academico.md) reúnen los pasos verificados y el plan de evolución. |

La figura 7 (p. 30) también contempla portal del paciente, aplicación móvil, límites de solicitudes, SMS, conexión con HCE externa por SOAP/XML/HL7 y pasarela de pagos. Esas diferencias quedan identificadas en el [plan de evolución](cierre-academico.md#plan-de-evolución).

## Indicadores del PDF

| Indicador, pp. 48–50 | Cobertura y límite |
| --- | --- |
| Tiempo de registro, meta 2 min | El piloto anterior cronometró tres altas automatizadas. Se requiere personal y tareas reales para acreditar la meta. |
| Duplicados, meta 0,5 % | La restricción impide duplicar DNI y se probó el rechazo. La tasa del PDF requiere medir la población real y distinguir registros persistidos de intentos. |
| Exactitud, meta 98 % | Tres fichas de navegador coincidieron con los datos ficticios. La exactitud real requiere cotejo de una muestra operativa. |
| Capacidad diaria, meta 120 | Las altas observadas del piloto son ilustrativas. La capacidad requiere medición diaria del policlínico. |
| Tiempo de agendamiento, meta 3 min | Tres recorridos automatizados cronometrados. La meta se acredita con la tarea completa de Recepción. |
| Disponibilidad, meta 85 % | Se midieron 12 fechas/horas solicitadas previamente y 9 estaban libres (75 %). Es una muestra con ocupación controlada. La meta real queda por acreditar. |
| Cancelación, meta 5 %, e inasistencia, meta 8 % | La captura y los reportes están operativos. Se requiere un período representativo para acreditar las tasas. |
| Tiempo hasta atención, meta 5 días | Reporte de reserva a atención y tiempos BPM verificados. Se requiere historial operativo. |
| Satisfacción | Encuesta de un uso y promedio por fechas comprobados. La satisfacción real requiere respuestas de pacientes. |
| Rendimiento, nivel de servicio y ROI | Prueba local y monitoreo técnico con resultados documentados. Disponibilidad sostenida, niveles de servicio y retorno de inversión requieren datos operativos y financieros. |
