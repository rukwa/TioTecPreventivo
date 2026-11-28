# TíoTec Preventivo

App Android para que personas no especialistas evalúen y mejoren sus hábitos de seguridad digital (Caso 005V).
El usuario responde un cuestionario, obtiene su nivel de riesgo y un plan de acciones con fechas para mejorar.

**Asignatura:** DSY1105 Desarrollo de Aplicaciones Móviles · Evaluaciones Parciales 2 a 5 · Duoc UC

## Integrantes

| Nombre | GitHub | Aporte principal en EP4 |
|---|---|---|
| Matías Echeverría | [rukwa](https://github.com/rukwa) | Microservicio de solicitudes, Retrofit, firma del APK |
| Jorge Zárate | [jorge-zarate](https://github.com/jorge-zarate) | Microservicio de contenidos, API externa |

## Enlaces

- App móvil: https://github.com/rukwa/TioTecPreventivo
- Microservicios: https://github.com/rukwa/TioTecMicroservicios
- Tablero Trello: https://trello.com/b/rZJQsJGn/tiotec-preventivo-dsy1105

## Funcionalidades

- [x] Crear perfil con validaciones (datos ficticios)
- [x] Evaluación de 12 preguntas en 4 áreas, con resultado, nivel de riesgo y plan de acciones
- [x] Historial de evaluaciones y checklist de acciones (Room)
- [x] Registro de dispositivos con foto desde cámara o galería (Room)
- [x] **EP4** · Consultar si la versión del sistema de un dispositivo sigue con soporte de seguridad (API externa)
- [x] **EP4** · Contenidos de "Aprende" desde el microservicio, con agregar, editar y eliminar
- [x] **EP4** · Solicitudes de asistencia en el microservicio: crear, listar, avanzar estado y eliminar
- [x] Recordatorio de revisión con notificación (WorkManager)
- [x] Pruebas unitarias de ViewModels y repositorios
- [x] APK release firmado con llave propia (`.jks`)

## Arquitectura

MVVM: pantalla (Compose) → ViewModel (StateFlow) → Repository → fuente de datos.

| Fuente de datos | Qué guarda | Dónde |
|---|---|---|
| Room (SQLite local) | Perfil, dispositivos, evaluaciones, acciones | `data/local` |
| Microservicio `ms-contenidos` | Contenidos de "Aprende" | `data/remote/ContenidoApi.kt` |
| Microservicio `ms-solicitudes` | Solicitudes de asistencia | `data/remote/SolicitudApi.kt` |
| API externa endoflife.date | Soporte de versiones de Android, iOS, Windows y macOS (solo lectura) | `data/remote/EndOfLifeApi.kt` |

## Endpoints utilizados

### Microservicio de contenidos (Spring Boot + MySQL, puerto 8081)

| Método | Endpoint | Uso en la app |
|---|---|---|
| GET | `/api/contenidos` | Lista los consejos de "Aprende" |
| GET | `/api/contenidos?area=RESPALDOS` | Filtra por área (disponible) |
| GET | `/api/contenidos/{id}` | Un contenido (disponible) |
| POST | `/api/contenidos` | Botón + → Guardar |
| PUT | `/api/contenidos/{id}` | Lápiz → Guardar |
| DELETE | `/api/contenidos/{id}` | Basurero |

### Microservicio de solicitudes (Spring Boot + MySQL, puerto 8082)

| Método | Endpoint | Uso en la app |
|---|---|---|
| GET | `/api/solicitudes` | Lista "Mis solicitudes" |
| GET | `/api/solicitudes?estado=ENVIADA` | Filtra por estado (disponible) |
| GET | `/api/solicitudes/{id}` | Una solicitud (disponible) |
| POST | `/api/solicitudes` | Botón "Enviar solicitud" |
| PUT | `/api/solicitudes/{id}` | Botón "Pasar a: En revisión / Resuelta" |
| DELETE | `/api/solicitudes/{id}` | Basurero |

### API externa

| Método | Endpoint | Uso en la app |
|---|---|---|
| GET | `https://endoflife.date/api/v1/products/{producto}/` | Dispositivos → "¿Sigue recibiendo actualizaciones?" (`producto` = android, ios, windows o macos) |

## Pasos para ejecutar

1. **Base de datos:** iniciar MySQL en Laragon o XAMPP (usuario `root`, sin clave). Las bases `tiotec_contenidos` y `tiotec_solicitudes` se crean solas.
2. **Microservicios:** abrir cada carpeta del repositorio [TioTecMicroservicios](https://github.com/rukwa/TioTecMicroservicios) en IntelliJ o Spring Tool Suite y ejecutar `MsContenidosApplication` (8081) y `MsSolicitudesApplication` (8082).
3. **App:** abrir este proyecto en Android Studio, esperar el Sync y presionar **Run ▶** en un emulador. El emulador llega al PC con la dirección `10.0.2.2`.
4. **Teléfono físico (opcional):** cambiar `10.0.2.2` por la IP del PC en `data/remote/ApiConfig.kt` y agregarla en `res/xml/network_security_config.xml`.

## Pruebas unitarias

- Herramientas: JUnit 4, MockK (mocks), kotlinx-coroutines-test (corrutinas) y Kotest (aserciones `shouldBe`).
- Ubicación: `app/src/test/java/cl/duoc/tiotec/` (`viewmodel`, `data/repository` y `utils`).
- Ejecutar: clic derecho en la carpeta `test` → **Run 'Tests in ...' with Coverage**.
- Reporte HTML de cobertura: `gradlew createDebugUnitTestCoverageReport` → `app/build/reports/coverage/test/debug/index.html`.
- - Cobertura de la lógica (ViewModel + Repository): **90 % de líneas** (viewmodel 88 % y data.repository 78 % de instrucciones). Las pantallas Compose no entran en las pruebas unitarias.

![Cobertura](docs/capturas/cobertura.png)

## APK firmado

- Llave: `keystore/tiotec-release.jks` (alias `tiotec`).
- Configuración: bloque `signingConfigs` en `app/build.gradle.kts`, que lee `keystore.properties`.
- Generar: **Build → Generate Signed App Bundle or APK → APK → release**, o `gradlew assembleRelease`.
- APK: `app/build/outputs/apk/release/app-release.apk`, también publicado en Releases.

> La llave y sus claves están en el repositorio solo porque la pauta académica lo exige. En un proyecto real nunca se suben.

![APK firmado](docs/capturas/apk-firmado.png)
![Llave .jks](docs/capturas/jks.png)

## Flujo de trabajo

- `main`: versión entregada.
- `develop`: integración.
- `feature/*`: una rama por funcionalidad, integrada mediante Pull Request revisado por el compañero.
