package com.example.appmedidoragua

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

class MainActivity : AppCompatActivity() {

    lateinit var fusedLocationProviderClient: FusedLocationProviderClient

    var latitud: Double? = null
    var longitud: Double? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        fusedLocationProviderClient = LocationServices.getFusedLocationProviderClient(this)
    }

    fun CalcularUbicacion(view: View) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
            && ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 101)
            Toast.makeText(this, "Acepte el permiso y presione de nuevo", Toast.LENGTH_SHORT).show()
            return
        }

        val txtLatitud = findViewById<TextView>(R.id.txtLatitud)
        val txtLongitud = findViewById<TextView>(R.id.txtLongitud)
        txtLatitud.text = "calculando..."
        txtLongitud.text = "calculando..."

        fusedLocationProviderClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener {
                if (it != null) {
                    latitud = it.latitude
                    longitud = it.longitude
                    txtLatitud.text = it.latitude.toString()
                    txtLongitud.text = it.longitude.toString()
                } else {
                    txtLatitud.text = ""
                    txtLongitud.text = ""
                    Toast.makeText(this, "Ubicación no disponible, active el GPS", Toast.LENGTH_SHORT).show()
                }
            }
    }

    fun Guardar(view: View) {
        val etCodigo = findViewById<EditText>(R.id.etCodigo)
        val etConsumo = findViewById<EditText>(R.id.etConsumo)
        val etBarrio = findViewById<EditText>(R.id.etBarrio)

        val codigo = etCodigo.text.toString().trim()
        val consumo = etConsumo.text.toString().trim()
        val barrio = etBarrio.text.toString().trim()

        if (codigo.isEmpty() || consumo.isEmpty() || barrio.isEmpty()) {
            Toast.makeText(this, "Llene todos los campos", Toast.LENGTH_SHORT).show()
            return
        }
        if (latitud == null || longitud == null) {
            Toast.makeText(this, "Primero calcule la latitud y longitud", Toast.LENGTH_SHORT).show()
            return
        }

        BaseDatos(this).guardarMedicion(codigo, consumo, barrio, latitud!!, longitud!!)
        Toast.makeText(this, "Medición guardada", Toast.LENGTH_SHORT).show()

        // Limpiar para la siguiente medición
        etCodigo.text.clear()
        etConsumo.text.clear()
        etBarrio.text.clear()
        latitud = null
        longitud = null
        findViewById<TextView>(R.id.txtLatitud).text = ""
        findViewById<TextView>(R.id.txtLongitud).text = ""
    }

    fun IrHistorial(view: View) {
        startActivity(Intent(this, Historial::class.java))
    }
}
