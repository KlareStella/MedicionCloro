package cl.duoc.cloro.model

import com.google.gson.annotations.SerializedName

// ---- ms-mediciones ----
data class PuntoDto(val id: Int, val granja: String, val galpon: String, val nombre: String)
data class MedicionDto(val puntoId: Int, val nivel: Double, val timestamp: Long)

// ---- ms-acciones ----
data class AccionDto(
    val id: Long? = null,
    val puntoId: Int,
    val tipo: String,
    val descripcion: String,
    val usuario: String,
    val perfil: String,
    val resuelta: Boolean,
    val timestamp: Long,
    val fotoUri: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null
)

/** Al crear no se envía el id: lo genera la base del microservicio. */
fun AccionEntity.toDto(incluirId: Boolean = true) = AccionDto(
    id = if (incluirId) id else null,
    puntoId = puntoId,
    tipo = tipo,
    descripcion = descripcion,
    usuario = usuario,
    perfil = perfil,
    resuelta = resuelta,
    timestamp = timestamp,
    fotoUri = fotoUri,
    latitud = latitud,
    longitud = longitud
)

fun AccionDto.toEntity() = AccionEntity(
    id = id ?: 0,
    puntoId = puntoId,
    tipo = tipo,
    descripcion = descripcion,
    usuario = usuario,
    perfil = perfil,
    resuelta = resuelta,
    timestamp = timestamp,
    fotoUri = fotoUri,
    latitud = latitud,
    longitud = longitud
)

// ---- API externa (Open-Meteo) ----
data class ClimaRespuesta(val current: ClimaActual?)

data class ClimaActual(
    @SerializedName("temperature_2m") val temperatura: Double?,
    @SerializedName("relative_humidity_2m") val humedad: Double?
)

// ---- ms-usuarios ----
data class UsuarioDto(val id: Long, val nombre: String, val correo: String, val perfil: String)
data class RegistroRequest(val nombre: String, val correo: String, val clave: String)
data class LoginRequest(val correo: String, val clave: String)
data class RecuperarRequest(val correo: String)
data class RestablecerRequest(val correo: String, val codigo: String, val nuevaClave: String)
data class PerfilRequest(
    val nombre: String,
    val correo: String,
    val claveActual: String? = null,
    val nuevaClave: String? = null
)
data class RolRequest(val perfil: String)
data class RecuperacionDto(val mensaje: String, val codigo: String)

/** Un perfil desconocido se trata como el de menos privilegios. */
fun UsuarioDto.perfilEnum(): Perfil = Perfil.entries.firstOrNull { it.name == perfil } ?: Perfil.OPERARIO

fun UsuarioDto.toSesion() = Sesion(usuario = nombre, perfil = perfilEnum(), id = id, correo = correo)
