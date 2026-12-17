package cl.duoc.cloro.repository

import cl.duoc.cloro.data.remote.UsuariosApi
import cl.duoc.cloro.model.AuthException
import cl.duoc.cloro.model.LoginRequest
import cl.duoc.cloro.model.PerfilRequest
import cl.duoc.cloro.model.Perfil
import cl.duoc.cloro.model.RecuperarRequest
import cl.duoc.cloro.model.RegistroRequest
import cl.duoc.cloro.model.RestablecerRequest
import cl.duoc.cloro.model.RolRequest
import cl.duoc.cloro.model.Sesion
import cl.duoc.cloro.model.UsuarioDto
import cl.duoc.cloro.model.toSesion
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException
import java.io.IOException

/**
 * Acceso a ms-usuarios. Todas las operaciones devuelven Result y, si fallan,
 * con una [AuthException] cuyo mensaje ya es legible para el usuario.
 */
class UsuariosRepository(private val api: UsuariosApi) {

    suspend fun registrar(nombre: String, correo: String, clave: String): Result<Sesion> =
        llamar { api.registro(RegistroRequest(nombre.trim(), correo.trim(), clave)).toSesion() }

    suspend fun ingresar(correo: String, clave: String): Result<Sesion> =
        llamar { api.login(LoginRequest(correo.trim(), clave)).toSesion() }

    /** Devuelve el código de recuperación (en producción llegaría por correo). */
    suspend fun solicitarCodigo(correo: String): Result<String> =
        llamar { api.recuperar(RecuperarRequest(correo.trim())).codigo }

    suspend fun restablecer(correo: String, codigo: String, nuevaClave: String): Result<Unit> =
        llamar { api.restablecer(RestablecerRequest(correo.trim(), codigo.trim(), nuevaClave)); Unit }

    suspend fun actualizarPerfil(
        id: Long,
        nombre: String,
        correo: String,
        claveActual: String?,
        nuevaClave: String?
    ): Result<Sesion> = llamar {
        val cambiaClave = !nuevaClave.isNullOrBlank()
        api.actualizarPerfil(
            id,
            PerfilRequest(
                nombre = nombre.trim(),
                correo = correo.trim(),
                claveActual = if (cambiaClave) claveActual else null,
                nuevaClave = if (cambiaClave) nuevaClave else null
            )
        ).toSesion()
    }

    // ---- administración ----

    suspend fun usuarios(adminId: Long): Result<List<UsuarioDto>> = llamar { api.listar(adminId) }

    suspend fun cambiarRol(id: Long, adminId: Long, perfil: Perfil): Result<UsuarioDto> =
        llamar { api.cambiarRol(id, adminId, RolRequest(perfil.name)) }

    suspend fun eliminar(id: Long, adminId: Long): Result<Unit> =
        llamar { api.eliminar(id, adminId) }

    // ---- manejo de errores ----

    private suspend fun <T> llamar(bloque: suspend () -> T): Result<T> = withContext(Dispatchers.IO) {
        try {
            Result.success(bloque())
        } catch (e: HttpException) {
            Result.failure(traducir(e))
        } catch (e: IOException) {
            Result.failure(AuthException.SinConexion(e))
        }
    }

    internal fun traducir(e: HttpException): AuthException {
        val detalle = mensajeDelServidor(e)
        return when (e.code()) {
            401 -> AuthException.CredencialesInvalidas(detalle ?: "Correo o clave incorrectos")
            403 -> AuthException.SinPermiso(detalle ?: "No tienes permisos para esta acción")
            404 -> AuthException.NoEncontrado(detalle ?: "No se encontró el recurso")
            409 -> AuthException.CorreoDuplicado(detalle ?: "Ya existe una cuenta con ese correo")
            400 -> AuthException.DatosInvalidos(detalle ?: "Los datos enviados no son válidos")
            else -> AuthException.ErrorServidor(detalle ?: "El servidor respondió con error (${e.code()})", e)
        }
    }

    /** ms-usuarios responde los errores como {"status":..., "error":"mensaje"}. */
    private fun mensajeDelServidor(e: HttpException): String? {
        val cuerpo = e.response()?.errorBody()?.string()
        return runCatching { JsonParser.parseString(cuerpo).asJsonObject.get("error").asString }.getOrNull()
    }
}
