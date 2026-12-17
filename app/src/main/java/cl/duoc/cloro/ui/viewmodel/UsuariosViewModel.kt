package cl.duoc.cloro.ui.viewmodel

import cl.duoc.cloro.model.Perfil
import cl.duoc.cloro.model.UsuarioDto
import cl.duoc.cloro.repository.UsuariosRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Pantalla exclusiva del rol ADMINISTRADOR: lista de cuentas, cambio de rol y eliminación. */
class UsuariosViewModel(private val repo: UsuariosRepository) : FormularioViewModel() {

    private val _usuarios = MutableStateFlow<List<UsuarioDto>>(emptyList())
    val usuarios: StateFlow<List<UsuarioDto>> = _usuarios.asStateFlow()

    private var adminId: Long = 0

    fun iniciar(idAdministrador: Long) {
        adminId = idAdministrador
        cargar()
    }

    fun cargar() {
        lanzar({ repo.usuarios(adminId) }) { _usuarios.value = it }
    }

    fun cambiarRol(id: Long, perfil: Perfil) {
        lanzar({ repo.cambiarRol(id, adminId, perfil) }) { actualizado ->
            _usuarios.value = _usuarios.value.map { if (it.id == actualizado.id) actualizado else it }
        }
    }

    fun eliminar(id: Long) {
        lanzar({ repo.eliminar(id, adminId) }) {
            _usuarios.value = _usuarios.value.filterNot { it.id == id }
        }
    }
}
