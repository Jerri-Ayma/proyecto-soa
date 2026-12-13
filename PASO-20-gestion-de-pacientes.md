# Paso 20 · Gestión y auditoría de pacientes

Recepción puede editar y desactivar una ficha desde **Pacientes**. Administración puede darla de baja de forma definitiva si carece de citas y consultas. Si tiene alguna cita, incluso cancelada, o alguna consulta clínica, se conserva **Inactiva** con su historial. Una ficha inactiva sigue apareciendo en la búsqueda y queda excluida de nuevas reservas.

## Arranque en IntelliJ

1. Detén **PacientesApplication** y **CitasApplication**. Compila ambos módulos.
2. Inicia primero **PacientesApplication** y espera `Started PacientesApplication`. Flyway aplica **3 - baja y auditoria de pacientes**. Luego inicia **CitasApplication**, que aplica **5 - integridad del paciente en citas**.
3. Deja **AutenticacionApplication** y **GatewayApplication** en ejecución y recarga el portal. Para consultar la historia clínica de una ficha inactiva, deja también **ClinicaApplication** en ejecución.

## Prueba en el portal

1. Como **Recepción**, crea un paciente ficticio sin citas. En su ficha, pulsa **Editar ficha**, cambia el teléfono y guarda. Vuelve a buscarlo para comprobar que el cambio quedó registrado.
2. Inicia sesión como **Administración**, abre **Pacientes** y busca la ficha que acabas de editar. Pulsa **Dar de baja → Confirmar baja**. Busca otra vez el DNI. El portal debe indicar que no lo encuentra.
3. Vuelve a **Recepción**, crea otro paciente ficticio y reserva una cita. Vuelve a su ficha y pulsa **Dar de baja → Confirmar baja**. La ficha debe quedar **Inactiva**, su cita debe seguir en **Ver citas** y la opción de reservar una nueva debe desaparecer.
4. Para verificar que se conserva una consulta anterior, puedes repetir el paso de desactivación con una ficha ficticia que ya tenga historia clínica. Como **Médico**, busca ese DNI y abre la consulta.

## Auditoría

La base conserva el identificador de la ficha, la acción, el usuario autenticado y la fecha. Las altas nuevas y las acciones de edición, eliminación y desactivación quedan registradas junto con el cambio correspondiente. La auditoría se conserva tras la eliminación de una ficha. La confirmación de registro del buzón de prueba se retira al eliminar la ficha.

En el **Query Tool** de pgAdmin, conectado a `solidaridad`, puedes verificar los registros recientes con esta consulta.

```sql
SELECT paciente_id, accion, usuario, registrada_en
FROM public.pacientes_auditoria
ORDER BY id DESC
LIMIT 20;
```
