# Policlínico Solidaridad · Proyecto SOA

Portal local de demostración para gestionar pacientes, citas, cobros, consultas, exámenes y dispensaciones. Flowable permite seguir el estado de los procesos desde Administración.

- [Arranque, uso por roles y pruebas](guia-de-arranque.md)
- [Auditoría y recuperación de PostgreSQL](auditoria-clinica-y-recuperacion.md)
- [Monitoreo y alertas](monitoreo-y-alertas.md)
- [Frontend](frontend/README.md) y [servicio de Citas](servicios/citas/README.md)

El `pom.xml` de la raíz corresponde a Pacientes. Los demás módulos están en `servicios/`. Los contratos OpenAPI se agrupan en [Pacientes](openapi.yaml), [Operaciones](openapi-operaciones.yaml), [Clínica](openapi-clinica.yaml), [Indicadores](openapi-indicadores.yaml), [Procesos](openapi-procesos.yaml) y [Facturación](openapi-facturacion.yaml).
