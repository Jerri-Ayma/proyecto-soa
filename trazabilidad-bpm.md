# Trazabilidad BPM del Policlínico Solidaridad

Comparación del PDF (páginas desde la portada) con el commit `f426c9e`. Los identificadores con formato de código son nodos o secuencias de los archivos en `servicios/citas/src/main/resources/procesos`. Las tareas humanas previas o posteriores al BPM se relacionan con la pantalla o API que las apoya. El flujo vigente es Recepción → Caja → Médico → Farmacia.

## Tareas de registro de paciente

Correspondencia de todas las tareas de la descomposición de pp. 18–21 y del diagrama de p. 28. A y T son la actividad y la tarea numeradas por el PDF.

| Tarea del PDF | Modelo o mecanismo actual | Evidencia o decisión |
| --- | --- | --- |
| A1 T1. Conocer especialidades | `GET /especialidades` y selector en Recepción | Catálogo consultado por la prueba integral y el piloto. |
| A1 T2. Solicitar atención por especialidad | Selección humana en Recepción. La reserva confirmada inicia `atencionMedica` | Prueba integral y piloto. La solicitud se realiza con personal de Recepción. |
| A2 T1. Pedir DNI vigente | Interacción humana antes de la búsqueda | Actividad presencial. La interfaz solicita DNI. |
| A2 T2. Entregar DNI | Interacción humana. El portal recibe los ocho dígitos | Actividad presencial. La prueba comprueba formato y rechazo. |
| A2 T3. Consultar si ya existe | `GET /pacientes/buscar?dni=…` | La prueba valida la búsqueda y la restricción de unicidad. |
| A2 T4. Si existe, solicitar atención | Recepción abre la ficha y reserva. `recepcion → caja` | Se reutiliza la ficha existente y se valida la transición al reservar. |
| A2 T5. Si falta, abrir alta | Formulario de Pacientes y `solicitudRegistroPaciente` al guardar | Rama de interfaz. La prueba crea una ficha y verifica la instancia de registro. |
| A3 T1. Capturar los datos del DNI | Formulario y validación en Pacientes | Alta 201 y edición probadas. Verificación externa de identidad aplazada. |
| A3 T2. Pedir correo y teléfono | Captura humana y campos de contacto | La prueba comprueba correo de alta y teléfono al editar. |
| A3 T3. Guardar ficha | `crearFicha` llama a Pacientes. Evento de alta completa `registro` | Validación dirigida de Flowable, alta 201, auditoría y ausencia de alta duplicada. |
| A3 T4. Confirmar por correo | `decidirCorreo → autorizarConfirmacion → confirmacion` con destinatario `.test`; sin correo de prueba toma `cerrarSinCorreo` | La prueba integral comprueba `PAC-…`, buzón y `CONFIRMACION_PUBLICADA`. La prueba de cierre confirmó `SIN_CORREO_DE_PRUEBA` al omitir el correo. Correo real aplazado. |
| A4 T1. Seleccionar especialidad | Pantalla de reserva consulta especialidad, fecha y horas | Piloto y prueba de agenda. |
| A4 T2. Guardar solicitud | `POST /citas`, código `CITA-…`, evento `RESERVADA` y confirmación local | Se verifica 201, evento, mensaje y reenvío. |

## Tareas de atención médica

Correspondencia de todas las tareas de pp. 22–26 y del diagrama con carriles de p. 29. El texto de §5.2 pone el pago antes de la consulta, como el flujo vigente. El esquema superior de p. 28 dibuja Clínica antes de Caja. Esa diferencia queda registrada.

| Tarea del PDF | Modelo o mecanismo actual | Evidencia o decisión |
| --- | --- | --- |
| A1 T1. Acudir y entregar DNI | Acto presencial y búsqueda de ficha | La confirmación explícita de llegada queda aplazada. Se registra inasistencia cuando corresponde. |
| A1 T2. Buscar cita | Agenda y citas por paciente en Recepción. Caja consulta por código | Prueba integral de agenda, búsqueda y acceso al cobro. |
| A1 T3. Mostrar datos de la cita | Fila de agenda o ficha de cobro | Contratos de Citas y Caja y lectura 200 en integración. |
| A2 T1. Consultar monto | Caja lee tarifa de la especialidad y el estado de la cita | Prueba integral comprueba monto y emisión. |
| A2 T2. Generar ticket previo | Código `CITA-…` para localizar el cobro | Ticket independiente aplazado. El código de reserva está probado. |
| A2 T3. Entregar ticket y DNI | Entrega física manual | La demostración comunica el código de reserva. |
| A3 T1. Elegir medio de pago | Tarea `caja` completada tras el pago registrado por Caja | La prueba envía un medio permitido y valida el pago. |
| A3 T2. Emitir boleta o factura | Pago y emisión de demostración en Caja. `facturacionCitas/emision → liquidacion` | Pruebas de emisión, reapertura, PDF y anulación. |
| A3 T3. Dar ticket de atención | La cita pagada aparece habilitada en Clínica. Comprobante de Caja consultable | La prueba pasa a `medico` al confirmar el pago. El ticket independiente queda aplazado. |
| A4 T1. Iniciar historia con ficha personal | Clínica consulta por paciente. La primera consulta alimenta su historia | Pruebas de historia y registro vinculado al paciente. |
| A4 T2. Entregar historia al médico | Acceso directo de Médico con auditoría | Lecturas y restricciones de rol verificadas. La entrega física queda fuera del portal. |
| A4 T3. Llamar y atender | Trabajo humano durante `medico` | El BPM espera el registro. El llamado presencial queda fuera del portal. |
| A4 T4. Completar la consulta | `guardarConsulta` llama a Clínica. Guarda y marca atendida en la misma transacción | Prueba integral y dirigida de Flowable. Se verifica 409 sin pago, 201 tras el pago y una sola consulta. |
| A4 T5. Archivar | Persistencia, historia digital, auditoría y recuperación | Se restauró una base aislada y se verificaron conteos en Clínica y lecturas auditadas. |
| A5 T1. Generar receta | Operación de Médico vinculada a la consulta ya guardada | La prueba integral verifica emisión, lista por paciente y avisos. El cierre de atención queda en el registro de consulta. |
| A5 T2. Entregar receta y finalizar | Correo de prueba y aviso a Farmacia; la dispensación se registra aparte | La prueba comprueba ambos avisos y la entrega con stock. Correo y entrega reales quedan fuera del entorno académico. |

## Decisiones, errores y transiciones del diseño

| Referencia | Correspondencia | Evidencia o aplazamiento |
| --- | --- | --- |
| P. 28, disponibilidad sí → crear/confirmar | Disponibilidad por especialidad y reserva. `iniciarRecepcion → irACaja` después de la reserva confirmada | Piloto 9 reservas aceptadas y correo de reserva validado en integración. |
| P. 28, disponibilidad no → alternativa/lista de espera | Consulta de otra fecha y respuesta `409` ante turno ocupado | Piloto 3 rechazos. La lista de espera persistente y el ofrecimiento automático quedan aplazados. |
| P. 28, confirmar y luego asistir | Confirmación de correo y cita `PROGRAMADA` | El correo se publica y puede reenviarse. La confirmación de asistencia es una operación distinta y está aplazada. |
| P. 28, existe/no existe el paciente | Búsqueda en el portal. El existente se puede reservar y el nuevo pasa por `crearFicha` | Pruebas de alta, búsqueda, duplicado y reserva. La decisión está en Recepción. |
| P. 28, DNI inválido | Validación 400 y corrección en el formulario | Prueba integral de formato inválido. Cambio de documento físico fuera del sistema. |
| P. 28, correo inválido | Validación del campo. `cerrarSinCorreo` si no corresponde correo de prueba | Se comprobó el fin de la instancia sin correo de prueba y la ausencia de mensaje. Captura de otro contacto depende de Recepción. |
| P. 28, error del alta o abandono | Fallo incierto devuelve 503 y se verifica el DNI antes de reintentar. Abandonar un formulario inconcluso no abre una instancia. Una ficha eliminada con publicación pendiente puede cerrar como retirada | Fallo y respuesta perdida probados. En la prueba de cierre, Administración retiró la ficha con el mensaje pendiente y la misma instancia terminó como `CONFIRMACION_RETIRADA`. |
| P. 29, cita inexistente | Búsqueda y validación por código o paciente. Permite corregir la entrada y buscar de nuevo | Contratos de Citas, Caja y Clínica y validaciones de recurso inexistente. |
| P. 29, pago rechazado y §5.3 fallo de pago → cancelar | Error de pago deja la cita pendiente de Caja. Un pago válido lleva a `medico` | La integración rechaza conflictos y prueba reintento tras anulación. Cancelar automáticamente ante error cambiaría el flujo. Rechazo por proveedor real queda aplazado. |
| Pp. 28–29, ausencia → liberar/reprogramar | `NO_ASISTIO` tras el fin del turno. `cerrarDesdeCaja` o `cerrarAtencion` según tarea activa | Portal e indicadores verificados en el paso 22. El turno vencido se cierra, sin reasignación automática. |
| P. 29, cancelación → liberar y reembolsar si aplica | Cancelación de cita futura sin pago libera el turno y cierra en Caja. Para pago registrado, Caja puede anular cuando el estado lo admite y reabrir la etapa mediante compensación | Cancelación y disponibilidad probadas en Citas. Compensación y nuevo pago probados en integración. Reembolso financiero real aplazado. |
| P. 29, error de historia → registro manual temporal | `guardarConsulta` responde 503 cuando el resultado es incierto. Médico puede actualizar la historia antes de reintentar | Prueba dirigida de indisponibilidad y respuesta perdida sin duplicar. Registro manual en papel queda fuera del portal. |
| P. 29, receta no generada → emisión manual/incidente | La consulta sigue registrada. Se puede emitir desde su detalle y la unicidad evita duplicar la receta de esa consulta | Emisión y consulta clínica probadas. Emisión manual e incidente externo quedan fuera de la automatización. |
| P. 28, validar receta → dispensar o derivar | Farmacia usa aviso y receta, verifica stock y registra entrega. El portal clínico dispone de derivación por especialidad, separada del stock | Prueba de entrega y rechazo sin stock. Derivación automática de farmacia a otra sede queda aplazada. |
| Pp. 35–36, envío paralelo y compensación del registro | La receta encola correo y aviso de farmacia. El alta y la consulta se confirman transaccionalmente en su servicio. La respuesta perdida no vuelve a escribir automáticamente | Ambos avisos y el caso de fallo se verificaron. Los avisos son asíncronos y quedan fuera de una compuerta BPM paralela. |

## Inventario de secuencias ejecutables

| Modelo | ID de secuencia y destino | Evidencia |
| --- | --- | --- |
| `solicitudRegistroPaciente` | `recibirSolicitudPaciente`: inicio → `crearFicha`; `responderAlta`: tarea → fin | Tarea completada en historial, 201 y Location. Prueba dirigida de fallos. |
| `solicitudRegistroConsulta` | `recibirSolicitudConsulta`: inicio → `guardarConsulta`; `responderConsulta`: tarea → fin | Tarea completada en historial, 201 y Location. Prueba dirigida de fallos. |
| `registroPacientes` | `iniciarRegistro`: inicio → `registro`; `resolverCorreo`: decide correo; `autorizarCorreo`: autoriza; `esperarCorreo`: espera confirmación; `cerrarConfirmacion`: fin | La prueba integral verifica la rama publicada. La prueba de cierre confirma la alternativa retirada y el orden `REGISTRADO → RETIRADO`. |
| `registroPacientes` | `cerrarSinCorreo`: decisión → fin cuando no se requiere correo de prueba | La prueba de cierre verificó `SIN_CORREO_DE_PRUEBA`, fin de la instancia en el historial y ausencia de mensaje. |
| `atencionMedica` | `iniciarRecepcion`: inicio → `recepcion`; `irACaja`: `recepcion` → `caja`; `resolverCaja`: decide al completar Caja | Reserva creada y proceso pendiente en Caja. |
| `atencionMedica` | `irAMedico`: pago confirmado → `medico`; `resolverClinica`: resuelve cierre; `cerrarAtencion`: fin | Pago y consulta probados con estado final `ATENDIDA`. La rama de ausencia desde Médico está definida en `ProcesosAtencion`. |
| `atencionMedica` | `cerrarDesdeCaja`: fin sin pago confirmado | Eventos `CANCELADA` o `NO_ASISTIO` antes de Médico. La cancelación y la inasistencia se verificaron en sus pruebas funcionales. |
| `atencionMedica` | `iniciarCompensacion`: anulación → `compensarAnulacion`; `volverACaja`: retira pago y devuelve a `caja` | Prueba integral con anulación y segundo pago. Prueba dirigida de compensación previamente comprobada. |
| `facturacionCitas` | `emitir`: inicia `emision`; `esperarCierre`: `liquidacion`; `evaluarCierre`: `decidirCierre` | La emisión deja el comprobante pendiente de cierre. |
| `facturacionCitas` | `guardarVigente`: fin vigente; `guardarAnulacion`: fin anulado | La integración verifica `VIGENTE` al completar la atención y `ANULADO` tras la anulación. |

Fuentes de evidencia del repositorio: `registro-de-pacientes-bpm.md`, `flujo-de-atencion-bpm.md`, `facturacion-y-auditoria-de-caja.md`, `probar-integracion.ps1`, `validacion-academica.md` y los BPMN y adaptadores `Procesos*` de Citas. Las comprobaciones funcionales previas de citas y del paso 22 respaldan cancelación e inasistencia. El nuevo [piloto de disponibilidad](disponibilidad-de-horarios.md) verifica la decisión de disponibilidad en la versión publicada.

[Procedimiento de comprobación de los tres cierres](registro-de-pacientes-bpm.md#comprobar-los-cierres-del-registro).
