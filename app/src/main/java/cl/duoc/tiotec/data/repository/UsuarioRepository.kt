package cl.duoc.tiotec.data.repository

import cl.duoc.tiotec.data.local.PerfilEntity
import cl.duoc.tiotec.data.model.Rol
import cl.duoc.tiotec.data.remote.UsuarioApi
import cl.duoc.tiotec.data.remote.dto.CodigoRecuperacionDto
import cl.duoc.tiotec.data.remote.dto.LoginDto
import cl.duoc.tiotec.data.remote.dto.PerfilDto
import cl.duoc.tiotec.data.remote.dto.RecuperarDto
import cl.duoc.tiotec.data.remote.dto.RegistroDto
import cl.duoc.tiotec.data.remote.dto.RestablecerDto
import cl.duoc.tiotec.data.remote.dto.RolDto
import cl.duoc.tiotec.data.remote.dto.UsuarioDto
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException

/**
 * Única puerta a las cuentas de usuario. Junta las dos fuentes de datos:
 * - Remota: el microservicio ms-usuarios (registro, login, recuperación, perfil, roles).
 * - Local: la sesión guardada en Room (tabla perfil) mediante PerfilRepository.
 * Los ViewModels no saben de dónde viene cada dato: solo usan estas funciones.
 */
class UsuarioRepository(
    private val api: UsuarioApi,
    private val perfil: PerfilRepository
) {

    /** El usuario conectado, o null si nadie inició sesión. */
    val sesion: Flow<PerfilEntity?> = perfil.perfil

    suspend fun login(correo: String, clave: String): PerfilEntity =
        guardarSesion(api.login(LoginDto(correo.trim(), clave)))

    /** Crea la cuenta (siempre con rol USUARIO) y deja la sesión iniciada. */
    suspend fun registrar(nombre: String, correo: String, clave: String, nivel: String): PerfilEntity =
        guardarSesion(api.registrar(RegistroDto(nombre.trim(), correo.trim(), clave, nivel)))

    suspend fun solicitarCodigo(correo: String): CodigoRecuperacionDto =
        api.recuperar(RecuperarDto(correo.trim()))

    suspend fun restablecerClave(correo: String, codigo: String, claveNueva: String) {
        val respuesta = api.restablecer(RestablecerDto(correo.trim(), codigo.trim(), claveNueva))
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
    }

    /** Modifica el perfil en el servidor y actualiza la copia local. */
    suspend fun actualizarPerfil(actual: PerfilEntity, nombre: String, nivel: String): PerfilEntity =
        guardarSesion(api.actualizarPerfil(actual.usuarioId, PerfilDto(nombre.trim(), nivel)))

    suspend fun cerrarSesion() = perfil.borrar()

    // ---------- Administración (el servidor exige que adminId sea ADMIN) ----------

    suspend fun listarUsuarios(adminId: Long): List<UsuarioDto> = api.listar(adminId)

    suspend fun cambiarRol(adminId: Long, usuarioId: Long, rol: Rol): UsuarioDto =
        api.cambiarRol(adminId, usuarioId, RolDto(rol.codigo))

    suspend fun eliminarUsuario(adminId: Long, usuarioId: Long) {
        val respuesta = api.eliminar(adminId, usuarioId)
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
    }

    /** Copia en Room lo que respondió el servidor (nunca la contraseña). */
    private suspend fun guardarSesion(usuario: UsuarioDto): PerfilEntity {
        val sesion = PerfilEntity(
            usuarioId = usuario.id,
            nombre = usuario.nombre,
            correo = usuario.correo,
            nivelExperiencia = usuario.nivelExperiencia,
            rol = usuario.rol
        )
        perfil.guardar(sesion)
        return sesion
    }
}
