package cl.duoc.tiotec.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Utilidades de fechas. En la base guardamos las fechas como milisegundos (Long). */
object Fechas {

    /** Milisegundos que tiene un día. */
    const val DIA_MS = 86_400_000L

    private val formato = SimpleDateFormat("dd-MM-yyyy", Locale.forLanguageTag("es-CL"))

    /** 1792454448000 → "19-10-2026" */
    fun formatear(milisegundos: Long): String = formato.format(Date(milisegundos))

    /**
     * Fecha que envía el microservicio → texto para la pantalla.
     * "2026-11-24T22:30:15" → "24-11-2026 22:30". Si no viene o es corta, devuelve "".
     */
    fun formatearIso(texto: String?): String {
        if (texto == null || texto.length < 16) return ""
        val anio = texto.substring(0, 4)
        val mes = texto.substring(5, 7)
        val dia = texto.substring(8, 10)
        val hora = texto.substring(11, 16)
        return "$dia-$mes-$anio $hora"
    }
}
