package cl.duoc.tiotec.data.remote

import io.kotest.matchers.shouldBe
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Comprueba que cada excepción de red se convierte en un mensaje claro para la pantalla. */
class ErroresApiTest {

    private fun errorHttp(codigo: Int, cuerpo: String) = HttpException(
        Response.error<Unit>(codigo, cuerpo.toResponseBody("application/json".toMediaType()))
    )

    @Test
    fun usaElMensajeQueEnviaElServidor() {
        ErroresApi.mensaje(errorHttp(401, """{"error":"Correo o contraseña incorrectos"}""")) shouldBe
            "Correo o contraseña incorrectos"
    }

    @Test
    fun errorDeValidacion_usaElPrimerMensajeDeCampo() {
        ErroresApi.mensaje(errorHttp(400, """{"clave":"La contraseña debe tener al menos 8 caracteres"}""")) shouldBe
            "La contraseña debe tener al menos 8 caracteres"
    }

    @Test
    fun cuerpoVacioONoJson_usaElMensajeSegunElCodigo() {
        ErroresApi.mensaje(errorHttp(409, "")) shouldBe "Ese correo ya tiene una cuenta"
        ErroresApi.mensaje(errorHttp(403, "<html>")) shouldBe "No tienes permiso para hacer esto"
        ErroresApi.porCodigo(500) shouldBe "Error del servidor (500)"
    }

    @Test
    fun sinRespuesta_avisaQueNoHayConexion() {
        ErroresApi.mensaje(IOException("timeout")) shouldBe ErroresApi.SIN_CONEXION
        ErroresApi.mensaje(IllegalStateException()) shouldBe ErroresApi.INESPERADO
    }
}
