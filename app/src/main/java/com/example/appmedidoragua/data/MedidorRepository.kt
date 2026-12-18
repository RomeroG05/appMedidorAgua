package com.example.appmedidoragua.data

import android.content.ContentValues
import android.content.Context
import androidx.annotation.WorkerThread

/** API compartida. Ejecutar guardar/listar fuera del hilo principal. */
class MedidorRepository private constructor(private val helper: MedidorDatabaseHelper) {
    @WorkerThread
    fun guardar(nuevo: NuevoMedidor): RegistroMedidor {
        val dato = nuevo.validado()
        val fecha = System.currentTimeMillis()
        val values = ContentValues().apply {
            put(MedidorContract.CODIGO, dato.codigo)
            put(MedidorContract.NUMERO, dato.numeroMedidor)
            put(MedidorContract.BARRIO, dato.barrio)
            put(MedidorContract.LATITUD, dato.latitud)
            put(MedidorContract.LONGITUD, dato.longitud)
            put(MedidorContract.FECHA, fecha)
        }
        val id = helper.writableDatabase.insertOrThrow(MedidorContract.TABLE, null, values)
        return RegistroMedidor(id, dato.codigo, dato.numeroMedidor, dato.barrio, dato.latitud, dato.longitud, fecha)
    }

    /** Más recientes primero; id desempata registros guardados en el mismo milisegundo. */
    @WorkerThread
    fun listarRegistros(): List<RegistroMedidor> {
        val c = MedidorContract
        return helper.readableDatabase.query(
            c.TABLE, arrayOf(c.ID, c.CODIGO, c.NUMERO, c.BARRIO, c.LATITUD, c.LONGITUD, c.FECHA),
            null, null, null, null, "${c.FECHA} DESC, ${c.ID} DESC"
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(RegistroMedidor(
                        cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                        cursor.getString(3), cursor.getDouble(4), cursor.getDouble(5), cursor.getLong(6)
                    ))
                }
            }
        }
    }

    companion object {
        @Volatile private var instance: MedidorRepository? = null

        fun getInstance(context: Context): MedidorRepository =
            instance ?: synchronized(this) {
                instance ?: MedidorRepository(MedidorDatabaseHelper(context.applicationContext))
                    .also { instance = it }
            }

        internal fun forTest(helper: MedidorDatabaseHelper) = MedidorRepository(helper)
    }
}
