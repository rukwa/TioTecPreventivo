package cl.duoc.tiotec.viewmodel

import cl.duoc.tiotec.MainDispatcherRule
import cl.duoc.tiotec.data.local.DispositivoEntity
import cl.duoc.tiotec.data.repository.DispositivoRepository
import cl.duoc.tiotec.data.repository.ResultadoSoporte
import cl.duoc.tiotec.data.repository.SoporteRepository
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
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
 * Pruebas del ViewModel de dispositivos.
 * - Se mockean: DispositivoRepository (Room) y SoporteRepository (API externa).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DispositivoViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val repositorio: DispositivoRepository = mockk {
        every { dispositivos } returns flowOf(emptyList())
    }
    private val repoSoporte: SoporteRepository = mockk()

    private val telefono = DispositivoEntity(id = 7, nombre = "Teléfono 1", tipo = "Teléfono", sistema = "Android", version = "14")

    private fun crear() = DispositivoViewModel(repositorio, repoSoporte)

    @Test
    fun guardar_formularioVacio_muestraErroresYNoGuarda() = runTest {
        val vm = crear()

        vm.nuevo()
        vm.guardar()
        advanceUntilIdle()

        val f = vm.ui.value.formulario
        f?.errorTipo shouldBe "Selecciona una opción"
        f?.errorSistema shouldBe "Selecciona una opción"
        f?.errorVersion shouldBe "La versión es obligatoria"
        coVerify(exactly = 0) { repositorio.guardar(any()) }
    }

    @Test
    fun guardar_valido_guardaYCierraElFormulario() = runTest {
        coEvery { repositorio.guardar(any()) } just Runs
        val vm = crear()

        vm.nuevo()
        vm.onNombreChange("Tablet de prueba")
        vm.onTipoChange("Tablet")
        vm.onSistemaChange("Android")
        vm.onVersionChange("13")
        vm.guardar()
        advanceUntilIdle()

        coVerify {
            repositorio.guardar(
                DispositivoEntity(nombre = "Tablet de prueba", tipo = "Tablet", sistema = "Android", version = "13")
            )
        }
        vm.ui.value.formulario shouldBe null
    }

    @Test
    fun editar_cargaLosDatosDelDispositivo() = runTest {
        val vm = crear()

        vm.editar(telefono)

        vm.ui.value.formulario?.id shouldBe 7L
        vm.ui.value.formulario?.esNuevo shouldBe false
        vm.ui.value.formulario?.version shouldBe "14"
    }

    @Test
    fun consultarSoporte_respuestaCorrecta_quedaListo() = runTest {
        val resultado = ResultadoSoporte("Android", "14", encontrada = true, conSoporte = true)
        coEvery { repoSoporte.consultar("Android", "14") } returns resultado
        val vm = crear()

        vm.consultarSoporte(telefono)
        vm.ui.value.soporte.shouldBeInstanceOf<EstadoSoporte.Cargando>()
        advanceUntilIdle()

        vm.ui.value.soporte shouldBe EstadoSoporte.Listo("Teléfono 1", resultado)
    }

    @Test
    fun consultarSoporte_sinInternet_quedaEnError() = runTest {
        coEvery { repoSoporte.consultar(any(), any()) } throws IOException("sin internet")
        val vm = crear()

        vm.consultarSoporte(telefono)
        advanceUntilIdle()

        vm.ui.value.soporte shouldBe EstadoSoporte.Error("Teléfono 1")
    }

    @Test
    fun cerrarSoporte_cierraElDialogo() = runTest {
        coEvery { repoSoporte.consultar(any(), any()) } throws IOException("sin internet")
        val vm = crear()
        vm.consultarSoporte(telefono)
        advanceUntilIdle()

        vm.cerrarSoporte()

        vm.ui.value.soporte shouldBe null
    }

    @Test
    fun eliminar_llamaAlRepositorio() = runTest {
        coEvery { repositorio.eliminar(telefono) } just Runs
        val vm = crear()

        vm.eliminar(telefono)
        advanceUntilIdle()

        coVerify { repositorio.eliminar(telefono) }
    }
}
