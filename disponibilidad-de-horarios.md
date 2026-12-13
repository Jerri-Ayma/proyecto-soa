# Piloto académico de disponibilidad de horarios

**Resultado: 9 de 12 horarios solicitados estaban disponibles (75 %).** La prueba se realizó el 13 de diciembre de 2026 con la versión `f426c9e`, usando una base aislada. Se usaron los servicios existentes de Pacientes, Autenticación, Citas y Gateway y una cuenta ficticia de Recepción.

## Método

1. Se fijaron 12 solicitudes de Medicina General antes de mirar el calendario. Se cruzaron los días hábiles 14, 15 y 16 de diciembre de 2026 con las horas 08:00, 08:30, 09:00 y 09:30 de Lima.
2. Se prepararon tres ocupaciones de control por la API de reserva, una en cada fecha. Los otros nueve turnos quedaron sin reservas en la base de prueba.
3. Para cada una de las 12 solicitudes se consultó `GET /api/v1/citas/disponibilidad` y se comprobó si el horario **originalmente solicitado** aparecía en la respuesta. Se intentó reservar ese mismo horario mediante `POST /api/v1/citas`. Cada horario se usó una sola vez en la medición y las tres ocupaciones de control quedaron fuera del denominador.

| Fecha solicitada | Solicitudes | Disponibles / HTTP 201 | Ocupados / HTTP 409 |
| --- | ---: | ---: | ---: |
| 14 dic. 2026 | 4 | 3 | 1 |
| 15 dic. 2026 | 4 | 3 | 1 |
| 16 dic. 2026 | 4 | 3 | 1 |
| Total | 12 | 9 | 3 |

La lectura coincidió con el resultado de la reserva en los 12 casos. Los turnos ocupados fueron el 14 a las 08:30, el 15 a las 09:00 y el 16 a las 08:00, en hora de Lima.

El 75 % refleja las tres ocupaciones preparadas. La meta del 85 % del PDF (p. 49) requiere registrar las solicitudes originales de pacientes a lo largo de un período representativo y dividir las horas inicialmente disponibles entre todas las solicitadas. El piloto comprueba la medición y la coherencia de la API en una muestra controlada.
