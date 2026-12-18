package com.example.appmedidoragua.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

internal class MedidorDatabaseHelper(
    context: Context,
    databaseName: String = MedidorContract.DATABASE_NAME
) : SQLiteOpenHelper(context.applicationContext, databaseName, null, MedidorContract.DATABASE_VERSION) {
    override fun onCreate(db: SQLiteDatabase) {
        with(MedidorContract) {
            db.execSQL("""
                CREATE TABLE $TABLE (
                    $ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $CODIGO TEXT NOT NULL CHECK(length(trim($CODIGO)) > 0),
                    $NUMERO TEXT NOT NULL CHECK(length(trim($NUMERO)) > 0),
                    $BARRIO TEXT NOT NULL CHECK(length(trim($BARRIO)) > 0),
                    $LATITUD REAL NOT NULL CHECK($LATITUD BETWEEN -90 AND 90),
                    $LONGITUD REAL NOT NULL CHECK($LONGITUD BETWEEN -180 AND 180),
                    $FECHA INTEGER NOT NULL
                )
            """.trimIndent())
            db.execSQL("CREATE INDEX idx_registros_fecha ON $TABLE ($FECHA DESC, $ID DESC)")
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Añadir migraciones incrementales al aumentar DATABASE_VERSION; nunca borrar registros.
        error("Falta migración de $oldVersion a $newVersion")
    }
}
