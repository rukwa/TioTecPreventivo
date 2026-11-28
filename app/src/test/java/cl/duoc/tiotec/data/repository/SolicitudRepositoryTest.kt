package cl.duoc.tiotec.data.repository

import cl.duoc.tiotec.data.remote.SolicitudApi
import cl.duoc.tiotec.data.remote.dto.EstadoSolicitud
import cl.duoc.tiotec.data.remote.dto.SolicitudDto
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class SolicitudRepositoryTest {

    private val api: SolicitudApi = mockk()
    private val repositorio = SolicitudRepository(api)

    private val solicitud = SolicitudDto(
        id = 3,
        categoria = "Respaldos",
        dispositivo = "Tablet",
        descripcion = "Mi tablet no respalda las fotos hace un mes",
        estado = "ENVIADA"
    )

    @Test
    fun enviar_siempreMandaSinIdYEnEstadoEnviada() = runTest {
        val enviada = slot<SolicitudDto>()
        coEvery { api.crear(capture(enviada)) } returns solicitud

        repositorio.enviar(solicitud.copy(id = 50, estado = "RESUELTA"))

        enviada.captured.id shouldBe null
        enviada.captured.estado shouldBe "ENVIADA"
    }

    @Test
    fun cambiarEstado_haceUnPutConElEstadoNuevo() = runTest {
        val enRevision = solicitud.copy(estado = "EN_REVISION")
        coEvery { api.actualizar(3, enRevision) } returns enRevision

        repositorio.cambiarEstado(solicitud, EstadoSolicitud.EN_REVISION) shouldBe enRevision
        coVerify { api.actualizar(3, enRevision) }
    }

    @Test
    fun cambiarEstado_sinId_lanzaError() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repositorio.cambiarEstado(solicitud.copy(id = null), EstadoSolicitud.RESUELTA) }
        }
    }

    @Test
    fun eliminar_respuesta500_lanzaHttpException() {
        coEvery { api.eliminar(3) } returns Response.error(500, "".toResponseBody(null))

        assertThrows(HttpException::class.java) {
            runBlocking { repositorio.eliminar(3) }
        }
    }

    @Test
    fun eliminar_respuestaCorrecta_llamaAlEndpoint() = runTest {
        coEvery { api.eliminar(3) } returns Response.success(Unit)

        repositorio.eliminar(3)

        coVerify { api.eliminar(3) }
    }
}
