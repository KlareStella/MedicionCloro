package cl.duoc.cloro.repository

import cl.duoc.cloro.data.remote.ClimaApi
import cl.duoc.cloro.model.ClimaActual
import cl.duoc.cloro.model.ClimaRespuesta
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class ClimaRepositoryTest {

    private val api = mockk<ClimaApi>()
    private lateinit var repo: ClimaRepository

    @Before fun setUp() { repo = ClimaRepository(api) }

    @Test fun entregaElClimaActualDeLaApiExterna() = runTest {
        coEvery { api.actual(any(), any(), any()) } returns ClimaRespuesta(ClimaActual(25.0, 60.0))

        val resultado = repo.actual()

        assertTrue(resultado.isSuccess)
        assertEquals(25.0, resultado.getOrThrow().temperatura!!, 0.0)
        assertEquals(60.0, resultado.getOrThrow().humedad!!, 0.0)
    }

    @Test fun consultaConLasCoordenadasYCamposConfigurados() = runTest {
        coEvery { api.actual(any(), any(), any()) } returns ClimaRespuesta(ClimaActual(20.0, 50.0))

        repo.actual()

        coVerify(exactly = 1) {
            api.actual(ClimaRepository.LATITUD, ClimaRepository.LONGITUD, ClimaRepository.CAMPOS)
        }
    }

    @Test fun respuestaSinDatosEsFailure() = runTest {
        coEvery { api.actual(any(), any(), any()) } returns ClimaRespuesta(null)
        assertTrue(repo.actual().isFailure)
    }

    @Test fun fallaDeRedEsFailure() = runTest {
        coEvery { api.actual(any(), any(), any()) } throws IOException("sin red")
        assertTrue(repo.actual().isFailure)
    }
}
