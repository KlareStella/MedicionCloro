package cl.duoc.cloro.ui.screens

import cl.duoc.cloro.ClorApp
import cl.duoc.cloro.model.Sesion
import cl.duoc.cloro.ui.components.BotonPrincipal
import cl.duoc.cloro.ui.components.CampoValidado
import cl.duoc.cloro.ui.components.MensajeError
import cl.duoc.cloro.ui.components.Pantalla
import cl.duoc.cloro.ui.viewmodel.Fabrica
import cl.duoc.cloro.ui.viewmodel.RegistroViewModel
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun RegistroScreen(onBack: () -> Unit, onRegistrado: (Sesion) -> Unit) {
    val app = LocalContext.current.applicationContext as ClorApp
    val form: RegistroViewModel = viewModel(factory = Fabrica { RegistroViewModel(app.usuariosRepo) })
    val estado by form.estado.collectAsStateWithLifecycle()
    val errores by form.errores.collectAsStateWithLifecycle()
    val cargando by form.cargando.collectAsStateWithLifecycle()
    val mensaje by form.mensaje.collectAsStateWithLifecycle()

    Pantalla("Crear cuenta", onBack = onBack) {
        Column(
            Modifier
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                "Las cuentas nuevas parten como Operario. Un administrador puede cambiar tu rol.",
                style = MaterialTheme.typography.bodyMedium
            )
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
            CampoValidado(
                valor = estado.clave,
                onCambio = form::onClave,
                etiqueta = "Clave",
                icono = Icons.Filled.Lock,
                error = errores.clave,
                esClave = true,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Password),
                ayuda = "Mínimo 6 caracteres y un número"
            )
            CampoValidado(
                valor = estado.repetir,
                onCambio = form::onRepetir,
                etiqueta = "Repite la clave",
                icono = Icons.Filled.Lock,
                error = errores.repetir,
                esClave = true,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = estado.aceptaTerminos, onCheckedChange = form::onTerminos)
                Text("Acepto el uso de mis datos en la app", style = MaterialTheme.typography.bodyMedium)
            }
            errores.terminos?.let {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Error, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
            MensajeError(mensaje)
            BotonPrincipal(
                texto = "Registrarme",
                cargando = cargando,
                onClick = { form.registrar(onRegistrado) },
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
