# Backlog y Sprint

**Objetivo del producto:** que una persona escanee un QR, vea un contenido 3D colocado en su entorno con RA y lo comparta en una TV.

| ID | Historia | Criterios de aceptación | Prioridad | Estimación | Sprint |
|---|---|---|---|---|---|
| H1 | Como usuario, inicio sesión | Credenciales inválidas muestran error; rol visible | Alta | 2 | 1 |
| H2 | Escaneo un QR de contenido | Valida formato; maneja inválido, inexistente y sin permiso | Alta | 3 | 1 |
| H3 | Coloco un objeto en una superficie | Plano, hit-test, anclaje, estados escaneo/plano/perdido/recuperado | Alta | 5 | 1 |
| H4 | Muevo, roto y escalo el objeto | Gestos funcionan; animación si aplica | Alta | 3 | 1 |
| H5 | Uso la app sin RA | Cámara denegada o sin ARCore muestran alternativa sin cerrar | Alta | 2 | 1 |
| H6 | Vinculo mi móvil con la TV | QR en TV; token de un solo uso; sesión expira | Alta | 5 | 2 |
| H7 | Envío contenido a la TV | TV lo muestra; duplicados/obsoletos resueltos | Alta | 3 | 2 |
| H8 | Navego la TV con control remoto | Foco visible, D-pad completo, atrás, error y reconexión | Media | 3 | 2 |
| H9 | Recorrido sin conexión | Catálogo y modelos locales; reintento | Media | 3 | 2 |

**Objetivo del Sprint 1:** colocar y manipular un modelo 3D tras escanear un QR válido.
**Objetivo del Sprint 2:** sincronizar con la TV y cubrir los casos de error.
**Retrospectiva:** registrar aquí una mejora acordada por sprint.
**Revisión del incremento:** registrar aquí qué se demostró.

Copiar estas historias al tablero de GitHub Projects con estado e iteración.
