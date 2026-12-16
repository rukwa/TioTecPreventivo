package cl.duoc.tiotec.data.model

import io.kotest.matchers.shouldBe
import org.junit.Test

/**
 * Prueba la jerarquía de roles: herencia y polimorfismo.
 * No se mockea nada: Rol es lógica pura.
 */
class RolTest {

    @Test
    fun usuario_puedeEvaluarseYPedirAyuda_peroNoEditarNiAtender() {
        val rol: Rol = Rol.Usuario

        rol.puede(Permiso.EVALUARSE) shouldBe true
        rol.puede(Permiso.ENVIAR_SOLICITUDES) shouldBe true
        rol.puede(Permiso.EDITAR_CONTENIDOS) shouldBe false
        rol.puede(Permiso.ATENDER_SOLICITUDES) shouldBe false
        rol.puede(Permiso.GESTIONAR_USUARIOS) shouldBe false
    }

    @Test
    fun cadaRolSoloTieneSuPermisoEspecial() {
        Rol.Tecnico.puede(Permiso.ATENDER_SOLICITUDES) shouldBe true
        Rol.Tecnico.puede(Permiso.EDITAR_CONTENIDOS) shouldBe false
        Rol.Editor.puede(Permiso.EDITAR_CONTENIDOS) shouldBe true
        Rol.Editor.puede(Permiso.ATENDER_SOLICITUDES) shouldBe false
    }

    @Test
    fun administrador_puedeTodo_porPolimorfismo() {
        val rol: Rol = Rol.Administrador

        Permiso.entries.all { rol.puede(it) } shouldBe true
    }

    @Test
    fun desde_convierteElCodigoDelServidorYUsaUsuarioSiNoLoConoce() {
        Rol.desde("TECNICO") shouldBe Rol.Tecnico
        Rol.desde("ADMIN") shouldBe Rol.Administrador
        Rol.desde("JEFE") shouldBe Rol.Usuario
        Rol.desde(null) shouldBe Rol.Usuario
    }

    @Test
    fun todosLosRolesTienenDescripcionYCodigoDistinto() {
        Rol.todos.size shouldBe 4
        Rol.todos.map { it.codigo }.toSet().size shouldBe 4
        Rol.todos.all { it.descripcion().isNotBlank() } shouldBe true
    }
}
