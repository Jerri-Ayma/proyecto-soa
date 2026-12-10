# Paso 6 · Receta médica digital

El médico emite una receta desde una consulta guardada. La receta queda vinculada a esa consulta y a su paciente. El sistema conserva el código `REC-…`, el usuario emisor y la fecha, junto con el nombre, la dosis, la frecuencia y la duración de cada medicamento ingresado.

## Arranque y prueba

1. En IntelliJ, detén **ClinicaApplication**. En **Maven → clinica → Lifecycle**, ejecuta **compile** y espera **BUILD SUCCESS**. Arranca **ClinicaApplication** con la configuración de PostgreSQL que ya usas. Flyway debe aplicar **`2 - crear recetas`** en el esquema `clinica`.
2. Mantén el Gateway y los otros servicios ejecutándose. Si el frontend sigue abierto con Vite, recarga el portal. Si está detenido, ejecuta `npm.cmd run dev` en `frontend` y abre `http://127.0.0.1:5173/`.
3. Entra con tu cuenta de **Médico**. Busca a Ana Demo con DNI `01234567` y despliega la consulta de **CITA-6** en **Historia clínica**. Puedes usar otra consulta de prueba que ya esté guardada.
4. En **Receta médica**, pulsa **Emitir receta**. Completa los cuatro campos del primer medicamento con datos ficticios. Usa **Agregar medicamento** para añadir otro y **Guardar receta** para emitirla.
5. Anota el código `REC-…`. Cierra y vuelve a abrir la consulta. Verifica que el código, el médico emisor, la fecha y los medicamentos sigan visibles.

La primera versión emite una receta por consulta. El formulario admite entre uno y veinte medicamentos. Una segunda emisión para la misma consulta devuelve `409` y permite recuperar la receta existente.

## Datos y permisos

- El Gateway y Clínica usan los permisos del paso 5. Se requiere el rol **Médico** para emitir y consultar recetas.
- La migración crea `clinica.recetas` y `clinica.receta_medicamentos`. El encabezado y sus medicamentos se guardan en una sola transacción.
- La API usa `GET` y `POST` en `/api/v1/historias/paciente/{pacienteId}/consultas/{consultaId}/receta`. El `GET` de una consulta existente sin receta devuelve `{"receta":null}`. El `POST` recibe una lista `medicamentos` de objetos con `nombre`, `dosis`, `frecuencia` y `duracion`.
- Para comprobar el vínculo en pgAdmin, ejecuta esta consulta sobre `solidaridad`. Ajusta `6` al número de la cita de prueba.

```sql
SELECT r.id AS receta_id, c.cita_id, r.medico, r.emitida_en, COUNT(m.posicion) AS medicamentos
FROM clinica.recetas r
JOIN clinica.consultas c ON c.id = r.consulta_id
JOIN clinica.receta_medicamentos m ON m.receta_id = r.id
WHERE c.cita_id = 6
GROUP BY r.id, c.cita_id;
```
