# Monitoreo y alertas

En **Administración → Monitoreo** puedes comprobar el estado de los servicios, las latencias y los rechazos de acceso del Gateway.

| Indicador | Qué muestra |
| --- | --- |
| Estado HTTP | Sondeo directo cada cinco segundos, más el tiempo de respuesta. Un 401 o 403 esperado acredita que el servicio HTTP responde. |
| Tráfico | Solicitudes, errores y latencias de los últimos cinco minutos. |
| Alerta | Se activa con tres respuestas 401 o 403 en 60 segundos y muestra los rechazos recientes. |

Los datos del panel se reinician con Gateway. Para probar la recuperación en local, detén **FarmaciaApplication**, observa **Sin respuesta** y vuelve a iniciarla. Comprueba que el panel indique **Responde** y que puedas volver a abrir la receta pendiente. El [comprobador de arranque](guia-de-arranque.md#comprobaciones) permite verificar los servicios desde PowerShell.

## Medir el piloto

[`medir-piloto.ps1`](../scripts/medir-piloto.ps1) recibe un CSV con las columnas `Fecha,Operacion,Segundos,Resultado,Coincide`. Para calcular disponibilidad, registra el turno deseado antes de mirar el calendario. En el piloto académico, coincidieron la consulta de la agenda y el intento de reserva en los 12 casos. **9 de 12 turnos solicitados estaban disponibles (75 %)**.
