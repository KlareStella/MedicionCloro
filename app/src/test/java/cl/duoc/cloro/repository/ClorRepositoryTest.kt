package cl.duoc.cloro.repository

import cl.duoc.cloro.data.local.ClorDao
import cl.duoc.cloro.data.remote.ClorApi
import cl.duoc.cloro.model.AccionEntity
import cl.duoc.cloro.model.AlertaEntity
import cl.duoc.cloro.model.MedicionDto
import cl.duoc.cloro.model.PuntoDto
import cl.duoc.cloro.model.PuntoEntity
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class ClorRepositoryTest {

    private val dao = mockk<ClorDao>(relaxed = true)
    private val api = mockk<ClorApi>()
    private lateinit var repo: ClorRepository

    private val puntos = listOf(PuntoDto(1, "Granja A", "Galpón 1", "PM-01"))

    @Before fun setUp() {
        coEvery { api.puntos() } returns puntos
        coEvery { dao.alertaActiva(any()) } returns null
        coEvery { dao.insertAlerta(any()) } returns 7L
        repo = ClorRepository(dao, api)
    }

    private fun mediciones(vararg m: Pair<Double, Long>) =
        m.map { MedicionDto(1, it.first, it.second) }

    private fun alertaActiva(estado: String) = AlertaEntity(
        id = 3, puntoId = 1, nivel = 2.5, estado = estado, timestamp = 1L
    )

    private fun accion(resuelta: Boolean) = AccionEntity(
        puntoId = 1, tipo = "Control de cloro", descripcion = "Descripción de prueba",
        usuario = "luis", perfil = "OPERARIO", resuelta = resuelta, timestamp = 0L
    )

    // ---- refrescar ----

    @Test fun refrescarGuardaPuntosYMedicionesEnRoom() = runTest {
        coEvery { api.mediciones() } returns mediciones(0.9 to 1000L)

        val resultado = repo.refrescar()

        assertTrue(resultado.isSuccess)
        coVerify(exactly = 1) { dao.upsertPuntos(any()) }
        coVerify(exactly = 1) { dao.insertMediciones(any()) }
    }

    @Test fun nivelNormalSinAlertaPrevia_noGeneraAlerta() = runTest {
        coEvery { api.mediciones() } returns mediciones(0.9 to 1000L)

        val nuevas = repo.refrescar().getOrThrow()

        assertTrue(nuevas.isEmpty())
        coVerify(exactly = 0) { dao.insertAlerta(any()) }
    }

    @Test fun nivelCriticoGeneraAlertaNueva() = runTest {
        coEvery { api.mediciones() } returns mediciones(2.5 to 1000L)

        val nuevas = repo.refrescar().getOrThrow()

        assertEquals(1, nuevas.size)
        assertEquals("CRITICO", nuevas[0].estado)
        assertEquals(7L, nuevas[0].id)
        coVerify(exactly = 1) { dao.insertAlerta(any()) }
    }

    @Test fun nivelFueraDeRangoLeveGeneraAdvertencia() = runTest {
        coEvery { api.mediciones() } returns mediciones(1.8 to 1000L)

        val nuevas = repo.refrescar().getOrThrow()

        assertEquals("ADVERTENCIA", nuevas[0].estado)
    }

    @Test fun usaLaMedicionMasReciente() = runTest {
        coEvery { api.mediciones() } returns mediciones(0.9 to 1000L, 2.5 to 2000L)

        val nuevas = repo.refrescar().getOrThrow()

        assertEquals("CRITICO", nuevas[0].estado)
    }

    @Test fun volverANormalCierraLaAlertaActiva() = runTest {
        coEvery { dao.alertaActiva(1) } returns alertaActiva("CRITICO")
        coEvery { api.mediciones() } returns mediciones(0.9 to 1000L)

        repo.refrescar()

        coVerify(exactly = 1) { dao.cerrarAlertas(1) }
        coVerify(exactly = 0) { dao.insertAlerta(any()) }
    }

    @Test fun mismaAlertaActivaNoSeDuplica() = runTest {
        coEvery { dao.alertaActiva(1) } returns alertaActiva("CRITICO")
        coEvery { api.mediciones() } returns mediciones(2.5 to 1000L)

        val nuevas = repo.refrescar().getOrThrow()

        assertTrue(nuevas.isEmpty())
        coVerify(exactly = 0) { dao.insertAlerta(any()) }
    }

    @Test fun cambioDeEstadoCierraLaAnteriorYCreaOtra() = runTest {
        coEvery { dao.alertaActiva(1) } returns alertaActiva("ADVERTENCIA")
        coEvery { api.mediciones() } returns mediciones(2.5 to 1000L)

        val nuevas = repo.refrescar().getOrThrow()

        assertEquals(1, nuevas.size)
        coVerify(exactly = 1) { dao.cerrarAlertas(1) }
        coVerify(exactly = 1) { dao.insertAlerta(any()) }
    }

    @Test fun fallaDeRedRetornaFailureYNoTocaRoom() = runTest {
        coEvery { api.puntos() } throws IOException("sin red")

        val resultado = repo.refrescar()

        assertTrue(resultado.isFailure)
        coVerify(exactly = 0) { dao.upsertPuntos(any()) }
    }

    // ---- CRUD de acciones ----

    @Test fun registrarAccionResueltaCierraAlertas() = runTest {
        repo.registrarAccion(accion(resuelta = true))
        coVerify(exactly = 1) { dao.insertAccion(any()) }
        coVerify(exactly = 1) { dao.cerrarAlertas(1) }
    }

    @Test fun registrarAccionNoResueltaNoCierraAlertas() = runTest {
        repo.registrarAccion(accion(resuelta = false))
        coVerify(exactly = 1) { dao.insertAccion(any()) }
        coVerify(exactly = 0) { dao.cerrarAlertas(any()) }
    }

    @Test fun actualizarAccionResueltaCierraAlertas() = runTest {
        repo.actualizarAccion(accion(resuelta = true))
        coVerify(exactly = 1) { dao.actualizarAccion(any()) }
        coVerify(exactly = 1) { dao.cerrarAlertas(1) }
    }

    @Test fun eliminarAccionDelegaEnElDao() = runTest {
        val a = accion(resuelta = false)
        repo.eliminarAccion(a)
        coVerify(exactly = 1) { dao.eliminarAccion(a) }
    }

    // ---- nombrePunto ----

    @Test fun nombrePuntoUsaGranjaYGalpon() = runTest {
        coEvery { dao.puntoOnce(1) } returns PuntoEntity(1, "Granja A", "Galpón 1", "PM-01")
        assertEquals("Granja A · Galpón 1", repo.nombrePunto(1))
    }

    @Test fun nombrePuntoDesconocidoUsaTextoPorDefecto() = runTest {
        coEvery { dao.puntoOnce(9) } returns null
        assertEquals("Punto 9", repo.nombrePunto(9))
    }
}