package cl.duoc.tiotec.data.remote

import cl.duoc.tiotec.data.remote.dto.SolicitudDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/** Endpoints del microservicio ms-solicitudes. */
interface SolicitudApi {

    @GET("api/solicitudes")
    suspend fun listar(): List<SolicitudDto>

    @POST("api/solicitudes")
    suspend fun crear(@Body solicitud: SolicitudDto): SolicitudDto

    @PUT("api/solicitudes/{id}")
    suspend fun actualizar(@Path("id") id: Long, @Body solicitud: SolicitudDto): SolicitudDto

    @DELETE("api/solicitudes/{id}")
    suspend fun eliminar(@Path("id") id: Long): Response<Unit>
}
