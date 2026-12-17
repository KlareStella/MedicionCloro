package cl.duoc.cloro.ui.viewmodel

// ---- Inicio de sesión ----
data class LoginUiState(val correo: String = "", val clave: String = "")
data class LoginErrores(val correo: String? = null, val clave: String? = null)

// ---- Registro de usuario ----
data class RegistroUiState(
    val nombre: String = "",
    val correo: String = "",
    val clave: String = "",
    val repetir: String = "",
    val aceptaTerminos: Boolean = false
)

data class RegistroErrores(
    val nombre: String? = null,
    val correo: String? = null,
    val clave: String? = null,
    val repetir: String? = null,
    val terminos: String? = null
)

// ---- Recuperación de clave (paso 1: correo, paso 2: código + clave nueva) ----
data class RecuperarUiState(
    val correo: String = "",
    val codigo: String = "",
    val nuevaClave: String = "",
    val repetir: String = ""
)

data class RecuperarErrores(
    val correo: String? = null,
    val codigo: String? = null,
    val nuevaClave: String? = null,
    val repetir: String? = null
)

// ---- Modificación de perfil ----
data class PerfilUiState(
    val nombre: String = "",
    val correo: String = "",
    val claveActual: String = "",
    val nuevaClave: String = "",
    val repetir: String = ""
)

data class PerfilErrores(
    val nombre: String? = null,
    val correo: String? = null,
    val claveActual: String? = null,
    val nuevaClave: String? = null,
    val repetir: String? = null
)

// ---- Formulario de registro de acción ----
val TIPOS_ACCION = listOf(
    "Control de cloro",
    "Ajuste de dosificación",
    "Recloración",
    "Revisión de equipo",
    "Aviso a supervisor"
)

data class AccionUiState(
    val tipo: String = TIPOS_ACCION[0],
    val descripcion: String = "",
    val resuelta: Boolean = false,
    val fotoUri: String? = null,
    val latitud: Double? = null,
    val longitud: Double? = null
)

data class AccionErrores(val descripcion: String? = null)
