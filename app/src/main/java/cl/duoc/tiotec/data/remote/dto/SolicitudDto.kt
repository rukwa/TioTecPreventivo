package cl.duoc.tiotec.data.remote.dto

/**
 * JSON del microservicio de solicitudes:
 * { "id": 3, "categoria": "Respaldos", "dispositivo": "Tablet", "descripcion": "...",
 *   "estado": "EN_REVISION", "fecha": "2026-11-24T22:30:15" }
 */
data class SolicitudDto(
    val id: Long? = null,
    val categoria: String,
    val dispositivo: String,
    val descripcion: String,
    val estado: String = EstadoSolicitud.ENVIADA.name,
    val fecha: String? = null
)

/** Estados que acepta el microservicio, con el texto que se muestra en pantalla. */
enum class EstadoSolicitud(val etiqueta: String) {
    ENVIADA("Enviada"),
    EN_REVISION("En revisión"),
    RESUELTA("Resuelta");

    /** El estado que viene después, o null si ya está resuelta. */
    fun siguiente(): EstadoSolicitud? = when (this) {
        ENVIADA -> EN_REVISION
        EN_REVISION -> RESUELTA
        RESUELTA -> null
    }

    companion object {
        fun desde(codigo: String?): EstadoSolicitud = entries.firstOrNull { it.name == codigo } ?: ENVIADA
    }
}
