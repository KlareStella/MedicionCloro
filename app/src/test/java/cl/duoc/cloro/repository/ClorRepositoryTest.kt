package cl.duoc.cloro.repository

import cl.duoc.cloro.data.local.ClorDao
import cl.duoc.cloro.data.remote.AccionesApi
import cl.duoc.cloro.data.remote.ClorApi
import cl.duoc.cloro.model.AccionDto
import cl.duoc.cloro.model.AccionEntity
import cl.duoc.cloro.model.AlertaEntity
import cl.duoc.cloro.model.MedicionDto
import cl.duoc.cloro.model.PuntoDto
import cl.duoc.cloro.model.PuntoEntity
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

class ClorRepositoryTest {

    private val dao = mockk<ClorDao>(relaxed = true)
    private val api = mockk<ClorApi>()
    private val accionesApi = mockk<AccionesApi>()
    private lateinit var repo: ClorRepository

    private val puntos = listOf(PuntoDto(1, "Granja A", "Galpón 1", "PM-01"))

    @Before fun setUp() {
        coEvery { api.puntos() } returns puntos
        coEvery { api.mediciones(any()) } returns emptyList()
        coEvery { accionesApi.listar() } returns emptyList()
        coEvery { dao.alertaActiva(any()) } returns null
        coEvery { dao.insertAlerta(any()) } returns 7L
        repo = ClorRepository(dao, api, accionesApi)
    }

    // ---------- helpers ----------

    private fun mediciones(vararg m: Pair<Double, Long>) =
        m.map { MedicionDto(1, it.first, it.second) }

    private fun alertaActiva(estado: String) = AlertaEntity(
        id = 3, puntoId = 1, nivel = 2.5, estado = estado, timestamp = 1L
    )

    private fun accion(resuelta: Boolean, id: Long = 0L) = AccionEntity(
        id = id, puntoId = 1, tipo = "Control de cloro", descripcion = "Descripción de prueba",
        usuario = "luis", perfil = "OPERARIO", resuelta = resuelta, timestamp = 0L
    )

    private fun dto(id: Long?, resuelta: Boolean = false) = AccionDto(
        id = id, puntoId = 1, tipo = "Control de cloro", descripcion = "Descripción de prueba",
        usuario = "luis", perfil = "OPERARIO", resuelta = resuelta, timestamp = 0L
    )

    private fun httpError(codigo: Int) =
        HttpException(Response.error<Any>(codigo, "".toResponseBody(null)))

    // ---------- refrescar: mediciones y alertas (ms-mediciones) ----------

    @Test fun refrescarGuardaPuntosYMedicionesEnRoom() = runTest {
        coEvery { api.mediciones(any()) } returns mediciones(0.9 to 1000L)

        val resultado = repo.refrescar()

        assertTrue(resultado.isSuccess)
        coVerify(exactly = 1) { dao.upsertPuntos(any()) }
        coVerify(exactly = 1) { dao.insertMediciones(any()) }
    }

    @Test fun refrescarPideLasHorasDeHistorialConfiguradas() = runTest {
        repo.refrescar()
        coVerify(exactly = 1) { api.mediciones(ClorRepository.HORAS_HISTORIAL) }
    }

    @Test fun nivelNormalSinAlertaPrevia_noGeneraAlerta() = runTest {
        coEvery { api.mediciones(any()) } returns mediciones(0.9 to 1000L)

        val nuevas = repo.refrescar().getOrThrow()

        assertTrue(nuevas.isEmpty())
        coVerify(exactly = 0) { dao.insertAlerta(any()) }
    }

    @Test fun nivelCriticoGeneraAlertaNueva() = runTest {
        coEvery { api.mediciones(any()) } returns mediciones(2.5 to 1000L)

        val nuevas = repo.refrescar().getOrThrow()

        assertEquals(1, nuevas.size)
        assertEquals("CRITICO", nuevas[0].estado)
        assertEquals(7L, nuevas[0].id)
        coVerify(exactly = 1) { dao.insertAlerta(any()) }
    }

    @Test fun nivelFueraDeRangoLeveGeneraAdvertencia() = runTest {
        coEvery { api.mediciones(any()) } returns mediciones(1.8 to 1000L)

        val nuevas = repo.refrescar().getOrThrow()

        assertEquals("ADVERTENCIA", nuevas[0].estado)
    }

    @Test fun usaLaMedicionMasReciente() = runTest {
        coEvery { api.mediciones(any()) } returns mediciones(0.9 to 1000L, 2.5 to 2000L)

        val nuevas = repo.refrescar().getOrThrow()

        assertEquals("CRITICO", nuevas[0].estado)
    }

    @Test fun volverANormalCierraLaAlertaActiva() = runTest {
        coEvery { dao.alertaActiva(1) } returns alertaActiva("CRITICO")
        coEvery { api.mediciones(any()) } returns mediciones(0.9 to 1000L)

        repo.refrescar()

        coVerify(exactly = 1) { dao.cerrarAlertas(1) }
        coVerify(exactly = 0) { dao.insertAlerta(any()) }
    }

    @Test fun mismaAlertaActivaNoSeDuplica() = runTest {
        coEvery { dao.alertaActiva(1) } returns alertaActiva("CRITICO")
        coEvery { api.mediciones(any()) } returns mediciones(2.5 to 1000L)

        val nuevas = repo.refrescar().getOrThrow()

        assertTrue(nuevas.isEmpty())
        coVerify(exactly = 0) { dao.insertAlerta(any()) }
    }

    @Test fun cambioDeEstadoCierraLaAnteriorYCreaOtra() = runTest {
        coEvery { dao.alertaActiva(1) } returns alertaActiva("ADVERTENCIA")
        coEvery { api.mediciones(any()) } returns mediciones(2.5 to 1000L)

        val nuevas = repo.refrescar().getOrThrow()

        assertEquals(1, nuevas.size)
        coVerify(exactly = 1) { dao.cerrarAlertas(1) }
        coVerify(exactly = 1) { dao.insertAlerta(any()) }
    }

    @Test fun fallaMsMedicionesEnPuntosRetornaFailureYNoTocaRoom() = runTest {
        coEvery { api.puntos() } throws IOException("sin red")

        val resultado = repo.refrescar()

        assertTrue(resultado.isFailure)
        coVerify(exactly = 0) { dao.upsertPuntos(any()) }
    }

    @Test fun fallaMsMedicionesEnMedicionesRetornaFailure() = runTest {
        coEvery { api.mediciones(any()) } throws IOException("sin red")

        val resultado = repo.refrescar()

        assertTrue(resultado.isFailure)
        coVerify(exactly = 0) { dao.insertMediciones(any()) }
    }

    // ---------- refrescar: sincronización de acciones (ms-acciones) ----------

    @Test fun sincronizaAccionesRemotasYBorraLasQueYaNoExisten() = runTest {
        coEvery { accionesApi.listar() } returns listOf(dto(10L), dto(11L))

        repo.refrescar()

        coVerify(exactly = 1) { dao.upsertAcciones(match { it.map { a -> a.id } == listOf(10L, 11L) }) }
        coVerify(exactly = 1) { dao.borrarAccionesFueraDe(listOf(10L, 11L)) }
        coVerify(exactly = 0) { dao.borrarAcciones() }
    }

    @Test fun sinAccionesRemotasVaciaLaCacheLocal() = runTest {
        coEvery { accionesApi.listar() } returns emptyList()

        repo.refrescar()

        coVerify(exactly = 1) { dao.borrarAcciones() }
        coVerify(exactly = 0) { dao.upsertAcciones(any()) }
    }

    @Test fun siFallaMsAccionesLaCacheNoSeTocaYRefrescarContinua() = runTest {
        coEvery { accionesApi.listar() } throws IOException("ms-acciones caído")

        val resultado = repo.refrescar()

        assertTrue(resultado.isSuccess)
        coVerify(exactly = 0) { dao.borrarAcciones() }
        coVerify(exactly = 0) { dao.upsertAcciones(any()) }
    }

    // ---------- CRUD de acciones contra ms-acciones ----------

    @Test fun registrarAccionEnviaSinIdYGuardaLaRespuestaDelServidor() = runTest {
        val enviado = slot<AccionDto>()
        coEvery { accionesApi.crear(capture(enviado)) } returns dto(id = 10L)

        val resultado = repo.registrarAccion(accion(resuelta = false))

        assertTrue(resultado.isSuccess)
        assertNull(enviado.captured.id)
        coVerify(exactly = 1) { dao.upsertAccion(match { it.id == 10L }) }
        coVerify(exactly = 0) { dao.cerrarAlertas(any()) }
    }

    @Test fun registrarAccionResueltaCierraLasAlertas() = runTest {
        coEvery { accionesApi.crear(any()) } returns dto(id = 10L, resuelta = true)

        repo.registrarAccion(accion(resuelta = true))

        coVerify(exactly = 1) { dao.cerrarAlertas(1) }
    }

    @Test fun registrarAccionConServidorCaidoNoGuardaEnRoom() = runTest {
        coEvery { accionesApi.crear(any()) } throws IOException("sin red")

        val resultado = repo.registrarAccion(accion(resuelta = false))

        assertTrue(resultado.isFailure)
        coVerify(exactly = 0) { dao.upsertAccion(any()) }
    }

    @Test fun actualizarAccionGuardaLaVersionDelServidor() = runTest {
        coEvery { accionesApi.actualizar(5L, any()) } returns dto(id = 5L)

        val resultado = repo.actualizarAccion(accion(resuelta = false, id = 5L))

        assertTrue(resultado.isSuccess)
        coVerify(exactly = 1) { dao.upsertAccion(match { it.id == 5L }) }
        coVerify(exactly = 0) { dao.cerrarAlertas(any()) }
    }

    @Test fun actualizarAccionResueltaCierraLasAlertas() = runTest {
        coEvery { accionesApi.actualizar(5L, any()) } returns dto(id = 5L, resuelta = true)

        repo.actualizarAccion(accion(resuelta = true, id = 5L))

        coVerify(exactly = 1) { dao.cerrarAlertas(1) }
    }

    @Test fun actualizarAccionConErrorDelServidorNoGuardaEnRoom() = runTest {
        coEvery { accionesApi.actualizar(any(), any()) } throws httpError(500)

        val resultado = repo.actualizarAccion(accion(resuelta = false, id = 5L))

        assertTrue(resultado.isFailure)
        coVerify(exactly = 0) { dao.upsertAccion(any()) }
    }

    @Test fun eliminarAccionBorraEnServidorYLuegoEnRoom() = runTest {
        val a = accion(resuelta = false, id = 5L)
        coEvery { accionesApi.eliminar(5L) } just Runs

        val resultado = repo.eliminarAccion(a)

        assertTrue(resultado.isSuccess)
        coVerify(exactly = 1) { accionesApi.eliminar(5L) }
        coVerify(exactly = 1) { dao.eliminarAccion(a) }
    }

    @Test fun eliminarAccionQueYaNoExisteEnServidorIgualLimpiaLaCopiaLocal() = runTest {
        val a = accion(resuelta = false, id = 5L)
        coEvery { accionesApi.eliminar(5L) } throws httpError(404)

        val resultado = repo.eliminarAccion(a)

        assertTrue(resultado.isSuccess)
        coVerify(exactly = 1) { dao.eliminarAccion(a) }
    }

    @Test fun eliminarAccionConErrorDelServidorNoBorraLaCopiaLocal() = runTest {
        val a = accion(resuelta = false, id = 5L)
        coEvery { accionesApi.eliminar(5L) } throws httpError(500)

        val resultado = repo.eliminarAccion(a)

        assertTrue(resultado.isFailure)
        coVerify(exactly = 0) { dao.eliminarAccion(any()) }
    }

    @Test fun eliminarAccionSinConexionNoBorraLaCopiaLocal() = runTest {
        val a = accion(resuelta = false, id = 5L)
        coEvery { accionesApi.eliminar(5L) } throws IOException("sin red")

        val resultado = repo.eliminarAccion(a)

        assertTrue(resultado.isFailure)
        coVerify(exactly = 0) { dao.eliminarAccion(any()) }
    }

    // ---------- consultas locales ----------

    @Test fun accionPorIdDelegaEnElDao() = runTest {
        val a = accion(resuelta = false, id = 5L)
        coEvery { dao.accionOnce(5L) } returns a
        assertEquals(a, repo.accion(5L))
    }

    @Test fun nombrePuntoUsaGranjaYGalpon() = runTest {
        coEvery { dao.puntoOnce(1) } returns PuntoEntity(1, "Granja A", "Galpón 1", "PM-01")
        assertEquals("Granja A · Galpón 1", repo.nombrePunto(1))
    }

    @Test fun nombrePuntoDesconocidoUsaTextoPorDefecto() = runTest {
        coEvery { dao.puntoOnce(9) } returns null
        assertEquals("Punto 9", repo.nombrePunto(9))
    }
}
