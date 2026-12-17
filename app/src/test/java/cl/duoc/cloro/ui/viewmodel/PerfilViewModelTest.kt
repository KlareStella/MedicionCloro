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
class PerfilViewModelTest {

    private val repo = mockk<UsuariosRepository>()
    private lateinit var vm: PerfilViewModel
    private val sesion = Sesion("Ana", Perfil.SUPERVISOR, 4, "ana@cloro.cl")

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = PerfilViewModel(repo)
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun cargarCopiaNombreYCorreoDeLaSesion() {
        vm.cargar(sesion)
        assertEquals("Ana", vm.estado.value.nombre)
        assertEquals("ana@cloro.cl", vm.estado.value.correo)
    }

    @Test fun cargarDeNuevoConLaMismaSesionNoPisaLaEdicion() {
        vm.cargar(sesion)
        vm.onNombre("Ana María")
        vm.cargar(sesion)
        assertEquals("Ana María", vm.estado.value.nombre)
    }

    @Test fun nombreCortoGeneraError() {
        vm.onNombre("A")
        assertNotNull(vm.errores.value.nombre)
    }

    @Test fun correoInvalidoGeneraError() {
        vm.onCorreo("x")
        assertNotNull(vm.errores.value.correo)
    }

    @Test fun nuevaClaveSinActualGeneraErrorEnLaActual() {
        vm.onNuevaClave("nueva1")
        assertNotNull(vm.errores.value.claveActual)
        vm.onClaveActual("vieja1")
        assertNull(vm.errores.value.claveActual)
    }

    @Test fun nuevaClaveVaciaNoGeneraErrores() {
        vm.onNuevaClave("")
        assertNull(vm.errores.value.nuevaClave)
        assertNull(vm.errores.value.claveActual)
    }

    @Test fun repetirDistintaGeneraError() {
        vm.onNuevaClave("nueva1")
        vm.onRepetir("otra22")
        assertNotNull(vm.errores.value.repetir)
    }

    @Test fun guardarInvalidoNoLlamaAlServidor() {
        vm.cargar(sesion)
        vm.onNombre("A")
        vm.guardar { }
        coVerify(exactly = 0) { repo.actualizarPerfil(any(), any(), any(), any(), any()) }
    }

    @Test fun guardarSoloNombreYCorreoEntregaLaSesionNueva() {
        vm.cargar(sesion)
        vm.onNombre("Ana María")
        val nueva = sesion.copy(usuario = "Ana María")
        coEvery { repo.actualizarPerfil(4, "Ana María", "ana@cloro.cl", "", "") } returns Result.success(nueva)

        var recibida: Sesion? = null
        vm.guardar { recibida = it }

        assertEquals(nueva, recibida)
    }

    @Test fun guardarConCambioDeClaveLimpiaLosCamposDeClave() {
        vm.cargar(sesion)
        vm.onClaveActual("vieja1")
        vm.onNuevaClave("nueva1")
        vm.onRepetir("nueva1")
        coEvery { repo.actualizarPerfil(4, "Ana", "ana@cloro.cl", "vieja1", "nueva1") } returns Result.success(sesion)

        vm.guardar { }

        assertEquals("", vm.estado.value.claveActual)
        assertEquals("", vm.estado.value.nuevaClave)
        assertEquals("", vm.estado.value.repetir)
    }

    @Test fun claveActualIncorrectaMuestraElMensaje() {
        vm.cargar(sesion)
        vm.onClaveActual("mala12")
        vm.onNuevaClave("nueva1")
        vm.onRepetir("nueva1")
        coEvery { repo.actualizarPerfil(any(), any(), any(), any(), any()) } returns
            Result.failure(AuthException.CredencialesInvalidas("La clave actual no es correcta"))

        var llamado = false
        vm.guardar { llamado = true }

        assertFalse(llamado)
        assertTrue(vm.mensaje.value == "La clave actual no es correcta")
    }
}
