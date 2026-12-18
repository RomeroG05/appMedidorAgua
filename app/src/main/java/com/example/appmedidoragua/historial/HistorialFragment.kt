package com.example.appmedidoragua.historial

import android.os.Bundle
import android.view.View
import android.widget.ListView
import android.widget.SimpleAdapter
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.appmedidoragua.R
import com.example.appmedidoragua.registro.RegistroViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistorialFragment : Fragment(R.layout.fragment_historial) {
    private lateinit var model: RegistroViewModel

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        model = ViewModelProvider(requireActivity())[RegistroViewModel::class.java]
        val lista = view.findViewById<ListView>(R.id.lista_historial)
        val mensaje = view.findViewById<TextView>(R.id.historial_mensaje)
        lista.emptyView = mensaje

        model.historial.observe(viewLifecycleOwner) { registros ->
            val fecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val filas = registros.orEmpty().map {
                mapOf("codigo" to it.codigo, "fecha" to fecha.format(Date(it.fechaRegistro)))
            }
            mensaje.setText(if (registros == null) R.string.historial_error else R.string.historial_vacio)
            lista.adapter = SimpleAdapter(
                requireContext(), filas, android.R.layout.simple_list_item_2,
                arrayOf("codigo", "fecha"), intArrayOf(android.R.id.text1, android.R.id.text2)
            )
        }
    }

    override fun onResume() {
        super.onResume()
        model.cargarHistorial()
    }
}
