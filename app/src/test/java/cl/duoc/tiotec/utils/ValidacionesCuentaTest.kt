package cl.duoc.tiotec.utils

import io.kotest.matchers.shouldBe
import org.junit.Test

/** Validaciones nuevas del EFT: contraseña, confirmación y código de recuperación. */
class ValidacionesCuentaTest {

    @Test
    fun clave_aplicaLasTresReglas() {
        Validaciones.clave("") shouldBe "La contraseña es obligatoria"
        Validaciones.clave("abc1") shouldBe "Mínimo 8 caracteres"
        Validaciones.clave("12345678") shouldBe "Debe tener al menos una letra"
        Validaciones.clave("abcdefgh") shouldBe "Debe tener al menos un número"
        Validaciones.clave("Clave1234") shouldBe null
    }

    @Test
    fun claveIngresada_soloExigeQueNoEsteVacia() {
        Validaciones.claveIngresada("") shouldBe "La contraseña es obligatoria"
        Validaciones.claveIngresada("x") shouldBe null
    }

    @Test
    fun confirmacion_tieneQueCoincidir() {
        Validaciones.confirmacion("Clave1234", "") shouldBe "Repite la contraseña"
        Validaciones.confirmacion("Clave1234", "Clave12345") shouldBe "Las contraseñas no coinciden"
        Validaciones.confirmacion("Clave1234", "Clave1234") shouldBe null
    }

    @Test
    fun codigo_sonSeisNumeros() {
        Validaciones.codigo(" ") shouldBe "El código es obligatorio"
        Validaciones.codigo("12a456") shouldBe "El código tiene 6 números"
        Validaciones.codigo("12345") shouldBe "El código tiene 6 números"
        Validaciones.codigo(" 123456 ") shouldBe null
    }
}
