package cl.duoc.tiotec.data.remote

import cl.duoc.tiotec.data.remote.dto.ContenidoDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Endpoints del microservicio ms-contenidos.
 * Retrofit genera la implementación de esta interfaz: cada función es una llamada HTTP.
 * "suspend" hace que la llamada no bloquee la pantalla (corre en una corrutina).
 */
interface ContenidoApi {

    @GET("api/contenidos")
    suspend fun listar(): List<ContenidoDto>

    @POST("api/contenidos")
    suspend fun crear(@Body contenido: ContenidoDto): ContenidoDto

    @PUT("api/contenidos/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body contenido: ContenidoDto): ContenidoDto

    // DELETE responde 204 sin cuerpo: por eso Response<Unit>
    @DELETE("api/contenidos/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}
