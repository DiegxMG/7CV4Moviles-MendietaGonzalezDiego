# Arquitectura

- `backend`: Node + Express, datos en memoria, contenido en `data/content.json`.
- `shared`: Kotlin Multiplatform. Modelos serializables, `QrFormat` (parser/validador) y `Ra10Api` (Ktor).
- `mobile`: Android, Compose. ARCore con SceneView, escáner QR de Google Code Scanner.
- `tv`: Android TV, Compose para TV. Genera el QR de sesión con ZXing y consulta el estado.

Sesión de TV: la TV crea la sesión y conserva `tvToken` (solo lectura del estado). El móvil canjea `pairToken` una vez y queda como dueño; solo el dueño puede enviar contenido.
