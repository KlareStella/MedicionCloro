package cl.duoc.cloro.repository

import cl.duoc.cloro.data.remote.UsuariosApi
import cl.duoc.cloro.model.AuthException
import cl.duoc.cloro.model.LoginRequest
import cl.duoc.cloro.model.Perfil
import cl.duoc.cloro.model.PerfilRequest
import cl.duoc.cloro.model.RecuperacionDto
import cl.duoc.cloro.model.RecuperarRequest
import cl.duoc.cloro.model.RegistroRequest
import cl.duoc.cloro.model.RestablecerRequest
import cl.duoc.cloro.model.RolRequest
import cl.duoc.cloro.model.Sesion
import cl.duoc.cloro.model.UsuarioDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class UsuariosRepositoryTest {

    private val api = mockk<UsuariosApi>()
    private val repo = UsuariosRepository(api)

    private fun http(codigo: Int, cuerpo: String = "") =
        HttpException(Response.error<Any>(codigo, cuerpo.toResponseBody()))

    private val ana = UsuarioDto(1, "Ana", "ana@cloro.cl", "SUPERVISOR")

    @Test fun ingresarExitosoDevuelveLaSesion() = runTest {
        coEvery { api.login(LoginRequest("ana@cloro.cl", "abc123")) } returns ana
        val r = repo.ingresar(" ana@cloro.cl ", "abc123")
        assertEquals(Sesion("Ana", Perfil.SUPERVISOR, 1, "ana@cloro.cl"), r.getOrNull())
    }

    @Test fun credencialesIncorrectasUsanElMensajeDelServidor() = runTest {
        coEvery { api.login(any()) } throws http(401, """{"status":401,"error":"Correo o clave incorrectos"}""")
        val e = repo.ingresar("a@a.cl", "x").exceptionOrNull()
        assertTrue(e is AuthException.CredencialesInvalidas)
        assertEquals("Correo o clave incorrectos", e?.message)
    }

    @Test fun sinCuerpoJsonUsaElMensajePorDefecto() = runTest {
        coEvery { api.login(any()) } throws http(401)
        val e = repo.ingresar("a@a.cl", "x").exceptionOrNull()
        assertTrue(e is AuthException.CredencialesInvalidas)
        assertEquals("Correo o clave incorrectos", e?.message)
    }

    @Test fun registrarEnviaLosDatosSinEspacios() = runTest {
        coEvery { api.registro(RegistroRequest("Ana", "ana@cloro.cl", "abc123")) } returns ana
        val r = repo.registrar(" Ana ", " ana@cloro.cl ", "abc123")
        assertEquals(1L, r.getOrNull()?.id)
    }

    @Test fun correoRepetidoEsCorreoDuplicado() = runTest {
        coEvery { api.registro(any()) } throws http(409, """{"error":"Ya existe una cuenta con ese correo"}""")
        val e = repo.registrar("Ana", "ana@cloro.cl", "abc123").exceptionOrNull()
        assertTrue(e is AuthException.CorreoDuplicado)
    }

    @Test fun errorDeRedSeTraduceASinConexion() = runTest {
        coEvery { api.login(any()) } throws IOException("timeout")
        val e = repo.ingresar("a@a.cl", "x").exceptionOrNull()
        assertTrue(e is AuthException.SinConexion)
    }

    @Test fun solicitarCodigoDevuelveElCodigo() = runTest {
        coEvery { api.recuperar(RecuperarRequest("ana@cloro.cl")) } returns RecuperacionDto("ok", "654321")
        assertEquals("654321", repo.solicitarCodigo("ana@cloro.cl").getOrNull())
    }

    @Test fun solicitarCodigoDeCorreoInexistenteEsNoEncontrado() = runTest {
        coEvery { api.recuperar(any()) } throws http(404, """{"error":"No existe una cuenta con ese correo"}""")
        assertTrue(repo.solicitarCodigo("x@x.cl").exceptionOrNull() is AuthException.NoEncontrado)
    }

    @Test fun restablecerConCodigoMalo400EsDatosInvalidos() = runTest {
        coEvery { api.restablecer(any()) } throws http(400, """{"error":"El código es incorrecto o expiró"}""")
        val e = repo.restablecer("ana@cloro.cl", "000000", "abc123").exceptionOrNull()
        assertTrue(e is AuthException.DatosInvalidos)
        assertEquals("El código es incorrecto o expiró", e?.message)
    }

    @Test fun restablecerExitosoRetornaExito() = runTest {
        coEvery { api.restablecer(RestablecerRequest("ana@cloro.cl", "123456", "nueva1")) } returns ana
        assertTrue(repo.restablecer("ana@cloro.cl", " 123456 ", "nueva1").isSuccess)
    }

    @Test fun actualizarPerfilSinNuevaClaveNoEnviaClaves() = runTest {
        coEvery { api.actualizarPerfil(1, PerfilRequest("Ana", "ana@cloro.cl", null, null)) } returns ana
        val r = repo.actualizarPerfil(1, "Ana", "ana@cloro.cl", "ignorada", "")
        assertTrue(r.isSuccess)
        coVerify { api.actualizarPerfil(1, PerfilRequest("Ana", "ana@cloro.cl", null, null)) }
    }

    @Test fun actualizarPerfilConNuevaClaveEnviaAmbas() = runTest {
        coEvery { api.actualizarPerfil(1, PerfilRequest("Ana", "ana@cloro.cl", "vieja1", "nueva1")) } returns ana
        assertTrue(repo.actualizarPerfil(1, "Ana", "ana@cloro.cl", "vieja1", "nueva1").isSuccess)
    }

    @Test fun listarSinPermisoEsSinPermiso() = runTest {
        coEvery { api.listar(9) } throws http(403, """{"error":"Solo un administrador puede realizar esta acción"}""")
        assertTrue(repo.usuarios(9).exceptionOrNull() is AuthException.SinPermiso)
    }

    @Test fun cambiarRolEnviaElNombreDelPerfil() = runTest {
        coEvery { api.cambiarRol(2, 1, RolRequest("JEFATURA")) } returns UsuarioDto(2, "Luis", "l@c.cl", "JEFATURA")
        assertEquals("JEFATURA", repo.cambiarRol(2, 1, Perfil.JEFATURA).getOrNull()?.perfil)
    }

    @Test fun eliminarExitosoRetornaExito() = runTest {
        coEvery { api.eliminar(2, 1) } returns Unit
        assertTrue(repo.eliminar(2, 1).isSuccess)
    }

    @Test fun errorDelServidorEsErrorServidor() = runTest {
        coEvery { api.listar(any()) } throws http(500)
        assertTrue(repo.usuarios(1).exceptionOrNull() is AuthException.ErrorServidor)
    }
}
