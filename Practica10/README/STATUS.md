# Estado y limitaciones

| Parte | Estado |
|---|---|
| Backend y pruebas | Implementado, pruebas automáticas pasando |
| Validación de QR | Implementado, `QrFormatTest` |
| Móvil: login, escaneo, detalle, caché, vinculación, envío | Implementado, falta verificar en dispositivo |
| Móvil: RA (plano, hit-test, anclaje, gestos, estados) | Implementado, falta verificar en dispositivo con ARCore |
| TV: QR, D-pad, reconexión | Implementado, falta verificar en emulador Android TV |
| iOS / ARKit | No implementado; `shared` declara targets iOS sin probar |
| Profundidad | Se activa si el dispositivo la soporta; sin oclusión probada |
| Geospatial y anclajes compartidos | No incluido |
| Datos | Usuarios, contenido y modelos son simulados |
| Seguridad | Tokens en memoria del servidor, HTTP en debug; falta HTTPS y límite de intentos para producción |
| Consumo | Sesión AR limitada a 5 min; falta medición registrada |

Completar con resultados reales tras ejecutar la matriz de pruebas.
