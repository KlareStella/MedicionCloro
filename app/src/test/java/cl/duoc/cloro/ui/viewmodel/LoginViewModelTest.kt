package cl.duoc.cloro.ui.viewmodel

import cl.duoc.cloro.model.Perfil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LoginViewModelTest {

    private lateinit var vm: LoginViewModel

    @Before fun setUp() { vm = LoginViewModel() }

    @Test fun estadoInicialVacioYSinErrores() {
        assertEquals("", vm.estado.value.nombre)
        assertEquals(Perfil.OPERARIO, vm.estado.value.perfil)
        assertNull(vm.errores.value.nombre)
    }

    @Test fun nombreCortoGeneraError() {
        vm.onNombre("Al")
        assertEquals("Al", vm.estado.value.nombre)
        assertNotNull(vm.errores.value.nombre)
    }

    @Test fun corregirNombreLimpiaElError() {
        vm.onNombre("Al")
        vm.onNombre("Alexis")
        assertNull(vm.errores.value.nombre)
    }

    @Test fun correoInvalidoGeneraError() {
        vm.onCorreo("sin-arroba")
        assertNotNull(vm.errores.value.correo)
    }

    @Test fun claveSinNumeroGeneraError() {
        vm.onClave("abcdefg")
        assertNotNull(vm.errores.value.clave)
    }

    @Test fun rechazarTerminosGeneraError() {
        vm.onTerminos(false)
        assertNotNull(vm.errores.value.terminos)
        vm.onTerminos(true)
        assertNull(vm.errores.value.terminos)
    }

    @Test fun cambiarPerfilActualizaEstado() {
        vm.onPerfil(Perfil.SUPERVISOR)
        assertEquals(Perfil.SUPERVISOR, vm.estado.value.perfil)
    }

    @Test fun formularioVacioNoEsValidoYMarcaTodosLosErrores() {
        assertFalse(vm.validarFormulario())
        val e = vm.errores.value
        assertNotNull(e.nombre); assertNotNull(e.correo)
        assertNotNull(e.clave); assertNotNull(e.terminos)
    }

    @Test fun formularioCompletoEsValido() {
        vm.onNombre("Alexis")
        vm.onCorreo("alexis@cloro.cl")
        vm.onClave("abc123")
        vm.onTerminos(true)
        assertTrue(vm.validarFormulario())
    }
}