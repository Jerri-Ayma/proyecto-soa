# Policlínico Solidaridad · Proyecto SOA

Portal web para gestionar fichas de pacientes, citas, cobros, consultas médicas y dispensaciones. Incluye Laboratorio, reportes de Administración y seguimiento de procesos con Flowable. La demostración local usa datos ficticios.

## Documentación

| Documento | Qué encontrarás |
| --- | --- |
| [Guía de arranque](guia-de-arranque.md) | Configuración de PostgreSQL, IntelliJ, los ocho servicios y el portal. |
| [Cierre académico](cierre-academico.md) | Recorrido por roles, pruebas, contratos de API y plan de evolución. |
| [Cobertura frente al PDF](cobertura-del-proyecto.md) | Requisitos implementados, evidencia y ampliaciones aplazadas. |
| [Acta de jornada simulada](acta-de-jornada-simulada.md) | Resultados del recorrido, la recuperación de Farmacia y la restauración de PostgreSQL. |

## Módulos

- El `pom.xml` de la raíz corresponde a Pacientes. Su [contrato OpenAPI](openapi.yaml) cubre el alta, la búsqueda, la edición, el padrón y la baja de fichas. Para probar el módulo por separado, ejecuta `PacientesIntegrationTest` desde el módulo raíz con Docker activo.
- [Citas](servicios/citas/README.md) documenta la agenda, la configuración del servicio y la prueba de reservas.
- [Frontend](frontend/README.md) documenta el portal y su compilación local.
