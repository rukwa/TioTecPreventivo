package cl.duoc.tiotec

import android.app.Application
import cl.duoc.tiotec.data.local.AppDatabase
import cl.duoc.tiotec.data.remote.RetrofitClient
import cl.duoc.tiotec.data.repository.AccionRepository
import cl.duoc.tiotec.data.repository.ContenidoRepository
import cl.duoc.tiotec.data.repository.DispositivoRepository
import cl.duoc.tiotec.data.repository.EvaluacionRepository
import cl.duoc.tiotec.data.repository.PerfilRepository
import cl.duoc.tiotec.data.repository.SolicitudRepository
import cl.duoc.tiotec.data.repository.SoporteRepository
import cl.duoc.tiotec.data.repository.UsuarioRepository
import cl.duoc.tiotec.utils.Notificaciones

/**
 * Clase Application: se crea una sola vez cuando abre la app.
 * Aquí creamos la base de datos, los clientes Retrofit y los repositorios
 * (inyección de dependencias manual).
 * - Datos locales (Room): evaluaciones, acciones, dispositivos y la sesión del usuario (tabla perfil).
 * - Datos remotos (microservicios): contenidos, solicitudes y usuarios.
 * - API externa: soporte de sistemas operativos.
 * "by lazy" hace que se creen recién la primera vez que alguien los usa.
 *
 * Los ViewModels los obtienen en su Factory:
 *   val app = this[APPLICATION_KEY] as TioTecApp
 *
 * Requiere android:name=".TioTecApp" en el AndroidManifest.xml.
 */
class TioTecApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // El canal de notificaciones debe existir antes de mostrar cualquier aviso
        Notificaciones.crearCanal(this)
    }

    val baseDeDatos: AppDatabase by lazy { AppDatabase.obtener(this) }

    val evaluacionRepository: EvaluacionRepository by lazy {
        EvaluacionRepository(baseDeDatos.evaluacionDao())
    }

    val accionRepository: AccionRepository by lazy {
        AccionRepository(baseDeDatos.accionDao())
    }

    val perfilRepository: PerfilRepository by lazy {
        PerfilRepository(baseDeDatos.perfilDao())
    }

    val dispositivoRepository: DispositivoRepository by lazy {
        DispositivoRepository(baseDeDatos.dispositivoDao())
    }

    // EP4: microservicio ms-solicitudes
    val solicitudRepository: SolicitudRepository by lazy {
        SolicitudRepository(RetrofitClient.solicitudApi)
    }

    // EP4: microservicio ms-contenidos
    val contenidoRepository: ContenidoRepository by lazy {
        ContenidoRepository(RetrofitClient.contenidoApi)
    }

    // EFT: microservicio ms-usuarios + sesión local
    val usuarioRepository: UsuarioRepository by lazy {
        UsuarioRepository(RetrofitClient.usuarioApi, perfilRepository)
    }

    // EP4: API externa endoflife.date
    val soporteRepository: SoporteRepository by lazy {
        SoporteRepository(RetrofitClient.endOfLifeApi)
    }
}
