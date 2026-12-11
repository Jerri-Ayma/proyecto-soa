# Paso 14 · Revisión de Flyway con PostgreSQL 19

Durante el piloto, los módulos con migraciones emitieron un aviso al conectarse a PostgreSQL 19.0. El proyecto usa Flyway 12.11.0, gestionado por Spring Boot 4.2.0. El módulo `flyway-database-postgresql` de esa versión usa PostgreSQL 18 como límite de verificación. La tabla oficial consultada el 11 de diciembre de 2026 también enumera versiones verificadas hasta PostgreSQL 18. PostgreSQL 19.0 es una versión publicada y mantenida por el proyecto PostgreSQL. [Bases de datos soportadas por Flyway](https://documentation.red-gate.com/flyway/getting-started-with-flyway/system-requirements/supported-databases-and-versions) · [Política de versiones de PostgreSQL](https://www.postgresql.org/support/versioning/)

## Ajuste aplicado

Se aclaró en el README que PostgreSQL 17 es la referencia de `compose.yaml` y de las pruebas de Pacientes con Testcontainers. El entorno local existente puede continuar con PostgreSQL 19 para el piloto. Para una instalación nueva que deba estar dentro de la matriz de Flyway, la referencia del repositorio es PostgreSQL 17. El aviso sigue visible y las validaciones de Flyway quedan activas.

La revisión se limitó a documentación. La configuración de Maven y las migraciones se conservaron. La comprobación se realizó en un entorno temporal separado de la base habitual.

## Validación en PostgreSQL 19.0

| Historial de Flyway | Migraciones exitosas | Versión final |
| --- | ---: | ---: |
| Pacientes (`public`) | 2 | 2 |
| Citas | 3 | 3 |
| Autenticación | 4 | 4 |
| Clínica | 4 | 4 |
| Caja | 2 | 2 |
| Farmacia | 1 | 1 |

Flyway aplicó **16 migraciones versionadas**. Al reiniciar los seis módulos sobre la misma base, validó el historial y conservó las versiones y sus sumas de verificación. Las 16 migraciones se aplicaron una sola vez.

Tras el reinicio, `probar-integracion.ps1` aprobó el recorrido funcional y los permisos a través del Gateway. Se registraron un pago y una dispensación de prueba. En 20 solicitudes secuenciales por operación, el inicio de sesión tuvo un máximo de **64,82 ms**. Terminada la revisión, se eliminó la base temporal.

## Cierre

El aviso corresponde al alcance de verificación de Flyway. La comprobación documentada cubre las migraciones y operaciones de este proyecto en el entorno local. Cuando Redgate incorpore PostgreSQL 19 a su matriz, conviene revisar la versión gestionada por Spring Boot y repetir el arranque sobre una base nueva y otra ya migrada. [Referencia de PostgreSQL en Flyway](https://documentation.red-gate.com/flyway/reference/database-driver-reference/postgresql-database)
