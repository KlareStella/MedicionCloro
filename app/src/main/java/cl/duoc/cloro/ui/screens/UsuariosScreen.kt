package cl.duoc.cloro.ui.screens

import cl.duoc.cloro.ClorApp
import cl.duoc.cloro.model.Perfil
import cl.duoc.cloro.model.UsuarioDto
import cl.duoc.cloro.model.perfilEnum
import cl.duoc.cloro.ui.components.MensajeError
import cl.duoc.cloro.ui.components.Pantalla
import cl.duoc.cloro.ui.viewmodel.Fabrica
import cl.duoc.cloro.ui.viewmodel.MainViewModel
import cl.duoc.cloro.ui.viewmodel.UsuariosViewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/** Gestión de cuentas: solo se llega aquí con el rol ADMINISTRADOR. */
@Composable
fun UsuariosScreen(vm: MainViewModel) {
    val app = LocalContext.current.applicationContext as ClorApp
    val form: UsuariosViewModel = viewModel(factory = Fabrica { UsuariosViewModel(app.usuariosRepo) })
    val sesion by vm.sesion.collectAsStateWithLifecycle()
    val usuarios by form.usuarios.collectAsStateWithLifecycle()
    val cargando by form.cargando.collectAsStateWithLifecycle()
    val mensaje by form.mensaje.collectAsStateWithLifecycle()
    var aEliminar by remember { mutableStateOf<UsuarioDto?>(null) }
    val miId = sesion?.id ?: 0L

    LaunchedEffect(miId) { form.iniciar(miId) }

    Pantalla(
        "Usuarios",
        acciones = {
            IconButton(onClick = { form.cargar() }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Actualizar lista")
            }
        }
    ) {
        if (cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
        MensajeError(mensaje, Modifier.padding(horizontal = 16.dp))
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(usuarios, key = { it.id }) { u ->
                TarjetaUsuario(
                    usuario = u,
                    esYo = u.id == miId,
                    onRol = { form.cambiarRol(u.id, it) },
                    onEliminar = { aEliminar = u }
                )
            }
        }
    }

    aEliminar?.let { u ->
        AlertDialog(
            onDismissRequest = { aEliminar = null },
            title = { Text("Eliminar usuario") },
            text = { Text("¿Eliminar la cuenta de ${u.nombre}? Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = { form.eliminar(u.id); aEliminar = null }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { aEliminar = null }) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun TarjetaUsuario(
    usuario: UsuarioDto,
    esYo: Boolean,
    onRol: (Perfil) -> Unit,
    onEliminar: () -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(usuario.nombre + if (esYo) " (tú)" else "", style = MaterialTheme.typography.titleSmall)
                Text(usuario.correo, style = MaterialTheme.typography.bodySmall)
            }
            Box {
                var abierto by remember { mutableStateOf(false) }
                TextButton(onClick = { abierto = true }, enabled = !esYo) {
                    Text(usuario.perfilEnum().etiqueta)
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Cambiar rol")
                }
                DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
                    Perfil.entries.forEach { p ->
                        DropdownMenuItem(text = { Text(p.etiqueta) }, onClick = { abierto = false; onRol(p) })
                    }
                }
            }
            IconButton(onClick = onEliminar, enabled = !esYo) {
                Icon(Icons.Filled.Delete, contentDescription = "Eliminar a ${usuario.nombre}")
            }
        }
    }
}
