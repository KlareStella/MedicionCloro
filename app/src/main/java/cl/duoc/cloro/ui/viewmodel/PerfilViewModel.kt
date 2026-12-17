package cl.duoc.cloro.ui.viewmodel

import cl.duoc.cloro.model.Sesion
import cl.duoc.cloro.repository.UsuariosRepository
import cl.duoc.cloro.validation.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class PerfilViewModel(private val repo: UsuariosRepository) : FormularioViewModel() {

    private val _estado = MutableStateFlow(PerfilUiState())
    val estado: StateFlow<PerfilUiState> = _estado.asStateFlow()

    private val _errores = MutableStateFlow(PerfilErrores())
    val errores: StateFlow<PerfilErrores> = _errores.asStateFlow()

    private var usuarioId: Long = 0

    /** Carga los datos de la sesión actual en el formulario (solo la primera vez). */
    fun cargar(sesion: Sesion) {
        if (usuarioId == sesion.id && usuarioId != 0L) return
        usuarioId = sesion.id
        _estado.value = PerfilUiState(nombre = sesion.usuario, correo = sesion.correo)
        _errores.value = PerfilErrores()
    }

    fun onNombre(valor: String) {
        _estado.update { it.copy(nombre = valor) }
        _errores.update { it.copy(nombre = Validadores.nombre(valor)) }
    }

    fun onCorreo(valor: String) {
        _estado.update { it.copy(correo = valor) }
        _errores.update { it.copy(correo = Validadores.correo(valor)) }
    }

    fun onClaveActual(valor: String) {
        _estado.update { it.copy(claveActual = valor) }
        _errores.update { it.copy(claveActual = Validadores.claveActualSiCambia(_estado.value.nuevaClave, valor)) }
    }

    fun onNuevaClave(valor: String) {
        _estado.update { it.copy(nuevaClave = valor) }
        _errores.update {
            it.copy(
                nuevaClave = Validadores.claveNuevaOpcional(valor),
                claveActual = Validadores.claveActualSiCambia(valor, _estado.value.claveActual),
                repetir = Validadores.claveRepetida(valor, _estado.value.repetir)
            )
        }
    }

    fun onRepetir(valor: String) {
        _estado.update { it.copy(repetir = valor) }
        _errores.update { it.copy(repetir = Validadores.claveRepetida(_estado.value.nuevaClave, valor)) }
    }

    override fun validar(): Boolean {
        val e = _estado.value
        val errores = PerfilErrores(
            nombre = Validadores.nombre(e.nombre),
            correo = Validadores.correo(e.correo),
            claveActual = Validadores.claveActualSiCambia(e.nuevaClave, e.claveActual),
            nuevaClave = Validadores.claveNuevaOpcional(e.nuevaClave),
            repetir = Validadores.claveRepetida(e.nuevaClave, e.repetir)
        )
        _errores.value = errores
        return errores == PerfilErrores()
    }

    fun guardar(onListo: (Sesion) -> Unit) {
        if (!validar()) return
        val e = _estado.value
        lanzar({ repo.actualizarPerfil(usuarioId, e.nombre, e.correo, e.claveActual, e.nuevaClave) }) { sesion ->
            _estado.update { it.copy(claveActual = "", nuevaClave = "", repetir = "") }
            onListo(sesion)
        }
    }
}
