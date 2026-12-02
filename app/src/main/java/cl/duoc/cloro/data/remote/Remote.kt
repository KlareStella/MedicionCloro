package cl.duoc.cloro.data.remote

import cl.duoc.cloro.model.AccionDto
import cl.duoc.cloro.model.ClimaRespuesta
import cl.duoc.cloro.model.MedicionDto
import cl.duoc.cloro.model.PuntoDto
import okhttp3.Interceptor
import okhttp3.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import java.io.IOException

/** Microservicio ms-mediciones (puerto 8081). */
interface ClorApi {
    @GET("puntos")
    suspend fun puntos(): List<PuntoDto>

    @GET("mediciones")
    suspend fun mediciones(@Query("horas") horas: Int): List<MedicionDto>
}

/** Microservicio ms-acciones (puerto 8082): CRUD de acciones correctivas. */
interface AccionesApi {
    @GET("acciones")
    suspend fun listar(): List<AccionDto>

    @POST("acciones")
    suspend fun crear(@Body accion: AccionDto): AccionDto

    @PUT("acciones/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body accion: AccionDto): AccionDto

    @DELETE("acciones/{id}")
    suspend fun eliminar(@Path("id") id: Long)
}

/** API externa pública Open-Meteo (sin API key). */
interface ClimaApi {
    @GET("v1/forecast")
    suspend fun actual(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") campos: String
    ): ClimaRespuesta
}

/** Permite demostrar el modo sin conexión con el botón de la nube tachada. */
object Simulador {
    @Volatile
    var sinConexion = false
}

class SinConexionInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        if (Simulador.sinConexion) throw IOException("Sin conexión (simulada)")
        return chain.proceed(chain.request())
    }
}
