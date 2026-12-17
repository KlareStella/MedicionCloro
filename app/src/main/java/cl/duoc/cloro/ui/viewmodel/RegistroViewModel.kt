package cl.duoc.cloro.ui.viewmodel

import cl.duoc.cloro.model.Sesion
import cl.duoc.cloro.repository.UsuariosRepository
import cl.duoc.cloro.validation.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class RegistroViewModel(private val repo: UsuariosRepository) : FormularioViewModel() {

    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    private val _errores = MutableStateFlow(RegistroErrores())
    val errores: StateFlow<RegistroErrores> = _errores.asStateFlow()

    fun onNombre(valor: String) {
        _estado.update { it.copy(nombre = valor) }
        _errores.update { it.copy(nombre = Validadores.nombre(valor)) }
    }

    fun onCorreo(valor: String) {
        _estado.update { it.copy(correo = valor) }
        _errores.update { it.copy(correo = Validadores.correo(valor)) }
    }

    fun onClave(valor: String) {
        _estado.update { it.copy(clave = valor) }
        _errores.update {
            it.copy(
                clave = Validadores.clave(valor),
                repetir = Validadores.claveRepetida(valor, _estado.value.repetir)
            )
        }
    }

    fun onRepetir(valor: String) {
        _estado.update { it.copy(repetir = valor) }
        _errores.update { it.copy(repetir = Validadores.claveRepetida(_estado.value.clave, valor)) }
    }

    fun onTerminos(acepta: Boolean) {
        _estado.update { it.copy(aceptaTerminos = acepta) }
        _errores.update { it.copy(terminos = Validadores.terminos(acepta)) }
    }

    override fun validar(): Boolean {
        val e = _estado.value
        val errores = RegistroErrores(
            nombre = Validadores.nombre(e.nombre),
            correo = Validadores.correo(e.correo),
            clave = Validadores.clave(e.clave),
            repetir = Validadores.claveRepetida(e.clave, e.repetir),
            terminos = Validadores.terminos(e.aceptaTerminos)
        )
        _errores.value = errores
        return errores == RegistroErrores()
    }

    fun registrar(onListo: (Sesion) -> Unit) {
        if (!validar()) return
        val e = _estado.value
        lanzar({ repo.registrar(e.nombre, e.correo, e.clave) }, onListo)
    }
}
