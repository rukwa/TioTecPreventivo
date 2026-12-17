package cl.duoc.tiotec.data.repository

import cl.duoc.tiotec.data.local.PerfilDao
import cl.duoc.tiotec.data.local.PerfilEntity
import kotlinx.coroutines.flow.Flow

/** Única puerta de acceso a la sesión local (tabla perfil de Room). */
class PerfilRepository(private val dao: PerfilDao) {

    /** Emite null mientras no haya nadie con la sesión iniciada. */
    val perfil: Flow<PerfilEntity?> = dao.obtener()

    suspend fun guardar(perfil: PerfilEntity) = dao.guardar(perfil)

    suspend fun borrar() = dao.borrar()
}
