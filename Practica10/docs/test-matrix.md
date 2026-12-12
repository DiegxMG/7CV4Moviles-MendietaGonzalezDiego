# Matriz de pruebas

Llenar *Resultado*, *Dispositivo* y *Evidencia* con lo realmente ejecutado.

| # | Caso | Esperado | Automatizada | Resultado | Dispositivo | Evidencia |
|---|---|---|---|---|---|---|
| 1 | QR de contenido válido | Abre detalle | `QrFormatTest` + manual | | | `docs/img/` |
| 2 | QR con URL | "QR no válido", no se abre nada | `QrFormatTest` | | | |
| 3 | QR con id inexistente | "El recurso no existe" | `api.test.js` (404) | | | |
| 4 | Invitado abre contenido `member` | "Tu cuenta no tiene acceso" | `api.test.js` (403) | | | |
| 5 | Plano detectado y colocación | Objeto anclado en la superficie | No | | | |
| 6 | Mover / rotar / escalar | Responde a gestos | No | | | |
| 7 | Seguimiento perdido y recuperación | Mensajes correspondientes | No | | | |
| 8 | Cámara denegada | Pantalla alternativa, app no se cierra | No | | | |
| 9 | Dispositivo sin ARCore | Pantalla alternativa | No | | | |
| 10 | ARCore no instalado | Botón de instalación | No | | | |
| 11 | Vincular TV | TV pasa a "Móvil vinculado" | `api.test.js` + manual | | | |
| 12 | Reutilizar QR de TV | "QR de TV ya usado" | `api.test.js` | | | |
| 13 | Envío duplicado / obsoleto | Ignorado (409) | `api.test.js` | | | |
| 14 | Sesión de TV expirada | TV genera nueva; móvil lo indica | `api.test.js` | | | |
| 15 | Sin Internet (móvil) | Catálogo en caché, error con reintento | No | | | |
| 16 | Sin Internet (TV) | "Reconectando…" y recupera | No | | | |
| 17 | D-pad en TV | Foco visible, todos los botones alcanzables, Atrás cierra contenido | No | | | |
| 18 | Consumo en RA | Sesión se cierra a los 5 min; medir CPU/batería con Android Studio Profiler | No | | | |
