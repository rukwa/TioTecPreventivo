package cl.duoc.tiotec.viewmodel

import cl.duoc.tiotec.MainDispatcherRule
import cl.duoc.tiotec.data.local.PerfilEntity
import cl.duoc.tiotec.data.model.Rol
import cl.duoc.tiotec.data.remote.ErroresApi
import cl.duoc.tiotec.data.repository.UsuarioRepository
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
 * Pruebas de "Mi perfil".
 * - Se mockea: UsuarioRepository, con una sesión de un técnico.
 * - Se prueba: carga de datos, validación, guardado en el servidor y cierre de sesión.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PerfilViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val sesionTecnico = PerfilEntity(
        usuarioId = 7, nombre = "Tomás Técnico", correo = "tecnico@tiotec.cl",
        nivelExperiencia = "Avanzado", rol = "TECNICO"
    )
    private val repositorio: UsuarioRepository = mockk {
        every { this@mockk.sesion } returns flowOf(sesionTecnico)
    }

    @Test
    fun alIniciar_cargaLosDatosYElRolDeLaSesion() = runTest {
        val vm = PerfilViewModel(repositorio)
        advanceUntilIdle()

        vm.ui.value.cargado shouldBe true
        vm.ui.value.nombre shouldBe "Tomás Técnico"
        vm.ui.value.correo shouldBe "tecnico@tiotec.cl"
        vm.ui.value.rol shouldBe Rol.Tecnico
    }

    @Test
    fun nombreConNumeros_muestraErrorYNoGuarda() = runTest {
        val vm = PerfilViewModel(repositorio)
        advanceUntilIdle()

        vm.onNombreChange("Tomás 2")
        vm.guardar()
        advanceUntilIdle()

        vm.ui.value.errorNombre shouldBe "Solo letras y espacios"
        coVerify(exactly = 0) { repositorio.actualizarPerfil(any(), any(), any()) }
    }

    @Test
    fun guardar_valido_actualizaEnElServidorYAvisa() = runTest {
        coEvery { repositorio.actualizarPerfil(sesionTecnico, "Tomás Pérez", "Intermedio") } returns
            sesionTecnico.copy(nombre = "Tomás Pérez", nivelExperiencia = "Intermedio")
        val vm = PerfilViewModel(repositorio)
        advanceUntilIdle()

        vm.onNombreChange("Tomás Pérez")
        vm.onNivelChange("Intermedio")
        vm.guardar()
        advanceUntilIdle()

        coVerify { repositorio.actualizarPerfil(sesionTecnico, "Tomás Pérez", "Intermedio") }
        vm.ui.value.mensaje shouldBe "Perfil actualizado"
        vm.ui.value.guardando shouldBe false
    }

    @Test
    fun guardar_sinConexion_muestraElError() = runTest {
        coEvery { repositorio.actualizarPerfil(any(), any(), any()) } throws IOException("sin red")
        val vm = PerfilViewModel(repositorio)
        advanceUntilIdle()

        vm.guardar()
        advanceUntilIdle()

        vm.ui.value.errorGeneral shouldBe ErroresApi.SIN_CONEXION
    }

    @Test
    fun cerrarSesion_borraLaSesionYAvisaALaPantalla() = runTest {
        coEvery { repositorio.cerrarSesion() } just Runs
        val vm = PerfilViewModel(repositorio)
        advanceUntilIdle()

        vm.cerrarSesion()
        advanceUntilIdle()

        coVerify { repositorio.cerrarSesion() }
        vm.ui.value.sesionCerrada shouldBe true
    }
}
