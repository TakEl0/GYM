/**
 * @file AgendaEntrenosTest.kt
 * @brief Pruebas de la agenda real: sesiones hechas y rutinas previstas.
 */
package com.gym.app.domain.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * @class AgendaEntrenosTest
 * @brief Verifica que Inicio y Agenda conocen las rutinas por día de semana
 * y cuentan solo la semana real, domingo incluido.
 */
class AgendaEntrenosTest {

    // Lunes 2026-12-21, el día de la prueba en Fitness Park Aljub.
    private val lunes: LocalDate = LocalDate.of(2026, 12, 21)
    private val domingo: LocalDate = lunes.plusDays(6)

    private fun epochDe(fecha: LocalDate): Long = fecha.atTime(LocalTime.NOON)
        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun sesion(
        id: String,
        fecha: LocalDate,
        nombre: String,
        completo: Boolean = true
    ) = SesionEntrenamiento(
        id = id,
        userId = "usuario-1",
        fecha = epochDe(fecha),
        nombreRutina = nombre,
        serieRealizadas = 12,
        duracionMinutos = 60,
        completo = completo
    )

    private val rutinaLunes = Rutina(
        id = "rutina-lunes",
        nombre = "Empuje",
        descripcion = "Pecho y tríceps",
        diasSemana = listOf(1),
        bloques = listOf(
            BloqueRutina(id = "b1", ejercicioId = "press", serie = 4, repeticiones = 8),
            BloqueRutina(id = "b2", ejercicioId = "fondos", serie = 3, repeticiones = 10)
        )
    )

    private val rutinaMiercolesViernes = Rutina(
        id = "rutina-mx",
        nombre = "Pierna",
        diasSemana = listOf(3, 5)
    )

    @Test
    fun `la rutina prevista el lunes aparece como sesion de hoy`() {
        val resumen = AgendaEntrenos.resumenSemana(
            hoy = lunes,
            sesiones = emptyList(),
            rutinas = listOf(rutinaLunes, rutinaMiercolesViernes)
        )

        assertEquals("Empuje", resumen.entrenamientoDeHoy?.nombre)
        assertEquals("rutina-lunes", resumen.rutinaHoyId)
        assertEquals(7, resumen.entrenamientoDeHoy?.seriesTotales)
        assertFalse(resumen.entrenamientoDeHoy?.completo ?: true)
        assertEquals(3, resumen.sesionesPrevistas)
        assertEquals(0, resumen.sesionesCompletadas)
    }

    @Test
    fun `la semana cuenta solo sesiones de esta semana domingo incluido`() {
        val sesiones = listOf(
            sesion("antes", lunes.minusDays(1), "Empuje"),
            sesion("lunes", lunes, "Empuje"),
            sesion("domingo", domingo, "Libre"),
            sesion("despues", domingo.plusDays(1), "Empuje"),
            sesion("a-medias", lunes.plusDays(2), "Pierna", completo = false)
        )

        val resumen = AgendaEntrenos.resumenSemana(
            hoy = lunes.plusDays(3),
            sesiones = sesiones,
            rutinas = listOf(rutinaLunes, rutinaMiercolesViernes)
        )

        assertEquals(2, resumen.sesionesCompletadas)
        assertEquals(3, resumen.sesionesPrevistas)
    }

    @Test
    fun `sin rutinas previstas el total no inventa un denominador`() {
        val resumen = AgendaEntrenos.resumenSemana(
            hoy = lunes,
            sesiones = listOf(sesion("libre", lunes, "Libre")),
            rutinas = listOf(Rutina(id = "sin-dias", nombre = "Suelta"))
        )

        assertEquals(1, resumen.sesionesCompletadas)
        assertEquals(1, resumen.sesionesPrevistas)
        assertNull(resumen.entrenamientoDeHoy)
        assertNull(resumen.rutinaHoyId)
    }

    @Test
    fun `la sesion de hoy marca la rutina prevista como hecha`() {
        val resumen = AgendaEntrenos.resumenSemana(
            hoy = lunes,
            sesiones = listOf(sesion("hoy", lunes, " empuje ")),
            rutinas = listOf(rutinaLunes)
        )

        assertTrue(resumen.entrenamientoDeHoy?.completo ?: false)
        assertEquals(2, resumen.entrenamientoDeHoy?.ejerciciosRealizados)
    }

    @Test
    fun `el dia de agenda cruza hechas previstas e importados sin duplicar`() {
        val importadoDuplicado = Entrenamiento(
            id = "imp-1",
            nombre = "Empuje",
            grupoMuscular = listOf("Pecho"),
            seriesTotales = 7,
            ejerciciosRealizados = 0,
            totalEjercicios = 2,
            duracionMinutos = 60,
            completo = false,
            fecha = epochDe(lunes)
        )
        val dia = AgendaEntrenos.diaAgenda(
            fecha = lunes,
            sesiones = listOf(sesion("hoy", lunes, "Empuje")),
            rutinas = listOf(rutinaLunes, rutinaMiercolesViernes),
            importados = listOf(importadoDuplicado)
        )

        assertEquals(1, dia.sesionesHechas.size)
        assertEquals(listOf("Empuje"), dia.rutinasPrevistas.map { it.nombre })
        assertTrue(dia.previstasSinRegistrar.isEmpty())
        assertTrue(dia.entrenosImportados.isEmpty())
        assertTrue(dia.tieneActividad)
    }

    @Test
    fun `los puntos del mes no pintan previstas pasadas sin registrar`() {
        val fechas = AgendaEntrenos.fechasConActividad(
            mes = YearMonth.from(lunes),
            sesiones = listOf(sesion("hecha", lunes.minusDays(7), "Empuje")),
            rutinas = listOf(rutinaLunes, rutinaMiercolesViernes),
            importados = emptyList(),
            hoy = lunes
        )

        // Lunes anterior: hay sesión real, lleva punto.
        assertTrue(lunes.minusDays(7) in fechas)
        // Miércoles pasado sin sesión: no se pinta como entreno.
        assertFalse(lunes.minusDays(5) in fechas)
        // Hoy y el miércoles próximo: previstos, llevan punto.
        assertTrue(lunes in fechas)
        assertTrue(lunes.plusDays(2) in fechas)
    }
}
