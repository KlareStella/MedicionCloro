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
