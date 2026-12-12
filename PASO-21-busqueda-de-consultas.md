# Paso 21 · Búsqueda de consultas médicas

El RF01 de Registro de Atención Médica (pág. 16) pide buscar consultas por DNI, nombre o fecha desde una interfaz web. El rol **Médico** dispone de **Atención médica → Buscar consultas**.

## Prueba local

1. En IntelliJ, deja activos **Pacientes**, **Citas**, **Autenticación** y **Gateway**. Reinicia `ClinicaApplication` con su configuración habitual. Abre o recarga el portal que sirve Vite.
2. Entra como **Médico** y abre **Atención médica**. En **Buscar consultas**, usa el DNI de un paciente que ya tenga una consulta registrada. Si conservas los datos de demostración, prueba con `01234567`.
3. Busca ahora por una parte del nombre o apellido, dejando vacío el DNI. Prueba después con la fecha en que se registró la atención, según la hora de Lima. También puedes completar varios filtros al mismo tiempo para reducir los resultados.
4. Pulsa **Abrir consulta** junto al código de la cita que quieres revisar. Se abre esa consulta dentro de **Historia clínica**. Pulsa **Volver a la búsqueda** para recuperar los resultados.
5. Prueba un nombre que no exista y una búsqueda con los tres campos vacíos. El portal debe mostrar un mensaje para cada caso.

La API `GET /api/v1/historias/consultas/buscar` admite `dni`, `nombre`, `fecha` en formato `AAAA-MM-DD` y `pagina` desde 1. Devuelve hasta 20 resultados por página, con las consultas más recientes primero. El Gateway y Clínica exigen el rol Médico. La búsqueda usa las tablas existentes de PostgreSQL y los detalles clínicos se cargan al abrir la historia.
