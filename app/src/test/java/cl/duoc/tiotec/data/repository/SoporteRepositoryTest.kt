package cl.duoc.tiotec.data.repository

import cl.duoc.tiotec.data.remote.EndOfLifeApi
import cl.duoc.tiotec.data.remote.dto.ProductoEol
import cl.duoc.tiotec.data.remote.dto.ProductoEolRespuesta
import cl.duoc.tiotec.data.remote.dto.VersionEol
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Prueba la lógica de la API externa con una respuesta falsa (no necesita internet). */
class SoporteRepositoryTest {

    private val api: EndOfLifeApi = mockk()
    private val repositorio = SoporteRepository(api)

    private fun version(nombre: String, eol: Boolean, desde: String? = null) =
        VersionEol(name = nombre, label = nombre, releaseDate = null, isEol = eol, eolFrom = desde, isMaintained = !eol)

    private val android = ProductoEolRespuesta(
        ProductoEol(
            name = "android",
            label = "Android",
            releases = listOf(version("14", false), version("12.1", true, "2025-03-03"), version("12", true, "2025-03-03"))
        )
    )

    @Test
    fun android14_tieneSoporte() = runTest {
        coEvery { api.producto("android") } returns android

        val resultado = repositorio.consultar("Android", "14")

        resultado.encontrada shouldBe true
        resultado.conSoporte shouldBe true
    }

    @Test
    fun android12_yaNoTieneSoporteYTraeLaFecha() = runTest {
        coEvery { api.producto("android") } returns android

        val resultado = repositorio.consultar("Android", "12")

        resultado.conSoporte shouldBe false
        resultado.finSoporte shouldBe "2025-03-03"
    }

    @Test
    fun versionQueNoExiste_noEncontrada() = runTest {
        coEvery { api.producto("android") } returns android

        repositorio.consultar("Android", "99").encontrada shouldBe false
    }

    @Test
    fun sistemaDesconocido_noLlamaALaApi() = runTest {
        repositorio.consultar("Linux", "6").encontrada shouldBe false

        coVerify(exactly = 0) { api.producto(any()) }
    }

    @Test
    fun productoPara_convierteElNombreDelSistema() {
        SoporteRepository.productoPara("iOS") shouldBe "ios"
        SoporteRepository.productoPara(" macOS ") shouldBe "macos"
        SoporteRepository.productoPara("Linux") shouldBe null
    }

    @Test
    fun buscarVersion_usaLaVersionMayorYLosSufijos() {
        val versiones = listOf(version("17", false), version("11-24h2-w", false))

        SoporteRepository.buscarVersion(versiones, "17.2")?.name shouldBe "17"
        SoporteRepository.buscarVersion(versiones, "11")?.name shouldBe "11-24h2-w"
    }
}
