package cl.duoc.tiotec.ui.screens.asistencia

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tiotec.data.remote.dto.EstadoSolicitud
import cl.duoc.tiotec.data.model.Permiso
import cl.duoc.tiotec.data.remote.dto.SolicitudDto
import cl.duoc.tiotec.ui.components.CampoConError
import cl.duoc.tiotec.ui.components.SelectorOpciones
import cl.duoc.tiotec.utils.Fechas
import cl.duoc.tiotec.viewmodel.AsistenciaViewModel

/**
 * Formulario 3: solicitud de asistencia técnica.
 * EP4: las solicitudes se guardan en el microservicio ms-solicitudes.
 * Desde aquí se crean (POST), se listan (GET), se avanza su estado (PUT) y se eliminan (DELETE).
 */
@Composable
fun AsistenciaScreen(
    viewModel: AsistenciaViewModel = viewModel(factory = AsistenciaViewModel.Factory)
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val opcionesDispositivo by viewModel.opcionesDispositivo.collectAsStateWithLifecycle()
    val rol by viewModel.rol.collectAsStateWithLifecycle()
    // Polimorfismo: la pantalla no sabe qué rol es, solo pregunta si puede
    val puedeAtender = rol.puede(Permiso.ATENDER_SOLICITUDES)
    val context = LocalContext.current

    // Muestra cada mensaje una sola vez
    LaunchedEffect(ui.mensaje) {
        ui.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.mensajeMostrado()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Solicitar asistencia", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Cuéntanos qué necesitas y un técnico de TíoTec revisará tu solicitud.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        SelectorOpciones(
            titulo = "Categoría",
            opciones = AsistenciaViewModel.CATEGORIAS,
            seleccion = ui.categoria,
            onSeleccion = viewModel::onCategoriaChange,
            error = ui.errorCategoria
        )
        SelectorOpciones(
            titulo = "Dispositivo",
            opciones = opcionesDispositivo,
            seleccion = ui.dispositivo,
            onSeleccion = viewModel::onDispositivoChange,
            error = ui.errorDispositivo
        )
        CampoConError(
            valor = ui.descripcion,
            onValorChange = viewModel::onDescripcionChange,
            etiqueta = "Describe el problema",
            error = ui.errorDescripcion,
            lineas = 4,
            ayuda = "${ui.descripcion.trim().length}/${AsistenciaViewModel.LARGO_MINIMO} caracteres mínimos"
        )

        Button(
            onClick = viewModel::enviar,
            enabled = !ui.enviando,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            if (ui.enviando) {
                CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
                Text("Enviar solicitud")
            }
        }

        // Confirmación animada después de enviar
        AnimatedVisibility(visible = ui.enviada) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Text("Solicitud enviada al servidor. Puedes ver su estado más abajo.")
                }
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Mis solicitudes", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            IconButton(onClick = viewModel::cargar) {
                Icon(Icons.Filled.Refresh, contentDescription = "Actualizar solicitudes")
            }
        }

        when {
            ui.cargando && ui.solicitudes.isEmpty() -> Box(
                Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            ui.solicitudes.isEmpty() -> Text(
                "No hay solicitudes. Si el servidor está apagado, enciéndelo y presiona Actualizar.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            else -> ui.solicitudes.forEach { solicitud ->
                TarjetaSolicitud(
                    solicitud = solicitud,
                    puedeAtender = puedeAtender,
                    onAvanzar = { viewModel.avanzarEstado(solicitud) },
                    onEliminar = { viewModel.eliminar(solicitud) }
                )
            }
        }
    }
}

@Composable
private fun TarjetaSolicitud(
    solicitud: SolicitudDto,
    puedeAtender: Boolean,
    onAvanzar: () -> Unit,
    onEliminar: () -> Unit
) {
    val estado = EstadoSolicitud.desde(solicitud.estado)
    val siguiente = estado.siguiente()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${solicitud.categoria} · ${solicitud.dispositivo}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (puedeAtender) {
                    IconButton(onClick = onEliminar) {
                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar solicitud")
                    }
                }
            }
            Text(
                solicitud.descripcion,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    Fechas.formatearIso(solicitud.fecha),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                EtiquetaEstado(estado)
            }
            // Solo Técnico o Administrador cambian el estado
            if (siguiente != null && puedeAtender) {
                TextButton(onClick = onAvanzar) {
                    Text("Pasar a: ${siguiente.etiqueta}")
                }
            }
        }
    }
}

@Composable
private fun EtiquetaEstado(estado: EstadoSolicitud) {
    val color = when (estado) {
        EstadoSolicitud.ENVIADA -> MaterialTheme.colorScheme.tertiaryContainer
        EstadoSolicitud.EN_REVISION -> MaterialTheme.colorScheme.primaryContainer
        EstadoSolicitud.RESUELTA -> MaterialTheme.colorScheme.secondaryContainer
    }
    Surface(shape = RoundedCornerShape(50), color = color) {
        Text(
            estado.etiqueta,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
        )
    }
}
