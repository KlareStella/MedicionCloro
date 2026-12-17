package cl.duoc.cloro.model

/**
 * Excepciones propias del dominio de autenticación. El repositorio traduce los errores HTTP
 * y de red a estas clases; los ViewModels solo muestran el mensaje.
 */
sealed class AuthException(mensaje: String, causa: Throwable? = null) : Exception(mensaje, causa) {
    class CredencialesInvalidas(mensaje: String) : AuthException(mensaje)
    class CorreoDuplicado(mensaje: String) : AuthException(mensaje)
    class NoEncontrado(mensaje: String) : AuthException(mensaje)
    class SinPermiso(mensaje: String) : AuthException(mensaje)
    class DatosInvalidos(mensaje: String) : AuthException(mensaje)
    class ErrorServidor(mensaje: String, causa: Throwable? = null) : AuthException(mensaje, causa)
    class SinConexion(causa: Throwable? = null) :
        AuthException("No se pudo conectar con el servidor. Revisa la conexión e intenta de nuevo", causa)
}
