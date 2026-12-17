package cl.duoc.tiotec.viewmodel

import cl.duoc.tiotec.MainDispatcherRule
import cl.duoc.tiotec.data.local.PerfilEntity
import cl.duoc.tiotec.data.model.Area
import cl.duoc.tiotec.data.model.Rol
import cl.duoc.tiotec.data.remote.dto.ContenidoDto
import cl.duoc.tiotec.data.repository.ContenidoRepository
import cl.duoc.tiotec.data.repository.PerfilRepository
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import java.io.IOException

/**
 * Pruebas del ViewModel de "Aprende".
 * - Se mockean: ContenidoRepository (no hay servidor) y PerfilRepository (la sesión: un Editor).
 * - Se prueba: el estado que ve la pantalla después de cargar, validar, guardar y eliminar,
 *   y que un rol sin permiso no pueda modificar.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AprendeViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val repositorio: ContenidoRepository = mockk()

    private fun sesionCon(rol: Rol): PerfilRepository = mockk {
        every { perfil } returns flowOf(
            PerfilEntity(usuarioId = 3, nombre = "Elena", correo = "editor@tiotec.cl", nivelExperiencia = "Intermedio", rol = rol.codigo)
        )
    }
    private val perfilEditor = sesionCon(Rol.Editor)
    private val contenido = ContenidoDto(id = 1, area = "RESPALDOS", titulo = "Copia", detalle = "Activa la copia automática")

    @Test
    fun alIniciar_cargaLosContenidosDelServidor() = runTest {
        coEvery { repositorio.listar() } returns listOf(contenido)

        val vm = AprendeViewModel(repositorio, perfilEditor)
        advanceUntilIdle()

        vm.ui.value.contenidos shouldBe listOf(contenido)
        vm.ui.value.sinConexion shouldBe false
        vm.ui.value.cargando shouldBe false
    }

    @Test
    fun servidorApagado_muestraLosConsejosDeLaApp() = runTest {
        coEvery { repositorio.listar() } throws IOException("sin conexión")

        val vm = AprendeViewModel(repositorio, perfilEditor)
        advanceUntilIdle()

        vm.ui.value.sinConexion shouldBe true
        vm.ui.value.contenidos.size shouldBe 12
        vm.ui.value.contenidosDe(Area.RESPALDOS).size shouldBe 3
    }

    @Test
    fun guardar_formularioVacio_muestraErroresYNoLlamaAlServidor() = runTest {
        coEvery { repositorio.listar() } returns emptyList()
        val vm = AprendeViewModel(repositorio, perfilEditor)
        advanceUntilIdle()

        vm.nuevo()
        vm.guardar()
        advanceUntilIdle()

        val formulario = vm.ui.value.formulario
        formulario shouldNotBe null
        formulario?.errorArea shouldBe "Selecciona una opción"
        formulario?.errorTitulo shouldBe "Este campo es obligatorio"
        coVerify(exactly = 0) { repositorio.guardar(any()) }
    }

    @Test
    fun guardar_contenidoNuevoValido_haceElPostYCierraElFormulario() = runTest {
        coEvery { repositorio.listar() } returnsMany listOf(emptyList(), listOf(contenido))
        coEvery { repositorio.guardar(any()) } returns contenido
        val vm = AprendeViewModel(repositorio, perfilEditor)
        advanceUntilIdle()

        vm.nuevo()
        vm.onAreaChange("Respaldos")
        vm.onTituloChange("Copia")
        vm.onDetalleChange("Activa la copia automática")
        vm.guardar()
        advanceUntilIdle()

        coVerify { repositorio.guardar(ContenidoDto(null, "RESPALDOS", "Copia", "Activa la copia automática")) }
        vm.ui.value.formulario shouldBe null
        vm.ui.value.contenidos shouldBe listOf(contenido)
        vm.ui.value.mensaje shouldBe "Contenido agregado"
    }

    @Test
    fun editar_cargaElFormularioYAlGuardarActualiza() = runTest {
        coEvery { repositorio.listar() } returns listOf(contenido)
        coEvery { repositorio.guardar(any()) } returns contenido
        val vm = AprendeViewModel(repositorio, perfilEditor)
        advanceUntilIdle()

        vm.editar(contenido)
        vm.ui.value.formulario?.areaTitulo shouldBe "Respaldos"
        vm.onTituloChange("Copia en la nube")
        vm.guardar()
        advanceUntilIdle()

        coVerify { repositorio.guardar(contenido.copy(titulo = "Copia en la nube")) }
        vm.ui.value.mensaje shouldBe "Contenido actualizado"
    }

    @Test
    fun guardar_errorDelServidor_muestraMensajeYMantieneElFormulario() = runTest {
        coEvery { repositorio.listar() } returns emptyList()
        coEvery { repositorio.guardar(any()) } throws IOException("caído")
        val vm = AprendeViewModel(repositorio, perfilEditor)
        advanceUntilIdle()

        vm.nuevo(Area.AUTENTICACION)
        vm.onTituloChange("Dos pasos")
        vm.onDetalleChange("Activa la verificación en dos pasos")
        vm.guardar()
        advanceUntilIdle()

        vm.ui.value.mensaje shouldBe AprendeViewModel.MENSAJE_ERROR
        vm.ui.value.formulario shouldNotBe null
        vm.ui.value.guardando shouldBe false
    }

    @Test
    fun eliminar_llamaAlDeleteYRecargaLaLista() = runTest {
        coEvery { repositorio.listar() } returnsMany listOf(listOf(contenido), emptyList())
        coEvery { repositorio.eliminar(1) } just Runs
        val vm = AprendeViewModel(repositorio, perfilEditor)
        advanceUntilIdle()

        vm.eliminar(contenido)
        advanceUntilIdle()

        coVerify { repositorio.eliminar(1) }
        vm.ui.value.contenidos shouldBe emptyList()
        vm.ui.value.mensaje shouldBe "Contenido eliminado"
    }

    @Test
    fun eliminar_contenidoSinId_noHaceNada() = runTest {
        coEvery { repositorio.listar() } returns emptyList()
        val vm = AprendeViewModel(repositorio, perfilEditor)
        advanceUntilIdle()

        vm.eliminar(contenido.copy(id = null))
        advanceUntilIdle()

        coVerify(exactly = 0) { repositorio.eliminar(any()) }
    }

    @Test
    fun cerrarFormularioYMensajeMostrado_limpianElEstado() = runTest {
        coEvery { repositorio.listar() } returns emptyList()
        val vm = AprendeViewModel(repositorio, perfilEditor)
        advanceUntilIdle()

        vm.nuevo()
        vm.cerrarFormulario()
        vm.mensajeMostrado()

        vm.ui.value.formulario shouldBe null
        vm.ui.value.mensaje shouldBe null
    }

    @Test
    fun usuarioComun_noPuedeAgregarNiEliminar() = runTest {
        coEvery { repositorio.listar() } returns listOf(contenido)
        val vm = AprendeViewModel(repositorio, sesionCon(Rol.Usuario))
        advanceUntilIdle()

        vm.rol.value shouldBe Rol.Usuario
        vm.nuevo()
        vm.eliminar(contenido)
        advanceUntilIdle()

        vm.ui.value.formulario shouldBe null
        vm.ui.value.mensaje shouldBe AprendeViewModel.MENSAJE_SIN_PERMISO
        coVerify(exactly = 0) { repositorio.eliminar(any()) }
    }

    @Test
    fun administrador_tambienPuedeEditar_porPolimorfismo() = runTest {
        coEvery { repositorio.listar() } returns emptyList()
        val vm = AprendeViewModel(repositorio, sesionCon(Rol.Administrador))
        advanceUntilIdle()

        vm.nuevo(Area.RESPALDOS)

        vm.ui.value.formulario?.area shouldBe "RESPALDOS"
    }
}
