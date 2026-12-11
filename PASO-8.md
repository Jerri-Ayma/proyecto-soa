# Paso 8 · Caja, pagos y comprobantes

El rol **Caja** consulta una cita por código, verifica el importe y registra un pago de prueba. El comprobante de demostración conserva el importe en soles, la especialidad, la fecha de la cita, el método y el usuario que lo registró. El código se identifica con `BOL-…` o `FAC-…`.

## Arranque en IntelliJ

1. En el panel **Maven**, pulsa **+** e importa `servicios/caja/pom.xml`.
2. Detén **AutenticacionApplication** y **GatewayApplication**. Ejecuta **Lifecycle → compile** en los módulos `autenticacion`, `gateway` y `caja`.
3. Arranca **AutenticacionApplication** con su configuración habitual. Flyway aplicará la migración `4 - agregar rol caja`.
4. Configura **CajaApplication** usando el módulo `caja` y la clase `pe.edu.solidaridad.caja.CajaApplication`. Agrega `DB_PASSWORD` con la contraseña de PostgreSQL que usas en Clínica o Farmacia. Si la base usa otro usuario o dirección, copia también `DB_USER` y `DB_URL`. Arráncala y busca `Started CajaApplication` en el puerto **8085**. Flyway creará el esquema `caja`.
5. Inicia **GatewayApplication** en el puerto habitual **8090**. Recarga el portal en `http://127.0.0.1:5173/` o arráncalo con `npm.cmd run dev` en `frontend`.

Caja consulta las citas y pacientes en el PostgreSQL compartido. Los módulos deben conectarse a la misma base `solidaridad`.

## Prueba de cobro

1. Entra al portal como **admin**, ve a **Usuarios → Nueva cuenta** y crea un usuario de prueba con rol **Caja**. Cierra sesión y entra con esa cuenta.
2. En **Caja → Cobros**, busca `CITA-6` si sigue disponible, o usa otra cita ficticia **Programada** o **Atendida**. Puedes crearla primero desde Recepción.
3. Comprueba el paciente y la especialidad. Las tarifas de prueba son **S/ 35,00** para Medicina General, **S/ 60,00** para Cardiología y **S/ 45,00** para Pediatría.
4. Pulsa **Registrar pago**, elige un método y el tipo de comprobante de demostración y confirma. El sistema mostrará una boleta o factura de prueba con código propio.
5. Cierra el comprobante. Vuelve a buscar la misma cita y verifica el estado **Pagada**. Abre **Comprobantes** y consulta de nuevo el mismo código. La cita conserva su estado anterior de atención.

## Reglas del registro

- El importe se toma de `caja.tarifas`. Antes de cobrar, Caja compara la fecha, la especialidad y el importe con los que se mostraron al usuario. Si cambiaron, pide volver a consultar la cita.
- Cada cita admite un solo pago. La cita se bloquea durante el cobro y la base refuerza la unicidad. Un segundo intento devuelve `409`. También se rechaza un cobro de una cita cancelada.
- El pago y su comprobante quedan en `caja.pagos` en una operación. El importe y los datos de la cita en el comprobante quedan guardados tal como se cobraron.
- Los métodos de pago y ambos tipos de comprobante son de demostración. El historial del portal muestra los 50 comprobantes más recientes.

Puedes contrastar el estado clínico y el pago desde pgAdmin sobre `solidaridad`. Sustituye el número de la cita por el que usaste.

```sql
SELECT r.id AS cita_id, r.estado AS estado_cita, p.id AS pago_id, p.tipo,
       p.importe, p.metodo, p.usuario, p.registrado_en
FROM citas.reservas r
JOIN caja.pagos p ON p.cita_id = r.id
WHERE r.id = 6;
```
