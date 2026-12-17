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
class RegistroViewModelTest {

    private val repo = mockk<UsuariosRepository>()
    private lateinit var vm: RegistroViewModel

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = RegistroViewModel(repo)
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    private fun llenarValido() {
        vm.onNombre("Ana Pérez")
        vm.onCorreo("ana@cloro.cl")
        vm.onClave("abc123")
        vm.onRepetir("abc123")
        vm.onTerminos(true)
    }

    @Test fun nombreCortoGeneraError() {
        vm.onNombre("Al")
        assertNotNull(vm.errores.value.nombre)
    }

    @Test fun correoInvalidoGeneraError() {
        vm.onCorreo("x")
        assertNotNull(vm.errores.value.correo)
    }

    @Test fun clavesDistintasGeneranErrorEnRepetir() {
        vm.onClave("abc123")
        vm.onRepetir("abc124")
        assertNotNull(vm.errores.value.repetir)
        vm.onRepetir("abc123")
        assertNull(vm.errores.value.repetir)
    }

    @Test fun cambiarLaClaveRevalidaLaRepeticion() {
        vm.onRepetir("abc123")
        vm.onClave("abc123")
        assertNull(vm.errores.value.repetir)
        vm.onClave("abc999")
        assertNotNull(vm.errores.value.repetir)
    }

    @Test fun rechazarTerminosGeneraError() {
        vm.onTerminos(false)
        assertNotNull(vm.errores.value.terminos)
        vm.onTerminos(true)
        assertNull(vm.errores.value.terminos)
    }

    @Test fun formularioVacioMarcaTodosLosErrores() {
        assertFalse(vm.validar())
        val e = vm.errores.value
        assertNotNull(e.nombre); assertNotNull(e.correo); assertNotNull(e.clave); assertNotNull(e.terminos)
    }

    @Test fun formularioCompletoEsValido() {
        llenarValido()
        assertTrue(vm.validar())
    }

    @Test fun registrarConDatosInvalidosNoLlamaAlServidor() {
        vm.registrar { }
        coVerify(exactly = 0) { repo.registrar(any(), any(), any()) }
    }

    @Test fun registrarExitosoEntregaLaSesion() {
        val sesion = Sesion("Ana Pérez", Perfil.OPERARIO, 5, "ana@cloro.cl")
        coEvery { repo.registrar("Ana Pérez", "ana@cloro.cl", "abc123") } returns Result.success(sesion)
        llenarValido()

        var recibida: Sesion? = null
        vm.registrar { recibida = it }

        assertEquals(sesion, recibida)
    }

    @Test fun correoDuplicadoMuestraElMensaje() {
        coEvery { repo.registrar(any(), any(), any()) } returns
            Result.failure(AuthException.CorreoDuplicado("Ya existe una cuenta con ese correo"))
        llenarValido()

        vm.registrar { }

        assertEquals("Ya existe una cuenta con ese correo", vm.mensaje.value)
    }
}
