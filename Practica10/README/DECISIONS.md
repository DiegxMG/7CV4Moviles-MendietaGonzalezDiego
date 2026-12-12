# Decisiones

| Decisión | Motivo |
|---|---|
| KMP en vez de Flutter | ARCore/SceneView y Compose para TV son nativos; lo compartible es lógica y contratos |
| Backend propio | Sin costo ni cuenta externa |
| Short polling en TV | Más simple y tolerante a pérdida de conexión que sockets para este alcance |
| QR con formato propio, no URL | No se ejecuta nada recibido; se valida y se consulta el backend |
| Google Code Scanner para leer QR | No requiere permiso de cámara propio; la cámara se pide solo para RA |
| Ruta A (Android TV) | No requiere hardware automotriz |
| Modelos de ejemplo de Khronos | Evita depender de Sceneform |
