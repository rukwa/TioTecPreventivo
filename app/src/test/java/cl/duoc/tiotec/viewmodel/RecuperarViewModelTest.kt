package cl.duoc.tiotec.viewmodel

import cl.duoc.tiotec.MainDispatcherRule
import cl.duoc.tiotec.data.remote.ErroresApi
import cl.duoc.tiotec.data.remote.dto.CodigoRecuperacionDto
import cl.duoc.tiotec.data.repository.UsuarioRepository
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/**
 * Pruebas de recuperar contraseña.
 * - Se mockea: UsuarioRepository (sin servidor).
 * - Se prueba: el paso a paso, la validación de cada campo y los errores del servidor.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecuperarViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val repositorio: UsuarioRepository = mockk()
    private val codigo = CodigoRecuperacionDto("482913", 10, "Simulación: en producción este código llegaría por correo")

    private suspend fun enPasoDos(vm: RecuperarViewModel) {
        coEvery { repositorio.solicitarCodigo("ana@tiotec.cl") } returns codigo
        vm.onCorreoChange("ana@tiotec.cl")
        vm.pedirCodigo()
    }

    @Test
    fun pedirCodigo_correoInvalido_noLlamaAlServidor() = runTest {
        val vm = RecuperarViewModel(repositorio)

        vm.onCorreoChange("ana@")
        vm.pedirCodigo()
        advanceUntilIdle()

        vm.ui.value.errorCorreo shouldBe "Correo no válido (ej: nombre@correo.cl)"
        vm.ui.value.paso shouldBe PasoRecuperacion.PEDIR_CODIGO
        coVerify(exactly = 0) { repositorio.solicitarCodigo(any()) }
    }

    @Test
    fun pedirCodigo_valido_pasaAlSegundoPasoYMuestraElCodigo() = runTest {
        val vm = RecuperarViewModel(repositorio)

        enPasoDos(vm)
        advanceUntilIdle()

        vm.ui.value.paso shouldBe PasoRecuperacion.CAMBIAR_CLAVE
        vm.ui.value.codigoRecibido shouldBe "482913"
        vm.ui.value.minutosVigencia shouldBe 10
    }

    @Test
    fun pedirCodigo_correoSinCuenta_muestraElMensajeDelServidor() = runTest {
        coEvery { repositorio.solicitarCodigo(any()) } throws HttpException(
            Response.error<Unit>(404, """{"error":"No hay una cuenta con el correo nadie@tiotec.cl"}""".toResponseBody())
        )
        val vm = RecuperarViewModel(repositorio)

        vm.onCorreoChange("nadie@tiotec.cl")
        vm.pedirCodigo()
        advanceUntilIdle()

        vm.ui.value.errorGeneral shouldBe "No hay una cuenta con el correo nadie@tiotec.cl"
        vm.ui.value.paso shouldBe PasoRecuperacion.PEDIR_CODIGO
    }

    @Test
    fun cambiarClave_camposInvalidos_marcaCadaError() = runTest {
        val vm = RecuperarViewModel(repositorio)
        enPasoDos(vm)
        advanceUntilIdle()

        vm.onCodigoChange("12")
        vm.onClaveNuevaChange("corta")
        vm.onConfirmacionChange("otra")
        vm.cambiarClave()
        advanceUntilIdle()

        vm.ui.value.errorCodigo shouldBe "El código tiene 6 números"
        vm.ui.value.errorClave shouldBe "Mínimo 8 caracteres"
        vm.ui.value.errorConfirmacion shouldBe "Las contraseñas no coinciden"
        coVerify(exactly = 0) { repositorio.restablecerClave(any(), any(), any()) }
    }

    @Test
    fun cambiarClave_valido_guardaYTermina() = runTest {
        coEvery { repositorio.restablecerClave("ana@tiotec.cl", "482913", "Nueva1234") } just Runs
        val vm = RecuperarViewModel(repositorio)
        enPasoDos(vm)
        advanceUntilIdle()

        vm.onCodigoChange("482913")
        vm.onClaveNuevaChange("Nueva1234")
        vm.onConfirmacionChange("Nueva1234")
        vm.cambiarClave()
        advanceUntilIdle()

        vm.ui.value.listo shouldBe true
        coVerify { repositorio.restablecerClave("ana@tiotec.cl", "482913", "Nueva1234") }
    }

    @Test
    fun cambiarClave_codigoVencido_muestraErrorYNoTermina() = runTest {
        coEvery { repositorio.restablecerClave(any(), any(), any()) } throws HttpException(
            Response.error<Unit>(400, """{"error":"El código es incorrecto o ya venció"}""".toResponseBody())
        )
        val vm = RecuperarViewModel(repositorio)
        enPasoDos(vm)
        advanceUntilIdle()

        vm.onCodigoChange("111111")
        vm.onClaveNuevaChange("Nueva1234")
        vm.onConfirmacionChange("Nueva1234")
        vm.cambiarClave()
        advanceUntilIdle()

        vm.ui.value.errorGeneral shouldBe "El código es incorrecto o ya venció"
        vm.ui.value.listo shouldBe false
    }

    @Test
    fun sinConexion_yPedirOtroCodigo_vuelveAlPrimerPasoConElCorreo() = runTest {
        val vm = RecuperarViewModel(repositorio)
        enPasoDos(vm)
        advanceUntilIdle()
        coEvery { repositorio.restablecerClave(any(), any(), any()) } throws IOException("sin red")
        vm.onCodigoChange("482913")
        vm.onClaveNuevaChange("Nueva1234")
        vm.onConfirmacionChange("Nueva1234")
        vm.cambiarClave()
        advanceUntilIdle()
        vm.ui.value.errorGeneral shouldBe ErroresApi.SIN_CONEXION

        vm.pedirOtroCodigo()

        vm.ui.value.paso shouldBe PasoRecuperacion.PEDIR_CODIGO
        vm.ui.value.correo shouldBe "ana@tiotec.cl"
        vm.ui.value.codigoRecibido shouldBe null
    }
}
