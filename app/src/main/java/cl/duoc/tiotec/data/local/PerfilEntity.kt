package cl.duoc.tiotec.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Tabla "perfil": la SESIÓN del usuario conectado, guardada en el teléfono (almacenamiento local).
 * Se llena al iniciar sesión o registrarse con lo que responde ms-usuarios, y se borra al cerrar sesión.
 * La cuenta "real" (contraseña, rol) vive en MySQL; aquí solo queda una copia para no pedir
 * el login cada vez que se abre la app y para saber el rol sin conexión.
 * Siempre hay una sola fila, por eso el id es fijo (1).
 */
@Entity(tableName = "perfil")
data class PerfilEntity(
    @PrimaryKey val id: Int = 1,
    // id del usuario en el microservicio ms-usuarios
    val usuarioId: Long = 0,
    val nombre: String,
    val correo: String,
    // "Básico", "Intermedio" o "Avanzado"
    val nivelExperiencia: String,
    // "USUARIO", "TECNICO", "EDITOR" o "ADMIN" (ver data/model/Rol.kt)
    val rol: String = "USUARIO",
    val creado: Long = System.currentTimeMillis()
)
