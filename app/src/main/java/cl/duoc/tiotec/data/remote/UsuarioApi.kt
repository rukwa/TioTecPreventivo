package cl.duoc.tiotec.data.remote

import cl.duoc.tiotec.data.remote.dto.CodigoRecuperacionDto
import cl.duoc.tiotec.data.remote.dto.LoginDto
import cl.duoc.tiotec.data.remote.dto.PerfilDto
import cl.duoc.tiotec.data.remote.dto.RecuperarDto
import cl.duoc.tiotec.data.remote.dto.RegistroDto
import cl.duoc.tiotec.data.remote.dto.RestablecerDto
import cl.duoc.tiotec.data.remote.dto.RolDto
import cl.duoc.tiotec.data.remote.dto.UsuarioDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Endpoints del microservicio ms-usuarios (puerto 8083).
 * Los de administración mandan el encabezado X-Usuario-Id: el servidor revisa que sea un ADMIN.
 */
interface UsuarioApi {

    @POST("api/usuarios/registro")
    suspend fun registrar(@Body datos: RegistroDto): UsuarioDto

    @POST("api/usuarios/login")
    suspend fun login(@Body datos: LoginDto): UsuarioDto

    @POST("api/usuarios/recuperar")
    suspend fun recuperar(@Body datos: RecuperarDto): CodigoRecuperacionDto

    // Responde 204 sin cuerpo
    @POST("api/usuarios/restablecer")
    suspend fun restablecer(@Body datos: RestablecerDto): Response<Unit>

    @PUT("api/usuarios/{id}")
    suspend fun actualizarPerfil(@Path("id") id: Long, @Body datos: PerfilDto): UsuarioDto

    @GET("api/usuarios")
    suspend fun listar(@Header(ENCABEZADO_USUARIO) adminId: Long): List<UsuarioDto>

    @PUT("api/usuarios/{id}/rol")
    suspend fun cambiarRol(
        @Header(ENCABEZADO_USUARIO) adminId: Long,
        @Path("id") id: Long,
        @Body datos: RolDto
    ): UsuarioDto

    @DELETE("api/usuarios/{id}")
    suspend fun eliminar(@Header(ENCABEZADO_USUARIO) adminId: Long, @Path("id") id: Long): Response<Unit>

    companion object {
        const val ENCABEZADO_USUARIO = "X-Usuario-Id"
    }
}
