package cl.duoc.tiotec.data.remote

import cl.duoc.tiotec.data.remote.dto.ProductoEolRespuesta
import retrofit2.http.GET
import retrofit2.http.Path

/**
 * API externa pública endoflife.date (no requiere clave).
 * Ejemplo: GET https://endoflife.date/api/v1/products/android/
 * Devuelve cada versión del sistema y si todavía recibe actualizaciones de seguridad.
 */
interface EndOfLifeApi {

    @GET("api/v1/products/{producto}/")
    suspend fun producto(@Path("producto") producto: String): ProductoEolRespuesta
}
