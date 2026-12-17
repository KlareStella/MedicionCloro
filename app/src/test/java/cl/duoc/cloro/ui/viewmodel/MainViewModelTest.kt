package cl.duoc.cloro.ui.viewmodel

import cl.duoc.cloro.ClorApp
import cl.duoc.cloro.data.remote.Simulador
import cl.duoc.cloro.model.AccionEntity
import cl.duoc.cloro.model.AlertaEntity
import cl.duoc.cloro.model.ClimaActual
import cl.duoc.cloro.model.Estado
import cl.duoc.cloro.model.MedicionEntity
import cl.duoc.cloro.model.Perfil
import cl.duoc.cloro.model.PuntoEntity
import cl.duoc.cloro.model.Sesion
import cl.duoc.cloro.notif.Notificador
import cl.duoc.cloro.repository.ClimaRepository
import cl.duoc.cloro.repository.ClorRepository
import cl.duoc.cloro.repository.PreferenciasRepository
import cl.duoc.cloro.util.Evidencias
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.slot
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val app = mockk<ClorApp>(relaxed = true)
    private val repo = mockk<ClorRepository>()
    private val climaRepo = mockk<ClimaRepository>()
    private val prefs = mockk<PreferenciasRepository>(relaxed = true)

    @Before fun setUp() {
        // viewModelScope usa Dispatchers.Main: lo reemplazamos por uno de pruebas
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { app.repo } returns repo
        every { app.climaRepo } returns climaRepo
        every { app.preferencias } returns prefs

        every { repo.puntos } returns flowOf(emptyList())
        every { repo.ultimas } returns flowOf(emptyList())
        every { repo.alertas } returns flowOf(emptyList())
        every { repo.ultimasAcciones } returns flowOf(emptyList())
        every { repo.todasAcciones } returns flowOf(emptyList())
        coEvery { repo.refrescar() } returns Result.success(emptyList())

        coEvery { climaRepo.actual() } returns Result.success(ClimaActual(25.0, 60.0))

        every { prefs.sesion } returns flowOf(null)
        every { prefs.soloProblemas } returns flowOf(false)

        // Notificaciones y archivos dependen de Android: se simulan
        mockkObject(Notificador, Evidencias)
        coEvery { Notificador.notificarNuevas(any(), any(), any()) } just Runs
        every { Evidencias.borrar(any(), any()) } just Runs

        Simulador.sinConexion = false
    }

    @After fun tearDown() {
        Simulador.sinConexion = false
        unmockkAll()
        Dispatchers.resetMain()
    }

    // ---------- helpers ----------

    private fun crearVm(sesionGuardada: Sesion? = null): MainViewModel {
        every { prefs.sesion } returns flowOf(sesionGuardada)
        return MainViewModel(app)
    }

    private fun TestScope.recolectarMensajes(vm: MainViewModel): List<String> {
        val lista = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            vm.mensajes.collect { lista += it }
        }
        return lista
    }

    private fun accion(fotoUri: String? = null) = AccionEntity(
        id = 5, puntoId = 1, tipo = "Control de cloro", descripcion = "Descripción de prueba",
        usuario = "ana", perfil = "OPERARIO", resuelta = false, timestamp = 0L, fotoUri = fotoUri
    )

    private val datos = AccionUiState(
        tipo = "Recloración", descripcion = "  Se recloró el estanque  ", resuelta = true,
        fotoUri = "content://foto", latitud = 1.0, longitud = 2.0
    )

    private fun httpError(codigo: Int) =
        HttpException(Response.error<Any>(codigo, "".toResponseBody(null)))

    // ---------- sesión ----------

    @Test fun sinSesionGuardadaQuedaListoYNoRefresca() {
        val vm = crearVm(null)

        assertNull(vm.sesion.value)
        assertTrue(vm.sesionLista.value)
        coVerify(exactly = 0) { repo.refrescar() }
    }

    @Test fun conSesionGuardadaLaRestauraYRefresca() {
        val guardada = Sesion("ana", Perfil.SUPERVISOR)
        val vm = crearVm(guardada)

        assertEquals(guardada, vm.sesion.value)
        assertTrue(vm.sesionLista.value)
        coVerify(exactly = 1) { repo.refrescar() }
    }

    @Test fun iniciarSesionLaGuardaYRefresca() {
        val vm = crearVm()

        vm.iniciarSesion(Sesion("luis", Perfil.OPERARIO))

        assertEquals(Sesion("luis", Perfil.OPERARIO), vm.sesion.value)
        coVerify(exactly = 1) { prefs.guardarSesion(Sesion("luis", Perfil.OPERARIO)) }
        coVerify(exactly = 1) { repo.refrescar() }
    }

    @Test fun cerrarSesionLimpiaElEstadoYLasPreferencias() {
        val vm = crearVm(Sesion("ana", Perfil.OPERARIO))

        vm.cerrarSesion()

        assertNull(vm.sesion.value)
        coVerify(exactly = 1) { prefs.cerrarSesion() }
    }

    @Test fun cambiarSoloProblemasLoGuardaEnPreferencias() {
        val vm = crearVm()
        vm.cambiarSoloProblemas(true)
        coVerify(exactly = 1) { prefs.guardarSoloProblemas(true) }
    }

    // ---------- refrescar ----------

    @Test fun refrescarExitosoNotificaLasAlertasNuevas() {
        val nuevas = listOf(AlertaEntity(id = 1, puntoId = 1, nivel = 2.5, estado = "CRITICO", timestamp = 1L))
        coEvery { repo.refrescar() } returns Result.success(nuevas)
        val vm = crearVm()

        vm.refrescar()

        assertFalse(vm.sinConexion.value)
        assertFalse(vm.cargando.value)
        coVerify(exactly = 1) { Notificador.notificarNuevas(any(), repo, nuevas) }
    }

    @Test fun refrescarFallidoMarcaSinConexionYAvisa() = runTest {
        coEvery { repo.refrescar() } returns Result.failure(IOException("sin red"))
        val vm = crearVm()
        val mensajes = recolectarMensajes(vm)

        vm.refrescar()

        assertTrue(vm.sinConexion.value)
        assertFalse(vm.cargando.value)
        assertEquals(listOf("Sin conexión: mostrando los últimos datos guardados"), mensajes)
    }

    @Test fun refrescarCargaElClimaDeLaApiExterna() {
        val vm = crearVm()
        vm.refrescar()
        assertEquals(25.0, vm.clima.value!!.temperatura!!, 0.0)
    }

    @Test fun siFallaLaApiDeClimaLosDemasDatosSiguenFuncionando() {
        coEvery { climaRepo.actual() } returns Result.failure(IOException("sin red"))
        val vm = crearVm()

        vm.refrescar()

        assertNull(vm.clima.value)
        assertFalse(vm.sinConexion.value)
    }

    @Test fun alternarSimulacionCambiaElModoYRefresca() {
        val vm = crearVm()

        vm.alternarSimulacionSinConexion()
        assertTrue(Simulador.sinConexion)
        assertTrue(vm.simulaOffline.value)

        vm.alternarSimulacionSinConexion()
        assertFalse(Simulador.sinConexion)
        assertFalse(vm.simulaOffline.value)

        coVerify(exactly = 2) { repo.refrescar() }
    }

    // ---------- flujos combinados ----------

    @Test fun puntosSeCombinanConSuUltimaMedicion() = runTest {
        every { repo.puntos } returns flowOf(
            listOf(PuntoEntity(1, "Granja A", "Galpón 1", "PM-01"), PuntoEntity(2, "Granja A", "Galpón 2", "PM-02"))
        )
        every { repo.ultimas } returns flowOf(listOf(MedicionEntity(puntoId = 1, nivel = 2.5, timestamp = 1L)))
        val vm = crearVm()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.puntos.collect { } }

        val lista = vm.puntos.value

        assertEquals(2, lista.size)
        assertEquals(Estado.CRITICO, lista[0].estado)
        assertNull(lista[1].ultima)
    }

    // ---------- registrar acción ----------

    @Test fun registrarAccionSinSesionNoHaceNada() {
        val vm = crearVm()
        var llamado = false

        vm.registrarAccion(1, datos) { llamado = true }

        assertFalse(llamado)
        coVerify(exactly = 0) { repo.registrarAccion(any()) }
    }

    @Test fun registrarAccionArmaLaEntidadConLosDatosDeLaSesion() = runTest {
        val enviada = slot<AccionEntity>()
        coEvery { repo.registrarAccion(capture(enviada)) } returns Result.success(Unit)
        val vm = crearVm()
        vm.iniciarSesion("ana", Perfil.SUPERVISOR)
        val mensajes = recolectarMensajes(vm)
        var llamado = false

        vm.registrarAccion(3, datos) { llamado = true }

        assertTrue(llamado)
        with(enviada.captured) {
            assertEquals(3, puntoId)
            assertEquals("ana", usuario)
            assertEquals("SUPERVISOR", perfil)
            assertEquals("Se recloró el estanque", descripcion)
            assertEquals("Recloración", tipo)
            assertTrue(resuelta)
            assertEquals("content://foto", fotoUri)
        }
        assertEquals(listOf("Acción registrada"), mensajes)
    }

    @Test fun registrarAccionConServidorCaidoMuestraErrorDeConexion() = runTest {
        coEvery { repo.registrarAccion(any()) } returns Result.failure(IOException("sin red"))
        val vm = crearVm()
        vm.iniciarSesion("ana", Perfil.OPERARIO)
        val mensajes = recolectarMensajes(vm)
        var llamado = false

        vm.registrarAccion(1, datos) { llamado = true }

        assertFalse(llamado)
        assertEquals(
            listOf("No se pudo conectar con el servidor. Revisa la conexión e intenta de nuevo"),
            mensajes
        )
    }

    @Test fun registrarAccionRechazadaPorElServidorMuestraElCodigo() = runTest {
        coEvery { repo.registrarAccion(any()) } returns Result.failure(httpError(500))
        val vm = crearVm()
        vm.iniciarSesion("ana", Perfil.OPERARIO)
        val mensajes = recolectarMensajes(vm)

        vm.registrarAccion(1, datos) { }

        assertEquals(listOf("El servidor rechazó la operación (500)"), mensajes)
    }

    // ---------- actualizar acción ----------

    @Test fun actualizarAccionAplicaLosCambiosYConfirma() = runTest {
        val enviada = slot<AccionEntity>()
        coEvery { repo.actualizarAccion(capture(enviada)) } returns Result.success(Unit)
        val vm = crearVm()
        val mensajes = recolectarMensajes(vm)
        var llamado = false

        vm.actualizarAccion(accion(), datos) { llamado = true }

        assertTrue(llamado)
        assertEquals(5L, enviada.captured.id)
        assertEquals("Se recloró el estanque", enviada.captured.descripcion)
        assertEquals("Recloración", enviada.captured.tipo)
        assertEquals(listOf("Cambios guardados"), mensajes)
    }

    @Test fun actualizarAccionBorraLaFotoAnteriorSiCambio() {
        coEvery { repo.actualizarAccion(any()) } returns Result.success(Unit)
        val vm = crearVm()

        vm.actualizarAccion(accion(fotoUri = "content://vieja"), datos) { }

        verify(exactly = 1) { Evidencias.borrar(any(), "content://vieja") }
    }

    @Test fun actualizarAccionConservaLaFotoSiNoCambio() {
        coEvery { repo.actualizarAccion(any()) } returns Result.success(Unit)
        val vm = crearVm()

        vm.actualizarAccion(accion(fotoUri = "content://foto"), datos) { }

        verify(exactly = 0) { Evidencias.borrar(any(), any()) }
    }

    @Test fun actualizarAccionFallidaNoBorraLaFotoNiConfirma() = runTest {
        coEvery { repo.actualizarAccion(any()) } returns Result.failure(IOException("sin red"))
        val vm = crearVm()
        val mensajes = recolectarMensajes(vm)
        var llamado = false

        vm.actualizarAccion(accion(fotoUri = "content://vieja"), datos) { llamado = true }

        assertFalse(llamado)
        verify(exactly = 0) { Evidencias.borrar(any(), any()) }
        assertEquals(1, mensajes.size)
        assertNotNull(mensajes.first())
    }

    // ---------- eliminar acción ----------

    @Test fun eliminarAccionBorraLaFotoYConfirma() = runTest {
        coEvery { repo.eliminarAccion(any()) } returns Result.success(Unit)
        val vm = crearVm()
        val mensajes = recolectarMensajes(vm)

        vm.eliminarAccion(accion(fotoUri = "content://foto"))

        verify(exactly = 1) { Evidencias.borrar(any(), "content://foto") }
        assertEquals(listOf("Acción eliminada"), mensajes)
    }

    @Test fun eliminarAccionFallidaMuestraErrorYConservaLaFoto() = runTest {
        coEvery { repo.eliminarAccion(any()) } returns Result.failure(httpError(500))
        val vm = crearVm()
        val mensajes = recolectarMensajes(vm)

        vm.eliminarAccion(accion(fotoUri = "content://foto"))

        verify(exactly = 0) { Evidencias.borrar(any(), any()) }
        assertEquals(listOf("El servidor rechazó la operación (500)"), mensajes)
    }

    // ---------- consultas ----------

    @Test fun obtenerAccionDelegaEnElRepositorio() = runTest {
        coEvery { repo.accion(5L) } returns accion()
        val vm = crearVm()
        assertEquals(5L, vm.obtenerAccion(5L)!!.id)
    }
}
