package cl.duoc.tiotec.data.remote

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea los clientes Retrofit (uno por servicio) una sola vez para toda la app.
 * - OkHttp hace las llamadas HTTP; el interceptor escribe cada llamada en el Logcat
 *   (filtren por "okhttp" para ver los GET, POST, PUT y DELETE en tiempo real).
 * - Gson convierte el JSON en nuestros DTO de Kotlin y viceversa.
 */
object RetrofitClient {

    private val clienteHttp: OkHttpClient by lazy {
        val registro = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(registro)
            .build()
    }

    private fun crear(urlBase: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(urlBase)
            .client(clienteHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    val contenidoApi: ContenidoApi by lazy {
        crear(ApiConfig.URL_CONTENIDOS).create(ContenidoApi::class.java)
    }

    val solicitudApi: SolicitudApi by lazy {
        crear(ApiConfig.URL_SOLICITUDES).create(SolicitudApi::class.java)
    }

    val usuarioApi: UsuarioApi by lazy {
        crear(ApiConfig.URL_USUARIOS).create(UsuarioApi::class.java)
    }

    val endOfLifeApi: EndOfLifeApi by lazy {
        crear(ApiConfig.URL_END_OF_LIFE).create(EndOfLifeApi::class.java)
    }
}
