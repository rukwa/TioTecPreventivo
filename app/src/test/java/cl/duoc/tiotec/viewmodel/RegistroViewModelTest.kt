package cl.duoc.tiotec.viewmodel

import cl.duoc.tiotec.MainDispatcherRule
import cl.duoc.tiotec.data.local.PerfilEntity
import cl.duoc.tiotec.data.repository.UsuarioRepository
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/**
 * Pruebas del registro de usuarios.
 * - Se mockea: UsuarioRepository.
 * - Se prueba: errores por campo, confirmación de contraseña y respuesta del servidor.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RegistroViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val repositorio: UsuarioRepository = mockk()

    private fun llenarValido(vm: RegistroViewModel) {
        vm.onNombreChange("Pedro Pérez")
        vm.onCorreoChange("pedro@correo.cl")
        vm.onClaveChange("Clave1234")
        vm.onConfirmacionChange("Clave1234")
        vm.onNivelChange("Básico")
        vm.onDatosFicticiosChange(true)
    }

    @Test
    fun formularioVacio_marcaTodosLosCamposYNoLlamaAlServidor() = runTest {
        val vm = RegistroViewModel(repositorio)

        vm.registrar()
        advanceUntilIdle()

        val ui = vm.ui.value
        ui.errorNombre shouldBe "El nombre es obligatorio"
        ui.errorCorreo shouldBe "El correo es obligatorio"
        ui.errorClave shouldBe "La contraseña es obligatoria"
        ui.errorConfirmacion shouldBe "Repite la contraseña"
        ui.errorNivel shouldBe "Selecciona una opción"
        ui.errorFicticios shouldBe RegistroViewModel.MENSAJE_FICTICIOS
        coVerify(exactly = 0) { repositorio.registrar(any(), any(), any(), any()) }
    }

    @Test
    fun cambiarLaClave_vuelveARevisarLaConfirmacion() {
        val vm = RegistroViewModel(repositorio)

        vm.onClaveChange("Clave1234")
        vm.onConfirmacionChange("Clave1234")
        vm.ui.value.errorConfirmacion shouldBe null

        vm.onClaveChange("Clave12345")
        vm.ui.value.errorConfirmacion shouldBe "Las contraseñas no coinciden"
    }

    @Test
    fun valido_creaLaCuentaYAvisaALaPantalla() = runTest {
        coEvery { repositorio.registrar("Pedro Pérez", "pedro@correo.cl", "Clave1234", "Básico") } returns
            PerfilEntity(usuarioId = 10, nombre = "Pedro Pérez", correo = "pedro@correo.cl", nivelExperiencia = "Básico")
        val vm = RegistroViewModel(repositorio)
        llenarValido(vm)

        vm.registrar()
        advanceUntilIdle()

        vm.ui.value.registrado shouldBe true
        vm.ui.value.enviando shouldBe false
    }

    @Test
    fun correoYaRegistrado_muestraElMensajeDelServidor() = runTest {
        coEvery { repositorio.registrar(any(), any(), any(), any()) } throws HttpException(
            Response.error<Unit>(409, """{"error":"Ya existe una cuenta con el correo pedro@correo.cl"}""".toResponseBody())
        )
        val vm = RegistroViewModel(repositorio)
        llenarValido(vm)

        vm.registrar()
        advanceUntilIdle()

        vm.ui.value.errorGeneral shouldBe "Ya existe una cuenta con el correo pedro@correo.cl"
        vm.ui.value.registrado shouldBe false
    }
}
