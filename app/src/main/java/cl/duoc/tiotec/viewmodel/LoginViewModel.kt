package cl.duoc.tiotec.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tiotec.TioTecApp
import cl.duoc.tiotec.data.local.PerfilEntity
import cl.duoc.tiotec.data.remote.ErroresApi
import cl.duoc.tiotec.data.repository.UsuarioRepository
import cl.duoc.tiotec.utils.Validaciones
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

data class LoginUiState(
    val correo: String = "",
    val errorCorreo: String? = null,
    val clave: String = "",
    val errorClave: String? = null,
    val cargando: Boolean = false,
    // Error que no es de un campo: credenciales incorrectas o servidor apagado
    val errorGeneral: String? = null
)

/**
 * Inicio de sesión contra ms-usuarios.
 * Si el login sale bien, el repositorio guarda la sesión en Room y "sesion" deja de ser null:
 * la pantalla lo observa y navega sola a Inicio.
 */
class LoginViewModel(private val repositorio: UsuarioRepository) : ViewModel() {

    private val _ui = MutableStateFlow(LoginUiState())
    val ui: StateFlow<LoginUiState> = _ui.asStateFlow()

    val sesion: StateFlow<PerfilEntity?> = repositorio.sesion
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun onCorreoChange(valor: String) = _ui.update {
        it.copy(correo = valor, errorCorreo = Validaciones.correo(valor), errorGeneral = null)
    }

    fun onClaveChange(valor: String) = _ui.update {
        it.copy(clave = valor, errorClave = Validaciones.claveIngresada(valor), errorGeneral = null)
    }

    fun ingresar() {
        val actual = _ui.value
        if (actual.cargando) return
        val revisado = actual.copy(
            errorCorreo = Validaciones.correo(actual.correo),
            errorClave = Validaciones.claveIngresada(actual.clave)
        )
        if (revisado.errorCorreo != null || revisado.errorClave != null) {
            _ui.value = revisado
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, errorGeneral = null) }
            try {
                repositorio.login(actual.correo, actual.clave)
                _ui.update { it.copy(cargando = false, clave = "") }
            } catch (e: HttpException) {
                // El servidor respondió: 401 credenciales, 400 datos mal formados...
                _ui.update { it.copy(cargando = false, errorGeneral = ErroresApi.mensaje(e)) }
            } catch (e: IOException) {
                // No hubo respuesta: ms-usuarios apagado o sin red
                _ui.update { it.copy(cargando = false, errorGeneral = ErroresApi.SIN_CONEXION) }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TioTecApp
                LoginViewModel(app.usuarioRepository)
            }
        }
    }
}
