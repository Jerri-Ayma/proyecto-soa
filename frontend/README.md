# Frontend del portal

Portal React y TypeScript con Vite y Tailwind CSS. Para la configuración de PostgreSQL, Gateway y los servicios Java, sigue la [guía de arranque](../docs/guia-de-arranque.md).

Desde la carpeta `frontend`:

```powershell
npm.cmd ci
npm.cmd run dev
```

Abre [http://127.0.0.1:5173](http://127.0.0.1:5173/). Vite envía `/api/v1` a `http://127.0.0.1:8090`. Si el Gateway usa otro puerto, define `GATEWAY_URL` en esa terminal antes de iniciar Vite.

Ejecuta `npm.cmd run build` para verificar TypeScript y generar `dist/`. `src/App.tsx` configura las áreas por rol y `src/api.ts` concentra las llamadas al Gateway.
