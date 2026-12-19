/**
 * @file NutricionFechaTest.kt
 * @brief Pruebas de Nutrición con fecha: corregir días pasados.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.data.repository.RepositorioIngestaFake
import com.gym.app.data.repository.RepositorioPlanComidaFake
import com.gym.app.domain.model.AdherenciaComida
import com.gym.app.domain.model.EstadoAdherencia
import com.gym.app.domain.model.Toma
import com.gym.app.domain.model.etiquetaFechaNutricion
import com.gym.app.domain.model.moverFechaNutricion
import com.gym.app.domain.model.referenciaFechaNutricion
import com.gym.app.domain.repository.RepositorioAdherencia
import com.gym.app.domain.repository.RepositorioAgua
import com.gym.app.test.MainDispatcherRule
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * @class NutricionFechaTest
 * @brief Verifica que el día mirado nunca pasa de hoy y que agua,
 * adherencia y comida anotadas mirando ayer caen en ayer sin tocar hoy,
 * con el resumen semanal de la semana del día mirado.
 */
class NutricionFechaTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val hoy: LocalDate = LocalDate.now()
    private val ayer: LocalDate = hoy.minusDays(1)

    @Test
    fun `mover la fecha nunca pasa de hoy`() {
        assertEquals(ayer, moverFechaNutricion(hoy, -1, hoy))
        assertEquals(hoy.minusDays(7), moverFechaNutricion(hoy, -7, hoy))
        assertEquals(hoy, moverFechaNutricion(ayer, 1, hoy))
        assertEquals(hoy, moverFechaNutricion(hoy, 1, hoy))
        assertEquals(hoy, moverFechaNutricion(ayer, 7, hoy))
        assertTrue(etiquetaFechaNutricion(hoy, hoy).startsWith("Hoy"))
        assertTrue(etiquetaFechaNutricion(ayer, hoy).startsWith("Ayer"))
        assertEquals("hoy", referenciaFechaNutricion(hoy, hoy))
        assertEquals("ayer", referenciaFechaNutricion(ayer, hoy))
    }

    @Test
    fun `anotar ayer no toca hoy en agua adherencia ni comida`() {
        val agua = RepositorioAguaFake()
        val adherencia = RepositorioAdherenciaFake()
        val viewModel = NutricionViewModel(
            RepositorioPlanComidaFake(),
            RepositorioIngestaFake(),
            repositorioAgua = agua,
            repositorioAdherencia = adherencia
        )
        // Hoy ya tiene sus datos.
        viewModel.registrarAgua(250)
        viewModel.marcarAdherencia(Toma.TIPO_COMIDA, EstadoAdherencia.CUMPLE)
        viewModel.registrarComidaReal(
            "Comida de hoy", Toma.TIPO_COMIDA, "600", "", "", ""
        )
        assertEquals(250, viewModel.estado.value.aguaHoyMl)
        assertEquals(1, viewModel.estado.value.ingestasHoy.size)

        // Ayer estaba vacío: se ve vacío y lo anotado cae en ayer.
        viewModel.cambiarFecha(-1)
        assertEquals(ayer, viewModel.estado.value.fechaSeleccionada)
        assertFalse(viewModel.estado.value.esHoy)
        assertEquals(0, viewModel.estado.value.aguaHoyMl)
        assertTrue(viewModel.estado.value.adherenciaHoy.isEmpty())
        assertTrue(viewModel.estado.value.ingestasHoy.isEmpty())

        viewModel.registrarAgua(500)
        viewModel.marcarAdherencia(Toma.TIPO_CENA, EstadoAdherencia.NO_CUMPLE)
        viewModel.registrarComidaReal(
            "Cena de ayer", Toma.TIPO_CENA, "800", "", "", ""
        )
        assertEquals(500, viewModel.estado.value.aguaHoyMl)
        assertEquals(
            EstadoAdherencia.NO_CUMPLE,
            viewModel.estado.value.adherenciaHoy[Toma.TIPO_CENA]
        )
        assertEquals(1, viewModel.estado.value.ingestasHoy.size)
        assertEquals(ayer, viewModel.estado.value.ingestasHoy[0].fecha)
        assertEquals(800.0, viewModel.estado.value.totalesComidaReal.kcal, 0.001)

        // Deshacer agua mirando ayer deshace la de ayer, no la de hoy.
        viewModel.deshacerUltimoAgua()
        assertEquals(0, viewModel.estado.value.aguaHoyMl)

        // Volver a hoy: sus datos siguen intactos.
        viewModel.irAHoy()
        assertTrue(viewModel.estado.value.esHoy)
        assertEquals(250, viewModel.estado.value.aguaHoyMl)
        assertEquals(
            EstadoAdherencia.CUMPLE,
            viewModel.estado.value.adherenciaHoy[Toma.TIPO_COMIDA]
        )
        assertEquals(1, viewModel.estado.value.ingestasHoy.size)
        assertEquals(hoy, viewModel.estado.value.ingestasHoy[0].fecha)
    }

    @Test
    fun `el resumen semanal es el de la semana del dia mirado`() = runBlocking {
        val adherencia = RepositorioAdherenciaFake()
        // Marca de hace dos semanas: no debe contar en la semana actual.
        adherencia.marcar(
            hoy.minusDays(14), Toma.TIPO_COMIDA, EstadoAdherencia.CUMPLE
        )
        val viewModel = NutricionViewModel(
            RepositorioPlanComidaFake(),
            RepositorioIngestaFake(),
            repositorioAdherencia = adherencia
        )
        assertEquals(0, viewModel.estado.value.resumenSemanalAdherencia.totalMarcas)

        viewModel.cambiarFecha(-14)
        assertEquals(1, viewModel.estado.value.resumenSemanalAdherencia.cumple)
        assertEquals(
            EstadoAdherencia.CUMPLE,
            viewModel.estado.value.adherenciaHoy[Toma.TIPO_COMIDA]
        )

        viewModel.irAHoy()
        assertEquals(0, viewModel.estado.value.resumenSemanalAdherencia.totalMarcas)
    }

    @Test
    fun `no se puede ir al futuro y el rebalanceo solo es de hoy`() {
        val viewModel = NutricionViewModel(
            RepositorioPlanComidaFake(),
            RepositorioIngestaFake()
        )
        viewModel.cambiarFecha(1)
        assertEquals(hoy, viewModel.estado.value.fechaSeleccionada)
        viewModel.cambiarFecha(-3)
        viewModel.cambiarFecha(7)
        assertEquals(hoy, viewModel.estado.value.fechaSeleccionada)

        viewModel.cambiarFecha(-1)
        viewModel.rebalancear()
        assertNotNull(viewModel.estado.value.error)
        assertTrue(viewModel.estado.value.error!!.contains("rebalanceo"))
    }

    /** Agua en memoria por día, solo para estos tests. */
    private class RepositorioAguaFake : RepositorioAgua {
        private val registros = MutableStateFlow<List<Pair<LocalDate, Int>>>(
            emptyList()
        )

        override suspend fun registrar(mililitros: Int) =
            registrarEnFecha(LocalDate.now(), mililitros)

        override suspend fun registrarEnFecha(fecha: LocalDate, mililitros: Int) {
            registros.value = registros.value + (fecha to mililitros)
        }

        override suspend fun deshacerUltimoEnFecha(fecha: LocalDate): Boolean {
            val indice = registros.value.indexOfLast { it.first == fecha }
            if (indice < 0) return false
            registros.value = registros.value.filterIndexed { i, _ -> i != indice }
            return true
        }

        override fun observarTotalHoy(): Flow<Int> =
            observarTotalEnFecha(LocalDate.now())

        override fun observarTotalEnFecha(fecha: LocalDate): Flow<Int> =
            registros.map { lista ->
                lista.filter { it.first == fecha }.sumOf { it.second }
            }
    }

    /** Adherencia en memoria, solo para estos tests. */
    private class RepositorioAdherenciaFake : RepositorioAdherencia {
        private val marcas = MutableStateFlow<List<AdherenciaComida>>(emptyList())

        override suspend fun marcar(
            fechaDia: LocalDate,
            tipoIngesta: String,
            estado: EstadoAdherencia,
            nota: String?
        ) {
            marcas.value = marcas.value.filterNot {
                it.fechaDia == fechaDia.toString() && it.tipoIngesta == tipoIngesta
            } + AdherenciaComida(fechaDia.toString(), tipoIngesta, estado, nota)
        }

        override suspend fun desmarcar(fechaDia: LocalDate, tipoIngesta: String) {
            marcas.value = marcas.value.filterNot {
                it.fechaDia == fechaDia.toString() && it.tipoIngesta == tipoIngesta
            }
        }

        override fun observarDia(fechaDia: LocalDate): Flow<List<AdherenciaComida>> =
            marcas.map { lista -> lista.filter { it.fechaDia == fechaDia.toString() } }

        override fun observarRango(
            desde: LocalDate,
            hasta: LocalDate
        ): Flow<List<AdherenciaComida>> = marcas.map { lista ->
            lista.filter {
                it.fechaDia >= desde.toString() && it.fechaDia <= hasta.toString()
            }
        }
    }
}
