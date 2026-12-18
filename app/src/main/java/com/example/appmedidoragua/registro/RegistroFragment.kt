package com.example.appmedidoragua.registro

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.example.appmedidoragua.R
import com.example.appmedidoragua.data.NuevoMedidor
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText

class RegistroFragment : Fragment(R.layout.fragment_registro) {
    private lateinit var model: RegistroViewModel
    private lateinit var ubicacion: UbicacionMedidor
    private var permisoSolicitado = false
    private var estadoUbicacion = EstadoUbicacion.SIN_PERMISO

    private val permisos = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (view != null && isResumed) ubicacion.iniciar()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        permisoSolicitado = savedInstanceState?.getBoolean("permiso_solicitado") ?: false
        model = ViewModelProvider(requireActivity())[RegistroViewModel::class.java]
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        ubicacion = UbicacionMedidor(requireContext(), ::mostrarUbicacion)
        listOf(R.id.codigo, R.id.numero, R.id.barrio).forEach { input ->
            view.findViewById<TextInputEditText>(input).doAfterTextChanged { actualizarGuardar() }
        }
        view.findViewById<MaterialButton>(R.id.accion_ubicacion).setOnClickListener {
            when {
                !ubicacion.tienePermiso() -> pedirPermiso()
                estadoUbicacion == EstadoUbicacion.DESACTIVADA ->
                    startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                else -> ubicacion.iniciar()
            }
        }
        view.findViewById<MaterialButton>(R.id.guardar).setOnClickListener { guardar() }
        model.estado.observe(viewLifecycleOwner) { mostrarGuardado(it) }
    }

    override fun onResume() {
        super.onResume()
        mostrarGuardado(model.estado.value ?: EstadoGuardado.LISTO)
        ubicacion.iniciar()
        if (!ubicacion.tienePermiso() && !permisoSolicitado) pedirPermiso()
    }

    override fun onPause() {
        ubicacion.detener()
        mostrarUbicacion(EstadoUbicacion.BUSCANDO, null)
        super.onPause()
    }

    override fun onDestroyView() {
        ubicacion.detener()
        super.onDestroyView()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("permiso_solicitado", permisoSolicitado)
        super.onSaveInstanceState(outState)
    }

    private fun pedirPermiso() {
        val fine = Manifest.permission.ACCESS_FINE_LOCATION
        val coarse = Manifest.permission.ACCESS_COARSE_LOCATION
        when {
            ubicacion.tienePermiso() -> ubicacion.iniciar()
            shouldShowRequestPermissionRationale(fine) || shouldShowRequestPermissionRationale(coarse) ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.permiso_titulo)
                    .setMessage(R.string.permiso_motivo)
                    .setNegativeButton(R.string.cancelar, null)
                    .setPositiveButton(R.string.continuar) { _, _ -> lanzarPermisos() }.show()
            permisoSolicitado ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.permiso_titulo)
                    .setMessage(R.string.permiso_ajustes)
                    .setNegativeButton(R.string.cancelar, null)
                    .setPositiveButton(R.string.abrir_ajustes) { _, _ ->
                        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", requireContext().packageName, null)))
                    }.show()
            else -> lanzarPermisos()
        }
    }

    private fun lanzarPermisos() {
        permisoSolicitado = true
        permisos.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    private fun mostrarUbicacion(estado: EstadoUbicacion, location: Location?) {
        val root = view ?: return
        estadoUbicacion = estado
        val fine = ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        root.findViewById<TextView>(R.id.estado_ubicacion).text = when (estado) {
            EstadoUbicacion.BUSCANDO -> getString(R.string.ubicacion_buscando)
            EstadoUbicacion.DISPONIBLE -> getString(
                if (fine) R.string.ubicacion_lista else R.string.ubicacion_aproximada,
                location?.accuracy ?: 0f)
            EstadoUbicacion.SIN_PERMISO -> getString(R.string.ubicacion_sin_permiso)
            EstadoUbicacion.DESACTIVADA -> getString(R.string.ubicacion_desactivada)
            EstadoUbicacion.SIN_SENAL -> getString(R.string.ubicacion_sin_senal)
        }
        root.findViewById<TextView>(R.id.latitud).text =
            location?.let { getString(R.string.latitud_valor, it.latitude) } ?: getString(R.string.latitud_pendiente)
        root.findViewById<TextView>(R.id.longitud).text =
            location?.let { getString(R.string.longitud_valor, it.longitude) } ?: getString(R.string.longitud_pendiente)
        root.findViewById<MaterialButton>(R.id.accion_ubicacion).setText(when (estado) {
            EstadoUbicacion.DESACTIVADA -> R.string.activar_ubicacion
            EstadoUbicacion.SIN_PERMISO -> R.string.obtener_ubicacion
            else -> R.string.reintentar_ubicacion
        })
        actualizarGuardar()
    }

    private fun mostrarGuardado(estado: EstadoGuardado) {
        val root = view ?: return
        val guardando = estado == EstadoGuardado.GUARDANDO
        listOf(R.id.codigo, R.id.numero, R.id.barrio).forEach {
            root.findViewById<TextInputEditText>(it).isEnabled = !guardando
        }
        root.findViewById<MaterialButton>(R.id.guardar).setText(
            if (guardando) R.string.guardando else R.string.guardar)
        if (isResumed && (estado == EstadoGuardado.GUARDADO || estado == EstadoGuardado.ERROR)) {
            if (estado == EstadoGuardado.GUARDADO) {
                listOf(R.id.codigo, R.id.numero, R.id.barrio).forEach {
                    root.findViewById<TextInputEditText>(it).text?.clear()
                }
                root.findViewById<TextInputEditText>(R.id.codigo).requestFocus()
            }
            Snackbar.make(root, if (estado == EstadoGuardado.GUARDADO) R.string.guardado
                else R.string.error_guardado, Snackbar.LENGTH_LONG).show()
            model.consumirResultado()
        }
        actualizarGuardar()
    }

    private fun actualizarGuardar() {
        val root = view ?: return
        val completos = listOf(R.id.codigo, R.id.numero, R.id.barrio).all {
            !root.findViewById<TextInputEditText>(it).text.isNullOrBlank()
        }
        root.findViewById<MaterialButton>(R.id.guardar).isEnabled =
            completos && ubicacion.ubicacionActual() != null && model.estado.value != EstadoGuardado.GUARDANDO
    }

    private fun guardar() {
        val root = requireView()
        val location = ubicacion.ubicacionActual()
        if (location == null) {
            ubicacion.iniciar()
            return
        }
        fun texto(id: Int) = root.findViewById<TextInputEditText>(id).text.toString()
        model.guardar(NuevoMedidor(texto(R.id.codigo), texto(R.id.numero), texto(R.id.barrio),
            location.latitude, location.longitude))
    }
}
