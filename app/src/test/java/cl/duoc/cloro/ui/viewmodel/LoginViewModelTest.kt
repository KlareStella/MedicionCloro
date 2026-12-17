package cl.duoc.cloro.ui.viewmodel

import cl.duoc.cloro.model.AuthException
import cl.duoc.cloro.model.Perfil
import cl.duoc.cloro.model.Sesion
import cl.duoc.cloro.repository.UsuariosRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val repo = mockk<UsuariosRepository>()
    private lateinit var vm: LoginViewModel

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = LoginViewModel(repo)
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun estadoInicialVacioYSinErrores() {
        assertEquals("", vm.estado.value.correo)
        assertNull(vm.errores.value.correo)
        assertFalse(vm.cargando.value)
        assertNull(vm.mensaje.value)
    }

    @Test fun correoInvalidoGeneraError() {
        vm.onCorreo("sin-arroba")
        assertNotNull(vm.errores.value.correo)
    }

    @Test fun corregirElCorreoLimpiaElError() {
        vm.onCorreo("mal")
        vm.onCorreo("ana@cloro.cl")
        assertNull(vm.errores.value.correo)
    }

    @Test fun claveVaciaGeneraError() {
        vm.onClave("")
        assertNotNull(vm.errores.value.clave)
    }

    @Test fun formularioVacioNoEsValido() {
        assertFalse(vm.validar())
        assertNotNull(vm.errores.value.correo)
        assertNotNull(vm.errores.value.clave)
    }

    @Test fun ingresarConDatosInvalidosNoLlamaAlServidor() {
        vm.ingresar { }
        coVerify(exactly = 0) { repo.ingresar(any(), any()) }
    }

    @Test fun ingresarExitosoEntregaLaSesion() {
        val sesion = Sesion("Ana", Perfil.SUPERVISOR, 1, "ana@cloro.cl")
        coEvery { repo.ingresar("ana@cloro.cl", "abc123") } returns Result.success(sesion)
        vm.onCorreo("ana@cloro.cl")
        vm.onClave("abc123")

        var recibida: Sesion? = null
        vm.ingresar { recibida = it }

        assertEquals(sesion, recibida)
        assertFalse(vm.cargando.value)
        assertNull(vm.mensaje.value)
    }

    @Test fun ingresarConErrorMuestraElMensaje() {
        coEvery { repo.ingresar(any(), any()) } returns
            Result.failure(AuthException.CredencialesInvalidas("Correo o clave incorrectos"))
        vm.onCorreo("ana@cloro.cl")
        vm.onClave("mala")

        var llamado = false
        vm.ingresar { llamado = true }

        assertFalse(llamado)
        assertEquals("Correo o clave incorrectos", vm.mensaje.value)
        assertFalse(vm.cargando.value)
    }

    @Test fun mostrarMensajeNullLimpiaElMensaje() {
        vm.mostrarMensaje("algo")
        assertTrue(vm.mensaje.value != null)
        vm.mostrarMensaje(null)
        assertNull(vm.mensaje.value)
    }
}
