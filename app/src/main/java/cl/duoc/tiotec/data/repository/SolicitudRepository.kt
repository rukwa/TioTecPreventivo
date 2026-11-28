package cl.duoc.tiotec.data.repository

import cl.duoc.tiotec.data.remote.SolicitudApi
import cl.duoc.tiotec.data.remote.dto.EstadoSolicitud
import cl.duoc.tiotec.data.remote.dto.SolicitudDto
import retrofit2.HttpException

/**
 * Única puerta a las solicitudes de asistencia.
 * EP3: se guardaban en Room con un estado simulado.
 * EP4: se guardan en el microservicio ms-solicitudes y el estado es real (lo cambia el servidor).
 */
class SolicitudRepository(private val api: SolicitudApi) {

    suspend fun listar(): List<SolicitudDto> = api.listar()

    /** Una solicitud nueva siempre se envía sin id y en estado ENVIADA. */
    suspend fun enviar(solicitud: SolicitudDto): SolicitudDto =
        api.crear(solicitud.copy(id = null, estado = EstadoSolicitud.ENVIADA.name))

    /** PUT con el mismo contenido y el estado nuevo. */
    suspend fun cambiarEstado(solicitud: SolicitudDto, nuevo: EstadoSolicitud): SolicitudDto {
        val id = requireNotNull(solicitud.id) { "La solicitud no tiene id" }
        return api.actualizar(id, solicitud.copy(estado = nuevo.name))
    }

    suspend fun eliminar(id: Long) {
        val respuesta = api.eliminar(id)
        if (!respuesta.isSuccessful) throw HttpException(respuesta)
    }
}
