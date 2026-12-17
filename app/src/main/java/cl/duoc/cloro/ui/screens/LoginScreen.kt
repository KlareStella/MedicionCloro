package cl.duoc.cloro.ui.screens

import cl.duoc.cloro.ClorApp
import cl.duoc.cloro.R
import cl.duoc.cloro.model.Sesion
import cl.duoc.cloro.ui.components.BotonPrincipal
import cl.duoc.cloro.ui.components.CampoValidado
import cl.duoc.cloro.ui.components.MensajeError
import cl.duoc.cloro.ui.viewmodel.Fabrica
import cl.duoc.cloro.ui.viewmodel.LoginViewModel
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun LoginScreen(
    onEntrar: (Sesion) -> Unit,
    onRegistro: () -> Unit,
    onRecuperar: () -> Unit
) {
    val app = LocalContext.current.applicationContext as ClorApp
    val form: LoginViewModel = viewModel(factory = Fabrica { LoginViewModel(app.usuariosRepo) })
    val estado by form.estado.collectAsStateWithLifecycle()
    val errores by form.errores.collectAsStateWithLifecycle()
    val cargando by form.cargando.collectAsStateWithLifecycle()
    val mensaje by form.mensaje.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .widthIn(max = 480.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher),
                contentDescription = "Logo de la app",
                modifier = Modifier.size(72.dp)
            )
            Text("Control de cloro", style = MaterialTheme.typography.headlineMedium)
            Text("Inicia sesión con tu cuenta", style = MaterialTheme.typography.bodyMedium)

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
                teclado = KeyboardOptions(keyboardType = KeyboardType.Password)
            )
            MensajeError(mensaje)

            BotonPrincipal(
                texto = "Ingresar",
                cargando = cargando,
                onClick = { form.ingresar(onEntrar) },
                modifier = Modifier.padding(top = 8.dp)
            )
            TextButton(onClick = onRecuperar) { Text("¿Olvidaste tu clave?") }
            TextButton(onClick = onRegistro) { Text("Crear una cuenta") }
        }
    }
}
