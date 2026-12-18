package com.example.appmedidoragua

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Base de datos compartida: MainActivity guarda las mediciones y Historial las lee
class BaseDatos(context: Context) : SQLiteOpenHelper(context, "medidor.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE mediciones (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "codigo TEXT, " +
                    "consumo TEXT, " +
                    "barrio TEXT, " +
                    "latitud REAL, " +
                    "longitud REAL, " +
                    "fecha TEXT)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS mediciones")
        onCreate(db)
    }

    fun guardarMedicion(codigo: String, consumo: String, barrio: String, latitud: Double, longitud: Double) {
        val fecha = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date())

        val valores = ContentValues()
        valores.put("codigo", codigo)
        valores.put("consumo", consumo)
        valores.put("barrio", barrio)
        valores.put("latitud", latitud)
        valores.put("longitud", longitud)
        valores.put("fecha", fecha)

        writableDatabase.insert("mediciones", null, valores)
    }

    // Devuelve "1. 007 / 12-12-2027", del último guardado al más antiguo
    fun obtenerHistorial(): List<String> {
        val lista = mutableListOf<String>()
        val cursor = readableDatabase.rawQuery(
            "SELECT codigo, fecha FROM mediciones ORDER BY id DESC", null
        )
        var numero = 1
        while (cursor.moveToNext()) {
            val codigo = cursor.getString(0)
            val fecha = cursor.getString(1)
            lista.add("$numero. $codigo / $fecha")
            numero++
        }
        cursor.close()
        return lista
    }
}
