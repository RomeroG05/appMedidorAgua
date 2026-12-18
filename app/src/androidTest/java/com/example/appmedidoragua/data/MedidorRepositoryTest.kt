package com.example.appmedidoragua.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MedidorRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "medidores-instrumentation.db"
    private lateinit var helper: MedidorDatabaseHelper
    private lateinit var repository: MedidorRepository

    @Before fun preparar() {
        context.deleteDatabase(name)
        helper = MedidorDatabaseHelper(context, name)
        repository = MedidorRepository.forTest(helper)
    }

    @After fun limpiar() {
        helper.close()
        context.deleteDatabase(name)
    }

    @Test fun persisteTodosLosCamposYFechaAlReabrir() {
        val antes = System.currentTimeMillis()
        val saved = repository.guardar(NuevoMedidor("007", "00356", "O'Higgins", -2.17, -79.9))
        val despues = System.currentTimeMillis()
        helper.close()
        helper = MedidorDatabaseHelper(context, name)
        repository = MedidorRepository.forTest(helper)

        assertEquals(saved, repository.listarRegistros().single())
        assertTrue(saved.id > 0)
        assertTrue(saved.fechaRegistro in antes..despues)
        assertEquals("007", saved.codigo)
        assertEquals("00356", saved.numeroMedidor)
    }

    @Test fun devuelveHistorialDescendenteSinSobrescribirCodigoRepetido() {
        val dato = NuevoMedidor("007", "356", "Centro", 0.0, 0.0)
        val first = repository.guardar(dato)
        val second = repository.guardar(dato)
        // Fuerza empate de fecha para verificar también el desempate por id.
        helper.writableDatabase.execSQL("UPDATE registros_medidores SET fecha_registro = 1000")
        assertEquals(listOf(second.id, first.id), repository.listarRegistros().map { it.id })
    }

    @Test fun validacionNoDejaRegistrosParciales() {
        try {
            repository.guardar(NuevoMedidor(" ", "356", "Centro", 0.0, 0.0))
            fail("Debía rechazar el código vacío")
        } catch (_: IllegalArgumentException) {
            assertTrue(repository.listarRegistros().isEmpty())
        }
    }
}
