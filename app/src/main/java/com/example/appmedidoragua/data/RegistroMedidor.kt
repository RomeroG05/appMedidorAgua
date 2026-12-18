package com.example.appmedidoragua.data

/** fechaRegistro: milisegundos Unix (UTC). Código y número conservan ceros iniciales. */
data class RegistroMedidor(
    val id: Long,
    val codigo: String,
    val numeroMedidor: String,
    val barrio: String,
    val latitud: Double,
    val longitud: Double,
    val fechaRegistro: Long
)

data class NuevoMedidor(
    val codigo: String,
    val numeroMedidor: String,
    val barrio: String,
    val latitud: Double,
    val longitud: Double
) {
    fun validado(): NuevoMedidor {
        val limpio = copy(codigo = codigo.trim(), numeroMedidor = numeroMedidor.trim(), barrio = barrio.trim())
        require(limpio.codigo.isNotEmpty()) { "El código es obligatorio" }
        require(limpio.numeroMedidor.isNotEmpty()) { "El número es obligatorio" }
        require(limpio.barrio.isNotEmpty()) { "El barrio es obligatorio" }
        require(latitud.isFinite() && latitud in -90.0..90.0) { "Latitud inválida" }
        require(longitud.isFinite() && longitud in -180.0..180.0) { "Longitud inválida" }
        return limpio
    }
}
