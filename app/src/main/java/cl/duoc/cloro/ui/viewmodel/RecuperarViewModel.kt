package cl.duoc.cloro.ui.viewmodel

import cl.duoc.cloro.repository.UsuariosRepository
import cl.duoc.cloro.validation.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Recuperación de clave en 2 pasos: 1) pedir código con el correo, 2) código + clave nueva. */
class RecuperarViewModel(private val repo: UsuariosRepository) : FormularioViewModel() {

    private val _estado = MutableStateFlow(RecuperarUiState())
    val estado: StateFlow<RecuperarUiState> = _estado.asStateFlow()

    private val _errores = MutableStateFlow(RecuperarErrores())
    val errores: StateFlow<RecuperarErrores> = _errores.asStateFlow()

    private val _paso = MutableStateFlow(1)
    val paso: StateFlow<Int> = _paso.asStateFlow()

    /** Demo: el código que "llegaría por correo". */
    private val _codigoDemo = MutableStateFlow<String?>(null)
    val codigoDemo: StateFlow<String?> = _codigoDemo.asStateFlow()

    fun onCorreo(valor: String) {
        _estado.update { it.copy(correo = valor) }
        _errores.update { it.copy(correo = Validadores.correo(valor)) }
    }

    fun onCodigo(valor: String) {
        _estado.update { it.copy(codigo = valor) }
        _errores.update { it.copy(codigo = Validadores.codigo(valor)) }
    }

    fun onNuevaClave(valor: String) {
        _estado.update { it.copy(nuevaClave = valor) }
        _errores.update {
            it.copy(
                nuevaClave = Validadores.clave(valor),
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
        val errores = if (_paso.value == 1) {
            RecuperarErrores(correo = Validadores.correo(e.correo))
        } else {
            RecuperarErrores(
                codigo = Validadores.codigo(e.codigo),
                nuevaClave = Validadores.clave(e.nuevaClave),
                repetir = Validadores.claveRepetida(e.nuevaClave, e.repetir)
            )
        }
        _errores.value = errores
        return errores == RecuperarErrores()
    }

    fun solicitarCodigo() {
        if (_paso.value != 1 || !validar()) return
        lanzar({ repo.solicitarCodigo(_estado.value.correo) }) { codigo ->
            _codigoDemo.value = codigo
            _paso.value = 2
        }
    }

    fun restablecer(onListo: () -> Unit) {
        if (_paso.value != 2 || !validar()) return
        val e = _estado.value
        lanzar({ repo.restablecer(e.correo, e.codigo, e.nuevaClave) }) { onListo() }
    }
}
