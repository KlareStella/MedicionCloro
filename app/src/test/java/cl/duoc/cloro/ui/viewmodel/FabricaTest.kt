package cl.duoc.cloro.ui.viewmodel

import cl.duoc.cloro.repository.UsuariosRepository
import io.mockk.mockk
import org.junit.Assert.assertTrue
import org.junit.Test

class FabricaTest {
    @Test fun creaElViewModelConLaDependenciaIndicada() {
        val repo = mockk<UsuariosRepository>()
        val vm = Fabrica { LoginViewModel(repo) }.create(LoginViewModel::class.java)
        assertTrue(vm is LoginViewModel)
    }
}
