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

/** La recuperación tiene dos pasos: pedir el código y luego cambiar la contraseña. */
enum class PasoRecuperacion { PEDIR_CODIGO, CAMBIAR_CLAVE }

data class RecuperarUiState(
    val paso: PasoRecuperacion = PasoRecuperacion.PEDIR_CODIGO,
    val correo: String = "",
    val errorCorreo: String? = null,
    // Lo que respondió el servidor (simulación del correo que llegaría)
    val codigoRecibido: String? = null,
    val aviso: String? = null,
    val minutosVigencia: Int = 0,
    val codigo: String = "",
    val errorCodigo: String? = null,
    val claveNueva: String = "",
    val errorClave: String? = null,
    val confirmacion: String = "",
    val errorConfirmacion: String? = null,
    val cargando: Boolean = false,
    val errorGeneral: String? = null,
    // true cuando la contraseña se cambió: la pantalla vuelve al login
    val listo: Boolean = false
)

/**
 * Recuperar contraseña con ms-usuarios:
 * 1) POST /recuperar → el servidor genera un código de 6 números que vence en 10 minutos.
 * 2) POST /restablecer → con ese código se guarda la contraseña nueva.
 */
class RecuperarViewModel(private val repositorio: UsuarioRepository) : ViewModel() {

    private val _ui = MutableStateFlow(RecuperarUiState())
    val ui: StateFlow<RecuperarUiState> = _ui.asStateFlow()

    fun onCorreoChange(valor: String) =
        _ui.update { it.copy(correo = valor, errorCorreo = Validaciones.correo(valor), errorGeneral = null) }

    fun onCodigoChange(valor: String) =
        _ui.update { it.copy(codigo = valor, errorCodigo = Validaciones.codigo(valor), errorGeneral = null) }

    fun onClaveNuevaChange(valor: String) = _ui.update {
        it.copy(
            claveNueva = valor,
            errorClave = Validaciones.clave(valor),
            errorConfirmacion = if (it.confirmacion.isEmpty()) null else Validaciones.confirmacion(valor, it.confirmacion)
        )
    }

    fun onConfirmacionChange(valor: String) =
        _ui.update { it.copy(confirmacion = valor, errorConfirmacion = Validaciones.confirmacion(it.claveNueva, valor)) }

    /** Paso 1: pide el código para el correo ingresado. */
    fun pedirCodigo() {
        val actual = _ui.value
        if (actual.cargando) return
        val errorCorreo = Validaciones.correo(actual.correo)
        if (errorCorreo != null) {
            _ui.update { it.copy(errorCorreo = errorCorreo) }
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, errorGeneral = null) }
            try {
                val respuesta = repositorio.solicitarCodigo(actual.correo)
                _ui.update {
                    it.copy(
                        cargando = false,
                        paso = PasoRecuperacion.CAMBIAR_CLAVE,
                        codigoRecibido = respuesta.codigo,
                        aviso = respuesta.aviso,
                        minutosVigencia = respuesta.minutosVigencia
                    )
                }
            } catch (e: HttpException) {
                // 404: no hay una cuenta con ese correo
                _ui.update { it.copy(cargando = false, errorGeneral = ErroresApi.mensaje(e)) }
            } catch (e: IOException) {
                _ui.update { it.copy(cargando = false, errorGeneral = ErroresApi.SIN_CONEXION) }
            }
        }
    }

    /** Paso 2: valida el código y la contraseña nueva, y la guarda en el servidor. */
    fun cambiarClave() {
        val actual = _ui.value
        if (actual.cargando) return
        val revisado = actual.copy(
            errorCodigo = Validaciones.codigo(actual.codigo),
            errorClave = Validaciones.clave(actual.claveNueva),
            errorConfirmacion = Validaciones.confirmacion(actual.claveNueva, actual.confirmacion)
        )
        if (revisado.errorCodigo != null || revisado.errorClave != null || revisado.errorConfirmacion != null) {
            _ui.value = revisado
            return
        }
        viewModelScope.launch {
            _ui.update { it.copy(cargando = true, errorGeneral = null) }
            try {
                repositorio.restablecerClave(actual.correo, actual.codigo, actual.claveNueva)
                _ui.update { it.copy(cargando = false, listo = true) }
            } catch (e: HttpException) {
                // 400: el código es incorrecto o ya venció
                _ui.update { it.copy(cargando = false, errorGeneral = ErroresApi.mensaje(e)) }
            } catch (e: IOException) {
                _ui.update { it.copy(cargando = false, errorGeneral = ErroresApi.SIN_CONEXION) }
            }
        }
    }

    /** Vuelve al paso 1 para pedir otro código (por ejemplo, si venció). */
    fun pedirOtroCodigo() = _ui.update {
        RecuperarUiState(correo = it.correo)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as TioTecApp
                RecuperarViewModel(app.usuarioRepository)
            }
        }
    }
}
