package cl.duoc.tiotec.viewmodel

import cl.duoc.tiotec.MainDispatcherRule
import cl.duoc.tiotec.data.local.PerfilEntity
import cl.duoc.tiotec.data.model.Rol
import cl.duoc.tiotec.data.remote.dto.UsuarioDto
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
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Rule
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/**
 * Pruebas de la gestión de usuarios (solo Administrador).
 * - Se mockea: UsuarioRepository (sesión y llamadas a ms-usuarios).
 * - Se prueba: el bloqueo para otros roles, la lista, el cambio de rol, la eliminación y el error 403.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class UsuariosViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val admin = UsuarioDto(4, "Andrés Administrador", "admin@tiotec.cl", "ADMIN", "Avanzado")
    private val ana = UsuarioDto(1, "Ana Usuaria", "usuario@tiotec.cl", "USUARIO", "Básico")

    private fun repositorioCon(rol: Rol, id: Long): UsuarioRepository = mockk {
        every { sesion } returns flowOf(
            PerfilEntity(usuarioId = id, nombre = "Prueba", correo = "prueba@tiotec.cl", nivelExperiencia = "Básico", rol = rol.codigo)
        )
    }

    @Test
    fun rolSinPermiso_quedaBloqueadoYNoLlamaAlServidor() = runTest {
        val repositorio = repositorioCon(Rol.Editor, 3)

        val vm = UsuariosViewModel(repositorio)
        advanceUntilIdle()

        vm.ui.value.accesoDenegado shouldBe true
        coVerify(exactly = 0) { repositorio.listarUsuarios(any()) }
    }

    @Test
    fun administrador_cargaLaListaConSuId() = runTest {
        val repositorio = repositorioCon(Rol.Administrador, 4)
        coEvery { repositorio.listarUsuarios(4) } returns listOf(ana, admin)

        val vm = UsuariosViewModel(repositorio)
        advanceUntilIdle()

        vm.ui.value.adminId shouldBe 4
        vm.ui.value.usuarios shouldBe listOf(ana, admin)
        vm.ui.value.cargando shouldBe false
    }

    @Test
    fun cambiarRol_llamaAlServidorRecargaYAvisa() = runTest {
        val repositorio = repositorioCon(Rol.Administrador, 4)
        coEvery { repositorio.listarUsuarios(4) } returnsMany listOf(listOf(ana, admin), listOf(ana.copy(rol = "TECNICO"), admin))
        coEvery { repositorio.cambiarRol(4, 1, Rol.Tecnico) } returns ana.copy(rol = "TECNICO")
        val vm = UsuariosViewModel(repositorio)
        advanceUntilIdle()

        vm.cambiarRol(ana, Rol.Tecnico)
        advanceUntilIdle()

        coVerify { repositorio.cambiarRol(4, 1, Rol.Tecnico) }
        vm.ui.value.usuarios.first().rol shouldBe "TECNICO"
        vm.ui.value.mensaje shouldBe "Ana Usuaria ahora es Técnico"
    }

    @Test
    fun noSeCambiaElRolDelPropioAdministradorNiSeRepiteElMismoRol() = runTest {
        val repositorio = repositorioCon(Rol.Administrador, 4)
        coEvery { repositorio.listarUsuarios(4) } returns listOf(ana, admin)
        val vm = UsuariosViewModel(repositorio)
        advanceUntilIdle()

        vm.cambiarRol(admin, Rol.Usuario)
        vm.cambiarRol(ana, Rol.Usuario)
        advanceUntilIdle()

        coVerify(exactly = 0) { repositorio.cambiarRol(any(), any(), any()) }
    }

    @Test
    fun eliminar_llamaAlServidorYRecarga() = runTest {
        val repositorio = repositorioCon(Rol.Administrador, 4)
        coEvery { repositorio.listarUsuarios(4) } returnsMany listOf(listOf(ana, admin), listOf(admin))
        coEvery { repositorio.eliminarUsuario(4, 1) } just Runs
        val vm = UsuariosViewModel(repositorio)
        advanceUntilIdle()

        vm.eliminar(ana)
        advanceUntilIdle()

        vm.ui.value.usuarios shouldBe listOf(admin)
        vm.ui.value.mensaje shouldBe "Usuario eliminado"
    }

    @Test
    fun servidorRechaza_muestraElMensajeDel403() = runTest {
        val repositorio = repositorioCon(Rol.Administrador, 4)
        coEvery { repositorio.listarUsuarios(4) } throws HttpException(
            Response.error<Unit>(403, """{"error":"Solo un administrador puede gestionar usuarios"}""".toResponseBody())
        )

        val vm = UsuariosViewModel(repositorio)
        advanceUntilIdle()

        vm.ui.value.errorGeneral shouldBe "Solo un administrador puede gestionar usuarios"
        vm.ui.value.cargando shouldBe false
    }
}
