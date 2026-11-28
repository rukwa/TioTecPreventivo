package cl.duoc.tiotec.data.repository

import cl.duoc.tiotec.data.remote.EndOfLifeApi
import cl.duoc.tiotec.data.remote.dto.VersionEol

/** Lo que se muestra en pantalla después de consultar la API externa. */
data class ResultadoSoporte(
    val sistema: String,
    val version: String,
    // false si la API no tiene datos de ese sistema o de esa versión
    val encontrada: Boolean,
    // true si la versión todavía recibe actualizaciones de seguridad
    val conSoporte: Boolean = false,
    // Nombre de la versión según la API, por ejemplo "14 'Upside Down Cake'"
    val etiqueta: String? = null,
    // Fecha en que terminó (o terminará) el soporte, por ejemplo "2025-03-03"
    val finSoporte: String? = null
)

/**
 * Consume la API externa endoflife.date para saber si la versión del sistema
 * de un dispositivo sigue recibiendo parches de seguridad (área "Actualizaciones" del caso).
 * No toca Room ni los microservicios: es una consulta de solo lectura.
 */
class SoporteRepository(private val api: EndOfLifeApi) {

    suspend fun consultar(sistema: String, version: String): ResultadoSoporte {
        val producto = productoPara(sistema)
            ?: return ResultadoSoporte(sistema, version, encontrada = false)

        val versiones = api.producto(producto).result?.releases.orEmpty()
        val encontrada = buscarVersion(versiones, version)
            ?: return ResultadoSoporte(sistema, version, encontrada = false)

        return ResultadoSoporte(
            sistema = sistema,
            version = version,
            encontrada = true,
            conSoporte = encontrada.isEol == false,
            etiqueta = encontrada.label ?: encontrada.name,
            finSoporte = encontrada.eolFrom
        )
    }

    companion object {
        /** Nombre del sistema en la app → nombre del producto en la API. */
        fun productoPara(sistema: String): String? = when (sistema.trim().lowercase()) {
            "android" -> "android"
            "ios" -> "ios"
            "windows" -> "windows"
            "macos" -> "macos"
            else -> null
        }

        /**
         * Busca la versión del dispositivo en la lista de la API:
         * 1) igual exacto ("12.1"), 2) por versión mayor ("17.2" → "17"),
         * 3) versiones con sufijo, como Windows ("11" → "11-24h2-w").
         */
        fun buscarVersion(versiones: List<VersionEol>, version: String): VersionEol? {
            val limpia = version.trim()
            val mayor = limpia.substringBefore(".")
            return versiones.firstOrNull { it.name == limpia }
                ?: versiones.firstOrNull { it.name == mayor }
                ?: versiones.firstOrNull { it.name?.startsWith("$mayor-") == true }
        }
    }
}
