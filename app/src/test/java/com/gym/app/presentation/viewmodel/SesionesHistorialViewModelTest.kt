/**
 * @file SesionesHistorialViewModelTest.kt
 * @brief Pruebas del historial navegable: orden reciente primero, semanas
 * anteriores, detalle desplegable y borrado con confirmación visible.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.data.repository.RepositorioSerieRealizadaFake
import com.gym.app.data.repository.RepositorioSesionEntrenamientoFake
import com.gym.app.domain.model.SerieRealizada
import com.gym.app.domain.model.SesionEntrenamiento
import com.gym.app.test.MainDispatcherRule
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * @class SesionesHistorialViewModelTest
 * @brief Verifica la navegación por semanas y el detalle/borrado del historial
 * con repositorios fake, sin debilitar las pruebas existentes de Sesiones.
 */
class SesionesHistorialViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    /** Epoch de un día a mediodía en la zona del dispositivo. */
    private fun epochDe(fecha: LocalDate): Long = fecha.atTime(LocalTime.NOON)
        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun sesion(id: String, fecha: LocalDate, nombre: String) =
        SesionEntrenamiento(
            id = id,
            userId = "usuario-1",
            fecha = epochDe(fecha),
            nombreRutina = nombre,
            serieRealizadas = 10,
            duracionMinutos = 60,
            completo = true
        )

    @Test
    fun `la sesion mas reciente va arriba del historial`() {
        val repositorio = RepositorioSesionEntrenamientoFake()
        val hoy = LocalDate.now()
        val lunes = hoy.minusDays((hoy.dayOfWeek.value - 1).toLong())
        runBlocking {
            repositorio.guardarSesion(sesion("vieja", lunes, "Lunes"))
            repositorio.guardarSesion(sesion("nueva", hoy, "Hoy"))
        }

        val viewModel = SesionesViewModel(repositorio)

        assertEquals(
            listOf("nueva", "vieja"),
            viewModel.estado.value.sesiones.map { it.id }
        )
        assertTrue(viewModel.estado.value.esSemanaActual)
    }

    @Test
    fun `navegar a la semana anterior ensena sus sesiones y no pasa de la actual`() {
        val repositorio = RepositorioSesionEntrenamientoFake()
        val hoy = LocalDate.now()
        val lunesActual = hoy.minusDays((hoy.dayOfWeek.value - 1).toLong())
        runBlocking {
            repositorio.guardarSesion(sesion("actual", hoy, "Esta semana"))
            repositorio.guardarSesion(
                sesion("pasada", lunesActual.minusDays(3), "Semana pasada")
            )
        }
        val viewModel = SesionesViewModel(repositorio)
        assertEquals(listOf("actual"), viewModel.estado.value.sesiones.map { it.id })

        viewModel.irSemanaAnterior()
        assertFalse(viewModel.estado.value.esSemanaActual)
        assertEquals(listOf("pasada"), viewModel.estado.value.sesiones.map { it.id })
        assertEquals(lunesActual.minusWeeks(1), viewModel.estado.value.inicioSemana)

        viewModel.irSemanaSiguiente()
        assertTrue(viewModel.estado.value.esSemanaActual)
        assertEquals(listOf("actual"), viewModel.estado.value.sesiones.map { it.id })

        // Desde la semana actual, «siguiente» no entra en el futuro.
        viewModel.irSemanaSiguiente()
        assertEquals(lunesActual, viewModel.estado.value.inicioSemana)
        assertEquals(listOf("actual"), viewModel.estado.value.sesiones.map { it.id })
    }

    @Test
    fun `tocar una sesion despliega su detalle y tocar de nuevo lo repliega`() {
        val sesiones = RepositorioSesionEntrenamientoFake()
        val series = RepositorioSerieRealizadaFake()
        runBlocking {
            sesiones.guardarSesion(sesion("sesion-1", LocalDate.now(), "Pierna"))
            series.guardarSerie(
                SerieRealizada(
                    id = "s1", sesionId = "sesion-1", ejercicioId = "prensa",
                    numeroSerie = 1, pesoKg = 100.0, repeticiones = 10,
                    fecha = System.currentTimeMillis()
                )
            )
        }
        val viewModel = SesionesViewModel(
            sesiones,
            dispatcher = Dispatchers.Unconfined,
            repositorioSerieRealizada = series
        )

        viewModel.alternarDetalle("sesion-1")
        assertEquals("sesion-1", viewModel.estado.value.sesionExpandidaId)
        assertFalse(viewModel.estado.value.cargandoDetalle)
        assertNotNull(viewModel.estado.value.detalle)
        assertEquals(1000.0, viewModel.estado.value.detalle!!.volumenTotalKg, 0.001)

        viewModel.alternarDetalle("sesion-1")
        assertNull(viewModel.estado.value.sesionExpandidaId)
        assertNull(viewModel.estado.value.detalle)
    }

    @Test
    fun `eliminar quita la sesion, confirma en pantalla y borra sus series`() {
        val sesiones = RepositorioSesionEntrenamientoFake()
        val series = RepositorioSerieRealizadaFake()
        val aEliminar = sesion("sesion-1", LocalDate.now(), "Pierna")
        runBlocking {
            sesiones.guardarSesion(aEliminar)
            series.guardarSerie(
                SerieRealizada(
                    id = "s1", sesionId = "sesion-1", ejercicioId = "prensa",
                    numeroSerie = 1, pesoKg = 100.0, repeticiones = 10,
                    fecha = System.currentTimeMillis()
                )
            )
        }
        val viewModel = SesionesViewModel(
            sesiones,
            dispatcher = Dispatchers.Unconfined,
            repositorioSerieRealizada = series
        )

        viewModel.eliminarSesion(aEliminar)

        val estado = viewModel.estado.value
        assertTrue(estado.sesiones.isEmpty())
        assertNull(estado.eliminandoId)
        assertNull(estado.error)
        assertNotNull(estado.mensajeGuardado)
        assertTrue(estado.mensajeGuardado!!.contains("Pierna"))
        runBlocking {
            assertTrue(series.observarPorSesion("sesion-1").first().isEmpty())
        }
    }

    @Test
    fun `registrar mirando una semana pasada vuelve a la actual y confirma`() {
        val repositorio = RepositorioSesionEntrenamientoFake()
        val viewModel = SesionesViewModel(
            repositorio,
            dispatcher = Dispatchers.Unconfined
        )
        viewModel.irSemanaAnterior()
        assertFalse(viewModel.estado.value.esSemanaActual)

        viewModel.registrarSesion("Pecho", 12, 55, completo = true)

        val estado = viewModel.estado.value
        assertTrue(estado.esSemanaActual)
        assertEquals(1, estado.sesiones.size)
        assertEquals("Pecho", estado.sesiones[0].nombreRutina)
        assertNotNull(estado.mensajeGuardado)
    }
}
