# RA10 — AR + QR + Android TV

[Español](#español) · [English](#english)

## Español

Práctica 10 · ESCOM-IPN · 7CV4 · 2027-1. App móvil con realidad aumentada (ARCore), QR propio y API, conectada a una app de Android TV (Ruta A).

### Arquitectura

```mermaid
flowchart LR
    subgraph Movil[App móvil Android - Kotlin/Compose]
        QR[Escáner QR] --> VM[AppViewModel]
        VM --> AR[ARCore + SceneView]
    end
    subgraph Shared[Módulo KMP shared]
        F[QrFormat - validación]
        A[Ra10Api - Ktor]
    end
    subgraph TV[Android TV - Compose TV]
        TQ[QR de sesión] --> TVM[TvViewModel]
    end
    API[(Backend Node/Express)]
    VM --> F & A
    TVM --> A
    A <-->|HTTP JSON| API
```

| Capa | Compartido (KMP `shared`) | Nativo |
|---|---|---|
| Modelos, formato/validación de QR, cliente HTTP | Sí | — |
| Cámara, ARCore, SceneView, escáner QR | — | `mobile` (Android) |
| UI TV, D-pad, generación de QR | — | `tv` (Android TV) |
| iOS | `shared` compila para iOS (`iosArm64`, `iosSimulatorArm64`); la RA en iOS (ARKit) **no está implementada** | — |

### Formato de QR

| Acción | Formato | Ejemplo |
|---|---|---|
| Contenido | `ESC10:1:C:<id>` | `ESC10:1:C:duck` |
| Vincular TV | `ESC10:1:S:<sessionId>:<pairToken>` | generado por la TV |

`id`: `[A-Za-z0-9_-]{3,32}`; `pairToken`: alfanumérico de 16 a 64; longitud máxima 100. Se valida estructura y se consulta al backend; nunca se abre una URL recibida.

### Protocolo de intercambio

| Método y ruta | Auth | Uso |
|---|---|---|
| `POST /auth/login` | — | Token de usuario |
| `GET /content`, `GET /content/:id` | Bearer + rol | 401 sin sesión, 403 sin rol, 404 inexistente |
| `POST /sessions` | — | La TV crea sesión (`sessionId`, `pairToken`, `tvToken`), expira en 15 min |
| `POST /sessions/:id/pair` | Bearer | El móvil canjea `pairToken` (un solo uso) |
| `POST /sessions/:id/select` | Bearer + dueño | `{contentId, seq}`; `seq` ≤ último → 409 (obsoleto); mismo contenido no incrementa versión |
| `GET /sessions/:id/state` | `X-TV-Token` | La TV consulta cada 1.5 s con reintento exponencial |

### Efectos y APIs que los realizan

| Efecto | API |
|---|---|
| Filtro visual (sepia / escala de grises) sobre la miniatura | `ColorFilter.colorMatrix` (Jetpack Compose) con el campo `filter` que entrega el backend |
| Interacción 3D: mover, rotar, escalar | `ModelNode.isEditable` (SceneView) |
| Animación 3D | Animaciones glTF (`autoAnimate`, SceneView/Filament) cuando `animated = true` |
| Plano, anclaje, iluminación, profundidad | ARCore: `Plane`, `HitResult.createAnchor`, `LightEstimationMode.ENVIRONMENTAL_HDR`, `DepthMode.AUTOMATIC` si el dispositivo lo soporta |

### Sin conexión

`assets/content.json` y los modelos `.glb` van en la app. El catálogo se guarda en caché tras cada consulta. Requieren Internet: login, escaneo de contenido que no esté en caché (en modo offline se busca localmente), vincular y enviar a la TV. Los errores muestran mensaje y se puede reintentar.

### Ejecutar

Requisitos: Android Studio Koala+, JDK 17, Node 20+. Dispositivo con ARCore para la parte de RA (o emulador con cámara virtual de ARCore).

```bash
cd backend && npm install && npm start      # :3000
npm test                                    # pruebas del backend
npm run qr                                  # QR de prueba en docs/qr/
```

Abrir la carpeta en Android Studio y ejecutar `mobile` y `tv`. En el emulador la URL por defecto es `http://10.0.2.2:3000`. En dispositivo físico definir `API_BASE_URL=http://<IP-LAN>:3000` en `gradle.properties`. Para la TV, crear un emulador *Android TV*.

Usuarios de prueba (datos simulados): `alumno / alumno123` (rol member), `invitado / invitado123` (rol guest).

Recorrido de demostración: 1) abrir TV, mostrar QR; 2) móvil: iniciar sesión → *Escanear QR* → vincular; 3) escanear `docs/qr/content-duck.png`; 4) *Ver en realidad aumentada* → plano → colocar → mover/rotar/escalar; 5) *Enviar a la TV*; 6) probar `content-nope.png` (inexistente), `content-bad.png` (no válido), `content-cesiumman.png` con `invitado` (403), permiso de cámara denegado, modo avión.

Matriz de pruebas: [docs/test-matrix.md](docs/test-matrix.md). Backlog y sprint: [docs/backlog.md](docs/backlog.md). Documentación técnica: [README for IAS](README%20for%20IAS/).

Capturas: añadir en `docs/img/` y enlazarlas en la matriz de pruebas.

### Versiones

Kotlin 2.0.21 · AGP 8.5.2 · Compose BOM 2024.09.03 · ARCore 1.45.0 · SceneView `arsceneview` 2.2.1 · ML Kit Code Scanner 16.1.0 · Ktor 2.3.12 · TV Material 1.0.0 · ZXing 3.5.3 · Express 4.21.

### Modelos 3D

Duck, BoxAnimated y CesiumMan del repositorio [glTF-Sample-Models](https://github.com/KhronosGroup/glTF-Sample-Models) de Khronos; revisar la licencia de cada modelo en ese repositorio.

---

## English

Practice 10 · ESCOM-IPN. Android AR app (ARCore + SceneView) with a custom QR format and a REST API, paired with an Android TV app (Route A). A shared KMP module holds the models, QR validation and HTTP client.

### Run

```bash
cd backend && npm install && npm start
npm test
npm run qr
```

Open the project in Android Studio and run `mobile` and `tv`. Emulator default API URL is `http://10.0.2.2:3000`; set `API_BASE_URL` in `gradle.properties` for physical devices.

### Flow

1. TV creates a session and shows a QR (`ESC10:1:S:<sessionId>:<pairToken>`).
2. Phone logs in, scans it and pairs (single-use token).
3. Phone scans a content QR (`ESC10:1:C:<id>`), which is validated and then fetched from the API (401/403/404 handled).
4. AR view: plane detection → hit-test placement → anchored model → move/rotate/scale + glTF animation. States: scanning, plane found, tracking lost, recovered. Fallback screens for denied camera, unsupported device or missing ARCore services.
5. "Send to TV" posts `{contentId, seq}`; stale or duplicate sends are rejected or ignored. The TV polls the session state and reconnects with exponential backoff.

Test users (simulated): `alumno / alumno123` (member), `invitado / invitado123` (guest).

### Known limits

See [README for IAS/STATUS.md](README%20for%20IAS/STATUS.md).
