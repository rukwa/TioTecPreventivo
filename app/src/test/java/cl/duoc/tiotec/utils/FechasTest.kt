package cl.duoc.tiotec.utils

import io.kotest.matchers.shouldBe
import org.junit.Test

class FechasTest {

    @Test
    fun formatearIso_fechaDelServidor_quedaEnFormatoChileno() {
        Fechas.formatearIso("2026-11-24T22:30:15") shouldBe "24-11-2026 22:30"
    }

    @Test
    fun formatearIso_nullOCorta_devuelveVacio() {
        Fechas.formatearIso(null) shouldBe ""
        Fechas.formatearIso("2026-11") shouldBe ""
    }
}
