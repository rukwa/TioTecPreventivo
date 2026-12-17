package cl.duoc.tiotec.viewmodel

import cl.duoc.tiotec.MainDispatcherRule
import cl.duoc.tiotec.data.local.PerfilEntity
import cl.duoc.tiotec.data.model.Rol
import cl.duoc.tiotec.data.remote.dto.EstadoSolicitud
import cl.duoc.tiotec.data.remote.dto.SolicitudDto
import cl.duoc.tiotec.data.repository.DispositivoRepository
import cl.duoc.tiotec.data.repository.PerfilRepository
import cl.duoc.tiotec.data.repository.SolicitudRepository
import io.kotest.matchers.shouldBe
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
 * Pruebas del ViewModel de solicitudes de asistencia.
 * - Se mockean: SolicitudRepository (microservicio), DispositivoRepository (Room)
 *   y PerfilRepository (la sesión: un Técnico, salvo en la prueba de permisos).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AsistenciaViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val repoSolicitudes: SolicitudRepository = mockk()
    private val repoDispositivos: DispositivoRepository = mockk {
        every { dispositivos } returns flowOf(emptyList())
    }

    private val solicitud = SolicitudDto(
        id = 3,
        categoria = "Respaldos",
        dispositivo = "Otro dispositivo",
        descripcion = "No sé si mis fotos se están respaldando",
        estado = "ENVIADA",
        fecha = "2026-11-24T22:30:15"
    )

    private fun sesionCon(rol: Rol): PerfilRepository = mockk {
        every { perfil } returns flowOf(
            PerfilEntity(usuarioId = 2, nombre = "Tomás", correo = "tecnico@tiotec.cl", nivelExperiencia = "Avanzado", rol = rol.codigo)
        )
    }

    private fun crear(rol: Rol = Rol.Tecnico) = AsistenciaViewModel(repoSolicitudes, repoDispositivos, sesionCon(rol))

    @Test
    fun alIniciar_cargaLasSolicitudesDelServidor() = runTest {
        coEvery { repoSolicitudes.listar() } returns listOf(solicitud)

        val vm = crear()
        advanceUntilIdle()

        vm.ui.value.solicitudes shouldBe listOf(solicitud)
    }

    @Test
    fun servidorApagado_muestraMensajeDeError() = runTest {
        coEvery { repoSolicitudes.listar() } throws IOException("sin conexión")

        val vm = crear()
        advanceUntilIdle()

        vm.ui.value.mensaje shouldBe AsistenciaViewModel.MENSAJE_ERROR
        vm.ui.value.cargando shouldBe false
    }

    @Test
    fun enviar_formularioVacio_muestraErroresYNoLlamaAlServidor() = runTest {
        coEvery { repoSolicitudes.listar() } returns emptyList()
        val vm = crear()
        advanceUntilIdle()

        vm.enviar()
        advanceUntilIdle()

        vm.ui.value.errorCategoria shouldBe "Selecciona una opción"
        vm.ui.value.errorDispositivo shouldBe "Selecciona una opción"
        vm.ui.value.errorDescripcion shouldBe "Este campo es obligatorio"
        coVerify(exactly = 0) { repoSolicitudes.enviar(any()) }
    }

    @Test
    fun enviar_valido_haceElPostYLimpiaElFormulario() = runTest {
        coEvery { repoSolicitudes.listar() } returnsMany listOf(emptyList(), listOf(solicitud))
        coEvery { repoSolicitudes.enviar(any()) } returns solicitud
        val vm = crear()
        advanceUntilIdle()

        vm.onCategoriaChange("Respaldos")
        vm.onDispositivoChange("Otro dispositivo")
        vm.onDescripcionChange("No sé si mis fotos se están respaldando")
        vm.enviar()
        advanceUntilIdle()

        coVerify {
            repoSolicitudes.enviar(
                SolicitudDto(
                    categoria = "Respaldos",
                    dispositivo = "Otro dispositivo",
                    descripcion = "No sé si mis fotos se están respaldando"
                )
            )
        }
        vm.ui.value.enviada shouldBe true
        vm.ui.value.descripcion shouldBe ""
        vm.ui.value.solicitudes shouldBe listOf(solicitud)
    }

    @Test
    fun enviar_errorDelServidor_muestraMensaje() = runTest {
        coEvery { repoSolicitudes.listar() } returns emptyList()
        coEvery { repoSolicitudes.enviar(any()) } throws IOException("caído")
        val vm = crear()
        advanceUntilIdle()

        vm.onCategoriaChange("Respaldos")
        vm.onDispositivoChange("Otro dispositivo")
        vm.onDescripcionChange("No sé si mis fotos se están respaldando")
        vm.enviar()
        advanceUntilIdle()

        vm.ui.value.mensaje shouldBe AsistenciaViewModel.MENSAJE_ERROR
        vm.ui.value.enviando shouldBe false
    }

    @Test
    fun avanzarEstado_deEnviadaPasaAEnRevision() = runTest {
        coEvery { repoSolicitudes.listar() } returns listOf(solicitud)
        coEvery { repoSolicitudes.cambiarEstado(solicitud, EstadoSolicitud.EN_REVISION) } returns
            solicitud.copy(estado = "EN_REVISION")
        val vm = crear()
        advanceUntilIdle()

        vm.avanzarEstado(solicitud)
        advanceUntilIdle()

        coVerify { repoSolicitudes.cambiarEstado(solicitud, EstadoSolicitud.EN_REVISION) }
        vm.ui.value.mensaje shouldBe "Estado: En revisión"
    }

    @Test
    fun avanzarEstado_solicitudResuelta_noHaceNada() = runTest {
        coEvery { repoSolicitudes.listar() } returns emptyList()
        val vm = crear()
        advanceUntilIdle()

        vm.avanzarEstado(solicitud.copy(estado = "RESUELTA"))
        advanceUntilIdle()

        coVerify(exactly = 0) { repoSolicitudes.cambiarEstado(any(), any()) }
    }

    @Test
    fun eliminar_llamaAlDeleteYMuestraMensaje() = runTest {
        coEvery { repoSolicitudes.listar() } returnsMany listOf(listOf(solicitud), emptyList())
        coEvery { repoSolicitudes.eliminar(3) } just Runs
        val vm = crear()
        advanceUntilIdle()

        vm.eliminar(solicitud)
        advanceUntilIdle()

        coVerify { repoSolicitudes.eliminar(3) }
        vm.ui.value.solicitudes shouldBe emptyList()
        vm.ui.value.mensaje shouldBe "Solicitud eliminada"
    }

    @Test
    fun usuarioComun_noPuedeCambiarEstadoNiEliminar() = runTest {
        coEvery { repoSolicitudes.listar() } returns listOf(solicitud)
        val vm = crear(Rol.Usuario)
        advanceUntilIdle()

        vm.avanzarEstado(solicitud)
        vm.eliminar(solicitud)
        advanceUntilIdle()

        vm.ui.value.mensaje shouldBe AsistenciaViewModel.MENSAJE_SIN_PERMISO
        coVerify(exactly = 0) { repoSolicitudes.cambiarEstado(any(), any()) }
        coVerify(exactly = 0) { repoSolicitudes.eliminar(any()) }
    }
}
