# Paso 3 · Autenticación y control de acceso

El acceso local pasa por Spring Cloud Gateway. El servicio de autenticación guarda las cuentas en el esquema `autenticacion` y firma tokens JWT RSA. El gateway, pacientes y citas comprueban firma, vigencia, emisor, audiencia y permisos. Citas reenvía el token del usuario al consultar pacientes.

| Aplicación | Puerto local | Propósito |
| --- | --- | --- |
| PacientesApplication | 8080 | Registro y consulta de pacientes |
| CitasApplication | 8081 | Agenda y reservas |
| AutenticacionApplication | 8082 | Inicio de sesión y cuentas |
| GatewayApplication | 8090 | Entrada para el cliente |

| Rol | Permisos |
| --- | --- |
| `ADMIN` | Listar, consultar, crear, desactivar y reactivar cuentas |
| `RECEPCION` | Registrar y consultar pacientes y gestionar citas |

La base guarda las contraseñas con PBKDF2. Los tokens duran 15 minutos y la clave de firma de esta demo se genera en memoria al iniciar el servicio de autenticación. Si reinicias ese servicio, inicia sesión de nuevo. Desactivar una cuenta impide volver a iniciar sesión. Un token que ya se emitió puede seguir vigente hasta su vencimiento. Usa esta configuración con datos ficticios en el equipo local.

## Arranque en IntelliJ

1. En la ventana **Maven**, pulsa **+** e importa `servicios/autenticacion/pom.xml` y `servicios/gateway/pom.xml`. Recarga Maven para aplicar las nuevas dependencias de pacientes y citas.
2. En **Run → Edit Configurations**, crea una configuración **Application** con módulo `autenticacion` y clase principal `pe.edu.solidaridad.autenticacion.AutenticacionApplication`.
3. En **Environment variables** de autenticación, agrega `DB_PASSWORD` con la contraseña de PostgreSQL y `AUTH_ADMIN_PASSWORD` con una contraseña nueva de 12 a 128 caracteres. El usuario inicial es `admin`; para elegir otro nombre usa `AUTH_ADMIN_USERNAME`. La base predeterminada es `solidaridad` en el puerto 5432, con el usuario `solidaridad`. Si tu instalación usa otros valores, agrega `DB_URL` y `DB_USER`.
4. Ejecuta **AutenticacionApplication**. Flyway creará su esquema y el servicio registrará al administrador inicial. Puedes quitar `AUTH_ADMIN_PASSWORD` de IntelliJ después de ese primer arranque.
5. Reinicia **PacientesApplication** y **CitasApplication** con las configuraciones de PostgreSQL que ya usas.
6. Ejecuta la clase `pe.edu.solidaridad.gateway.GatewayApplication` del módulo `gateway`. Con los puertos anteriores, el gateway arranca sin variables adicionales.

## Prueba guiada

Deja las cuatro aplicaciones abiertas. En PowerShell, desde la raíz del repositorio, ejecuta:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\probar-acceso.ps1 -PacienteId 1
```

La prueba te pedirá la contraseña del administrador sin mostrarla, creará una cuenta temporal de recepción y repetirá el flujo de citas. Debe mostrar `401` sin token o con credenciales inválidas, `403` con un rol sin permiso y terminar con **Flujo de acceso validado**. La cita de prueba se cancela y la cuenta temporal queda desactivada.

Puedes cambiar el usuario administrador con `-Administrador nombre` y el paciente con `-PacienteId otroId`. Usa siempre registros ficticios.

## API de autenticación y usuarios

Todas las rutas de esta tabla se usan bajo `http://127.0.0.1:8090/api/v1`.

| Método | Ruta | Entrada y resultado |
| --- | --- | --- |
| POST | `/auth/login` | Recibe `usuario` y `clave`. Devuelve `accessToken`, `refreshToken`, `tokenType`, `expiresIn` y `rol`. |
| POST | `/auth/refresh` | Recibe `refreshToken`. Devuelve un nuevo par de tokens e invalida el token de renovación anterior. |
| POST | `/auth/logout` | Requiere el JWT de acceso. Responde `204` y revoca la renovación de esa sesión. |
| GET | `/usuarios` | Lista las cuentas con ID, usuario, rol y estado. |
| POST | `/usuarios` | Recibe `usuario`, `clave` y `rol`. Crea una cuenta y devuelve `201`. |
| GET | `/usuarios/{id}` | Consulta una cuenta por ID. |
| PATCH | `/usuarios/{id}/estado` | Recibe `{"activo": false}` o `{"activo": true}`. |

Las operaciones protegidas requieren `Authorization: Bearer <accessToken>`. Si quieres probar solo citas con un token de recepción, define la variable `$token` en PowerShell y ejecuta:

```powershell
& .\servicios\citas\probar-citas.ps1 -PacienteId 1 -Token $token
```

## Archivos principales

- `AutenticacionController` recibe credenciales y expone las operaciones de usuarios.
- `UsuariosService` verifica contraseñas, crea cuentas y conserva al menos un administrador activo.
- `Sesiones` conserva el hash del token de renovación, lo rota y lo revoca al cerrar sesión o desactivar la cuenta.
- `Tokens` emite JWT de acceso. La ruta pública de claves comparte la clave pública con los servicios.
- `SeguridadPacientes`, `SeguridadCitas`, `SeguridadAutenticacion` y `SeguridadGateway` aplican los permisos de cada ruta.
- La configuración YAML del gateway dirige cada petición al servicio que la atiende.
