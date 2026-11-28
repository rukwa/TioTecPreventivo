package cl.duoc.tiotec.data.repository

import cl.duoc.tiotec.data.remote.ContenidoApi
import cl.duoc.tiotec.data.remote.dto.ContenidoDto
import retrofit2.HttpException

/**
 * Única puerta a los contenidos de "Aprende", que ahora viven en el microservicio ms-contenidos.
 * El ViewModel no sabe si los datos vienen de Room o de internet: solo habla con esta clase.
 */
class ContenidoRepository(private val api: ContenidoApi) {

    suspend fun listar(): List<ContenidoDto> = api.listar()

    /** Sin id → POST (crear). Con id → PUT (actualizar). */
    suspend fun guardar(contenido: ContenidoDto): ContenidoDto {
        val id = contenido.id
        return if (id == null) api.crear(contenido) else api.actualizar(id, contenido)
    }

    /** DELETE no devuelve cuerpo: si el código no es 2xx, lanzamos el error para que el ViewModel lo muestre. */
    suspend fun eliminar(id: Long) {
        val respuesta = api.eliminar(id)
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
    }
}
