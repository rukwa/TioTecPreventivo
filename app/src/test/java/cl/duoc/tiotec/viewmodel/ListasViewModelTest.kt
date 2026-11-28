package cl.duoc.tiotec.viewmodel

import cl.duoc.tiotec.MainDispatcherRule
import cl.duoc.tiotec.data.local.AccionEntity
import cl.duoc.tiotec.data.local.EvaluacionEntity
import cl.duoc.tiotec.data.local.PerfilEntity
import cl.duoc.tiotec.data.repository.AccionRepository
import cl.duoc.tiotec.data.repository.EvaluacionRepository
import cl.duoc.tiotec.data.repository.PerfilRepository
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

/**
 * ViewModels que solo leen listas de Room (Acciones, Historial e Inicio).
 * Sus StateFlow usan WhileSubscribed: solo trabajan si alguien los observa,
 * por eso en la prueba abrimos un "collect" en segundo plano (como haría la pantalla).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ListasViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val pendiente = AccionEntity(
        id = 1, evaluacionId = 1, titulo = "Activa el respaldo", detalle = "...",
        area = "RESPALDOS", prioridad = 1, fechaRevision = 0
    )
    private val completada = pendiente.copy(id = 2, completada = true)

    private val evaluacion = EvaluacionEntity(
        id = 1, puntajeTotal = 80, puntajeRespaldos = 80, puntajeActualizaciones = 80,
        puntajeAutenticacion = 80, puntajeRecuperacion = 80, nivelRiesgo = "Bajo", proximaRevision = 0
    )

    @Test
    fun acciones_filtroPendientesYCompletadas() = runTest {
        val repo: AccionRepository = mockk { every { acciones } returns flowOf(listOf(pendiente, completada)) }
        val vm = AccionesViewModel(repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.acciones.collect {} }
        advanceUntilIdle()

        vm.acciones.value shouldBe listOf(pendiente)

        vm.cambiarFiltro(FiltroAcciones.COMPLETADAS)
        advanceUntilIdle()
        vm.acciones.value shouldBe listOf(completada)

        vm.cambiarFiltro(FiltroAcciones.TODAS)
        advanceUntilIdle()
        vm.acciones.value shouldBe listOf(pendiente, completada)
    }

    @Test
    fun acciones_marcarComoCompletada_llamaAlRepositorio() = runTest {
        val repo: AccionRepository = mockk {
            every { acciones } returns flowOf(listOf(pendiente))
            coEvery { cambiarEstado(pendiente, true) } just Runs
        }
        val vm = AccionesViewModel(repo)

        vm.cambiarEstado(pendiente, completada = true)
        advanceUntilIdle()

        coVerify { repo.cambiarEstado(pendiente, true) }
    }

    @Test
    fun historial_eliminar_llamaAlRepositorio() = runTest {
        val repo: EvaluacionRepository = mockk {
            every { evaluaciones } returns flowOf(listOf(evaluacion))
            coEvery { eliminar(evaluacion) } just Runs
        }
        val vm = HistorialViewModel(repo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.evaluaciones.collect {} }
        advanceUntilIdle()

        vm.evaluaciones.value shouldBe listOf(evaluacion)
        vm.eliminar(evaluacion)
        advanceUntilIdle()

        coVerify { repo.eliminar(evaluacion) }
    }

    @Test
    fun inicio_juntaPerfilUltimaEvaluacionYPendientes() = runTest {
        val repoPerfil: PerfilRepository = mockk {
            every { perfil } returns flowOf(PerfilEntity(nombre = "Ana", correo = "ana@correo.cl", nivelExperiencia = "Básico"))
        }
        val repoEvaluaciones: EvaluacionRepository = mockk { every { ultima } returns flowOf(evaluacion) }
        val repoAcciones: AccionRepository = mockk { every { pendientes } returns flowOf(3) }
        val vm = InicioViewModel(repoPerfil, repoEvaluaciones, repoAcciones)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.ui.collect {} }
        advanceUntilIdle()

        vm.ui.value shouldBe InicioUiState(nombre = "Ana", ultima = evaluacion, pendientes = 3)
    }
}
