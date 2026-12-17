package cl.duoc.tiotec.viewmodel

import cl.duoc.tiotec.MainDispatcherRule
import cl.duoc.tiotec.data.local.PerfilEntity
import cl.duoc.tiotec.data.remote.ErroresApi
import cl.duoc.tiotec.data.repository.UsuarioRepository
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas del inicio de sesión.
 * - Se mockea: UsuarioRepository (sin servidor ni Room).
 * - Se prueba: validación por campo y el mensaje que ve el usuario en cada error.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val repositorio: UsuarioRepository = mockk {
        every { sesion } returns flowOf(null)
    }
    private val sesionAna = PerfilEntity(usuarioId = 1, nombre = "Ana", correo = "ana@tiotec.cl", nivelExperiencia = "Básico")

    @Test
    fun camposVacios_muestraErroresYNoLlamaAlServidor() = runTest {
        val vm = LoginViewModel(repositorio)

        vm.ingresar()
        advanceUntilIdle()

        vm.ui.value.errorCorreo shouldBe "El correo es obligatorio"
        vm.ui.value.errorClave shouldBe "La contraseña es obligatoria"
        coVerify(exactly = 0) { repositorio.login(any(), any()) }
    }

    @Test
    fun datosCorrectos_iniciaSesionYLimpiaLaClave() = runTest {
        coEvery { repositorio.login("ana@tiotec.cl", "Usuario123") } returns sesionAna
        val vm = LoginViewModel(repositorio)

        vm.onCorreoChange("ana@tiotec.cl")
        vm.onClaveChange("Usuario123")
        vm.ingresar()
        advanceUntilIdle()

        coVerify { repositorio.login("ana@tiotec.cl", "Usuario123") }
        vm.ui.value.clave shouldBe ""
        vm.ui.value.cargando shouldBe false
        vm.ui.value.errorGeneral shouldBe null
    }

    @Test
    fun claveIncorrecta_muestraElMensajeDelServidor() = runTest {
        coEvery { repositorio.login(any(), any()) } throws HttpException(
            Response.error<Unit>(401, """{"error":"Correo o contraseña incorrectos"}""".toResponseBody())
        )
        val vm = LoginViewModel(repositorio)

        vm.onCorreoChange("ana@tiotec.cl")
        vm.onClaveChange("Mala1234")
        vm.ingresar()
        advanceUntilIdle()

        vm.ui.value.errorGeneral shouldBe "Correo o contraseña incorrectos"
        vm.ui.value.cargando shouldBe false
    }

    @Test
    fun servidorApagado_avisaQueNoHayConexion() = runTest {
        coEvery { repositorio.login(any(), any()) } throws IOException("sin red")
        val vm = LoginViewModel(repositorio)

        vm.onCorreoChange("ana@tiotec.cl")
        vm.onClaveChange("Usuario123")
        vm.ingresar()
        advanceUntilIdle()

        vm.ui.value.errorGeneral shouldBe ErroresApi.SIN_CONEXION
    }

    @Test
    fun escribirDeNuevo_borraElErrorGeneral() = runTest {
        coEvery { repositorio.login(any(), any()) } throws IOException("sin red")
        val vm = LoginViewModel(repositorio)
        vm.onCorreoChange("ana@tiotec.cl")
        vm.onClaveChange("Usuario123")
        vm.ingresar()
        advanceUntilIdle()

        vm.onClaveChange("Usuario1234")

        vm.ui.value.errorGeneral shouldBe null
    }
}
