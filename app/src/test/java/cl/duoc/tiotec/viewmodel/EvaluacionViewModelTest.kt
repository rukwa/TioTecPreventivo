package cl.duoc.tiotec.viewmodel

import cl.duoc.tiotec.MainDispatcherRule
import cl.duoc.tiotec.data.model.BancoPreguntas
import cl.duoc.tiotec.data.repository.AccionRepository
import cl.duoc.tiotec.data.repository.EvaluacionRepository
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EvaluacionViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val evaluaciones: EvaluacionRepository = mockk()
    private val acciones: AccionRepository = mockk()
    private var recordatorioProgramado: Long? = null

    private fun crear() = EvaluacionViewModel(evaluaciones, acciones) { cuando -> recordatorioProgramado = cuando }

    @Test
    fun navegar_siguienteYAnterior_cambiaLaPregunta() {
        val vm = crear()

        vm.anterior()
        vm.ui.value.indice shouldBe 0
        vm.siguiente()
        vm.ui.value.indice shouldBe 1
        vm.anterior()
        vm.ui.value.indice shouldBe 0
    }

    @Test
    fun finalizar_conPreguntasSinResponder_muestraCuantasFaltan() = runTest {
        val vm = crear()

        vm.responder(2)
        vm.finalizar { }
        advanceUntilIdle()

        vm.ui.value.mostrarFaltantes shouldBe true
        vm.ui.value.faltantes shouldBe BancoPreguntas.preguntas.size - 1
        coVerify(exactly = 0) { evaluaciones.guardar(any()) }
    }

    @Test
    fun finalizar_todoRespondidoConSi_guardaPuntaje100YProgramaRecordatorio() = runTest {
        coEvery { evaluaciones.guardar(any()) } returns 9L
        coEvery { acciones.guardarTodas(any()) } just Runs
        val vm = crear()
        var idGuardado: Long? = null

        repeat(BancoPreguntas.preguntas.size) {
            vm.responder(2)
            vm.siguiente()
        }
        vm.finalizar { id -> idGuardado = id }
        advanceUntilIdle()

        idGuardado shouldBe 9L
        coVerify { evaluaciones.guardar(match { it.puntajeTotal == 100 && it.nivelRiesgo == "Bajo" }) }
        // Con todo en "Sí" no se genera ninguna acción pendiente
        coVerify { acciones.guardarTodas(emptyList()) }
        (recordatorioProgramado != null) shouldBe true
        vm.ui.value.respondidas shouldBe 0
    }
}
