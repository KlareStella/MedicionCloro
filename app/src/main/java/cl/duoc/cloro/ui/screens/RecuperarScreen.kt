package cl.duoc.cloro.ui.screens

import cl.duoc.cloro.ClorApp
import cl.duoc.cloro.ui.components.BotonPrincipal
import cl.duoc.cloro.ui.components.CampoValidado
import cl.duoc.cloro.ui.components.MensajeError
import cl.duoc.cloro.ui.components.Pantalla
import cl.duoc.cloro.ui.viewmodel.Fabrica
import cl.duoc.cloro.ui.viewmodel.RecuperarViewModel
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun RecuperarScreen(onBack: () -> Unit, onListo: () -> Unit) {
    val app = LocalContext.current.applicationContext as ClorApp
    val form: RecuperarViewModel = viewModel(factory = Fabrica { RecuperarViewModel(app.usuariosRepo) })
    val estado by form.estado.collectAsStateWithLifecycle()
    val errores by form.errores.collectAsStateWithLifecycle()
    val paso by form.paso.collectAsStateWithLifecycle()
    val codigoDemo by form.codigoDemo.collectAsStateWithLifecycle()
    val cargando by form.cargando.collectAsStateWithLifecycle()
    val mensaje by form.mensaje.collectAsStateWithLifecycle()

    Pantalla("Recuperar clave", onBack = onBack) {
        Column(
            Modifier
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                if (paso == 1) "Ingresa el correo de tu cuenta para generar un código de recuperación."
                else "Ingresa el código y elige tu nueva clave.",
                style = MaterialTheme.typography.bodyMedium
            )
            CampoValidado(
                valor = estado.correo,
                onCambio = form::onCorreo,
                etiqueta = "Correo",
                icono = Icons.Filled.Email,
                error = errores.correo,
                teclado = KeyboardOptions(keyboardType = KeyboardType.Email)
            )

            AnimatedVisibility(visible = paso == 2) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    // Demo: en producción el código llegaría por correo y no se mostraría aquí.
                    Card(Modifier.padding(vertical = 4.dp)) {
                        Text(
                            "Código de recuperación (demo): ${codigoDemo.orEmpty()}",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    CampoValidado(
                        valor = estado.codigo,
                        onCambio = form::onCodigo,
                        etiqueta = "Código de 6 dígitos",
                        icono = Icons.Filled.Pin,
                        error = errores.codigo,
                        teclado = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    CampoValidado(
                        valor = estado.nuevaClave,
                        onCambio = form::onNuevaClave,
                        etiqueta = "Nueva clave",
                        icono = Icons.Filled.Lock,
                        error = errores.nuevaClave,
                        esClave = true,
                        teclado = KeyboardOptions(keyboardType = KeyboardType.Password),
                        ayuda = "Mínimo 6 caracteres y un número"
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
                }
            }

            MensajeError(mensaje)
            if (paso == 1) {
                BotonPrincipal("Enviar código", cargando, form::solicitarCodigo, Modifier.padding(top = 8.dp))
            } else {
                BotonPrincipal(
                    "Cambiar clave",
                    cargando,
                    { form.restablecer(onListo) },
                    Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
