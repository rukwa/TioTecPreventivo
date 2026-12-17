package cl.duoc.tiotec.ui.screens.aprende

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.tiotec.data.model.Area
import cl.duoc.tiotec.data.model.Permiso
import cl.duoc.tiotec.data.remote.dto.ContenidoDto
import cl.duoc.tiotec.ui.components.CampoConError
import cl.duoc.tiotec.ui.components.SelectorOpciones
import cl.duoc.tiotec.viewmodel.AprendeUiState
import cl.duoc.tiotec.viewmodel.AprendeViewModel
import cl.duoc.tiotec.viewmodel.FormularioContenido

/**
 * Contenidos educativos por área, leídos desde el microservicio ms-contenidos.
 * Cada tarjeta se expande al tocarla. Con el botón + se agrega un contenido,
 * y cada consejo se puede editar o eliminar (CRUD completo desde la app).
 */
@Composable
fun AprendeScreen(
    viewModel: AprendeViewModel = viewModel(factory = AprendeViewModel.Factory)
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val rol by viewModel.rol.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Muestra cada mensaje una sola vez
    LaunchedEffect(ui.mensaje) {
        ui.mensaje?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            viewModel.mensajeMostrado()
        }
    }

    // Animación: cambia entre la lista y el formulario con un fundido
    Crossfade(targetState = ui.formulario != null, label = "aprende_formulario") { mostrarFormulario ->
        val formulario = ui.formulario
        if (mostrarFormulario && formulario != null) {
            EditorContenido(f = formulario, guardando = ui.guardando, viewModel = viewModel)
        } else {
            ListaContenidos(ui = ui, puedeEditar = rol.puede(Permiso.EDITAR_CONTENIDOS), viewModel = viewModel)
        }
    }
}

@Composable
private fun ListaContenidos(ui: AprendeUiState, puedeEditar: Boolean, viewModel: AprendeViewModel) {
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text("Aprende", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Consejos simples para cuidar tus dispositivos y cuentas. Toca un área para verlos.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (ui.sinConexion) {
                item { AvisoSinConexion(onReintentar = viewModel::cargar) }
            }
            if (ui.cargando && ui.contenidos.isEmpty()) {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            items(Area.entries) { area ->
                TarjetaArea(
                    area = area,
                    contenidos = ui.contenidosDe(area),
                    // Solo Editor o Administrador, y solo si el servidor responde
                    editable = puedeEditar && !ui.sinConexion,
                    onEditar = viewModel::editar,
                    onEliminar = viewModel::eliminar
                )
            }
        }
        // Solo se puede agregar cuando el microservicio responde y el rol lo permite
        if (puedeEditar && !ui.sinConexion) {
            FloatingActionButton(
                onClick = { viewModel.nuevo() },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Agregar contenido")
            }
        }
    }
}

@Composable
private fun AvisoSinConexion(onReintentar: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.CloudOff, contentDescription = null)
            Spacer(Modifier.width(12.dp))
            Text(
                "Sin conexión con el servidor: mostramos los consejos guardados en la app.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onReintentar) { Text("Reintentar") }
        }
    }
}

@Composable
private fun TarjetaArea(
    area: Area,
    contenidos: List<ContenidoDto>,
    editable: Boolean,
    onEditar: (ContenidoDto) -> Unit,
    onEliminar: (ContenidoDto) -> Unit
) {
    var abierta by rememberSaveable(area.name) { mutableStateOf(false) }
    // Animación: la flecha gira 180° al abrir la tarjeta
    val giro by animateFloatAsState(targetValue = if (abierta) 180f else 0f, label = "flecha_${area.name}")

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { abierta = !abierta }
    ) {
        // animateContentSize: la tarjeta crece suavemente al mostrar los consejos
        Column(
            Modifier
                .animateContentSize()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(iconoPara(area), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(area.titulo, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${area.descripcion} · ${contenidos.size} consejos",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = if (abierta) "Cerrar" else "Abrir",
                    modifier = Modifier.rotate(giro)
                )
            }
            if (abierta) {
                Spacer(Modifier.height(12.dp))
                if (contenidos.isEmpty()) {
                    Text(
                        "Todavía no hay consejos en esta área.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                contenidos.forEach { contenido ->
                    FilaContenido(
                        contenido = contenido,
                        editable = editable,
                        onEditar = { onEditar(contenido) },
                        onEliminar = { onEliminar(contenido) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilaContenido(
    contenido: ContenidoDto,
    editable: Boolean,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            if (contenido.titulo.isNotBlank()) {
                Text(contenido.titulo, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            }
            Text(contenido.detalle, style = MaterialTheme.typography.bodyLarge)
        }
        if (editable) {
            IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar contenido") }
            IconButton(onClick = onEliminar) { Icon(Icons.Filled.Delete, contentDescription = "Eliminar contenido") }
        }
    }
}

/** Formulario para crear o editar un contenido (validado igual que los demás formularios). */
@Composable
private fun EditorContenido(f: FormularioContenido, guardando: Boolean, viewModel: AprendeViewModel) {
    // El botón "atrás" del teléfono cierra el formulario en vez de salir de la pantalla
    BackHandler(onBack = viewModel::cerrarFormulario)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            if (f.esNuevo) "Nuevo contenido" else "Editar contenido",
            style = MaterialTheme.typography.headlineMedium
        )
        SelectorOpciones(
            titulo = "Área",
            opciones = Area.entries.map { it.titulo },
            seleccion = f.areaTitulo,
            onSeleccion = viewModel::onAreaChange,
            error = f.errorArea
        )
        CampoConError(
            valor = f.titulo,
            onValorChange = viewModel::onTituloChange,
            etiqueta = "Título",
            error = f.errorTitulo,
            ayuda = "Ej: Copia automática"
        )
        CampoConError(
            valor = f.detalle,
            onValorChange = viewModel::onDetalleChange,
            etiqueta = "Consejo",
            error = f.errorDetalle,
            lineas = 3,
            ayuda = "Mínimo ${AprendeViewModel.LARGO_DETALLE} caracteres"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = viewModel::cerrarFormulario, modifier = Modifier.weight(1f)) {
                Text("Cancelar")
            }
            Button(
                onClick = viewModel::guardar,
                enabled = !guardando,
                modifier = Modifier.weight(1f)
            ) {
                if (guardando) {
                    CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text("Guardar")
                }
            }
        }
    }
}

private fun iconoPara(area: Area): ImageVector = when (area) {
    Area.RESPALDOS -> Icons.Filled.CloudUpload
    Area.ACTUALIZACIONES -> Icons.Filled.SystemUpdate
    Area.AUTENTICACION -> Icons.Filled.Lock
    Area.RECUPERACION -> Icons.Filled.Restore
}
