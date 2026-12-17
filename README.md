# Medición de Cloro en Línea · DSY1105 (Caso 2)

MVP Android (Kotlin + Jetpack Compose) para consultar niveles de cloro libre por granja y punto de medición.

- **Nombre de la app:** Control de cloro (Medición de Cloro en Línea) · DSY1105 Desarrollo de Aplicaciones Móviles
- **Integrantes:** Klare Stella · Mathías Guerrero
- **Funcionalidades:** registro, inicio de sesión, recuperación de clave y edición de perfil (ms-usuarios); 4 roles con privilegios distintos; puntos de medición y alertas; bitácora de acciones con CRUD, foto y GPS; clima (API externa); notificaciones; modo sin conexión.

## Cómo abrirlo
1. Android Studio (Koala o superior) → *Open* → seleccionar esta carpeta.
2. Esperar el *Gradle Sync* (requiere internet la primera vez).
3. Ejecutar en un emulador o celular Android 8.0+ (API 26+). Para probar el diseño adaptable, usar también un emulador *Tablet* o *Foldable*.

## Estructura (Guía 9)
```
cl.duoc.cloro
├── model/        Entidades, enums, DTOs (Models.kt, Dtos.kt)
├── data/local    Room (Db.kt)
├── data/remote   Retrofit: microservicios propios + API externa (Remote.kt, Servidores.kt)
├── repository/   ClorRepository (microservicios + Room), ClimaRepository (API externa), PreferenciasRepository
├── notif/        Notificaciones + WorkManager
├── validation/   Reglas de validación centralizadas (Validadores.kt)
├── util/         Recursos del dispositivo: cámara (Evidencias.kt) y ubicación (Ubicacion.kt)
└── ui/
    ├── theme/  components/  navigation/  screens/  viewmodel/
```

## Requisitos del caso
| Requisito | Implementación |
|---|---|
| Navegación | Navigation Compose + `AppRoutes`; Drawer lateral, barra inferior y TopAppBar |
| Gestión de estado | ViewModels con StateFlow (`MainViewModel`, `LoginViewModel`, `AccionViewModel`) |
| Persistencia local | Room/SQLite con CRUD de acciones (datos) + DataStore (sesión y preferencia "solo fuera de rango") |
| Microservicios propios | Retrofit contra Spring Boot (`ms-mediciones`, `ms-acciones`, `ms-usuarios`); CRUD completo de acciones y de usuarios |
| Autenticación | Registro, login, recuperación de clave y modificación de perfil contra `ms-usuarios` (claves con hash PBKDF2 + sal) |
| Roles y POO | 4 roles (`Operario`, `Supervisor`, `Jefatura`, `Administrador`) como jerarquía de clases en `model/Usuarios.kt`; excepciones propias en `model/Errores.kt` |
| API externa | Open-Meteo (clima) vía Retrofit, mostrada en la tarjeta de *Puntos* |
| Notificaciones | Notificación local al detectar valor fuera de rango; WorkManager cada 15 min |
| Conectividad intermitente | Siempre se muestra lo guardado en Room; banner animado "Sin conexión" |

## Dónde se aplica cada guía
- **Guía 9 – Diseño adaptable:** `MainActivity` calcula `WindowSizeClass`. Celular = lista + pantalla de detalle; tablet/plegable = lista y detalle lado a lado (`HomeScreen`); alertas en grilla adaptable (`AlertasScreen`); drawer permanente en pantallas expandidas.
- **Guía 10 – Navegación:** `ui/navigation/` (`AppRoutes`, `CloroApp`): NavHost, TopAppBar, NavigationBar, NavigationDrawer.
- **Guía 11 – Formularios:** `LoginScreen` (nombre, correo, clave con `PasswordVisualTransformation`, checkbox) y `AccionScreen`, con `UiState` + `Errores`, validación en tiempo real y `isError`/`supportingText`.
- **Guía 14 – CRUD con SQLite/Room:** tabla `acciones` (controles y acciones correctivas) con CRUD completo. Create: formulario desde el detalle de un punto. Read: *Bitácora de acciones* (Flow que actualiza la lista sola). Update: botón *Editar* (el mismo formulario en modo edición, conserva el id). Delete: botón *Eliminar* con confirmación. Flujo: Pantalla → `MainViewModel`/`AccionViewModel` → `ClorRepository` → `ClorDao` (`@Insert`, `@Query`, `@Update`, `@Delete`) → Room/SQLite. La base es un singleton (`ClorDb.getDatabase`). Permisos: el supervisor edita/elimina cualquier registro, el operario solo los suyos, la jefatura solo consulta.
- **Guía 12 – DataStore y animaciones:** `PreferenciasRepository`; `animateColorAsState`, `AnimatedVisibility` y `animateContentSize` en tarjetas, detalle y banner.

## Perfiles (4 roles con privilegios diferenciados)
Cada rol es una subclase de `Usuario` (`model/Usuarios.kt`) que sobrescribe sus privilegios; `Sesion` los consulta sin `if` por perfil.

| Rol | Puntos y alertas | Registrar acciones | Modificar acciones | Cerrar desviaciones | Resumen e históricos | Gestionar usuarios |
|---|---|---|---|---|---|---|
| Operario | Sí | Sí | Solo las suyas | No | No | No |
| Supervisor | Sí | Sí | Todas | Sí | Sí | No |
| Jefatura | Sí | No | No | No | Sí (solo consulta) | No |
| Administrador | Sí | No | No | No | Sí | Sí (cambiar rol, eliminar) |

Las cuentas nuevas se registran como **Operario**; solo un administrador puede cambiar el rol (pantalla *Usuarios*).

### Usuarios de demostración (los crea `ms-usuarios` al primer arranque)
| Rol | Correo | Clave |
|---|---|---|
| Administrador | admin@cloro.cl | Admin123 |
| Operario | operario@cloro.cl | Operario1 |
| Supervisor | supervisor@cloro.cl | Super123 |
| Jefatura | jefatura@cloro.cl | Jefa1234 |

La sesión se guarda en DataStore; el registro, el login, la recuperación y el perfil siempre consultan a `ms-usuarios`. En la recuperación de clave el código de 6 dígitos (vigente 10 minutos, de un solo uso) se muestra en pantalla porque la demo no envía correos.

## Demo
- Nube tachada (barra superior de *Puntos*): simula pérdida de conexión.
- Actualizar: consulta los microservicios; `ms-mediciones` simula un sensor que agrega una lectura cada 5 minutos.
- Puntos 2, 4 y 7 tienden a salir de rango (alertas y notificaciones).
- Rangos en `model/Models.kt` (`Rangos`): normal 0,30–1,50 ppm. Son referenciales; ajústalos si tu docente indica otros.

## Microservicios y API externa

### Endpoints
| Origen | Método y ruta | Uso en la app |
|---|---|---|
| `ms-mediciones` :8081 | `GET /api/puntos` | Lista de puntos |
| `ms-mediciones` :8081 | `GET /api/mediciones?horas=48` | Mediciones para el Home, historial y alertas |
| `ms-acciones` :8082 | `GET /api/acciones` | Sincroniza la bitácora |
| `ms-acciones` :8082 | `POST /api/acciones` | Registrar acción |
| `ms-acciones` :8082 | `PUT /api/acciones/{id}` | Editar acción |
| `ms-acciones` :8082 | `DELETE /api/acciones/{id}` | Eliminar acción |
| `ms-usuarios` :8083 | `POST /api/usuarios/registro` | Crear cuenta (rol Operario) |
| `ms-usuarios` :8083 | `POST /api/usuarios/login` | Iniciar sesión |
| `ms-usuarios` :8083 | `POST /api/usuarios/recuperar` | Generar código de recuperación |
| `ms-usuarios` :8083 | `POST /api/usuarios/restablecer` | Cambiar la clave con el código |
| `ms-usuarios` :8083 | `PUT /api/usuarios/{id}` | Editar perfil (nombre, correo, clave) |
| `ms-usuarios` :8083 | `GET /api/usuarios` | Listar usuarios (solo administrador) |
| `ms-usuarios` :8083 | `PUT /api/usuarios/{id}/rol` | Cambiar rol (solo administrador) |
| `ms-usuarios` :8083 | `DELETE /api/usuarios/{id}` | Eliminar usuario (solo administrador) |
| Open-Meteo (externa) | `GET https://api.open-meteo.com/v1/forecast?latitude=..&longitude=..&current=temperature_2m,relative_humidity_2m` | Tarjeta de clima en *Puntos* |

Los tres microservicios están en la carpeta `microservicios/` (Spring Boot 3.3, Java 17, H2 en archivo o MySQL). Su README explica cómo ejecutarlos.

Además de los endpoints que usa la app, los servicios exponen:

| Servicio | Método y ruta | Respuestas |
|---|---|---|
| `ms-mediciones` :8081 | `GET /api/puntos/{id}` | 200 / 404 |
| `ms-mediciones` :8081 | `POST /api/mediciones` (lo usa el simulador; también sirve para pruebas manuales) | 201 / 400 / 404 / 409 |
| `ms-acciones` :8082 | `GET /api/acciones/{id}`, `GET /api/acciones?puntoId=` | 200 / 404 |

Códigos de error: `400` datos inválidos (con detalle por campo), `404` recurso o punto inexistente, `409` medición duplicada para el mismo punto y momento.

**Sensor simulado:** al arrancar, `ms-mediciones` carga 9 puntos (3 granjas × 3 ubicaciones) y 24 horas de mediciones; luego agrega una lectura por punto cada 5 minutos (`DatosIniciales`).

### Pasos para ejecutar
1. Levantar `ms-mediciones`, `ms-acciones` y `ms-usuarios` (puertos 8081, 8082 y 8083) desde IntelliJ.
2. **Emulador:** no requiere configuración; la app detecta que es un emulador y usa `10.0.2.2`.
3. **Teléfono físico:** conectar el teléfono a la misma red Wi‑Fi del PC y escribir la IP del PC en `local.properties` (archivo que no se sube a Git):
   `ms.host=192.168.1.50`. Luego volver a compilar la app. Si no conecta, permitir los puertos 8081, 8082 y 8083 en el firewall de Windows.
4. Ejecutar la app. Si los microservicios no responden, se muestra lo último guardado en Room y el banner "Sin conexión".

Las acciones se crean, editan y eliminan en el servidor; Room guarda una copia para consulta sin conexión.

## Pruebas unitarias

Hay **173 pruebas unitarias** en 16 clases (JUnit 4 + MockK + kotlinx-coroutines-test), en `app/src/test/java/cl/duoc/cloro/`:

| Paquete | Clases (pruebas) | Qué verifican |
|---|---|---|
| `model` | `DtosTest` (7), `UsuarioDtoTest` (3), `ModelosTest` (10), `RolesTest` (7) | Conversión entidad ↔ DTO, JSON con Gson, rangos de cloro, jerarquía de roles y privilegios por perfil |
| `validation` | `ValidadoresTest` (25) | Reglas de nombre, correo, clave, repetición de clave, código de recuperación, términos y descripción |
| `repository` | `ClimaRepositoryTest` (4), `ClorRepositoryTest` (27), `UsuariosRepositoryTest` (16) | Sincronización, alertas, CRUD de acciones, y traducción de errores HTTP/red de `ms-usuarios` a excepciones propias |
| `ui/viewmodel` | `AccionViewModelTest` (7), `LoginViewModelTest` (9), `RegistroViewModelTest` (10), `RecuperarViewModelTest` (10), `PerfilViewModelTest` (11), `UsuariosViewModelTest` (4), `MainViewModelTest` (22), `FabricaTest` (1) | Estado y errores de formularios, flujo de registro/login/recuperación/perfil/administración, sesión, refresco, clima y CRUD de acciones |

Ejecutarlas (Windows):

```powershell
.\gradlew.bat testDebugUnitTest
```

Reporte de cobertura de la lógica con JaCoCo (excluye UI, tema, navegación y notificaciones):

```powershell
.\gradlew.bat jacocoReporte
```

El reporte HTML queda en `app/build/reports/jacoco/jacocoReporte/html/index.html`.

## APK firmado

- **Keystore (.jks):** [`app/keystore.jks`](app/keystore.jks) (alias `cloro`, tipo PKCS12).
- **Configuración de la firma:** [`keystore.properties`](keystore.properties) en la raíz (claves de **prueba**, `cloro123`) y el bloque `signingConfigs { create("release") }` de [`app/build.gradle.kts`](app/build.gradle.kts), que `buildTypes.release` usa con `signingConfig = signingConfigs.getByName("release")`.
- **APK firmado:** [`app/release/app-release.apk`](app/release/app-release.apk).

El keystore y su configuración están en el repositorio a propósito, porque la pauta exige dejarlos funcionales junto al proyecto. Son claves de prueba: no sirven para publicar una app real.

**Para generar el APK:**

1. Desde la raíz: `.\gradlew.bat assembleRelease` (en Windows) o `./gradlew assembleRelease`. También: *Build → Generate Signed Bundle / APK → APK → release*, eligiendo `app/keystore.jks`.
2. Copiar `app/build/outputs/apk/release/app-release.apk` a `app/release/app-release.apk`.
3. Verificar la firma: `apksigner verify --verbose app\release\app-release.apk` (debe decir `Verifies`).
4. Instalar: `adb install -r app\release\app-release.apk`, o copiar el archivo al teléfono.

## Trabajo en equipo

- Flujo: una rama por funcionalidad (`feature/integracion-microservicios`, `testing`), Pull Request y merge a `main`. Ver `GUIA_GIT.md`.
- Mensajes de commit con convención (`feat(app)`, `feat(backend)`, `docs`, `test`).
- Backend, integración con Retrofit y documentación: Klare Stella. Pruebas unitarias con MockK: Mathías Guerrero.

### Evidencia de commits por persona
Sacar los números reales del repositorio antes de entregar y pegarlos aquí:

```bash
git shortlog -sn --all          # commits por integrante
git log --format='%an' | sort | uniq -c
```

| Integrante | Commits | Trabajo principal |
|---|---|---|
| Klare Stella | _completar_ | _completar_ |
| Mathías Guerrero | _completar_ | _completar_ |

Tablero de Trello: _pegar el enlace aquí_.

## Cumplimiento de la rúbrica (IE)
| IE | Dónde se cumple |
|---|---|
| 2.1.1 Interfaz coherente y navegación | Material 3, Drawer + barra inferior + TopAppBar (`ui/navigation`), diseño adaptable a tablet |
| 2.1.2 Formularios con validación visual e íconos | `LoginScreen`, `RegistroScreen`, `RecuperarScreen`, `PerfilScreen`, `AccionScreen` con `CampoValidado` (`ui/components/Campos.kt`): ícono inicial, ícono de error/válido, mensaje por campo, mostrar/ocultar clave |
| 2.2.1 Validación centralizada y desacoplada | `validation/Validadores.kt` (sin dependencias de Android ni de la UI) usado por `LoginViewModel` y `AccionViewModel`; pruebas en `src/test/.../ValidadoresTest.kt` |
| 2.2.2 Animaciones | Transiciones entre pantallas (`CloroApp`), colores animados por estado, banner y paneles con `AnimatedVisibility`, `animateContentSize` |
| 1.3.1 POO: clases, herencia y polimorfismo | `model/Usuarios.kt` (clase base `Usuario` y subclases por rol con métodos sobrescritos), `ui/viewmodel/FormularioViewModel.kt` (clase base de los formularios), `model/Errores.kt` (jerarquía de excepciones `AuthException`) |
| 2.3.1 Modularidad y persistencia local | Paquetes `model / data / repository / ui / util / validation`; Room (v2 con migración) + DataStore |
| 2.3.2 Colaboración y control de versiones | Ver `GUIA_GIT.md` (el repositorio debe mostrar commits y ramas de cada integrante) |
| 2.4.1 Dos o más recursos del dispositivo | **Cámara** (foto de evidencia con FileProvider, sin permisos de almacenamiento) y **ubicación GPS** (permiso en tiempo de ejecución, manejo de rechazo), además de **notificaciones**. Se guardan en la acción (Room) y se ven en Detalle y Bitácora, con botón "Ver en mapa" |

### Evaluación parcial 3 (IE 3.x)
| IE | Dónde se cumple |
|---|---|
| 3.1.1 Funcionamiento completo app ↔ microservicios | Flujo Puntos → detalle → Bitácora con datos de `ms-mediciones` y `ms-acciones`; clima de Open-Meteo; notificaciones; modo sin conexión con la nube tachada |
| 3.1.2 Estructura de los microservicios | `microservicios/ms-mediciones` (entidades `Punto` y `Medicion`), `microservicios/ms-acciones` (entidad `Accion`) y `microservicios/ms-usuarios` (entidad `Usuario`): controladores REST, repositorios JPA, validación con `@Valid`, H2 en archivo. Ver `microservicios/README.md` |
| 3.1.3 Modificación en tiempo real | Reglas en `model/Models.kt` (`Rangos`, `Sesion`), `validation/Validadores.kt`, endpoints en los controladores y datos en la consola H2 (`/h2-console`) |
| 3.2.1 / 3.2.2 Pruebas unitarias | Sección *Pruebas unitarias*: 98 pruebas y reporte JaCoCo |
| 3.3.1 APK firmado | Sección *APK firmado*: `app/keystore.jks`, `keystore.properties` y `app/release/app-release.apk` |
| 3.3.2 Participación en GitHub y Trello | Historial de commits, ramas y Pull Requests del repositorio; tablero de Trello del equipo |

Notas: la clave se valida por formato en la app (mínimo 6 caracteres y un número) y se verifica contra `ms-usuarios`. La foto y la ubicación son opcionales al registrar o editar una acción. Para ejecutar las pruebas unitarias: `.\gradlew.bat testDebugUnitTest` (Windows) o `./gradlew testDebugUnitTest`.
