package com.example.appmedidoragua

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class Historial : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.historial)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val lista = BaseDatos(this).obtenerHistorial()

        val lvHistorial = findViewById<ListView>(R.id.lvHistorial)
        lvHistorial.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, lista)

        if (lista.isEmpty()) {
            findViewById<TextView>(R.id.txtVacio).visibility = View.VISIBLE
        }
    }

    fun RegresarMain(view: View) {
        finish()
    }
}
