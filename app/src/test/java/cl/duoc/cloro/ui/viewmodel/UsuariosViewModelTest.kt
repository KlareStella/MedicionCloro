package cl.duoc.cloro.ui.viewmodel

import cl.duoc.cloro.model.AuthException
import cl.duoc.cloro.model.Perfil
import cl.duoc.cloro.model.UsuarioDto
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UsuariosViewModelTest {

    private val repo = mockk<UsuariosRepository>()
    private lateinit var vm: UsuariosViewModel

    private val admin = UsuarioDto(1, "Admin", "admin@cloro.cl", "ADMINISTRADOR")
    private val luis = UsuarioDto(2, "Luis", "luis@cloro.cl", "OPERARIO")

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = UsuariosViewModel(repo)
        coEvery { repo.usuarios(1) } returns Result.success(listOf(admin, luis))
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    @Test fun iniciarCargaLaListaConElIdDelAdministrador() {
        vm.iniciar(1)
        assertEquals(listOf(admin, luis), vm.usuarios.value)
        coVerify { repo.usuarios(1) }
    }

    @Test fun cambiarRolReemplazaElUsuarioEnLaLista() {
        vm.iniciar(1)
        coEvery { repo.cambiarRol(2, 1, Perfil.SUPERVISOR) } returns Result.success(luis.copy(perfil = "SUPERVISOR"))

        vm.cambiarRol(2, Perfil.SUPERVISOR)

        assertEquals("SUPERVISOR", vm.usuarios.value.first { it.id == 2L }.perfil)
        assertEquals(2, vm.usuarios.value.size)
    }

    @Test fun eliminarQuitaAlUsuarioDeLaLista() {
        vm.iniciar(1)
        coEvery { repo.eliminar(2, 1) } returns Result.success(Unit)

        vm.eliminar(2)

        assertEquals(listOf(admin), vm.usuarios.value)
    }

    @Test fun sinPermisoMuestraElMensajeYNoCambiaLaLista() {
        coEvery { repo.usuarios(9) } returns Result.failure(AuthException.SinPermiso("Solo un administrador puede realizar esta acción"))

        vm.iniciar(9)

        assertTrue(vm.usuarios.value.isEmpty())
        assertEquals("Solo un administrador puede realizar esta acción", vm.mensaje.value)
    }
}
