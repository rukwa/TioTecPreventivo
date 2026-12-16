package cl.duoc.tiotec.data.repository

import cl.duoc.tiotec.data.local.PerfilEntity
import cl.duoc.tiotec.data.model.Rol
import cl.duoc.tiotec.data.remote.UsuarioApi
import cl.duoc.tiotec.data.remote.dto.CodigoRecuperacionDto
import cl.duoc.tiotec.data.remote.dto.LoginDto
import cl.duoc.tiotec.data.remote.dto.PerfilDto
import cl.duoc.tiotec.data.remote.dto.RegistroDto
import cl.duoc.tiotec.data.remote.dto.RestablecerDto
import cl.duoc.tiotec.data.remote.dto.RolDto
import cl.duoc.tiotec.data.remote.dto.UsuarioDto
import io.kotest.matchers.shouldBe
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/**
 * Prueba el repositorio de usuarios sin servidor ni base de datos:
 * se mockean la API de Retrofit (ms-usuarios) y PerfilRepository (Room).
 */
class UsuarioRepositoryTest {

    private val api: UsuarioApi = mockk()
    private val perfil: PerfilRepository = mockk {
        every { this@mockk.perfil } returns flowOf(null)
        coEvery { guardar(any()) } just Runs
        coEvery { borrar() } just Runs
    }
    private val repositorio = UsuarioRepository(api, perfil)

    private val tecnico = UsuarioDto(7, "Tomás Técnico", "tecnico@tiotec.cl", "TECNICO", "Avanzado")

    @Test
    fun login_guardaLaSesionLocalConElIdYElRolDelServidor() = runTest {
        coEvery { api.login(LoginDto("tecnico@tiotec.cl", "Tecnico123")) } returns tecnico

        val sesion = repositorio.login(" tecnico@tiotec.cl ", "Tecnico123")

        sesion.usuarioId shouldBe 7
        sesion.rol shouldBe "TECNICO"
        coVerify { perfil.guardar(match { it.usuarioId == 7L && it.nombre == "Tomás Técnico" }) }
    }

    @Test
    fun registrar_mandaLosDatosLimpiosYDejaLaSesionIniciada() = runTest {
        val nuevo = UsuarioDto(10, "Pedro Pérez", "pedro@correo.cl", "USUARIO", "Básico")
        coEvery { api.registrar(RegistroDto("Pedro Pérez", "pedro@correo.cl", "Clave1234", "Básico")) } returns nuevo

        val sesion = repositorio.registrar(" Pedro Pérez ", "pedro@correo.cl ", "Clave1234", "Básico")

        sesion.rol shouldBe "USUARIO"
        coVerify { perfil.guardar(any()) }
    }

    @Test
    fun solicitarCodigo_devuelveElCodigoDelServidor() = runTest {
        val codigo = CodigoRecuperacionDto("123456", 10, "Simulación")
        coEvery { api.recuperar(any()) } returns codigo

        repositorio.solicitarCodigo("ana@correo.cl") shouldBe codigo
    }

    @Test
    fun restablecerClave_codigoRechazado_lanzaHttpException() {
        coEvery { api.restablecer(RestablecerDto("ana@correo.cl", "123456", "Nueva1234")) } returns
            Response.error(400, """{"error":"El código es incorrecto o ya venció"}""".toResponseBody())

        assertThrows(HttpException::class.java) {
            runBlocking { repositorio.restablecerClave("ana@correo.cl", "123456", "Nueva1234") }
        }
    }

    @Test
    fun actualizarPerfil_usaElIdDeLaSesionYActualizaLaCopiaLocal() = runTest {
        val actual = PerfilEntity(usuarioId = 7, nombre = "Tomás", correo = "tecnico@tiotec.cl", nivelExperiencia = "Básico", rol = "TECNICO")
        coEvery { api.actualizarPerfil(7, PerfilDto("Tomás Técnico", "Avanzado")) } returns tecnico

        val nuevo = repositorio.actualizarPerfil(actual, "Tomás Técnico ", "Avanzado")

        nuevo.nombre shouldBe "Tomás Técnico"
        coVerify { perfil.guardar(match { it.nivelExperiencia == "Avanzado" }) }
    }

    @Test
    fun cerrarSesion_borraLaSesionLocal() = runTest {
        repositorio.cerrarSesion()

        coVerify { perfil.borrar() }
    }

    @Test
    fun cambiarRol_mandaElCodigoDelRolYElIdDelAdmin() = runTest {
        coEvery { api.cambiarRol(1, 7, RolDto("EDITOR")) } returns tecnico.copy(rol = "EDITOR")

        repositorio.cambiarRol(adminId = 1, usuarioId = 7, rol = Rol.Editor).rol shouldBe "EDITOR"
    }

    @Test
    fun eliminarUsuario_sinPermiso_lanzaHttpException() {
        coEvery { api.eliminar(2, 7) } returns
            Response.error(403, """{"error":"Solo un administrador puede gestionar usuarios"}""".toResponseBody())

        assertThrows(HttpException::class.java) {
            runBlocking { repositorio.eliminarUsuario(adminId = 2, usuarioId = 7) }
        }
    }
}
