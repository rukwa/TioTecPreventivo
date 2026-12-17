# TíoTec Preventivo

App Android para que personas no especialistas evalúen y mejoren sus hábitos de seguridad digital (Caso 005V).
El usuario inicia sesión, responde un cuestionario, obtiene su nivel de riesgo y un plan de acciones con fechas para mejorar.
Según su rol, además atiende solicitudes de asistencia, administra los consejos de "Aprende" o gestiona los usuarios.

**Asignatura:** DSY1105 Desarrollo de Aplicaciones Móviles · Evaluación Final Transversal · Duoc UC

## Integrantes

| Nombre | GitHub | Aporte principal |
|---|---|---|
| Matías Echeverría | [rukwa](https://github.com/rukwa) | Microservicios `ms-solicitudes` y `ms-usuarios`, Retrofit, inicio de sesión, registro, roles (POO), firma del APK |
| Jorge Zárate | [Akuma2494](https://github.com/Akuma2494) (antes jorge-zarate) | Microservicio `ms-contenidos`, API externa, recuperación de contraseña, Mi perfil, permisos por rol, gestión de usuarios |

## Enlaces

- App móvil: https://github.com/rukwa/TioTecPreventivo
- Microservicios (código fuente): https://github.com/rukwa/TioTecMicroservicios
- APK firmado: https://github.com/rukwa/TioTecPreventivo/releases/tag/v3.0-eft
- Tablero Trello: https://trello.com/b/rZJQsJGn/tiotec-preventivo-dsy1105

## Funcionalidades

- [x] **Inicio de sesión, registro, recuperación de contraseña y modificación de perfil** contra el microservicio `ms-usuarios`
- [x] **4 roles con privilegios distintos:** Usuario, Técnico, Editor y Administrador
- [x] Evaluación de 12 preguntas en 4 áreas, con resultado, nivel de riesgo y plan de acciones
- [x] Historial de evaluaciones y checklist de acciones (Room)
- [x] Registro de dispositivos con foto desde la cámara o la galería (Room)
- [x] Consulta de soporte de la versión del sistema de un dispositivo (API externa endoflife.date)
- [x] Consejos de "Aprende" desde `ms-contenidos`: leer (todos) y agregar, editar o eliminar (Editor y Administrador)
- [x] Solicitudes de asistencia en `ms-solicitudes`: enviar (todos) y avanzar estado o eliminar (Técnico y Administrador)
- [x] Gestión de usuarios: listar, cambiar rol y eliminar (Administrador)
- [x] Recordatorio de revisión con notificación (WorkManager)
- [x] Formularios validados con ícono y mensaje de error por campo
- [x] Animaciones en navegación, formularios, listas y resultados
- [x] Pruebas unitarias de ViewModels, repositorios, roles y validaciones
- [x] APK release firmado con llave propia (`.jks`)

## Roles y privilegios

| Rol | Evaluarse y pedir asistencia | Atender solicitudes | Editar Aprende | Gestionar usuarios |
|---|---|---|---|---|
| Usuario | ✓ | | | |
| Técnico | ✓ | ✓ | | |
| Editor | ✓ | | ✓ | |
| Administrador | ✓ | ✓ | ✓ | ✓ |

- Toda cuenta nueva parte como **Usuario**. Solo el Administrador cambia roles (pantalla "Gestionar usuarios").
- Los permisos se revisan en el ViewModel (`rol.puede(Permiso.X)`) y, en la gestión de usuarios, también en el servidor (403 si no es ADMIN).

Cuentas de prueba (las crea `ms-usuarios` la primera vez):

| Correo | Contraseña | Rol |
|---|---|---|
| usuario@tiotec.cl | Usuario123 | Usuario |
| tecnico@tiotec.cl | Tecnico123 | Técnico |
| editor@tiotec.cl | Editor123 | Editor |
| admin@tiotec.cl | Admin123 | Administrador |

## Arquitectura

MVVM: pantalla (Compose) → ViewModel (StateFlow) → Repository → fuente de datos.

```
cl.duoc.tiotec
├── data
│   ├── local        Room: entidades, DAO y AppDatabase
│   ├── model        Modelos de la app (Rol, Area, preguntas...)
│   ├── remote       Retrofit: APIs, DTO, RetrofitClient, ApiConfig y ErroresApi
│   └── repository   Única puerta a cada fuente de datos
├── viewmodel        Estado de cada pantalla (StateFlow) y validaciones
├── ui
│   ├── components   Campos con error, chips, avisos reutilizables
│   ├── navigation   Rutas y NavHost
│   ├── screens      Una carpeta por pantalla
│   └── theme        Colores, tipografía y tema Material 3
└── utils            Validaciones, cálculo de riesgo, fechas, fotos y notificaciones
```

### Almacenamiento local y externo

| Dónde | Qué guarda | Por qué ahí |
|---|---|---|
| Room (SQLite en el teléfono) | Sesión del usuario conectado, evaluaciones, acciones y dispositivos con su foto | Son datos personales de este teléfono, deben funcionar sin conexión y la sesión evita pedir el login cada vez |
| `ms-usuarios` (MySQL) | Cuentas, contraseñas cifradas (BCrypt) y roles | Las cuentas tienen que existir fuera del teléfono para iniciar sesión desde cualquier dispositivo |
| `ms-contenidos` (MySQL) | Consejos de "Aprende" | Los mantiene un Editor y los leen todos los usuarios |
| `ms-solicitudes` (MySQL) | Solicitudes de asistencia | Las crea un usuario y las atiende un Técnico |
| API externa endoflife.date | Soporte de versiones de Android, iOS, Windows y macOS | Información pública de terceros, solo lectura |

## Endpoints utilizados

### Microservicio de usuarios (Spring Boot + MySQL, puerto 8083)

| Método | Endpoint | Uso en la app |
|---|---|---|
| POST | `/api/usuarios/registro` | Crear cuenta |
| POST | `/api/usuarios/login` | Ingresar |
| POST | `/api/usuarios/recuperar` | Recuperar contraseña → Pedir código |
| POST | `/api/usuarios/restablecer` | Recuperar contraseña → Cambiar contraseña |
| PUT | `/api/usuarios/{id}` | Mi perfil → Guardar cambios |
| GET | `/api/usuarios` | Gestionar usuarios (encabezado `X-Usuario-Id`, solo ADMIN) |
| PUT | `/api/usuarios/{id}/rol` | Gestionar usuarios → chip de rol (solo ADMIN) |
| DELETE | `/api/usuarios/{id}` | Gestionar usuarios → basurero (solo ADMIN) |

### Microservicio de contenidos (Spring Boot + MySQL, puerto 8081)

| Método | Endpoint | Uso en la app |
|---|---|---|
| GET | `/api/contenidos` | Lista los consejos de "Aprende" |
| GET | `/api/contenidos?area=RESPALDOS` | Filtra por área (disponible) |
| GET | `/api/contenidos/{id}` | Un contenido (disponible) |
| POST | `/api/contenidos` | Botón + → Guardar (Editor y Administrador) |
| PUT | `/api/contenidos/{id}` | Lápiz → Guardar (Editor y Administrador) |
| DELETE | `/api/contenidos/{id}` | Basurero (Editor y Administrador) |

### Microservicio de solicitudes (Spring Boot + MySQL, puerto 8082)

| Método | Endpoint | Uso en la app |
|---|---|---|
| GET | `/api/solicitudes` | Lista de solicitudes |
| GET | `/api/solicitudes?estado=ENVIADA` | Filtra por estado (disponible) |
| GET | `/api/solicitudes/{id}` | Una solicitud (disponible) |
| POST | `/api/solicitudes` | Botón "Enviar solicitud" |
| PUT | `/api/solicitudes/{id}` | Botón "Pasar a: En revisión / Resuelta" (Técnico y Administrador) |
| DELETE | `/api/solicitudes/{id}` | Basurero (Técnico y Administrador) |

### API externa

| Método | Endpoint | Uso en la app |
|---|---|---|
| GET | `https://endoflife.date/api/v1/products/{producto}/` | Dispositivos → "¿Sigue recibiendo actualizaciones?" (`producto` = android, ios, windows o macos) |

## Recursos nativos

| Recurso | Dónde | Permiso |
|---|---|---|
| Cámara | Dispositivos → foto del equipo (`TakePicture` + `FileProvider`) | `CAMERA`, pedido en tiempo de ejecución |
| Galería | Dispositivos → elegir foto (`PickVisualMedia`) | No necesita permiso (selector del sistema) |
| Notificaciones | Inicio → "Probar recordatorio" (WorkManager) | `POST_NOTIFICATIONS` en Android 13 o superior |

## Programación orientada a objetos

- **Herencia y polimorfismo en la app:** `data/model/Rol.kt` es una clase sellada; `Usuario`, `Tecnico`, `Editor` y `Administrador` heredan de ella, redefinen sus permisos y `descripcion()`, y `Administrador` redefine `puede()`. Las pantallas solo llaman `rol.puede(Permiso.X)`.
- **Herencia y polimorfismo en el backend:** en `ms-usuarios`, cada error hereda de `ErrorDeNegocio` y define su propio código HTTP en `estado()`; `ManejadorErrores` los atiende a todos con un solo método. El enum `Rol` redefine `descripcion()` por constante.
- **Excepciones:** los ViewModels separan `HttpException` (el servidor respondió con error) de `IOException` (no hubo respuesta) y `ErroresApi` traduce cada caso a un mensaje claro en pantalla.

## Pasos para ejecutar

1. **Base de datos:** iniciar MySQL en Laragon o XAMPP (usuario `root`, sin clave). Las bases `tiotec_usuarios`, `tiotec_contenidos` y `tiotec_solicitudes` se crean solas.
2. **Microservicios:** abrir cada carpeta del repositorio [TioTecMicroservicios](https://github.com/rukwa/TioTecMicroservicios) en IntelliJ o Spring Tool Suite (desde su `pom.xml`) y ejecutar `MsUsuariosApplication` (8083), `MsContenidosApplication` (8081) y `MsSolicitudesApplication` (8082).
3. **App:** abrir este proyecto en Android Studio, esperar el Sync y presionar **Run ▶** en un emulador. El emulador llega al PC con la dirección `10.0.2.2`.
4. **Ingresar** con una de las cuentas de prueba o crear una cuenta nueva.
5. **Teléfono físico (opcional):** cambiar `10.0.2.2` por la IP del PC en `data/remote/ApiConfig.kt` y agregarla en `res/xml/network_security_config.xml`.

## Pruebas unitarias

- Herramientas: JUnit 4, MockK (mocks), kotlinx-coroutines-test (corrutinas) y Kotest (aserciones `shouldBe`).
- Ubicación: `app/src/test/java/cl/duoc/tiotec/` (`viewmodel`, `data/repository`, `data/remote`, `data/model` y `utils`).
- Ejecutar: clic derecho en la carpeta `test` → **Run 'Tests in ...' with Coverage**, o `gradlew testDebugUnitTest`.
- Reporte HTML de cobertura: `gradlew createDebugUnitTestCoverageReport` → `app/build/reports/coverage/test/debug/index.html`.
- Cobertura de la lógica (ViewModel + Repository): **XX % de líneas** (viewmodel 92 % y data.repository 80 % de instrucciones; completar con el reporte del EFT). Las pantallas Compose no entran en las pruebas unitarias.
- Cada microservicio tiene además sus pruebas de servicio con JUnit 5 y Mockito.

![Cobertura](docs/capturas/cobertura.png)

## APK firmado

- Llave: `keystore/tiotec-release.jks` (alias `tiotec`).
- Configuración: bloque `signingConfigs` en `app/build.gradle.kts`, que lee `keystore.properties`.
- Generar: **Build → Generate Signed App Bundle or APK → APK → release**, o `gradlew assembleRelease`.
- APK: `app/build/outputs/apk/release/app-release.apk`, también publicado en [Releases](https://github.com/rukwa/TioTecPreventivo/releases/tag/v3.0-eft).

> La llave y sus claves están en el repositorio solo porque la pauta académica lo exige. En un proyecto real nunca se suben.

![APK firmado](docs/capturas/apk-firmado.png)
![Llave .jks](docs/capturas/jks.png)

## Trabajo colaborativo

- Commits por persona: [contribuidores de la app](https://github.com/rukwa/TioTecPreventivo/graphs/contributors) y [contribuidores de los microservicios](https://github.com/rukwa/TioTecMicroservicios/graphs/contributors).
- Planificación: una tarjeta de Trello por paso, con responsable, rama y criterio de terminado.

| Rama del EFT | Responsable | Qué agrega |
|---|---|---|
| `feature/ms-usuarios` (microservicios) | Matías | Microservicio de usuarios, login, recuperación y roles |
| `feature/login-registro` | Matías | Inicio de sesión, registro, roles (POO) y sesión local |
| `feature/recuperar-perfil` | Jorge | Recuperar contraseña, Mi perfil y cerrar sesión |
| `feature/roles-usuarios` | Jorge | Permisos por rol en Aprende y Asistencia, y gestión de usuarios |
| `feature/logo-readme-apk` | Matías | Logo propio, README del EFT y APK firmado |

## Flujo de trabajo

- `main`: versión entregada.
- `develop`: integración.
- `feature/*`: una rama por funcionalidad, integrada mediante Pull Request revisado por el compañero.
