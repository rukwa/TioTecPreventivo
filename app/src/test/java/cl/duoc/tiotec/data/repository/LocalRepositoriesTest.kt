package cl.duoc.tiotec.data.repository

import cl.duoc.tiotec.data.local.AccionDao
import cl.duoc.tiotec.data.local.AccionEntity
import cl.duoc.tiotec.data.local.DispositivoDao
import cl.duoc.tiotec.data.local.DispositivoEntity
import io.mockk.Runs
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Test

/** Repositorios que usan Room: el DAO se reemplaza por un mock, sin base de datos real. */
class LocalRepositoriesTest {

    private val dispositivoDao: DispositivoDao = mockk {
        every { obtenerTodos() } returns flowOf(emptyList())
    }
    private val accionDao: AccionDao = mockk {
        every { obtenerTodas() } returns flowOf(emptyList())
        every { contarPendientes() } returns flowOf(0)
    }

    private val telefono = DispositivoEntity(nombre = "Teléfono 1", tipo = "Teléfono", sistema = "Android", version = "14")

    @Test
    fun dispositivoNuevo_seInserta() = runTest {
        coEvery { dispositivoDao.insertar(telefono) } returns 1L

        DispositivoRepository(dispositivoDao).guardar(telefono)

        coVerify { dispositivoDao.insertar(telefono) }
        coVerify(exactly = 0) { dispositivoDao.actualizar(any()) }
    }

    @Test
    fun dispositivoExistente_seActualiza() = runTest {
        val existente = telefono.copy(id = 5)
        coEvery { dispositivoDao.actualizar(existente) } just Runs

        DispositivoRepository(dispositivoDao).guardar(existente)

        coVerify { dispositivoDao.actualizar(existente) }
        coVerify(exactly = 0) { dispositivoDao.insertar(any()) }
    }

    @Test
    fun marcarAccion_guardaLaCopiaCompletada() = runTest {
        val accion = AccionEntity(
            id = 2, evaluacionId = 1, titulo = "Activa el respaldo", detalle = "...",
            area = "RESPALDOS", prioridad = 1, fechaRevision = 0
        )
        coEvery { accionDao.actualizar(any()) } just Runs

        AccionRepository(accionDao).cambiarEstado(accion, completada = true)

        coVerify { accionDao.actualizar(accion.copy(completada = true)) }
    }
}
