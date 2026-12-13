# Facturación y auditoría de Caja

Cada boleta o factura de demostración tiene su propio proceso BPM. Al emitirla, el motor espera el cierre de la cita o una anulación. **Administración → Procesos → Facturación** permite seguir esa instancia con el código `BOL-…` o `FAC-…`.

**Caja** puede anular el comprobante vigente si la cita sigue **Programada**. El código del comprobante se conserva como **Anulado** con el motivo, la cuenta y la fecha. La cita vuelve a **Pendiente de pago**. Si se registra otro cobro, se genera un comprobante con un código nuevo. Una cita **Atendida** conserva su comprobante vigente.

La anulación es una operación de demostración dentro de PostgreSQL y del portal. El seguimiento BPM incluye los comprobantes nuevos y los que pertenecían a citas programadas al aplicar la migración. En el proceso de atención, la tabla muestra el tiempo del intento de pago más reciente cuando la cita vuelve a Caja.

## Prueba local

1. Detén **GatewayApplication**, **CajaApplication** y **CitasApplication**. En la ventana Maven, ejecuta **Lifecycle → compile** para cada módulo.
2. Inicia **CitasApplication** para aplicar la migración `V10`. Después inicia **CajaApplication** para aplicar su migración `V3`, y por último **GatewayApplication**. Deja activos PostgreSQL, Pacientes y Autenticación. Recarga el portal.
3. Como **Recepción**, reserva una cita ficticia nueva. Como **Caja**, registra su pago, abre el comprobante y anota su código. En **Administración → Procesos → Facturación** debe aparecer **Comprobante emitido**.
4. Regresa a Caja. Pulsa **Anular comprobante**, escribe un motivo ficticio y confirma. Verifica que el comprobante original figure como **Anulado** y que la cita quede **Pendiente de pago**. En Administración, el comprobante debe mostrar **Comprobante anulado** y la cita, **Pendiente en Caja**.
5. Registra un nuevo cobro y verifica que el código sea distinto. Si quieres probar el cierre, guarda la consulta como **Médico** y revisa que el segundo comprobante figure **Vigente** con el proceso cerrado.

En Caja, usa **Ver comprobante → Descargar PDF**. El archivo muestra el código, el estado y, si corresponde, los datos de anulación. El comprobante es de demostración.

## Verificación en pgAdmin

Abre **Query Tool** sobre `solidaridad`. Cambia el número `1` por la parte numérica del comprobante anulado.

```sql
  SELECT comprobante_id, cita_id, accion, usuario,
         registrada_en AT TIME ZONE 'America/Lima' AS fecha_lima, motivo
  FROM caja.comprobantes_auditoria
  WHERE comprobante_id = 1
  ORDER BY registrada_en, accion;
```

La vista de auditoría muestra la emisión y la anulación. El [contrato de facturación](openapi-facturacion.yaml) documenta las rutas; [probar-integracion.ps1](probar-integracion.ps1) comprueba permisos, anulación, nuevo cobro y cierre.
