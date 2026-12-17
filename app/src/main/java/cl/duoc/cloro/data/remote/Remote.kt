package cl.duoc.cloro.data.remote

import cl.duoc.cloro.model.AccionDto
import cl.duoc.cloro.model.ClimaRespuesta
import cl.duoc.cloro.model.LoginRequest
import cl.duoc.cloro.model.MedicionDto
import cl.duoc.cloro.model.PerfilRequest
import cl.duoc.cloro.model.PuntoDto
import cl.duoc.cloro.model.RecuperacionDto
import cl.duoc.cloro.model.RecuperarRequest
import cl.duoc.cloro.model.RegistroRequest
import cl.duoc.cloro.model.RestablecerRequest
import cl.duoc.cloro.model.RolRequest
import cl.duoc.cloro.model.UsuarioDto
import okhttp3.Interceptor
import okhttp3.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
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

/** Microservicio ms-usuarios (puerto 8083): registro, login, recuperación, perfil y administración. */
interface UsuariosApi {
    @POST("usuarios/registro")
    suspend fun registro(@Body req: RegistroRequest): UsuarioDto

    @POST("usuarios/login")
    suspend fun login(@Body req: LoginRequest): UsuarioDto

    @POST("usuarios/recuperar")
    suspend fun recuperar(@Body req: RecuperarRequest): RecuperacionDto

    @POST("usuarios/restablecer")
    suspend fun restablecer(@Body req: RestablecerRequest): UsuarioDto

    @PUT("usuarios/{id}")
    suspend fun actualizarPerfil(@Path("id") id: Long, @Body req: PerfilRequest): UsuarioDto

    @GET("usuarios")
    suspend fun listar(@Header("X-Admin-Id") adminId: Long): List<UsuarioDto>

    @PUT("usuarios/{id}/rol")
    suspend fun cambiarRol(
        @Path("id") id: Long,
        @Header("X-Admin-Id") adminId: Long,
        @Body req: RolRequest
    ): UsuarioDto

    @DELETE("usuarios/{id}")
    suspend fun eliminar(@Path("id") id: Long, @Header("X-Admin-Id") adminId: Long)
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
