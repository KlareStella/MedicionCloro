package cl.duoc.cloro.repository

import cl.duoc.cloro.data.local.ClorDao
import cl.duoc.cloro.data.remote.AccionesApi
import cl.duoc.cloro.data.remote.ClorApi
import cl.duoc.cloro.model.AccionEntity
import cl.duoc.cloro.model.AlertaEntity
import cl.duoc.cloro.model.Estado
import cl.duoc.cloro.model.MedicionEntity
import cl.duoc.cloro.model.PuntoEntity
import cl.duoc.cloro.model.Rangos
import cl.duoc.cloro.model.toDto
import cl.duoc.cloro.model.toEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.HttpException

/**
 * Los microservicios son la fuente de datos; Room es la caché que permite
 * ver lo último guardado cuando no hay conexión.
 */
class ClorRepository(
    private val dao: ClorDao,
    private val api: ClorApi,
    private val accionesApi: AccionesApi
) {

    val puntos = dao.puntos()
    val ultimas = dao.ultimas()
    val alertas = dao.alertas()
    val ultimasAcciones = dao.ultimasAcciones()

    val todasAcciones = dao.todasAcciones()

    fun punto(id: Int) = dao.punto(id)
    fun historial(id: Int) = dao.historial(id, 48)
    fun acciones(id: Int) = dao.acciones(id)

    suspend fun nombrePunto(id: Int): String =
        dao.puntoOnce(id)?.let { "${it.granja} · ${it.galpon}" } ?: "Punto $id"

    suspend fun accion(id: Long): AccionEntity? = dao.accionOnce(id)

    // ---- CRUD de acciones contra ms-acciones ----

    suspend fun registrarAccion(accion: AccionEntity): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val creada = accionesApi.crear(accion.toDto(incluirId = false)).toEntity()
            dao.upsertAccion(creada)
            if (creada.resuelta) dao.cerrarAlertas(creada.puntoId)
        }
    }

    suspend fun actualizarAccion(accion: AccionEntity): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val guardada = accionesApi.actualizar(accion.id, accion.toDto()).toEntity()
            dao.upsertAccion(guardada)
            if (guardada.resuelta) dao.cerrarAlertas(guardada.puntoId)
        }
    }

    suspend fun eliminarAccion(accion: AccionEntity): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            try {
                accionesApi.eliminar(accion.id)
            } catch (e: HttpException) {
                // Si ya no existe en el servidor, igual se limpia la copia local
                if (e.code() != 404) throw e
            }
            dao.eliminarAccion(accion)
        }
    }

    // ---- Lectura de ms-mediciones + sincronización de acciones ----

    suspend fun refrescar(): Result<List<AlertaEntity>> = withContext(Dispatchers.IO) {
        sincronizarAcciones()
        runCatching {
            val puntosApi = api.puntos()
            val medicionesApi = api.mediciones(HORAS_HISTORIAL)

            dao.upsertPuntos(puntosApi.map { PuntoEntity(it.id, it.granja, it.galpon, it.nombre) })
            dao.insertMediciones(
                medicionesApi.map { MedicionEntity(puntoId = it.puntoId, nivel = it.nivel, timestamp = it.timestamp) }
            )

            val nuevas = mutableListOf<AlertaEntity>()
            medicionesApi.groupBy { it.puntoId }.forEach { (id, lista) ->
                val ultima = lista.maxBy { it.timestamp }
                val estado = Rangos.estadoDe(ultima.nivel)
                val activa = dao.alertaActiva(id)
                if (estado == Estado.NORMAL) {
                    if (activa != null) dao.cerrarAlertas(id)
                } else if (activa == null || activa.estado != estado.name) {
                    dao.cerrarAlertas(id)
                    val alerta = AlertaEntity(
                        puntoId = id,
                        nivel = ultima.nivel,
                        estado = estado.name,
                        timestamp = ultima.timestamp
                    )
                    nuevas += alerta.copy(id = dao.insertAlerta(alerta))
                }
            }
            nuevas.toList()
        }
    }

    /** Trae las acciones del servidor y deja la caché local igual a ellas. */
    private suspend fun sincronizarAcciones() {
        runCatching { accionesApi.listar() }.onSuccess { remotas ->
            val entidades = remotas.map { it.toEntity() }
            if (entidades.isEmpty()) {
                dao.borrarAcciones()
            } else {
                dao.upsertAcciones(entidades)
                dao.borrarAccionesFueraDe(entidades.map { it.id })
            }
        }
    }

    companion object {
        const val HORAS_HISTORIAL = 48
    }
}
