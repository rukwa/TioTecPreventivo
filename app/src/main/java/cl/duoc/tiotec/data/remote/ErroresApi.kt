package cl.duoc.tiotec.data.remote

import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException

/**
 * Traduce las excepciones de red a un mensaje claro para mostrar en pantalla.
 * - HttpException: el servidor respondió con error (401, 403, 404, 409...). Se lee el {"error": "..."} del cuerpo.
 * - IOException: no hubo respuesta (microservicio apagado, sin red, tiempo agotado).
 */
object ErroresApi {

    const val SIN_CONEXION = "No se pudo conectar con el servidor. Revisa que los microservicios estén encendidos."
    const val INESPERADO = "Ocurrió un error inesperado. Intenta de nuevo."

    fun mensaje(error: Throwable): String = when (error) {
        is HttpException -> leerCuerpo(error) ?: porCodigo(error.code())
        is IOException -> SIN_CONEXION
        else -> INESPERADO
    }

    fun porCodigo(codigo: Int): String = when (codigo) {
        400 -> "Revisa los datos ingresados"
        401 -> "Correo o contraseña incorrectos"
        403 -> "No tienes permiso para hacer esto"
        404 -> "No se encontró lo que buscas"
        409 -> "Ese correo ya tiene una cuenta"
        else -> "Error del servidor ($codigo)"
    }

    /** {"error": "Correo o contraseña incorrectos"} o {"clave": "La contraseña debe..."} → el primer mensaje. */
    private fun leerCuerpo(error: HttpException): String? {
        return try {
            val texto = error.response()?.errorBody()?.string()
            if (texto.isNullOrBlank()) return null
            val mapa = Gson().fromJson(texto, Map::class.java) ?: return null
            (mapa["error"] as? String) ?: mapa.values.firstOrNull()?.toString()
        } catch (e: Exception) {
            // El cuerpo no era JSON: usamos el mensaje según el código
            null
        }
    }
}
