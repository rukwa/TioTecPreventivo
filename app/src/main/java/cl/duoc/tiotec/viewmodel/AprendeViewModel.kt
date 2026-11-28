package cl.duoc.tiotec.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tiotec.TioTecApp
import cl.duoc.tiotec.data.model.Area
import cl.duoc.tiotec.data.model.ContenidoAprende
import cl.duoc.tiotec.data.remote.dto.ContenidoDto
import cl.duoc.tiotec.data.repository.ContenidoRepository
import cl.duoc.tiotec.utils.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Valores y errores del formulario de un contenido. id = null significa contenido nuevo. */
data class FormularioContenido(
    val id: Long? = null,
    // Nombre del área: "RESPALDOS", "ACTUALIZACIONES"...
    val area: String? = null,
    val errorArea: String? = null,
    val titulo: String = "",
    val errorTitulo: String? = null,
    val detalle: String = "",
    val errorDetalle: String? = null
) {
    val esNuevo: Boolean get() = id == null

    /** El área como texto para el selector ("Respaldos"). */
    val areaTitulo: String? get() = Area.entries.firstOrNull { it.name == area }?.titulo
}

data class AprendeUiState(
    val cargando: Boolean = false,
    val contenidos: List<ContenidoDto> = emptyList(),
    // true cuando el microservicio no respondió y se muestran los consejos guardados en la app
    val sinConexion: Boolean = false,
    val formulario: FormularioContenido? = null,
    val guardando: Boolean = false,
    // Mensaje corto para mostrar una vez (Toast)
    val mensaje: String? = null
) {
    fun contenidosDe(area: Area): List<ContenidoDto> = contenidos.filter { it.area == area.name }
}

/**
 * Pantalla "Aprende": lee, crea, edita y elimina contenidos en el microservicio ms-contenidos.
 * Si el servidor no responde, muestra los consejos que vienen dentro de la app (modo sin conexión).
 */
class AprendeViewModel(private val repositorio: ContenidoRepository) : ViewModel() {

    private val _ui = MutableStateFlow(AprendeUiState())
    val ui: StateFlow<AprendeUiState> = _ui.asStateFlow()

    init {
        cargar()
    }

    /** GET /api/contenidos */
    fun cargar() {
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true) }
            try {
                val lista = repositorio.listar()
                _ui.update { it.copy(cargando = false, contenidos = lista, sinConexion = false) }
            } catch (e: Exception) {
                _ui.update {
                    it.copy(cargando = false, contenidos = contenidosLocales(), sinConexion = true)
                }
            }
        }
    }

    fun nuevo(area: Area? = null) =
        _ui.update { it.copy(formulario = FormularioContenido(area = area?.name)) }

    fun editar(contenido: ContenidoDto) = _ui.update {
        it.copy(
            formulario = FormularioContenido(
                id = contenido.id,
                area = contenido.area,
                titulo = contenido.titulo,
                detalle = contenido.detalle
            )
        )
    }

    fun cerrarFormulario() = _ui.update { it.copy(formulario = null) }

    /** Aplica un cambio al formulario solo si está abierto. */
    private fun cambiar(cambio: (FormularioContenido) -> FormularioContenido) = _ui.update { estado ->
        val formulario = estado.formulario ?: return@update estado
        estado.copy(formulario = cambio(formulario))
    }

    /** El selector entrega el título ("Respaldos"); guardamos el nombre del área ("RESPALDOS"). */
    fun onAreaChange(titulo: String) = cambiar {
        it.copy(area = Area.entries.firstOrNull { area -> area.titulo == titulo }?.name, errorArea = null)
    }

    fun onTituloChange(valor: String) =
        cambiar { it.copy(titulo = valor, errorTitulo = Validaciones.largoMinimo(valor, LARGO_TITULO)) }

    fun onDetalleChange(valor: String) =
        cambiar { it.copy(detalle = valor, errorDetalle = Validaciones.largoMinimo(valor, LARGO_DETALLE)) }

    /** Valida todo; si está bien hace POST (nuevo) o PUT (edición) y recarga la lista. */
    fun guardar() {
        val f = _ui.value.formulario ?: return
        if (_ui.value.guardando) return
        val revisado = f.copy(
            errorArea = Validaciones.seleccion(f.area),
            errorTitulo = Validaciones.largoMinimo(f.titulo, LARGO_TITULO),
            errorDetalle = Validaciones.largoMinimo(f.detalle, LARGO_DETALLE)
        )
        if (revisado.errorArea != null || revisado.errorTitulo != null || revisado.errorDetalle != null) {
            _ui.update { it.copy(formulario = revisado) }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(guardando = true) }
            try {
                repositorio.guardar(
                    ContenidoDto(
                        id = f.id,
                        area = f.area.orEmpty(),
                        titulo = f.titulo.trim(),
                        detalle = f.detalle.trim()
                    )
                )
                val lista = repositorio.listar()
                _ui.update {
                    it.copy(
                        guardando = false,
                        formulario = null,
                        contenidos = lista,
                        mensaje = if (f.esNuevo) "Contenido agregado" else "Contenido actualizado"
                    )
                }
            } catch (e: Exception) {
                _ui.update { it.copy(guardando = false, mensaje = MENSAJE_ERROR) }
            }
        }
    }

    /** DELETE /api/contenidos/{id} */
    fun eliminar(contenido: ContenidoDto) {
        val id = contenido.id ?: return
        viewModelScope.launch {
            try {
                repositorio.eliminar(id)
                val lista = repositorio.listar()
                _ui.update { it.copy(contenidos = lista, mensaje = "Contenido eliminado") }
            } catch (e: Exception) {
                _ui.update { it.copy(mensaje = MENSAJE_ERROR) }
            }
        }
    }

    fun mensajeMostrado() = _ui.update { it.copy(mensaje = null) }

    /** Los 12 consejos que vienen en la app, para cuando no hay servidor. Sin id: no se pueden editar. */
    private fun contenidosLocales(): List<ContenidoDto> =
        ContenidoAprende.consejos.flatMap { (area, consejos) ->
            consejos.map { consejo -> ContenidoDto(area = area.name, titulo = "", detalle = consejo) }
        }

    companion object {
        const val LARGO_TITULO = 3
        const val LARGO_DETALLE = 10
        const val MENSAJE_ERROR = "No se pudo conectar con el servidor de contenidos"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TioTecApp
                AprendeViewModel(app.contenidoRepository)
            }
        }
    }
}
