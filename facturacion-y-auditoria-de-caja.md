# Facturación y auditoría de Caja

Cada boleta o factura de demostración tiene su propio proceso BPM. Al emitirla, el motor espera el cierre de la cita o una anulación. **Administración → Procesos → Facturación** permite seguir esa instancia con el código `BOL-…` o `FAC-…`.

**Caja** puede anular el comprobante vigente si la cita sigue **Programada**. El código del comprobante se conserva como **Anulado** con el motivo, la cuenta y la fecha. Flowable consulta a Caja para confirmar que la anulación quedó guardada y ejecuta la compensación en Citas. La misma instancia vuelve a Caja y la cita queda **Pendiente de pago**. Si se registra otro cobro, se genera un comprobante con un código nuevo. Una cita **Atendida** conserva su comprobante vigente.

La anulación es una operación de demostración dentro de PostgreSQL y del portal. El seguimiento BPM incluye los comprobantes nuevos y los que pertenecían a citas programadas al aplicar la migración. En el proceso de atención, la tabla muestra el tiempo del intento de pago más reciente cuando la cita vuelve a Caja.

Mientras la confirmación está pendiente, Caja muestra **Anulación en proceso**. Se conserva el comprobante anulado y la cita queda bloqueada para un nuevo cobro y para la atención. Si Caja no responde, Flowable reintenta ese evento después de cinco segundos. El reintento guarda el orden de los cambios de esa cita y permite procesar otras citas. Las citas anteriores al seguimiento BPM conservan la actualización inmediata.

## Prueba local

1. Detén **GatewayApplication**, **CajaApplication** y **CitasApplication**. En la ventana Maven, ejecuta **Lifecycle → compile** para cada módulo.
2. Inicia **CitasApplication** para aplicar la migración `V11`. Después inicia **CajaApplication** para aplicar su migración `V4`, y por último **GatewayApplication**. Si Caja usa un puerto distinto de 8085, configura `CAJA_URL` en Citas. Deja activos PostgreSQL, Pacientes y Autenticación. Recarga el portal.
3. Como **Recepción**, reserva una cita ficticia nueva. Como **Caja**, registra su pago, abre el comprobante y anota su código. En **Administración → Procesos → Facturación** debe aparecer **Comprobante emitido**.
4. Regresa a Caja. Pulsa **Anular comprobante**, escribe un motivo ficticio y confirma. Verifica que el comprobante original figure como **Anulado** y que la cita quede **Pendiente de pago**. Si aparece **Anulación en proceso**, pulsa **Actualizar cita**. En Administración, el comprobante debe mostrar **Comprobante anulado** y la cita, **Pendiente en Caja** en la misma instancia.
5. Registra un nuevo cobro y verifica que el código sea distinto. Vuelve a abrir el comprobante anterior y comprueba que siga anulado. Si quieres probar el cierre, guarda la consulta como **Médico** y revisa que el segundo comprobante figure **Vigente** con el proceso cerrado.

En Caja, usa **Ver comprobante → Descargar PDF**. El archivo muestra el código, el estado y, si corresponde, los datos de anulación. El comprobante es de demostración.

## Comprobar el reintento

Para simular la caída entre servicios en el piloto local, crea y cobra primero una cita ficticia. En IntelliJ, reinicia solo Citas con `CAJA_URL=http://127.0.0.1:1`. Anula el comprobante desde Caja y comprueba **Anulación en proceso**. La consulta de la cita sigue disponible y un segundo cobro queda bloqueado. Restablece la URL habitual y vuelve a arrancar Citas. Tras el reintento, pulsa **Actualizar cita** y verifica **Pendiente de pago** y la misma instancia BPM en **Pendiente en Caja**.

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
