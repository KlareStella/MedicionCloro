package cl.duoc.cloro.ui.viewmodel

import cl.duoc.cloro.model.AccionEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AccionViewModelTest {

    private lateinit var vm: AccionViewModel

    @Before fun setUp() { vm = AccionViewModel() }

    @Test fun descripcionCortaGeneraError() {
        vm.onDescripcion("corta")
        assertNotNull(vm.errores.value.descripcion)
    }

    @Test fun descripcionValidaNoTieneError() {
        vm.onDescripcion("Se ajustó la dosificación del clorador")
        assertNull(vm.errores.value.descripcion)
    }

    @Test fun descripcionQueSuperaElMaximoSeIgnora() {
        vm.onDescripcion("a".repeat(AccionViewModel.MAX_DESCRIPCION + 1))
        assertEquals("", vm.estado.value.descripcion)
    }

    @Test fun camposSimplesActualizanElEstado() {
        vm.onTipo("Recloración")
        vm.onResuelta(true)
        vm.onFoto("content://foto")
        vm.onUbicacion(-33.45, -70.66)
        val s = vm.estado.value
        assertEquals("Recloración", s.tipo)
        assertTrue(s.resuelta)
        assertEquals("content://foto", s.fotoUri)
        assertEquals(-33.45, s.latitud!!, 0.0)
        assertEquals(-70.66, s.longitud!!, 0.0)
    }

    @Test fun validarFormularioFallaConDescripcionVacia() {
        assertFalse(vm.validarFormulario())
        assertNotNull(vm.errores.value.descripcion)
    }

    @Test fun validarFormularioPasaConDescripcionValida() {
        vm.onDescripcion("Revisión completa del equipo")
        assertTrue(vm.validarFormulario())
    }

    @Test fun cargarCopiaLosDatosDeLaAccionYGuardaElOriginal() {
        val accion = AccionEntity(
            id = 5, puntoId = 2, tipo = "Revisión de equipo",
            descripcion = "Descripción existente", usuario = "luis", perfil = "OPERARIO",
            resuelta = true, timestamp = 100L, fotoUri = "uri", latitud = 1.0, longitud = 2.0
        )
        vm.cargar(accion)
        val s = vm.estado.value
        assertEquals("Revisión de equipo", s.tipo)
        assertEquals("Descripción existente", s.descripcion)
        assertTrue(s.resuelta)
        assertEquals("uri", s.fotoUri)
        assertSame(accion, vm.original)
        assertNull(vm.errores.value.descripcion)
    }
}