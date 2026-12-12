# Paso 23 · Satisfacción del paciente

La captura asistida descrita abajo corresponde al paso 23. Desde el [paso 24](PASO-24-encuesta-del-paciente.md), el paciente registra la calificación desde el enlace de la encuesta.

La Fase 5 del documento incluye la satisfacción como indicador de desempeño. En el portal, **Recepción** registra una respuesta de 1 a 5 por cita **Atendida**. Una vez guardada, la fila muestra **Calificación registrada**.

**Administración → Reportes → Indicadores operativos** muestra el promedio sobre 5 y el número de citas calificadas. El filtro usa la fecha del turno en Lima e incluye ambos extremos. Si el período no tiene respuestas, el promedio muestra **Sin datos** y el contador muestra **0 respuestas**.

## Prueba local

1. Reinicia **CitasApplication** en IntelliJ. Flyway aplica `V7__satisfaccion_de_citas.sql`. Mantén en ejecución PostgreSQL, Pacientes, Autenticación y Gateway, y recarga el portal.
2. Entra como **Recepción**, busca un paciente ficticio y abre **Citas → Atendidas**. Pulsa **Calificar atención** en una cita, elige **4** y guarda. Comprueba que aparezca **Calificación registrada**.
3. Repite con otra cita atendida y elige **2**. Puedes usar citas atendidas en pasos anteriores.
4. Entra como **Administración** y abre **Reportes**. Filtra por un rango que incluya las fechas de ambos turnos. Si son las únicas respuestas del período, el indicador debe mostrar **3 de 5** y **2 respuestas**.
5. Consulta un rango sin citas calificadas y comprueba que muestre **Sin datos**.

Solo Recepción puede enviar una respuesta. La API rechaza las calificaciones repetidas, los valores fuera de la escala y los intentos sobre citas con otro estado.
