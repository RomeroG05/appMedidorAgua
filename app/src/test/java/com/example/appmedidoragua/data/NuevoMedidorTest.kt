package com.example.appmedidoragua.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class NuevoMedidorTest {
    private val valid = NuevoMedidor(" 007 ", " 00356 ", " San José ", -2.17, -79.9)

    @Test fun conservaCerosInicialesYRecortaEspacios() {
        val result = valid.validado()
        assertEquals("007", result.codigo)
        assertEquals("00356", result.numeroMedidor)
        assertEquals("San José", result.barrio)
    }

    @Test fun rechazaCamposVaciosYCoordenadasInvalidas() {
        listOf(
            valid.copy(codigo = " "),
            valid.copy(numeroMedidor = ""),
            valid.copy(barrio = "\t"),
            valid.copy(latitud = Double.NaN),
            valid.copy(longitud = Double.POSITIVE_INFINITY),
            valid.copy(latitud = 90.1),
            valid.copy(longitud = -180.1)
        ).forEach { invalid ->
            assertThrows(IllegalArgumentException::class.java) { invalid.validado() }
        }
    }

    @Test fun aceptaCoordenadasCeroYLimitesGeograficos() {
        valid.copy(latitud = 0.0, longitud = 0.0).validado()
        valid.copy(latitud = -90.0, longitud = 180.0).validado()
    }
}
