package cl.duoc.cloro.data.remote

import android.os.Build
import cl.duoc.cloro.BuildConfig

/**
 * Direcciones de los microservicios.
 * - Emulador: el PC es siempre 10.0.2.2 (se detecta solo).
 * - Teléfono físico: usa la IP del PC definida en local.properties (ms.host=192.168.x.x).
 */
object Servidores {
    const val PUERTO_MEDICIONES = 8081
    const val PUERTO_ACCIONES = 8082
    const val PUERTO_USUARIOS = 8083
    const val CLIMA = "https://api.open-meteo.com/"

    fun esEmulador(): Boolean =
        Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.startsWith("unknown") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.MODEL.contains("google_sdk") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for") ||
            Build.MANUFACTURER.contains("Genymotion") ||
            Build.PRODUCT.contains("sdk")

    val host: String get() = if (esEmulador()) "10.0.2.2" else BuildConfig.MS_HOST

    val mediciones: String get() = "http://$host:$PUERTO_MEDICIONES/api/"
    val acciones: String get() = "http://$host:$PUERTO_ACCIONES/api/"
    val usuarios: String get() = "http://$host:$PUERTO_USUARIOS/api/"
}
