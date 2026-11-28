package cl.duoc.tiotec.viewmodel

import cl.duoc.tiotec.MainDispatcherRule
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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val repositorio: PerfilRepository = mockk {
        every { perfil } returns flowOf(null)
    }

    @Test
    fun nombreConNumeros_muestraError() {
        val vm = PerfilViewModel(repositorio)

        vm.onNombreChange("Juan123")

        vm.ui.value.errorNombre shouldBe "Solo letras y espacios"
        vm.ui.value.esValido shouldBe false
    }

    @Test
    fun noMarcarDatosFicticios_muestraError() {
        val vm = PerfilViewModel(repositorio)

        vm.onDatosFicticiosChange(false)

        vm.ui.value.errorFicticios shouldBe PerfilViewModel.MENSAJE_FICTICIOS
    }

    @Test
    fun guardar_perfilValido_seGuardaConLosDatosLimpios() = runTest {
        coEvery { repositorio.guardar(any()) } just Runs
        val vm = PerfilViewModel(repositorio)

        vm.onNombreChange("  José Muñoz ")
        vm.onCorreoChange("jose@correo.cl")
        vm.onNivelChange("Básico")
        vm.onDatosFicticiosChange(true)
        vm.guardar()
        advanceUntilIdle()

        coVerify {
            repositorio.guardar(match { it.nombre == "José Muñoz" && it.correo == "jose@correo.cl" && it.nivelExperiencia == "Básico" })
        }
        vm.ui.value.guardando shouldBe false
    }

    @Test
    fun guardar_perfilIncompleto_noGuarda() = runTest {
        val vm = PerfilViewModel(repositorio)

        vm.onNombreChange("José Muñoz")
        vm.guardar()
        advanceUntilIdle()

        coVerify(exactly = 0) { repositorio.guardar(any()) }
    }
}
