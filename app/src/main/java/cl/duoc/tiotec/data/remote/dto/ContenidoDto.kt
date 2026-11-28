package cl.duoc.tiotec.data.remote.dto

/**
 * DTO (objeto de transferencia): tiene la misma forma que el JSON del microservicio.
 * { "id": 1, "area": "RESPALDOS", "titulo": "Copia automática", "detalle": "Activa..." }
 * id es null cuando el contenido todavía no existe en el servidor (al crear).
 */
data class ContenidoDto(
    val id: Long? = null,
    val area: String,
    val titulo: String,
    val detalle: String
)
