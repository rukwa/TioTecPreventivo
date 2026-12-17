package cl.duoc.tiotec.data.model

/** Acciones que la app permite o bloquea según el rol del usuario conectado. */
enum class Permiso {
    EVALUARSE,
    ENVIAR_SOLICITUDES,
    ATENDER_SOLICITUDES,
    EDITAR_CONTENIDOS,
    GESTIONAR_USUARIOS
}

/**
 * Rol del usuario conectado (programación orientada a objetos):
 * - Herencia: Usuario, Tecnico, Editor y Administrador heredan de la clase sellada Rol.
 * - Polimorfismo: cada uno define sus permisos y su descripcion(); Administrador además
 *   redefine puede() para tener todos los permisos.
 * Las pantallas solo preguntan rol.puede(Permiso.X), sin saber qué rol concreto es.
 * Los códigos ("USUARIO", "TECNICO"...) son los mismos que guarda el microservicio ms-usuarios.
 */
sealed class Rol(val codigo: String, val nombre: String) {

    protected abstract val permisos: Set<Permiso>

    open fun puede(permiso: Permiso): Boolean = permiso in permisos

    abstract fun descripcion(): String

    data object Usuario : Rol("USUARIO", "Usuario") {
        override val permisos = setOf(Permiso.EVALUARSE, Permiso.ENVIAR_SOLICITUDES)
        override fun descripcion() = "Se evalúa, sigue su plan de acciones y pide asistencia"
    }

    data object Tecnico : Rol("TECNICO", "Técnico") {
        override val permisos = setOf(Permiso.EVALUARSE, Permiso.ENVIAR_SOLICITUDES, Permiso.ATENDER_SOLICITUDES)
        override fun descripcion() = "Atiende las solicitudes de asistencia y cambia su estado"
    }

    data object Editor : Rol("EDITOR", "Editor") {
        override val permisos = setOf(Permiso.EVALUARSE, Permiso.ENVIAR_SOLICITUDES, Permiso.EDITAR_CONTENIDOS)
        override fun descripcion() = "Crea, edita y elimina los consejos de Aprende"
    }

    data object Administrador : Rol("ADMIN", "Administrador") {
        override val permisos = Permiso.entries.toSet()

        // Polimorfismo: el administrador no revisa ninguna lista, siempre puede
        override fun puede(permiso: Permiso) = true

        override fun descripcion() = "Tiene todos los permisos y gestiona los usuarios y sus roles"
    }

    companion object {
        // get(): se arma cada vez para no depender del orden en que se crean los objetos
        val todos: List<Rol> get() = listOf(Usuario, Tecnico, Editor, Administrador)

        /** Convierte el texto que viene del servidor o de Room en el objeto Rol. Si no lo reconoce, Usuario. */
        fun desde(codigo: String?): Rol = todos.firstOrNull { it.codigo == codigo } ?: Usuario
    }
}
