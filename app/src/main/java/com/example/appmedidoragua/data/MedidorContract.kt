package com.example.appmedidoragua.data

/** Contrato compartido por registro e historial. No cambiar sin una migración. */
object MedidorContract {
    const val DATABASE_NAME = "medidores.db"
    const val DATABASE_VERSION = 1
    const val TABLE = "registros_medidores"
    const val ID = "_id"
    const val CODIGO = "codigo"
    const val NUMERO = "numero_medidor"
    const val BARRIO = "barrio"
    const val LATITUD = "latitud"
    const val LONGITUD = "longitud"
    const val FECHA = "fecha_registro"
}
