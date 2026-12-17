package cl.duoc.cloro.ui.screens

import cl.duoc.cloro.ClorApp
import cl.duoc.cloro.ui.components.BotonPrincipal
import cl.duoc.cloro.ui.components.CampoValidado
import cl.duoc.cloro.ui.components.MensajeError
import cl.duoc.cloro.ui.components.Pantalla
import cl.duoc.cloro.ui.viewmodel.Fabrica
import cl.duoc.cloro.ui.viewmodel.MainViewModel
import cl.duoc.cloro.ui.viewmodel.PerfilViewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun PerfilScreen(vm: MainViewModel) {
    val app = LocalContext.current.applicationContext as ClorApp
    val form: PerfilViewModel = viewModel(factory = Fabrica { PerfilViewModel(app.usuariosRepo) })
    val sesion by vm.sesion.collectAsStateWithLifecycle()
    val estado by form.estado.collectAsStateWithLifecycle()
    val errores by form.errores.collectAsStateWithLifecycle()
    val cargando by form.cargando.collectAsStateWithLifecycle()
    val mensaje by form.mensaje.collectAsStateWithLifecycle()

    LaunchedEffect(sesion) { sesion?.let { form.cargar(it) } }

    Pantalla("Mi perfil") {
        Column(
            Modifier
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Rol: ${sesion?.perfil?.etiqueta.orEmpty()}", style = MaterialTheme.typography.titleMedium)
            CampoValidado(
                valor = estado.nombre,
                onCambio = form::onNombre,
                etiqueta = "Nombre",
                icono = Icons.Filled.Person,
                error = errores.nombre
            )
            CampoValidado(
                valor = estado.correo,
                onCambio = form::onCorreo,
                etiqueta = "Correo",
                icono = Icons.Filled.Email,
                error = errores.correo,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Text("Cambiar clave (opcional)", style = MaterialTheme.typography.titleSmall)
            CampoValidado(
                valor = estado.claveActual,
                onCambio = form::onClaveActual,
                etiqueta = "Clave actual",
                icono = Icons.Filled.Lock,
                error = errores.claveActual,
                esClave = true,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            CampoValidado(
                valor = estado.nuevaClave,
                onCambio = form::onNuevaClave,
                etiqueta = "Nueva clave",
                icono = Icons.Filled.Lock,
                error = errores.nuevaClave,
                esClave = true,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Password),
                ayuda = "Déjala vacía si no quieres cambiarla"
            )
            CampoValidado(
                valor = estado.repetir,
                onCambio = form::onRepetir,
                etiqueta = "Repite la nueva clave",
                icono = Icons.Filled.Lock,
                error = errores.repetir,
                esClave = true,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            MensajeError(mensaje)
            BotonPrincipal(
                texto = "Guardar cambios",
                cargando = cargando,
                onClick = {
                    form.guardar { nueva ->
                        vm.actualizarSesion(nueva)
                        vm.mensajes.tryEmit("Perfil actualizado")
                    }
                },
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
