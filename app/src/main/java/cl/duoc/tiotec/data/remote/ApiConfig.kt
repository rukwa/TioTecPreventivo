package cl.duoc.tiotec.data.remote

/**
 * Direcciones base de los servicios que consume la app.
 *
 * 10.0.2.2 es como el EMULADOR ve el "localhost" del PC donde corren los microservicios.
 * En un teléfono real cambien 10.0.2.2 por la IP del PC (ipconfig en Windows)
 * y agréguenla en res/xml/network_security_config.xml.
 */
object ApiConfig {
    // Microservicio propio: contenidos de "Aprende" (Spring Boot, puerto 8081)
    const val URL_CONTENIDOS = "http://10.0.2.2:8081/"

    // Microservicio propio: solicitudes de asistencia (Spring Boot, puerto 8082)
    const val URL_SOLICITUDES = "http://10.0.2.2:8082/"

    // Microservicio propio: usuarios, inicio de sesión y roles (Spring Boot, puerto 8083)
    const val URL_USUARIOS = "http://10.0.2.2:8083/"

    // API externa pública: fechas de soporte de sistemas operativos (https://endoflife.date)
    const val URL_END_OF_LIFE = "https://endoflife.date/"
}
