# Microservicios · Medición de Cloro (DSY1105)

Dos microservicios Spring Boot 3.3 (Java 17, Maven) con base de datos propia cada uno.

| Servicio | Puerto | Responsabilidad | BD (H2 en archivo) |
|---|---|---|---|
| `ms-mediciones` | 8081 | Puntos y mediciones de cloro (sensor simulado cada 5 min) | `./data/mediciones` |
| `ms-acciones` | 8082 | CRUD de acciones correctivas | `./data/acciones` |

## Cómo ejecutarlos
1. Abrir cada carpeta (`ms-mediciones`, `ms-acciones`) como proyecto Maven en IntelliJ.
2. Ejecutar `MsMedicionesApplication` y `MsAccionesApplication`.
   También por consola: `mvn spring-boot:run` dentro de cada carpeta.
3. Al primer arranque `ms-mediciones` carga 9 puntos y 24 h de mediciones.
4. Consola H2 (opcional): `http://localhost:8081/h2-console` o `:8082/h2-console`,
   JDBC URL `jdbc:h2:file:./data/mediciones` (o `acciones`), usuario `sa`, sin clave.

**Usar MySQL:** crear `cloro_mediciones` y `cloro_acciones`, poner la clave en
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

Los campos JSON coinciden con la app: `puntoId, tipo, descripcion, usuario, perfil, resuelta, timestamp, fotoUri, latitud, longitud`.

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
