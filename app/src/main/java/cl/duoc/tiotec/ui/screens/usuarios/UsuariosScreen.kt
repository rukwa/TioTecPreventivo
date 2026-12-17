package cl.duoc.tiotec.ui.screens.usuarios

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import cl.duoc.tiotec.data.model.Rol
import cl.duoc.tiotec.data.remote.dto.UsuarioDto
import cl.duoc.tiotec.ui.components.AvisoError
import cl.duoc.tiotec.viewmodel.UsuariosViewModel

/**
 * Gestión de usuarios para el Administrador: cambiar el rol con los chips y eliminar.
 * La lista anima los cambios (animateItem) cuando un usuario se elimina o cambia de lugar.
 */
@Composable
fun UsuariosScreen(
    viewModel: UsuariosViewModel = viewModel(factory = UsuariosViewModel.Factory)
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var porEliminar by remember { mutableStateOf<UsuarioDto?>(null) }

    LaunchedEffect(ui.mensaje) {
        ui.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.mensajeMostrado()
        }
    }

    if (ui.accesoDenegado) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Gestionar usuarios", style = MaterialTheme.typography.headlineMedium)
            AvisoError("Solo un Administrador puede ver esta pantalla.")
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Gestionar usuarios",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = viewModel::cargar) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar")
                    }
                }
                Text(
                    "Toca un rol para asignarlo. Los cambios se guardan en ms-usuarios.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item { AvisoError(ui.errorGeneral) }
        if (ui.cargando && ui.usuarios.isEmpty()) {
            item { CircularProgressIndicator(Modifier.padding(24.dp)) }
        }
        items(ui.usuarios, key = { it.id }) { usuario ->
            TarjetaUsuario(
                usuario = usuario,
                esYo = usuario.id == ui.adminId,
                onCambiarRol = { rol -> viewModel.cambiarRol(usuario, rol) },
                onEliminar = { porEliminar = usuario },
                modifier = Modifier.animateItem()
            )
        }
    }

    porEliminar?.let { usuario ->
        AlertDialog(
            onDismissRequest = { porEliminar = null },
            title = { Text("¿Eliminar a ${usuario.nombre}?") },
            text = { Text("Se borrará su cuenta de ms-usuarios. No se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminar(usuario)
                    porEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = { TextButton(onClick = { porEliminar = null }) { Text("Cancelar") } }
        )
    }
}

// FlowRow: los chips pasan a la línea siguiente si no caben
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TarjetaUsuario(
    usuario: UsuarioDto,
    esYo: Boolean,
    onCambiarRol: (Rol) -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (esYo) "${usuario.nombre} (tú)" else usuario.nombre,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(usuario.correo, style = MaterialTheme.typography.bodySmall)
                }
                // El administrador no puede eliminarse a sí mismo
                if (!esYo) {
                    IconButton(onClick = onEliminar) {
                        Icon(Icons.Filled.Delete, contentDescription = "Eliminar a ${usuario.nombre}")
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Rol.todos.forEach { rol ->
                    FilterChip(
                        selected = usuario.rol == rol.codigo,
                        onClick = { onCambiarRol(rol) },
                        enabled = !esYo,
                        label = { Text(rol.nombre) }
                    )
                }
            }
        }
    }
}
