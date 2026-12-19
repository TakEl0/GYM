/**
 * @file PesoMedidasFechaTest.kt
 * @brief Pruebas del bloque «peso y medidas con fecha»: anotar un día
 * pasado, corregir sin duplicar, borrar y validación en claro.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.data.repository.RepositorioPesoFake
import com.gym.app.domain.model.RegistroMedidas
import com.gym.app.domain.model.cambiosMedidas
import com.gym.app.domain.model.idRegistroPeso
import com.gym.app.domain.model.leerDecimalControl
import com.gym.app.domain.model.validarRegistroMedidas
import com.gym.app.domain.model.validarRegistroPeso
import com.gym.app.domain.repository.RepositorioMedidas
import com.gym.app.test.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Repositorio de medidas en memoria para las pruebas del ViewModel. */
private class RepositorioMedidasMemoria : RepositorioMedidas {
    private val flujo = MutableStateFlow<List<RegistroMedidas>>(emptyList())

    override suspend fun guardar(registro: RegistroMedidas) {
        flujo.value = (flujo.value.filterNot { it.fecha == registro.fecha } +
            registro).sortedByDescending { it.fecha }
    }

    override fun observarHistorial(): Flow<List<RegistroMedidas>> = flujo

    override suspend fun eliminar(fecha: LocalDate) {
        flujo.value = flujo.value.filterNot { it.fecha == fecha }
    }
}

class PesoMedidasFechaTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    @Test
    fun `la coma decimal se lee como decimal, nunca como miles`() {
        assertEquals(81.5, leerDecimalControl("81,5") ?: 0.0, 0.001)
        assertNull(leerDecimalControl("abc"))
        assertNull(leerDecimalControl(""))
    }

    @Test
    fun `fecha futura y valores imposibles no se guardan`() {
        val hoy = LocalDate.now()
        assertNotNull(
            validarRegistroPeso(hoy.plusDays(1), 81.5, null, false, hoy)
        )
        assertNotNull(validarRegistroPeso(hoy, 815.0, null, false, hoy))
        assertNotNull(validarRegistroPeso(hoy, 81.5, 90.0, true, hoy))
        assertNull(validarRegistroPeso(hoy.minusDays(3), 81.5, 17.8, true, hoy))
        assertNotNull(
            validarRegistroMedidas(RegistroMedidas(fecha = hoy), hoy)
        )
        assertNotNull(
            validarRegistroMedidas(
                RegistroMedidas(fecha = hoy, cinturaCm = 850.0), hoy
            )
        )
        assertNull(
            validarRegistroMedidas(
                RegistroMedidas(fecha = hoy.minusDays(1), cinturaCm = 85.0), hoy
            )
        )
    }

    @Test
    fun `el id del peso es estable por usuario y fecha`() {
        val fecha = LocalDate.of(2026, 12, 19)
        assertEquals(
            idRegistroPeso("local_user", fecha),
            idRegistroPeso("local_user", fecha)
        )
        assertTrue(
            idRegistroPeso("local_user", fecha) !=
                idRegistroPeso("local_user", fecha.minusDays(1))
        )
    }

    @Test
    fun `anotar el peso de ayer y corregirlo no duplica el dia`() {
        val viewModel = RegistroPesoViewModel(RepositorioPesoFake())
        viewModel.cargarHistorial()
        val antes = viewModel.estado.value.historial.size

        viewModel.moverFecha(-1)
        viewModel.actualizarPeso("81,5")
        viewModel.guardarRegistro()

        val ayer = LocalDate.now().minusDays(1)
        assertEquals(antes + 1, viewModel.estado.value.historial.size)
        assertEquals(
            81.5,
            viewModel.estado.value.historial.first { it.fecha == ayer }.pesoKg,
            0.001
        )

        viewModel.actualizarPeso("81,2")
        viewModel.guardarRegistro()

        assertEquals(antes + 1, viewModel.estado.value.historial.size)
        assertEquals(
            81.2,
            viewModel.estado.value.historial.first { it.fecha == ayer }.pesoKg,
            0.001
        )
        assertTrue(
            viewModel.estado.value.mensajeGuardado?.contains("corregido") == true
        )
    }

    @Test
    fun `la fecha no pasa de hoy y eliminar peso recalcula`() {
        val viewModel = RegistroPesoViewModel(RepositorioPesoFake())
        viewModel.cargarHistorial()
        viewModel.moverFecha(5)
        assertEquals(LocalDate.now(), viewModel.estado.value.fechaSeleccionada)

        val registro = viewModel.estado.value.historial.first()
        val antes = viewModel.estado.value.historial.size
        viewModel.eliminarRegistroPeso(registro)
        assertEquals(antes - 1, viewModel.estado.value.historial.size)
        assertTrue(
            viewModel.estado.value.historial.none { it.fecha == registro.fecha }
        )
    }

    @Test
    fun `medidas con fecha pasada, correccion y borrado`() {
        val repo = RepositorioMedidasMemoria()
        val viewModel = RegistroPesoViewModel(RepositorioPesoFake(), repo)
        viewModel.cargarHistorial()

        viewModel.moverFecha(-7)
        viewModel.actualizarMedida("cintura", "88,5")
        viewModel.guardarMedidas()
        assertEquals(1, viewModel.estado.value.historialMedidas.size)
        assertEquals(
            LocalDate.now().minusDays(7),
            viewModel.estado.value.historialMedidas.first().fecha
        )

        viewModel.actualizarMedida("cintura", "88")
        viewModel.guardarMedidas()
        assertEquals(1, viewModel.estado.value.historialMedidas.size)
        assertEquals(
            88.0,
            viewModel.estado.value.historialMedidas.first().cinturaCm ?: 0.0,
            0.001
        )

        viewModel.eliminarMedidas(LocalDate.now().minusDays(7))
        assertTrue(viewModel.estado.value.historialMedidas.isEmpty())
    }

    @Test
    fun `medida no numerica avisa y no guarda nada a medias`() {
        val repo = RepositorioMedidasMemoria()
        val viewModel = RegistroPesoViewModel(RepositorioPesoFake(), repo)
        viewModel.cargarHistorial()
        viewModel.actualizarMedida("cintura", "abc")
        viewModel.actualizarMedida("pecho", "104")
        viewModel.guardarMedidas()
        assertTrue(viewModel.estado.value.historialMedidas.isEmpty())
        assertNotNull(viewModel.estado.value.error)
    }

    @Test
    fun `cambios de todas las medidas con dos controles`() {
        val hoy = LocalDate.now()
        val historial = listOf(
            RegistroMedidas(
                fecha = hoy, cinturaCm = 86.0, brazoCm = 38.5
            ),
            RegistroMedidas(
                fecha = hoy.minusDays(30), cinturaCm = 89.0, brazoCm = 37.0
            )
        )
        val cambios = cambiosMedidas(historial)
        assertEquals(2, cambios.size)
        assertEquals(-3.0, cambios.first { it.nombre == "Cintura" }.cambioCm, 0.001)
        assertEquals(1.5, cambios.first { it.nombre == "Brazo" }.cambioCm, 0.001)
    }
}
