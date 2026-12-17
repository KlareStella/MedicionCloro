package cl.duoc.cloro

import cl.duoc.cloro.data.local.ClorDb
import cl.duoc.cloro.data.remote.AccionesApi
import cl.duoc.cloro.data.remote.ClimaApi
import cl.duoc.cloro.data.remote.ClorApi
import cl.duoc.cloro.data.remote.Servidores
import cl.duoc.cloro.data.remote.SinConexionInterceptor
import cl.duoc.cloro.data.remote.UsuariosApi
import cl.duoc.cloro.notif.ChequeoCloroWorker
import cl.duoc.cloro.notif.Notificador
import cl.duoc.cloro.repository.ClimaRepository
import cl.duoc.cloro.repository.ClorRepository
import cl.duoc.cloro.repository.PreferenciasRepository
import cl.duoc.cloro.repository.UsuariosRepository
import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class ClorApp : Application() {

    lateinit var repo: ClorRepository
        private set

    lateinit var climaRepo: ClimaRepository
        private set

    lateinit var preferencias: PreferenciasRepository
        private set

    lateinit var usuariosRepo: UsuariosRepository
        private set

    override fun onCreate() {
        super.onCreate()

        val cliente = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(SinConexionInterceptor())
            .build()

        fun retrofit(baseUrl: String) = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(cliente)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

        val medicionesApi = retrofit(Servidores.mediciones).create(ClorApi::class.java)
        val accionesApi = retrofit(Servidores.acciones).create(AccionesApi::class.java)
        val usuariosApi = retrofit(Servidores.usuarios).create(UsuariosApi::class.java)
        val climaApi = retrofit(Servidores.CLIMA).create(ClimaApi::class.java)

        repo = ClorRepository(ClorDb.getDatabase(this).dao(), medicionesApi, accionesApi)
        climaRepo = ClimaRepository(climaApi)
        preferencias = PreferenciasRepository(applicationContext)
        usuariosRepo = UsuariosRepository(usuariosApi)

        Notificador.crearCanal(this)
        val trabajo = PeriodicWorkRequestBuilder<ChequeoCloroWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork("chequeo_cloro", ExistingPeriodicWorkPolicy.KEEP, trabajo)
    }
}
