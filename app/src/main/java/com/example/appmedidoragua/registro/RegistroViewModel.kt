package com.example.appmedidoragua.registro

import android.app.Application
import android.database.sqlite.SQLiteException
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.example.appmedidoragua.data.MedidorRepository
import com.example.appmedidoragua.data.NuevoMedidor
import com.example.appmedidoragua.data.RegistroMedidor
import java.util.concurrent.Executors

enum class EstadoGuardado { LISTO, GUARDANDO, GUARDADO, ERROR }

class RegistroViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MedidorRepository.getInstance(application)
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val mutableEstado = MutableLiveData(EstadoGuardado.LISTO)
    val estado: LiveData<EstadoGuardado> = mutableEstado

    private val mutableHistorial = MutableLiveData<List<RegistroMedidor>?>()
    val historial: LiveData<List<RegistroMedidor>?> = mutableHistorial

    fun cargarHistorial() {
        executor.execute {
            val registros = try {
                repository.listarRegistros()
            } catch (_: SQLiteException) {
                null
            }
            mainHandler.post { mutableHistorial.value = registros }
        }
    }

    fun guardar(nuevo: NuevoMedidor) {
        // Impide un doble toque y sobrevive a la rotación durante la escritura.
        if (mutableEstado.value == EstadoGuardado.GUARDANDO) return
        mutableEstado.value = EstadoGuardado.GUARDANDO
        executor.execute {
            val resultado = try {
                repository.guardar(nuevo)
                EstadoGuardado.GUARDADO
            } catch (_: SQLiteException) {
                EstadoGuardado.ERROR
            } catch (_: IllegalArgumentException) {
                EstadoGuardado.ERROR
            }
            mainHandler.post { mutableEstado.value = resultado }
        }
    }

    fun consumirResultado() {
        mutableEstado.value = EstadoGuardado.LISTO
    }

    override fun onCleared() {
        // Deja terminar una escritura ya iniciada.
        executor.shutdown()
    }
}
