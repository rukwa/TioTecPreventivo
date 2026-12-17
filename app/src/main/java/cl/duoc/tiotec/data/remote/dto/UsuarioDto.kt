package cl.duoc.tiotec.data.remote.dto

/*
 * DTO del microservicio ms-usuarios: misma forma que el JSON que envía y recibe.
 * La respuesta nunca trae la contraseña.
 */

/** {"id": 1, "nombre": "Ana Usuaria", "correo": "usuario@tiotec.cl", "rol": "USUARIO", "nivelExperiencia": "Básico"} */
data class UsuarioDto(
    val id: Long,
    val nombre: String,
    val correo: String,
    val rol: String,
    val nivelExperiencia: String
)

data class RegistroDto(
    val nombre: String,
    val correo: String,
    val clave: String,
    val nivelExperiencia: String
)

data class LoginDto(
    val correo: String,
    val clave: String
)

data class RecuperarDto(
    val correo: String
)

data class RestablecerDto(
    val correo: String,
    val codigo: String,
    val claveNueva: String
)

data class PerfilDto(
    val nombre: String,
    val nivelExperiencia: String
)

data class RolDto(
    val rol: String
)

/** Respuesta de /recuperar. Simulación: en producción el código llegaría por correo. */
data class CodigoRecuperacionDto(
    val codigo: String,
    val minutosVigencia: Int,
    val aviso: String
)
