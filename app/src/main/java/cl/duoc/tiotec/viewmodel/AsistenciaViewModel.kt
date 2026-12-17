package cl.duoc.tiotec.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tiotec.TioTecApp
import cl.duoc.tiotec.data.model.Permiso
import cl.duoc.tiotec.data.model.Rol
import cl.duoc.tiotec.data.remote.dto.EstadoSolicitud
import cl.duoc.tiotec.data.remote.dto.SolicitudDto
import cl.duoc.tiotec.data.repository.DispositivoRepository
import cl.duoc.tiotec.data.repository.PerfilRepository
import cl.duoc.tiotec.data.repository.SolicitudRepository
import cl.duoc.tiotec.utils.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AsistenciaUiState(
    // Formulario
    val categoria: String? = null,
    val errorCategoria: String? = null,
    val dispositivo: String? = null,
    val errorDispositivo: String? = null,
    val descripcion: String = "",
    val errorDescripcion: String? = null,
    val enviando: Boolean = false,
    val enviada: Boolean = false,
    // Historial que viene del microservicio
    val cargando: Boolean = false,
    val solicitudes: List<SolicitudDto> = emptyList(),
    // Mensaje corto para mostrar una vez (Toast)
    val mensaje: String? = null
)

/**
 * Solicitudes de asistencia conectadas al microservicio ms-solicitudes:
 * crear (POST), listar (GET), avanzar el estado (PUT) y eliminar (DELETE).
 * Roles: cualquiera envía solicitudes; solo quien tiene ATENDER_SOLICITUDES
 * (Técnico y Administrador) cambia el estado o elimina.
 */
class AsistenciaViewModel(
    private val repoSolicitudes: SolicitudRepository,
    repoDispositivos: DispositivoRepository,
    perfil: PerfilRepository
) : ViewModel() {

    /** Rol del usuario conectado, leído de la sesión local (Room). */
    val rol: StateFlow<Rol> = perfil.perfil
        .map { Rol.desde(it?.rol) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Rol.Usuario)

    private fun puedeAtender(): Boolean {
        if (rol.value.puede(Permiso.ATENDER_SOLICITUDES)) return true
        _ui.update { it.copy(mensaje = MENSAJE_SIN_PERMISO) }
        return false
    }

    /** Los dispositivos registrados en Room más la opción "Otro dispositivo". */
    val opcionesDispositivo: StateFlow<List<String>> = repoDispositivos.dispositivos
        .map { lista -> lista.map { it.nombre } + OTRO_DISPOSITIVO }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf(OTRO_DISPOSITIVO))

    private val _ui = MutableStateFlow(AsistenciaUiState())
    val ui: StateFlow<AsistenciaUiState> = _ui.asStateFlow()

    init {
        cargar()
    }

    /** GET /api/solicitudes */
    fun cargar() {
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true) }
            try {
                val lista = repoSolicitudes.listar()
                _ui.update { it.copy(cargando = false, solicitudes = lista) }
            } catch (e: Exception) {
                _ui.update { it.copy(cargando = false, mensaje = MENSAJE_ERROR) }
            }
        }
    }

    fun onCategoriaChange(valor: String) =
        _ui.update { it.copy(categoria = valor, errorCategoria = null, enviada = false) }

    fun onDispositivoChange(valor: String) =
        _ui.update { it.copy(dispositivo = valor, errorDispositivo = null, enviada = false) }

    fun onDescripcionChange(valor: String) = _ui.update {
        it.copy(
            descripcion = valor,
            errorDescripcion = Validaciones.largoMinimo(valor, LARGO_MINIMO),
            enviada = false
        )
    }

    /** Valida el formulario; si está bien hace POST y recarga el historial. */
    fun enviar() {
        val actual = _ui.value
        if (actual.enviando) return
        val revisado = actual.copy(
            errorCategoria = Validaciones.seleccion(actual.categoria),
            errorDispositivo = Validaciones.seleccion(actual.dispositivo),
            errorDescripcion = Validaciones.largoMinimo(actual.descripcion, LARGO_MINIMO)
        )
        if (revisado.errorCategoria != null || revisado.errorDispositivo != null || revisado.errorDescripcion != null) {
            _ui.value = revisado
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(enviando = true) }
            try {
                repoSolicitudes.enviar(
                    SolicitudDto(
                        categoria = actual.categoria.orEmpty(),
                        dispositivo = actual.dispositivo.orEmpty(),
                        descripcion = actual.descripcion.trim()
                    )
                )
                val lista = repoSolicitudes.listar()
                // Limpia el formulario y deja el historial actualizado
                _ui.value = AsistenciaUiState(enviada = true, solicitudes = lista)
            } catch (e: Exception) {
                _ui.update { it.copy(enviando = false, mensaje = MENSAJE_ERROR) }
            }
        }
    }

    /** PUT: Enviada → En revisión → Resuelta. */
    fun avanzarEstado(solicitud: SolicitudDto) {
        if (!puedeAtender()) return
        val siguiente = EstadoSolicitud.desde(solicitud.estado).siguiente() ?: return
        viewModelScope.launch {
            try {
                repoSolicitudes.cambiarEstado(solicitud, siguiente)
                val lista = repoSolicitudes.listar()
                _ui.update { it.copy(solicitudes = lista, mensaje = "Estado: ${siguiente.etiqueta}") }
            } catch (e: Exception) {
                _ui.update { it.copy(mensaje = MENSAJE_ERROR) }
            }
        }
    }

    /** DELETE /api/solicitudes/{id} */
    fun eliminar(solicitud: SolicitudDto) {
        if (!puedeAtender()) return
        val id = solicitud.id ?: return
        viewModelScope.launch {
            try {
                repoSolicitudes.eliminar(id)
                val lista = repoSolicitudes.listar()
                _ui.update { it.copy(solicitudes = lista, mensaje = "Solicitud eliminada") }
            } catch (e: Exception) {
                _ui.update { it.copy(mensaje = MENSAJE_ERROR) }
            }
        }
    }

    fun mensajeMostrado() = _ui.update { it.copy(mensaje = null) }

    companion object {
        const val LARGO_MINIMO = 20
        const val OTRO_DISPOSITIVO = "Otro dispositivo"
        const val MENSAJE_ERROR = "No se pudo conectar con el servidor de solicitudes"
        const val MENSAJE_SIN_PERMISO = "Solo un Técnico o un Administrador puede atender solicitudes"
        val CATEGORIAS = listOf("Respaldos", "Actualizaciones", "Contraseñas y acceso", "Recuperar una cuenta")

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TioTecApp
                AsistenciaViewModel(app.solicitudRepository, app.dispositivoRepository, app.perfilRepository)
            }
        }
    }
}
