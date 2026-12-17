package cl.duoc.tiotec.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tiotec.TioTecApp
import cl.duoc.tiotec.data.model.Permiso
import cl.duoc.tiotec.data.model.Rol
import cl.duoc.tiotec.data.remote.ErroresApi
import cl.duoc.tiotec.data.remote.dto.UsuarioDto
import cl.duoc.tiotec.data.repository.UsuarioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class UsuariosUiState(
    val cargando: Boolean = false,
    val usuarios: List<UsuarioDto> = emptyList(),
    // id del administrador conectado: no puede quitarse el rol ni eliminarse
    val adminId: Long = 0,
    val accesoDenegado: Boolean = false,
    val errorGeneral: String? = null,
    // Mensaje corto para mostrar una vez (Toast)
    val mensaje: String? = null
)

/**
 * Gestión de usuarios (solo Administrador): listar, cambiar el rol y eliminar en ms-usuarios.
 * Se revisa el permiso aquí y también en el servidor, que responde 403 si quien pide no es ADMIN.
 */
class UsuariosViewModel(private val repositorio: UsuarioRepository) : ViewModel() {

    private val _ui = MutableStateFlow(UsuariosUiState())
    val ui: StateFlow<UsuariosUiState> = _ui.asStateFlow()

    init {
        viewModelScope.launch {
            val sesion = repositorio.sesion.first()
            if (sesion == null || !Rol.desde(sesion.rol).puede(Permiso.GESTIONAR_USUARIOS)) {
                _ui.update { it.copy(accesoDenegado = true) }
                return@launch
            }
            _ui.update { it.copy(adminId = sesion.usuarioId) }
            cargar()
        }
    }

    /** GET /api/usuarios */
    fun cargar() {
        if (_ui.value.accesoDenegado) return
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, errorGeneral = null) }
            ejecutar {
                val lista = repositorio.listarUsuarios(_ui.value.adminId)
                _ui.update { it.copy(cargando = false, usuarios = lista) }
            }
        }
    }

    /** PUT /api/usuarios/{id}/rol */
    fun cambiarRol(usuario: UsuarioDto, rol: Rol) {
        if (usuario.rol == rol.codigo || usuario.id == _ui.value.adminId) return
        viewModelScope.launch {
            ejecutar {
                repositorio.cambiarRol(_ui.value.adminId, usuario.id, rol)
                val lista = repositorio.listarUsuarios(_ui.value.adminId)
                _ui.update { it.copy(usuarios = lista, mensaje = "${usuario.nombre} ahora es ${rol.nombre}") }
            }
        }
    }

    /** DELETE /api/usuarios/{id} */
    fun eliminar(usuario: UsuarioDto) {
        if (usuario.id == _ui.value.adminId) return
        viewModelScope.launch {
            ejecutar {
                repositorio.eliminarUsuario(_ui.value.adminId, usuario.id)
                val lista = repositorio.listarUsuarios(_ui.value.adminId)
                _ui.update { it.copy(usuarios = lista, mensaje = "Usuario eliminado") }
            }
        }
    }

    fun mensajeMostrado() = _ui.update { it.copy(mensaje = null) }

    /** Manejo de excepciones en un solo lugar para las tres operaciones. */
    private suspend fun ejecutar(accion: suspend () -> Unit) {
        try {
            accion()
        } catch (e: HttpException) {
            // 403: quien pide ya no es administrador · 404: el usuario ya no existe
            _ui.update { it.copy(cargando = false, errorGeneral = ErroresApi.mensaje(e)) }
        } catch (e: IOException) {
            _ui.update { it.copy(cargando = false, errorGeneral = ErroresApi.SIN_CONEXION) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TioTecApp
                UsuariosViewModel(app.usuarioRepository)
            }
        }
    }
}
