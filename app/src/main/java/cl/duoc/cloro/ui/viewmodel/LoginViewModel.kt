package cl.duoc.cloro.ui.viewmodel

import cl.duoc.cloro.model.Sesion
import cl.duoc.cloro.repository.UsuariosRepository
import cl.duoc.cloro.validation.Validadores
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class LoginViewModel(private val repo: UsuariosRepository) : FormularioViewModel() {

    private val _estado = MutableStateFlow(LoginUiState())
    val estado: StateFlow<LoginUiState> = _estado.asStateFlow()

    private val _errores = MutableStateFlow(LoginErrores())
    val errores: StateFlow<LoginErrores> = _errores.asStateFlow()

    fun onCorreo(valor: String) {
        _estado.update { it.copy(correo = valor) }
        _errores.update { it.copy(correo = Validadores.correo(valor)) }
    }

    fun onClave(valor: String) {
        _estado.update { it.copy(clave = valor) }
        _errores.update { it.copy(clave = Validadores.claveLogin(valor)) }
    }

    override fun validar(): Boolean {
        val e = _estado.value
        val errores = LoginErrores(Validadores.correo(e.correo), Validadores.claveLogin(e.clave))
        _errores.value = errores
        return errores.correo == null && errores.clave == null
    }

    fun ingresar(onListo: (Sesion) -> Unit) {
        if (!validar()) return
        val e = _estado.value
        lanzar({ repo.ingresar(e.correo, e.clave) }, onListo)
    }
}
