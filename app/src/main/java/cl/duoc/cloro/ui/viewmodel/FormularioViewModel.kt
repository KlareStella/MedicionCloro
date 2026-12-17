package cl.duoc.cloro.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Clase base de los formularios que llaman a un microservicio (herencia).
 * Centraliza el indicador de carga y el mensaje de error; cada formulario sobrescribe [validar].
 */
abstract class FormularioViewModel : ViewModel() {

    private val _cargando = MutableStateFlow(false)
    val cargando: StateFlow<Boolean> = _cargando.asStateFlow()

    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    open fun validar(): Boolean = true

    fun mostrarMensaje(texto: String?) {
        _mensaje.value = texto
    }

    protected fun <T> lanzar(llamada: suspend () -> Result<T>, alExito: (T) -> Unit) {
        viewModelScope.launch {
            _cargando.value = true
            _mensaje.value = null
            llamada()
                .onSuccess { alExito(it) }
                .onFailure { _mensaje.value = it.message ?: "Ocurrió un error inesperado" }
            _cargando.value = false
        }
    }
}

/** Crea un ViewModel con dependencias (el repositorio) sin necesitar Hilt. */
class Fabrica(private val crear: () -> ViewModel) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = crear() as T
}
