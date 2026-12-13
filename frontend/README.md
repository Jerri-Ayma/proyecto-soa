# Paso 4 · Portal de admisión

Interfaz local del Policlínico Solidaridad con React, TypeScript, Tailwind CSS y Vite. Usa los servicios de pacientes, citas y autenticación a través del Gateway del paso 3.

## Ejecutar en Windows

Para iniciar todos los módulos del portal, usa la [guía de arranque local](../guia-de-arranque.md). Los pasos siguientes corresponden al recorrido de admisión.

1. Deja ejecutándose **AutenticacionApplication**, **PacientesApplication**, **CitasApplication** y **GatewayApplication** en IntelliJ, junto con PostgreSQL local.
2. Abre PowerShell en la raíz de `proyecto-soa`. Comprueba que tienes Node.js 24 o Node.js 22.12 en adelante y npm. [Descargar Node.js](https://nodejs.org/en/download)
3. En la terminal ejecuta:

   ```powershell
   Set-Location .\frontend
   npm.cmd ci
   npm.cmd run dev
   ```

4. Abre `http://127.0.0.1:5173`. Vite reenvía las solicitudes `/api/v1` a `http://127.0.0.1:8090`. Si configuraste un puerto diferente para el Gateway, establece `$env:GATEWAY_URL = 'http://127.0.0.1:OTRO_PUERTO'` en la misma terminal antes de ejecutar Vite.

## Prueba de admisión

1. Si ya tienes una cuenta activa de recepción, úsala. Como alternativa, inicia sesión con `admin`, pulsa **Nueva cuenta**, selecciona el rol **Recepción**, cierra sesión e ingresa con esa cuenta nueva.
2. En **Pacientes**, busca el DNI ficticio `01234567`. Debería aparecer Ana Demo si conservas los datos de los pasos anteriores. También puedes probar **Registrar paciente** con otro DNI ficticio de ocho dígitos.
3. Pulsa **Reservar cita**, elige una especialidad, una fecha laborable futura y un horario disponible. Confirma la reserva y verifica el código `CITA-…`.
4. Desde **Citas**, usa el icono de lápiz para reprogramar y el icono de cancelar para liberar el turno. La cita debe seguir en el historial con estado **Cancelada**.

La sesión se conserva en memoria del navegador. Recargar la página o dejar vencer el token te devuelve al inicio de sesión. Los datos de los pacientes y las citas se consultan desde la API.

Para probar el rol **Médico** y el registro de consultas, sigue la [demostración por roles](../cierre-academico.md#demostración-por-roles).

## Cómo se organiza el código

| Archivo | Qué hace |
| --- | --- |
| `src/App.tsx` y `src/Login.tsx` | Controlan la sesión y muestran el área correspondiente a cada rol. |
| `src/Pacientes.tsx` | Busca por DNI, muestra la ficha y registra pacientes. |
| `src/Citas.tsx` | Consulta el historial y los turnos, y permite reservar, reprogramar y cancelar. |
| `src/Usuarios.tsx` | Lista las cuentas y permite al administrador crear una cuenta de recepción. |
| `src/api.ts` y `vite.config.ts` | Envían las solicitudes autenticadas al Gateway. |
| `src/styles.css` | Define la identidad visual, las pantallas adaptables y los estilos compartidos con Tailwind CSS. |

Para verificar TypeScript y generar la compilación local, ejecuta `npm.cmd run build` desde `frontend`.
