package cl.duoc.tiotec.ui.screens.login

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tiotec.R
import cl.duoc.tiotec.ui.components.AvisoError
import cl.duoc.tiotec.ui.components.CampoClave
import cl.duoc.tiotec.ui.components.CampoConError
import cl.duoc.tiotec.viewmodel.LoginViewModel

/**
 * Inicio de sesión. La pantalla solo muestra el estado del ViewModel y le avisa cada cambio.
 * Cuando hay sesión guardada (recién iniciada o de antes), navega sola a Inicio.
 */
@Composable
fun LoginScreen(
    alIngresar: () -> Unit,
    irARegistro: () -> Unit,
    irARecuperar: () -> Unit,
    viewModel: LoginViewModel = viewModel(factory = LoginViewModel.Factory)
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val sesion by viewModel.sesion.collectAsStateWithLifecycle()

    LaunchedEffect(sesion) {
        if (sesion != null) alIngresar()
    }

    // Animación de entrada del logo y el título
    var mostrar by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { mostrar = true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = mostrar,
            enter = fadeIn(tween(600)) + slideInVertically(tween(600)) { -it / 2 }
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Logo propio del equipo (res/drawable/logo_tiotec.xml)
                Image(
                    painter = painterResource(R.drawable.logo_tiotec),
                    contentDescription = "Logo de TíoTec",
                    modifier = Modifier.size(96.dp)
                )
                Text("TíoTec Preventivo", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Tu seguridad digital, paso a paso",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        CampoConError(
            valor = ui.correo,
            onValorChange = viewModel::onCorreoChange,
            etiqueta = "Correo",
            error = ui.errorCorreo,
            tipoTeclado = KeyboardType.Email
        )
        CampoClave(
            valor = ui.clave,
            onValorChange = viewModel::onClaveChange,
            etiqueta = "Contraseña",
            error = ui.errorClave
        )

        AvisoError(ui.errorGeneral)

        Button(
            onClick = viewModel::ingresar,
            enabled = !ui.cargando,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (ui.cargando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text("Ingresar")
            }
        }

        TextButton(onClick = irARecuperar) { Text("¿Olvidaste tu contraseña?") }
        TextButton(onClick = irARegistro) { Text("¿No tienes cuenta? Crear una") }

        CuentasDePrueba()
    }
}

/** Las 4 cuentas que crea ms-usuarios la primera vez, una por rol, para la demostración. */
@Composable
private fun CuentasDePrueba() {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Cuentas de prueba", style = MaterialTheme.typography.titleSmall)
            Text("Usuario: usuario@tiotec.cl · Usuario123", style = MaterialTheme.typography.bodySmall)
            Text("Técnico: tecnico@tiotec.cl · Tecnico123", style = MaterialTheme.typography.bodySmall)
            Text("Editor: editor@tiotec.cl · Editor123", style = MaterialTheme.typography.bodySmall)
            Text("Administrador: admin@tiotec.cl · Admin123", style = MaterialTheme.typography.bodySmall)
        }
    }
}
