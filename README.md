# Medición de Cloro en Línea · DSY1105 (Caso 2)

MVP Android (Kotlin + Jetpack Compose) para consultar niveles de cloro libre por granja y punto de medición.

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
└── ui/
    ├── theme/  components/  navigation/  screens/  viewmodel/
```

## Requisitos del caso
| Requisito | Implementación |
|---|---|
| Navegación | Navigation Compose + `AppRoutes`; Drawer lateral, barra inferior y TopAppBar |
| Gestión de estado | ViewModels con StateFlow (`MainViewModel`, `LoginViewModel`, `AccionViewModel`) |
| Persistencia local | Room/SQLite con CRUD de acciones (datos) + DataStore (sesión y preferencia "solo fuera de rango") |
| Microservicios propios | Retrofit contra Spring Boot (`ms-mediciones`, `ms-acciones`); CRUD completo de acciones |
| API externa | Open-Meteo (clima) vía Retrofit, mostrada en la tarjeta de *Puntos* |
| Notificaciones | Notificación local al detectar valor fuera de rango; WorkManager cada 15 min |
| Conectividad intermitente | Siempre se muestra lo guardado en Room; banner animado "Sin conexión" |

## Dónde se aplica cada guía
- **Guía 9 – Diseño adaptable:** `MainActivity` calcula `WindowSizeClass`. Celular = lista + pantalla de detalle; tablet/plegable = lista y detalle lado a lado (`HomeScreen`); alertas en grilla adaptable (`AlertasScreen`); drawer permanente en pantallas expandidas.
- **Guía 10 – Navegación:** `ui/navigation/` (`AppRoutes`, `CloroApp`): NavHost, TopAppBar, NavigationBar, NavigationDrawer.
- **Guía 11 – Formularios:** `LoginScreen` (nombre, correo, clave con `PasswordVisualTransformation`, checkbox) y `AccionScreen`, con `UiState` + `Errores`, validación en tiempo real y `isError`/`supportingText`.
- **Guía 14 – CRUD con SQLite/Room:** tabla `acciones` (controles y acciones correctivas) con CRUD completo. Create: formulario desde el detalle de un punto. Read: *Bitácora de acciones* (Flow que actualiza la lista sola). Update: botón *Editar* (el mismo formulario en modo edición, conserva el id). Delete: botón *Eliminar* con confirmación. Flujo: Pantalla → `MainViewModel`/`AccionViewModel` → `ClorRepository` → `ClorDao` (`@Insert`, `@Query`, `@Update`, `@Delete`) → Room/SQLite. La base es un singleton (`ClorDb.getDatabase`). Permisos: el supervisor edita/elimina cualquier registro, el operario solo los suyos, la jefatura solo consulta.
- **Guía 12 – DataStore y animaciones:** `PreferenciasRepository`; `animateColorAsState`, `AnimatedVisibility` y `animateContentSize` en tarjetas, detalle y banner.

## Perfiles
- **Operario**: puntos y alertas; registra controles/acciones.
- **Supervisor**: lo anterior + resumen; puede marcar una desviación como resuelta.
- **Jefatura**: puntos, alertas, resumen e históricos (solo consulta).
La clave del formulario es solo de práctica (no se valida contra un servidor).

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
| Open-Meteo (externa) | `GET https://api.open-meteo.com/v1/forecast?latitude=..&longitude=..&current=temperature_2m,relative_humidity_2m` | Tarjeta de clima en *Puntos* |

Los microservicios están en la carpeta `microservicios/` (Spring Boot 3, Java 17, H2 en archivo o MySQL). Su README explica cómo ejecutarlos.

### Pasos para ejecutar
1. Levantar `ms-mediciones` y `ms-acciones` (puertos 8081 y 8082) desde IntelliJ.
2. **Emulador:** no requiere configuración; la app detecta que es un emulador y usa `10.0.2.2`.
3. **Teléfono físico:** conectar el teléfono a la misma red Wi‑Fi del PC y escribir la IP del PC en `local.properties` (archivo que no se sube a Git):
   `ms.host=192.168.1.50`. Luego volver a compilar la app. Si no conecta, permitir los puertos 8081 y 8082 en el firewall de Windows.
4. Ejecutar la app. Si los microservicios no responden, se muestra lo último guardado en Room y el banner "Sin conexión".

Las acciones se crean, editan y eliminan en el servidor; Room guarda una copia para consulta sin conexión.

## Cumplimiento de la rúbrica (IE)
| IE | Dónde se cumple |
|---|---|
| 2.1.1 Interfaz coherente y navegación | Material 3, Drawer + barra inferior + TopAppBar (`ui/navigation`), diseño adaptable a tablet |
| 2.1.2 Formularios con validación visual e íconos | `LoginScreen`, `AccionScreen` con `CampoValidado` (`ui/components/Campos.kt`): ícono inicial, ícono de error/válido, mensaje por campo, mostrar/ocultar clave |
| 2.2.1 Validación centralizada y desacoplada | `validation/Validadores.kt` (sin dependencias de Android ni de la UI) usado por `LoginViewModel` y `AccionViewModel`; pruebas en `src/test/.../ValidadoresTest.kt` |
| 2.2.2 Animaciones | Transiciones entre pantallas (`CloroApp`), colores animados por estado, banner y paneles con `AnimatedVisibility`, `animateContentSize` |
| 2.3.1 Modularidad y persistencia local | Paquetes `model / data / repository / ui / util / validation`; Room (v2 con migración) + DataStore |
| 2.3.2 Colaboración y control de versiones | Ver `GUIA_GIT.md` (el repositorio debe mostrar commits y ramas de cada integrante) |
| 2.4.1 Dos o más recursos del dispositivo | **Cámara** (foto de evidencia con FileProvider, sin permisos de almacenamiento) y **ubicación GPS** (permiso en tiempo de ejecución, manejo de rechazo), además de **notificaciones**. Se guardan en la acción (Room) y se ven en Detalle y Bitácora, con botón "Ver en mapa" |

Notas: la clave del login solo se valida por formato (mínimo 6 caracteres y un número). La foto y la ubicación son opcionales al registrar o editar una acción. Para ejecutar las pruebas unitarias: `./gradlew test`.
