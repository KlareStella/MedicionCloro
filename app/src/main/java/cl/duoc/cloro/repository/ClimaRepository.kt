package cl.duoc.cloro.repository

import cl.duoc.cloro.data.remote.ClimaApi
import cl.duoc.cloro.model.ClimaActual
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Consume la API externa de clima. Es independiente de los microservicios propios. */
class ClimaRepository(private val api: ClimaApi) {

    suspend fun actual(): Result<ClimaActual> = withContext(Dispatchers.IO) {
        runCatching {
            api.actual(LATITUD, LONGITUD, CAMPOS).current
                ?: error("La API de clima no entregó datos")
        }
    }

    companion object {
        // Coordenadas de la zona de las granjas (cámbialas si corresponde)
        const val LATITUD = -33.45
        const val LONGITUD = -70.66
        const val CAMPOS = "temperature_2m,relative_humidity_2m"
        const val TEMPERATURA_ALTA = 28.0
    }
}
