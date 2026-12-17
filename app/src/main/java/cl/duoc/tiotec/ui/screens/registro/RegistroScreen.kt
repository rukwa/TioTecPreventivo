package cl.duoc.tiotec.ui.screens.registro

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tiotec.ui.components.AvisoError
import cl.duoc.tiotec.ui.components.CampoClave
import cl.duoc.tiotec.ui.components.CampoConError
import cl.duoc.tiotec.ui.components.CasillaConError
import cl.duoc.tiotec.ui.components.SelectorOpciones
import cl.duoc.tiotec.utils.Validaciones
import cl.duoc.tiotec.viewmodel.RegistroViewModel

/** Registro de usuarios. Cada campo muestra su propio error, que calcula el ViewModel. */
@Composable
fun RegistroScreen(
    alRegistrar: () -> Unit,
    volver: () -> Unit,
    viewModel: RegistroViewModel = viewModel(factory = RegistroViewModel.Factory)
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()

    LaunchedEffect(ui.registrado) {
        if (ui.registrado) alRegistrar()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Crear cuenta", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Usa solo datos ficticios. Tu cuenta parte con el rol Usuario.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        CampoConError(
            valor = ui.nombre,
            onValorChange = viewModel::onNombreChange,
            etiqueta = "Nombre",
            error = ui.errorNombre
        )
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
            error = ui.errorClave,
            ayuda = "Mínimo ${Validaciones.LARGO_CLAVE} caracteres, con una letra y un número"
        )
        CampoClave(
            valor = ui.confirmacion,
            onValorChange = viewModel::onConfirmacionChange,
            etiqueta = "Repetir contraseña",
            error = ui.errorConfirmacion
        )
        SelectorOpciones(
            titulo = "Nivel de experiencia digital",
            opciones = RegistroViewModel.NIVELES,
            seleccion = ui.nivel,
            onSeleccion = viewModel::onNivelChange,
            error = ui.errorNivel
        )
        CasillaConError(
            texto = "Confirmo que usaré solo datos ficticios",
            marcada = ui.datosFicticios,
            onCambio = viewModel::onDatosFicticiosChange,
            error = ui.errorFicticios
        )

        AvisoError(ui.errorGeneral)

        Button(
            onClick = viewModel::registrar,
            enabled = !ui.enviando,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (ui.enviando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text("Crear cuenta")
            }
        }
        TextButton(onClick = volver, modifier = Modifier.fillMaxWidth()) { Text("Ya tengo cuenta") }
    }
}
