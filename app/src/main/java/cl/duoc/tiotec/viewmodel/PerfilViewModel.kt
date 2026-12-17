package cl.duoc.tiotec.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tiotec.TioTecApp
import cl.duoc.tiotec.data.local.PerfilEntity
import cl.duoc.tiotec.data.model.Rol
import cl.duoc.tiotec.data.remote.ErroresApi
import cl.duoc.tiotec.data.repository.UsuarioRepository
import cl.duoc.tiotec.utils.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

/** Lo que muestra "Mi perfil": datos de la sesión, campos editables y sus errores. */
data class PerfilUiState(
    val cargado: Boolean = false,
    val correo: String = "",
    val rol: Rol = Rol.Usuario,
    val nombre: String = "",
    val errorNombre: String? = null,
    val nivel: String? = null,
    val errorNivel: String? = null,
    val guardando: Boolean = false,
    val errorGeneral: String? = null,
    // Mensaje corto para mostrar una vez (Toast)
    val mensaje: String? = null,
    // true al cerrar sesión: la pantalla vuelve al login
    val sesionCerrada: Boolean = false
)

/**
 * Modificación de perfil y cierre de sesión.
 * Lee la sesión local (Room), guarda los cambios en ms-usuarios (PUT) y actualiza la copia local.
 */
class PerfilViewModel(private val repositorio: UsuarioRepository) : ViewModel() {

    private val _ui = MutableStateFlow(PerfilUiState())
    val ui: StateFlow<PerfilUiState> = _ui.asStateFlow()

    private var sesion: PerfilEntity? = null

    init {
        viewModelScope.launch {
            repositorio.sesion.collect { actual ->
                sesion = actual
                if (actual != null) {
                    _ui.update {
                        // La primera vez copia los datos al formulario; después solo actualiza el rol
                        if (it.cargado) it.copy(rol = Rol.desde(actual.rol))
                        else it.copy(
                            cargado = true,
                            correo = actual.correo,
                            rol = Rol.desde(actual.rol),
                            nombre = actual.nombre,
                            nivel = actual.nivelExperiencia
                        )
                    }
                }
            }
        }
    }

    fun onNombreChange(valor: String) =
        _ui.update { it.copy(nombre = valor, errorNombre = Validaciones.nombre(valor), errorGeneral = null) }

    fun onNivelChange(valor: String) = _ui.update { it.copy(nivel = valor, errorNivel = null) }

    /** PUT /api/usuarios/{id} con el nombre y el nivel nuevos. */
    fun guardar() {
        val actual = sesion ?: return
        val estado = _ui.value
        if (estado.guardando) return
        val revisado = estado.copy(
            errorNombre = Validaciones.nombre(estado.nombre),
            errorNivel = Validaciones.seleccion(estado.nivel)
        )
        if (revisado.errorNombre != null || revisado.errorNivel != null) {
            _ui.value = revisado
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(guardando = true, errorGeneral = null) }
            try {
                repositorio.actualizarPerfil(actual, estado.nombre, estado.nivel.orEmpty())
                _ui.update { it.copy(guardando = false, mensaje = "Perfil actualizado") }
            } catch (e: HttpException) {
                _ui.update { it.copy(guardando = false, errorGeneral = ErroresApi.mensaje(e)) }
            } catch (e: IOException) {
                _ui.update { it.copy(guardando = false, errorGeneral = ErroresApi.SIN_CONEXION) }
            }
        }
    }

    /** Borra la sesión local. La cuenta sigue existiendo en el servidor. */
    fun cerrarSesion() {
        viewModelScope.launch {
            repositorio.cerrarSesion()
            _ui.update { it.copy(sesionCerrada = true) }
        }
    }

    fun mensajeMostrado() = _ui.update { it.copy(mensaje = null) }

    companion object {
        val NIVELES = RegistroViewModel.NIVELES

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TioTecApp
                PerfilViewModel(app.usuarioRepository)
            }
        }
    }
}
