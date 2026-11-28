package cl.duoc.tiotec.data.remote.dto

/*
 * Forma del JSON de https://endoflife.date/api/v1/products/android/ (solo los campos que usamos):
 * { "result": { "name": "android", "label": "Android",
 *     "releases": [ { "name": "14", "label": "14 'Upside Down Cake'", "releaseDate": "2023-10-04",
 *                     "isEol": false, "eolFrom": null, "isMaintained": true }, ... ] } }
 * Todo es nullable porque es una API de terceros: no controlamos qué campos vienen.
 */

data class ProductoEolRespuesta(
    val result: ProductoEol?
)

data class ProductoEol(
    val name: String?,
    val label: String?,
    val releases: List<VersionEol>?
)

data class VersionEol(
    val name: String?,
    val label: String?,
    val releaseDate: String?,
    val isEol: Boolean?,
    val eolFrom: String?,
    val isMaintained: Boolean?
)
