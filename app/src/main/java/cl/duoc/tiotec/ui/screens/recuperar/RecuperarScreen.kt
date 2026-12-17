package cl.duoc.tiotec.ui.screens.recuperar

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tiotec.ui.components.AvisoError
import cl.duoc.tiotec.ui.components.CampoClave
import cl.duoc.tiotec.ui.components.CampoConError
import cl.duoc.tiotec.utils.Validaciones
import cl.duoc.tiotec.viewmodel.PasoRecuperacion
import cl.duoc.tiotec.viewmodel.RecuperarUiState
import cl.duoc.tiotec.viewmodel.RecuperarViewModel

/** Recuperar contraseña en dos pasos, con una transición animada entre ellos. */
@Composable
fun RecuperarScreen(
    alTerminar: () -> Unit,
    viewModel: RecuperarViewModel = viewModel(factory = RecuperarViewModel.Factory)
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(ui.listo) {
        if (ui.listo) {
            Toast.makeText(context, "Contraseña cambiada. Ya puedes iniciar sesión.", Toast.LENGTH_LONG).show()
            alTerminar()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Recuperar contraseña", style = MaterialTheme.typography.headlineMedium)

        // Animación: el paso 2 entra desde la derecha y el paso 1 sale hacia la izquierda
        AnimatedContent(
            targetState = ui.paso,
            transitionSpec = {
                (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
            },
            label = "paso_recuperacion"
        ) { paso ->
            when (paso) {
                PasoRecuperacion.PEDIR_CODIGO -> PasoPedirCodigo(ui, viewModel)
                PasoRecuperacion.CAMBIAR_CLAVE -> PasoCambiarClave(ui, viewModel)
            }
        }

        AvisoError(ui.errorGeneral)
        TextButton(onClick = alTerminar, modifier = Modifier.fillMaxWidth()) { Text("Volver al inicio de sesión") }
    }
}

@Composable
private fun PasoPedirCodigo(ui: RecuperarUiState, viewModel: RecuperarViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Escribe el correo de tu cuenta y te daremos un código para crear una contraseña nueva.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        CampoConError(
            valor = ui.correo,
            onValorChange = viewModel::onCorreoChange,
            etiqueta = "Correo",
            error = ui.errorCorreo,
            tipoTeclado = KeyboardType.Email
        )
        BotonConCarga(texto = "Pedir código", cargando = ui.cargando, onClick = viewModel::pedirCodigo)
    }
}

@Composable
private fun PasoCambiarClave(ui: RecuperarUiState, viewModel: RecuperarViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Simulación del correo: en producción el código no se mostraría aquí
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("Tu código", style = MaterialTheme.typography.labelLarge)
                Text(ui.codigoRecibido.orEmpty(), fontSize = 32.sp, fontWeight = FontWeight.Bold)
                Text("Vence en ${ui.minutosVigencia} minutos.", style = MaterialTheme.typography.bodySmall)
                Text(ui.aviso.orEmpty(), style = MaterialTheme.typography.bodySmall)
            }
        }
        CampoConError(
            valor = ui.codigo,
            onValorChange = viewModel::onCodigoChange,
            etiqueta = "Código de 6 números",
            error = ui.errorCodigo,
            tipoTeclado = KeyboardType.Number
        )
        CampoClave(
            valor = ui.claveNueva,
            onValorChange = viewModel::onClaveNuevaChange,
            etiqueta = "Contraseña nueva",
            error = ui.errorClave,
            ayuda = "Mínimo ${Validaciones.LARGO_CLAVE} caracteres, con una letra y un número"
        )
        CampoClave(
            valor = ui.confirmacion,
            onValorChange = viewModel::onConfirmacionChange,
            etiqueta = "Repetir contraseña nueva",
            error = ui.errorConfirmacion
        )
        BotonConCarga(texto = "Cambiar contraseña", cargando = ui.cargando, onClick = viewModel::cambiarClave)
        TextButton(onClick = viewModel::pedirOtroCodigo) { Text("Pedir otro código") }
    }
}

@Composable
private fun BotonConCarga(texto: String, cargando: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = !cargando,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        if (cargando) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Text(texto)
        }
    }
}
