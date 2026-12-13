# Acta de jornada simulada de producción

| Dato | Registro |
| --- | --- |
| Fecha y horario | 13 de diciembre de 2026, de 09:38:32 a 09:40:03 (Lima) |
| Versión | `e0a1c3d`, rama `main` |
| Entorno | Ocho aplicaciones Java, portal Vite y PostgreSQL 19 en una instancia local de prueba, con una base nueva para la jornada y otra para la restauración |
| Alcance | Cuentas y datos ficticios. Flujo vigente de Recepción, Caja, Médico y Farmacia, con Laboratorio y Administración desde sus módulos |
| Resultado | **Aprobado.** Arranque, recorrido, recuperación de Farmacia y restauración comprobados |

Se compilaron los ocho módulos Java desde una copia del commit. El comprobador de arranque reconoció PostgreSQL, los ocho servicios y el portal. Las operaciones de negocio se ejecutaron por el Gateway con las cuentas de cada rol. Después de restaurar, las lecturas se realizaron a través del proxy de API de Vite.

## Recorrido de la jornada

| Área | Acción y resultado |
| --- | --- |
| Recepción | Alta de `PAC-1` con confirmación en Correo de prueba. Reserva presencial `CITA-1` en Medicina General, para el 14 de diciembre a las 08:00 de Lima. La agenda mostró la cita programada y el BPM quedó pendiente en Caja. |
| Caja | Se comprobó el rechazo `409` al intentar atender antes del pago. Caja registró el cobro de demostración por S/ 35,00, reabrió `BOL-1` y recuperó su PDF. La misma instancia BPM pasó a Médico. |
| Médico | Guardó la consulta y emitió `REC-1`. La cita quedó **Atendida** y **Pagada**, y el comprobante quedó **Vigente**. |
| Laboratorio | Registró un resultado ficticio para `EXA-1`. Médico lo pudo consultar desde la misma historia. |
| Farmacia | Abrió el aviso de la receta pendiente y, tras la recuperación del servicio, registró `DIS-1`. Entregó 2 de 10 unidades ficticias y el saldo quedó en 8. Un segundo intento recibió `409`. |
| Administración | La instancia BPM `39` mantuvo su identificador durante Caja, Médico y el cierre **Atendida**. El panel registró la caída y recuperación de Farmacia. |

## Incidencia controlada de Farmacia

Se detuvo **FarmaciaApplication** después de que el aviso de `REC-1` estuvo disponible y antes de dispensar. Monitoreo pasó de **Disponible** a **Sin respuesta** en **1,26 s**. La consulta de la receta por el Gateway devolvió HTTP **500**, mientras la consulta de la cita desde Recepción continuó devolviendo `200`.

Al reiniciar Farmacia, Monitoreo volvió a **Disponible** a los **6,47 s desde la detención**. El aviso conservó su identificador `4`, la receta seguía pendiente y la entrega se pudo completar una sola vez. Los tiempos corresponden a esta ejecución automatizada en un equipo local.

## Respaldo, restauración y comprobación de datos

Se detuvieron los servicios Java de prueba para fijar el estado al cierre de la jornada. El script `respaldar-y-restaurar.ps1` creó un respaldo PostgreSQL en formato personalizado de **220369 bytes** y lo restauró en una segunda base. Generar el respaldo y restaurarlo tomó **2,72 s**. Esa medición excluye el nuevo arranque de las aplicaciones y la verificación por API.

| Tabla comparada después de restaurar | Filas en origen | Filas en copia |
| --- | ---: | ---: |
| `public.pacientes` | 1 | 1 |
| `citas.reservas` | 1 | 1 |
| `caja.pagos` | 1 | 1 |
| `clinica.consultas` | 1 | 1 |
| `clinica.recetas` | 1 | 1 |
| `clinica.examenes` | 1 | 1 |
| `clinica.accesos_auditoria` | 1 | 1 |
| `notificaciones.mensajes` | 5 | 5 |
| `bpm.act_hi_procinst` | 6 | 6 |

Después de comparar los conteos, se iniciaron los ocho servicios apuntando a la copia. Desde la API a través del proxy del portal se volvió a consultar la ficha `PAC-1`, la cita `CITA-1` **Atendida y Pagada**, el comprobante `BOL-1` con el mismo importe, la consulta en la historia, la dispensación `DIS-1` con saldo 8 y la misma instancia BPM cerrada. Se cerraron los procesos de prueba y se retiraron ambas bases temporales. El archivo de respaldo quedó en el área local de pruebas, fuera del repositorio.

## Cierre

La simulación comprobó que el recorrido vigente se puede ejecutar en una base nueva, continuar después de una interrupción de Farmacia y consultar sus datos al restaurar el respaldo. El ejercicio aporta evidencia al piloto académico. Las metas de disponibilidad sostenida, tiempos del personal y recuperación operativa requieren mediciones del policlínico.

Procedimientos de referencia: [guía de arranque](guia-de-arranque.md), [arranque por etapas](guia-de-arranque.md#arranque-por-etapas), [monitoreo](monitoreo-y-alertas.md) y [respaldo y recuperación](auditoria-clinica-y-recuperacion.md).
