# Microservicios · Medición de Cloro (DSY1105)

Tres microservicios Spring Boot 3.3 (Java 17, Maven) con base de datos propia cada uno.

| Servicio | Puerto | Responsabilidad | BD (H2 en archivo) |
|---|---|---|---|
| `ms-mediciones` | 8081 | Puntos y mediciones de cloro (sensor simulado cada 5 min) | `./data/mediciones` |
| `ms-acciones` | 8082 | CRUD de acciones correctivas | `./data/acciones` |
| `ms-usuarios` | 8083 | Registro, login, recuperación de clave, perfil y roles | `./data/usuarios` |

## Cómo ejecutarlos
1. Abrir cada carpeta (`ms-mediciones`, `ms-acciones`, `ms-usuarios`) como proyecto Maven en IntelliJ.
2. Ejecutar `MsMedicionesApplication`, `MsAccionesApplication` y `MsUsuariosApplication`.
   También por consola: `mvn spring-boot:run` dentro de cada carpeta.
3. Al primer arranque `ms-mediciones` carga 9 puntos y 24 h de mediciones.
4. Consola H2 (opcional): `http://localhost:8081/h2-console` (`:8082`, `:8083`),
   JDBC URL `jdbc:h2:file:./data/mediciones` (o `acciones`, `usuarios`), usuario `sa`, sin clave.

**Usar MySQL:** crear `cloro_mediciones`, `cloro_acciones` y `cloro_usuarios`, poner la clave en
`application-mysql.properties` y ejecutar con `--spring.profiles.active=mysql`.

## Endpoints

### ms-mediciones (`:8081`)
| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/puntos` | Lista de puntos |
| GET | `/api/puntos/{id}` | Un punto (404 si no existe) |
| GET | `/api/mediciones?horas=24&puntoId=` | Mediciones recientes (filtros opcionales) |
| POST | `/api/mediciones` | Registra una medición (201 / 404 / 409 / 400) |

### ms-acciones (`:8082`)
| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/acciones?puntoId=` | Lista (filtro opcional por punto) |
| GET | `/api/acciones/{id}` | Una acción |
| POST | `/api/acciones` | Crea (201) |
| PUT | `/api/acciones/{id}` | Actualiza |
| DELETE | `/api/acciones/{id}` | Elimina (204) |

### ms-usuarios (`:8083`)
| Método | Ruta | Descripción | Respuestas |
|---|---|---|---|
| POST | `/api/usuarios/registro` | `{nombre, correo, clave}` → crea un Operario | 201 / 400 / 409 |
| POST | `/api/usuarios/login` | `{correo, clave}` | 200 / 401 |
| POST | `/api/usuarios/recuperar` | `{correo}` → devuelve un código de 6 dígitos (demo, vigente 10 min) | 200 / 404 |
| POST | `/api/usuarios/restablecer` | `{correo, codigo, nuevaClave}` | 200 / 400 / 404 |
| GET | `/api/usuarios/{id}` | Un usuario | 200 / 404 |
| PUT | `/api/usuarios/{id}` | Editar perfil `{nombre, correo, claveActual?, nuevaClave?}` | 200 / 400 / 401 / 409 |
| GET | `/api/usuarios` | Lista (header `X-Admin-Id` de un administrador) | 200 / 403 |
| PUT | `/api/usuarios/{id}/rol` | `{perfil}` (header `X-Admin-Id`) | 200 / 400 / 403 / 404 |
| DELETE | `/api/usuarios/{id}` | Elimina (header `X-Admin-Id`) | 204 / 400 / 403 / 404 |

Las claves se guardan con PBKDF2-HMAC-SHA256 y sal aleatoria. Al primer arranque se crean 4 usuarios de demostración (uno por rol); ver el README principal.

Los campos JSON de acciones coinciden con la app: `puntoId, tipo, descripcion, usuario, perfil, resuelta, timestamp, fotoUri, latitud, longitud`.

## Prueba rápida
```bash
curl http://localhost:8081/api/puntos
curl -X POST http://localhost:8082/api/acciones -H "Content-Type: application/json" \
  -d '{"puntoId":2,"tipo":"Correctiva","descripcion":"Se ajustó la dosificación","usuario":"ana","perfil":"OPERARIO","resuelta":false,"timestamp":1764600000000}'
curl http://localhost:8082/api/acciones
```

## Desde la app Android
- Emulador: `http://10.0.2.2:8081/api/` y `http://10.0.2.2:8082/api/`. Celular físico: la IP del PC en la misma red.
- Como es HTTP (no HTTPS), la app necesita `android:usesCleartextTraffic="true"` en el `AndroidManifest.xml`.
