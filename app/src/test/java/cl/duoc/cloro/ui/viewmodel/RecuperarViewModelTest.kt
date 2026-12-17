package cl.duoc.cloro.ui.viewmodel

import cl.duoc.cloro.model.AuthException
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
class RecuperarViewModelTest {

    private val repo = mockk<UsuariosRepository>()
    private lateinit var vm: RecuperarViewModel

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        vm = RecuperarViewModel(repo)
    }

    @After fun tearDown() { Dispatchers.resetMain() }

    private fun llegarAlPaso2() {
        coEvery { repo.solicitarCodigo("ana@cloro.cl") } returns Result.success("123456")
        vm.onCorreo("ana@cloro.cl")
        vm.solicitarCodigo()
    }

    @Test fun empiezaEnElPaso1() {
        assertEquals(1, vm.paso.value)
        assertNull(vm.codigoDemo.value)
    }

    @Test fun correoInvalidoNoSolicitaCodigo() {
        vm.onCorreo("malo")
        vm.solicitarCodigo()
        assertEquals(1, vm.paso.value)
        assertNotNull(vm.errores.value.correo)
        coVerify(exactly = 0) { repo.solicitarCodigo(any()) }
    }

    @Test fun solicitarCodigoAvanzaAlPaso2YGuardaElCodigo() {
        llegarAlPaso2()
        assertEquals(2, vm.paso.value)
        assertEquals("123456", vm.codigoDemo.value)
    }

    @Test fun correoInexistenteMuestraElErrorYSeQuedaEnPaso1() {
        coEvery { repo.solicitarCodigo(any()) } returns
            Result.failure(AuthException.NoEncontrado("No existe una cuenta con ese correo"))
        vm.onCorreo("x@x.cl")
        vm.solicitarCodigo()
        assertEquals(1, vm.paso.value)
        assertEquals("No existe una cuenta con ese correo", vm.mensaje.value)
    }

    @Test fun restablecerEnPaso1NoHaceNada() {
        vm.restablecer { }
        coVerify(exactly = 0) { repo.restablecer(any(), any(), any()) }
    }

    @Test fun enPaso2ValidaCodigoYClaves() {
        llegarAlPaso2()
        assertFalse(vm.validar())
        val e = vm.errores.value
        assertNotNull(e.codigo); assertNotNull(e.nuevaClave)
    }

    @Test fun clavesDistintasGeneranErrorEnRepetir() {
        vm.onNuevaClave("abc123")
        vm.onRepetir("otra12")
        assertNotNull(vm.errores.value.repetir)
        vm.onRepetir("abc123")
        assertNull(vm.errores.value.repetir)
    }

    @Test fun codigoInvalidoGeneraError() {
        vm.onCodigo("12")
        assertNotNull(vm.errores.value.codigo)
        vm.onCodigo("123456")
        assertNull(vm.errores.value.codigo)
    }

    @Test fun restablecerExitosoLlamaAlCallback() {
        llegarAlPaso2()
        coEvery { repo.restablecer("ana@cloro.cl", "123456", "nueva1") } returns Result.success(Unit)
        vm.onCodigo("123456")
        vm.onNuevaClave("nueva1")
        vm.onRepetir("nueva1")

        var listo = false
        vm.restablecer { listo = true }

        assertTrue(listo)
    }

    @Test fun codigoIncorrectoMuestraElMensaje() {
        llegarAlPaso2()
        coEvery { repo.restablecer(any(), any(), any()) } returns
            Result.failure(AuthException.DatosInvalidos("El código es incorrecto o expiró"))
        vm.onCodigo("000000")
        vm.onNuevaClave("nueva1")
        vm.onRepetir("nueva1")

        var listo = false
        vm.restablecer { listo = true }

        assertFalse(listo)
        assertEquals("El código es incorrecto o expiró", vm.mensaje.value)
    }
}
