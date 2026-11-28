package cl.duoc.tiotec.data.repository

import cl.duoc.tiotec.data.remote.ContenidoApi
import cl.duoc.tiotec.data.remote.dto.ContenidoDto
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

/**
 * Prueba el repositorio SIN servidor: la interfaz de Retrofit se reemplaza por un mock de MockK.
 * Así verificamos qué endpoint se llama en cada caso.
 */
class ContenidoRepositoryTest {

    private val api: ContenidoApi = mockk()
    private val repositorio = ContenidoRepository(api)

    private val nuevo = ContenidoDto(area = "RESPALDOS", titulo = "Copia", detalle = "Activa la copia automática")
    private val existente = nuevo.copy(id = 4)

    @Test
    fun listar_devuelveLoQueEntregaLaApi() = runTest {
        coEvery { api.listar() } returns listOf(existente)

        repositorio.listar() shouldBe listOf(existente)
    }

    @Test
    fun guardar_sinId_haceUnPost() = runTest {
        coEvery { api.crear(nuevo) } returns existente

        repositorio.guardar(nuevo) shouldBe existente
        coVerify(exactly = 1) { api.crear(nuevo) }
        coVerify(exactly = 0) { api.actualizar(any(), any()) }
    }

    @Test
    fun guardar_conId_haceUnPut() = runTest {
        coEvery { api.actualizar(4, existente) } returns existente

        repositorio.guardar(existente)

        coVerify(exactly = 1) { api.actualizar(4, existente) }
        coVerify(exactly = 0) { api.crear(any()) }
    }

    @Test
    fun eliminar_respuestaCorrecta_noLanzaError() = runTest {
        coEvery { api.eliminar(4) } returns Response.success(Unit)

        repositorio.eliminar(4)

        coVerify { api.eliminar(4) }
    }

    @Test
    fun eliminar_respuesta404_lanzaHttpException() {
        coEvery { api.eliminar(99) } returns Response.error(404, "".toResponseBody(null))

        assertThrows(HttpException::class.java) {
            runBlocking { repositorio.eliminar(99) }
        }
    }
}
