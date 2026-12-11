# Paso 7 · Farmacia y dispensación

El rol **Farmacia** consulta las recetas por código `REC-…`, registra existencias, entrega las unidades indicadas y revisa las últimas dispensaciones. La pantalla muestra los datos de identificación del paciente, el médico emisor y los medicamentos prescritos.

## Arranque en IntelliJ

1. En **Maven → +**, importa `servicios/farmacia/pom.xml`.
2. Detén **AutenticacionApplication**, **ClinicaApplication** y **GatewayApplication**. Ejecuta **Lifecycle → compile** en los módulos `autenticacion`, `clinica`, `gateway` y `farmacia`.
3. Ejecuta **AutenticacionApplication** y **ClinicaApplication** con sus credenciales habituales. Flyway aplicará las migraciones V3 del nuevo rol y de la vista de recetas para Farmacia.
4. Configura **FarmaciaApplication** con el módulo `farmacia`, la clase principal `pe.edu.solidaridad.farmacia.FarmaciaApplication` y `DB_PASSWORD` con la contraseña de PostgreSQL que usas en Clínica. Si personalizaste la conexión, usa también los mismos `DB_URL` y `DB_USER`. Su puerto predeterminado es **8084**. Flyway creará el esquema `farmacia`.
5. Arranca **GatewayApplication**. Deja el portal abierto o ejecuta `npm.cmd run dev` desde `frontend` si lo detuviste. Recarga el navegador para volver a iniciar sesión.

## Prueba con inventario ficticio

1. Entra como **admin**. En **Usuarios → Nueva cuenta**, crea un usuario con rol **Farmacia**. Cierra sesión e ingresa con esa cuenta.
2. En **Farmacia → Recetas**, busca `REC-1` y revisa el nombre de cada medicamento que aparece.
3. Abre **Inventario → Nuevo medicamento**. Registra cada nombre tal como figura en la receta y asigna stock de prueba. Si el producto ya existe, puedes aumentar su stock con **Registrar entrada**.
4. Vuelve a **Recetas**, busca el mismo código y completa **Unidades a entregar** de cada renglón. Por ejemplo, para un inventario ficticio de 10 unidades, ingresa 2. Pulsa **Confirmar dispensación**.
5. En **Dispensaciones**, comprueba que aparezca el código `DIS-…` ligado a `REC-1`. Abre nuevamente la receta y verifica que figure como **Dispensada**. Revisa el saldo en **Inventario**. Si iniciabas con 10 unidades y entregaste 2, deben quedar 8.

## Reglas y persistencia

- El nombre del inventario coincide con el de la receta después de normalizar mayúsculas y espacios. Cada renglón recibe una cantidad de unidades de inventario ingresada por el personal de Farmacia.
- Se registra una entrega completa por receta. Si algún producto falta o no tiene suficiente stock, toda la operación se revierte. En dos solicitudes simultáneas, PostgreSQL garantiza que solo una pueda dispensar la misma receta y que el stock no quede negativo.
- `clinica.recetas_para_farmacia` publica los datos necesarios de la receta. El diagnóstico y las notas de consulta permanecen en la historia clínica.
- `farmacia.productos` conserva el saldo, `farmacia.entradas` registra las entradas y `farmacia.dispensaciones` y `farmacia.dispensacion_medicamentos` registran las entregas con su autor y fecha.

Puedes cruzar la entrega con el saldo actual en pgAdmin. Cambia `1` por el ID de la receta que probaste.

```sql
SELECT d.id AS dispensacion_id, d.receta_id, d.usuario, p.nombre,
       m.cantidad AS entregadas, p.stock AS saldo_actual
FROM farmacia.dispensaciones d
JOIN farmacia.dispensacion_medicamentos m ON m.dispensacion_id = d.id
JOIN farmacia.productos p ON p.id = m.producto_id
WHERE d.receta_id = 1
ORDER BY m.posicion;
```
