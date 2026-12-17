package cl.duoc.tiotec.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.tiotec.TioTecApp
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

/** Valores y errores de cada campo del registro. */
data class RegistroUiState(
    val nombre: String = "",
    val errorNombre: String? = null,
    val correo: String = "",
    val errorCorreo: String? = null,
    val clave: String = "",
    val errorClave: String? = null,
    val confirmacion: String = "",
    val errorConfirmacion: String? = null,
    val nivel: String? = null,
    val errorNivel: String? = null,
    val datosFicticios: Boolean = false,
    val errorFicticios: String? = null,
    val enviando: Boolean = false,
    val errorGeneral: String? = null,
    // true cuando la cuenta se creó: la pantalla navega a Inicio
    val registrado: Boolean = false
)

/**
 * Registro de usuarios: valida cada campo con Validaciones.kt (fuera de la pantalla)
 * y, si todo está bien, crea la cuenta en ms-usuarios con rol USUARIO.
 */
class RegistroViewModel(private val repositorio: UsuarioRepository) : ViewModel() {

    private val _ui = MutableStateFlow(RegistroUiState())
    val ui: StateFlow<RegistroUiState> = _ui.asStateFlow()

    fun onNombreChange(valor: String) =
        _ui.update { it.copy(nombre = valor, errorNombre = Validaciones.nombre(valor)) }

    fun onCorreoChange(valor: String) =
        _ui.update { it.copy(correo = valor, errorCorreo = Validaciones.correo(valor), errorGeneral = null) }

    /** Al cambiar la clave también se revisa de nuevo la confirmación, si ya se escribió. */
    fun onClaveChange(valor: String) = _ui.update {
        it.copy(
            clave = valor,
            errorClave = Validaciones.clave(valor),
            errorConfirmacion = if (it.confirmacion.isEmpty()) null else Validaciones.confirmacion(valor, it.confirmacion)
        )
    }

    fun onConfirmacionChange(valor: String) =
        _ui.update { it.copy(confirmacion = valor, errorConfirmacion = Validaciones.confirmacion(it.clave, valor)) }

    fun onNivelChange(valor: String) = _ui.update { it.copy(nivel = valor, errorNivel = null) }

    fun onDatosFicticiosChange(marcado: Boolean) = _ui.update {
        it.copy(datosFicticios = marcado, errorFicticios = Validaciones.aceptado(marcado, MENSAJE_FICTICIOS))
    }

    fun registrar() {
        val actual = _ui.value
        if (actual.enviando) return
        val revisado = actual.copy(
            errorNombre = Validaciones.nombre(actual.nombre),
            errorCorreo = Validaciones.correo(actual.correo),
            errorClave = Validaciones.clave(actual.clave),
            errorConfirmacion = Validaciones.confirmacion(actual.clave, actual.confirmacion),
            errorNivel = Validaciones.seleccion(actual.nivel),
            errorFicticios = Validaciones.aceptado(actual.datosFicticios, MENSAJE_FICTICIOS)
        )
        val hayErrores = listOf(
            revisado.errorNombre, revisado.errorCorreo, revisado.errorClave,
            revisado.errorConfirmacion, revisado.errorNivel, revisado.errorFicticios
        ).any { it != null }
        if (hayErrores) {
            _ui.value = revisado
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(enviando = true, errorGeneral = null) }
            try {
                repositorio.registrar(actual.nombre, actual.correo, actual.clave, actual.nivel.orEmpty())
                _ui.update { it.copy(enviando = false, registrado = true) }
            } catch (e: HttpException) {
                // 409: el correo ya tiene cuenta · 400: el servidor rechazó un campo
                _ui.update { it.copy(enviando = false, errorGeneral = ErroresApi.mensaje(e)) }
            } catch (e: IOException) {
                _ui.update { it.copy(enviando = false, errorGeneral = ErroresApi.SIN_CONEXION) }
            }
        }
    }

    companion object {
        val NIVELES = listOf("Básico", "Intermedio", "Avanzado")
        const val MENSAJE_FICTICIOS = "Debes confirmar que usarás datos ficticios"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TioTecApp
                RegistroViewModel(app.usuarioRepository)
            }
        }
    }
}
