/**
 * @file SesionManualFechaTest.kt
 * @brief Pruebas del registro manual con fecha: anotar un entreno
 * olvidado en su día sin falsear hoy, validación en claro y navegación
 * a la semana donde cae la sesión.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.data.repository.RepositorioSesionEntrenamientoFake
import com.gym.app.domain.model.RangoSemanaSesiones
import com.gym.app.domain.model.instanteRegistroSesionManual
import com.gym.app.domain.model.moverFechaSesionManual
import com.gym.app.domain.model.validarRegistroSesionManual
import com.gym.app.test.MainDispatcherRule
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * @class SesionManualFechaTest
 * @brief Verifica la lógica pura de fecha/validación y que el ViewModel
 * guarda en el día elegido enseñando la sesión en su semana.
 */
class SesionManualFechaTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    @Test
    fun `mover la fecha nunca pasa de hoy`() {
        val hoy = LocalDate.of(2026, 12, 19)
        assertEquals(hoy, moverFechaSesionManual(hoy, 1, hoy))
        assertEquals(hoy, moverFechaSesionManual(hoy.minusDays(3), 7, hoy))
        assertEquals(
            hoy.minusDays(8),
            moverFechaSesionManual(hoy.minusDays(1), -7, hoy)
        )
    }

    @Test
    fun `validacion rechaza futuro y cifras imposibles en claro`() {
        val hoy = LocalDate.of(2026, 12, 19)
        assertNotNull(validarRegistroSesionManual(10, 60, hoy.plusDays(1), hoy))
        assertNotNull(validarRegistroSesionManual(301, 60, hoy, hoy))
        assertNotNull(validarRegistroSesionManual(-1, 60, hoy, hoy))
        assertNotNull(validarRegistroSesionManual(10, 721, hoy, hoy))
        assertNull(validarRegistroSesionManual(0, 0, hoy.minusDays(30), hoy))
        assertNull(validarRegistroSesionManual(300, 720, hoy, hoy))
    }

    @Test
    fun `un dia pasado se anota a mediodia y hoy conserva la hora real`() {
        val hoy = LocalDate.of(2026, 12, 19)
        val zona = ZoneId.systemDefault()
        val ayerMediodia = hoy.minusDays(1).atTime(LocalTime.NOON)
            .atZone(zona).toInstant().toEpochMilli()
        assertEquals(
            ayerMediodia,
            instanteRegistroSesionManual(hoy.minusDays(1), hoy, 123456789L, zona)
        )
        assertEquals(
            123456789L,
            instanteRegistroSesionManual(hoy, hoy, 123456789L, zona)
        )
    }

    @Test
    fun `registrar ayer cae ayer y se ensena en su semana sin falsear hoy`() {
        val repositorio = RepositorioSesionEntrenamientoFake()
        val viewModel = SesionesViewModel(
            repositorio,
            dispatcher = Dispatchers.Unconfined
        )
        val ayer = LocalDate.now().minusDays(1)

        viewModel.registrarSesion(
            nombreRutina = "Pierna olvidada",
            serieRealizadas = 14,
            duracionMinutos = 65,
            completo = true,
            fecha = ayer
        )

        val estado = viewModel.estado.value
        assertNull(estado.error)
        assertEquals(RangoSemanaSesiones.inicioSemana(ayer), estado.inicioSemana)
        assertEquals(1, estado.sesiones.size)
        val fechaGuardada = Instant.ofEpochMilli(estado.sesiones[0].fecha)
            .atZone(ZoneId.systemDefault()).toLocalDate()
        assertEquals(ayer, fechaGuardada)
        assertNotNull(estado.mensajeGuardado)
        assertTrue(estado.mensajeGuardado!!.contains("ayer"))
        assertTrue(estado.mensajeGuardado!!.contains("Pierna olvidada"))
    }

    @Test
    fun `registrar hace diez dias navega a esa semana y la sesion se ve`() {
        val repositorio = RepositorioSesionEntrenamientoFake()
        val viewModel = SesionesViewModel(
            repositorio,
            dispatcher = Dispatchers.Unconfined
        )
        val fecha = LocalDate.now().minusDays(10)

        viewModel.registrarSesion("Espalda", 12, 55, completo = true, fecha = fecha)

        val estado = viewModel.estado.value
        assertEquals(RangoSemanaSesiones.inicioSemana(fecha), estado.inicioSemana)
        assertEquals(listOf("Espalda"), estado.sesiones.map { it.nombreRutina })
        assertNotNull(estado.mensajeGuardado)
    }

    @Test
    fun `fecha futura no se guarda y el motivo se ensena`() {
        val repositorio = RepositorioSesionEntrenamientoFake()
        val viewModel = SesionesViewModel(
            repositorio,
            dispatcher = Dispatchers.Unconfined
        )

        viewModel.registrarSesion(
            "Mañana",
            10,
            60,
            completo = true,
            fecha = LocalDate.now().plusDays(1)
        )

        val estado = viewModel.estado.value
        assertTrue(estado.sesiones.isEmpty())
        assertNotNull(estado.error)
        assertTrue(estado.error!!.contains("futuro"))
        assertNull(estado.mensajeGuardado)
    }

    @Test
    fun `series imposibles no se guardan a medias`() {
        val repositorio = RepositorioSesionEntrenamientoFake()
        val viewModel = SesionesViewModel(
            repositorio,
            dispatcher = Dispatchers.Unconfined
        )

        viewModel.registrarSesion("Pecho", 1200, 60, completo = true)

        val estado = viewModel.estado.value
        assertTrue(estado.sesiones.isEmpty())
        assertNotNull(estado.error)
        assertTrue(estado.error!!.contains("series"))
    }
}
