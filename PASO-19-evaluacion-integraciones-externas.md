# Paso 19 · Evaluación de integraciones externas

La fase 5 del documento propone evaluar nuevas tecnologías e integraciones. El esfuerzo de esta tabla es una estimación relativa para el proyecto actual, tomando como punto de partida los flujos de demostración.

| Integración | Requisitos básicos | Esfuerzo estimado | Utilidad |
| --- | --- | --- | --- |
| **Notificaciones** | Servicio de correo por SMTP o API, remitente verificado, credenciales de prueba y tratamiento de entregas fallidas. Para una prueba académica, usar un buzón controlado y mensajes ficticios. [Ejemplo de verificación de remitentes](https://docs.aws.amazon.com/us_en/ses/latest/dg/verify-addresses-and-domains.html) | **Bajo a medio.** Se puede reutilizar la cola de PostgreSQL y añadir el envío y su seguimiento. | Comprobar que una confirmación llega a un buzón externo. En un uso real, permite avisar que hay información disponible en el portal. |
| **Teleconsulta** | Plataforma de videollamadas, sala por cita, acceso controlado del médico e invitación temporal para el paciente. Probar audio, video y reconexión. [Ejemplo de integración con Jitsi](https://jitsi.github.io/handbook/docs/dev-guide/dev-guide-iframe/) | **Medio.** Requiere gestionar salas y añadir un acceso para el paciente. | Realizar una videollamada desde la cita y conservar la atención en la historia clínica. |
| **Caja** | Para una integración directa con el SEE del Contribuyente, contemplar los datos fiscales del emisor, el formato electrónico, la firma digital y el registro de la respuesta de SUNAT. Empezar con el servicio de pruebas aplicable al tipo de comprobante. [Sistema de Emisión del Contribuyente](https://cpe.sunat.gob.pe/sistema_emision/see_contribuyente) | **Alto.** Requiere adaptar los comprobantes, gestionar su numeración y probar aceptaciones y rechazos. | Vincular el cobro de Caja con la emisión electrónica y consultar el estado del comprobante. |

**Prioridad académica sugerida.** Notificaciones sería la primera candidata para un piloto por el menor esfuerzo y el aprovechamiento de la cola actual. La decisión de implementar una integración queda para una etapa posterior.
