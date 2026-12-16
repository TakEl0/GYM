/**
 * @file TestTiempoTest.kt
 * @brief Pruebas de los tests de tiempo: formato, mejor marca,
 * evolución, validación y cronómetro.
 */
package com.gym.app.domain.model

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de la lógica pura de tests de tiempo. */
class TestTiempoTest {

    private fun resultado(
        id: String,
        segundos: Double,
        fecha: LocalDate,
        tipo: TipoTestTiempo = TipoTestTiempo.PLANCHA,
        nombrePersonalizado: String? = null,
        creadoEpochMs: Long = fecha.toEpochDay() * 1_000L,
        pesoKg: Double? = null
    ) = ResultadoTestTiempo(
        id = id,
        tipo = tipo,
        nombrePersonalizado = nombrePersonalizado,
        segundos = segundos,
        fecha = fecha,
        creadoEpochMs = creadoEpochMs,
        pesoKg = pesoKg
    )

    @Test
    fun `formato de tiempo en minutos y segundos`() {
        assertEquals("0:00", formatearTiempo(0.0))
        assertEquals("0:45", formatearTiempo(45.0))
        assertEquals("1:05", formatearTiempo(65.0))
        assertEquals("12:34", formatearTiempo(754.0))
        assertEquals("1:02:03", formatearTiempo(3723.0))
        // Redondeo al segundo entero más cercano.
        assertEquals("1:30", formatearTiempo(89.6))
        assertEquals("1:29", formatearTiempo(89.4))
        // Valores imposibles nunca se enseñan como tiempo negativo.
        assertEquals("0:00", formatearTiempo(-30.0))
        assertEquals("0:00", formatearTiempo(Double.NaN))
    }

    @Test
    fun `formato con decimas para el cronometro`() {
        assertEquals("0:00.0", formatearTiempoConDecimas(0.0))
        assertEquals("1:05.3", formatearTiempoConDecimas(65.34))
        assertEquals("0:45.9", formatearTiempoConDecimas(45.99))
        assertEquals("1:02:03.5", formatearTiempoConDecimas(3723.5))
        assertEquals("0:00.0", formatearTiempoConDecimas(-1.0))
    }

    @Test
    fun `formato de cambio con signo`() {
        assertEquals("+0:15", formatearCambioTiempo(15.0))
        assertEquals("-0:05", formatearCambioTiempo(-5.0))
        assertEquals("0:00", formatearCambioTiempo(0.0))
        assertEquals("+1:30", formatearCambioTiempo(90.0))
        assertEquals("-1:30", formatearCambioTiempo(-90.0))
    }

    @Test
    fun `resumen con mejor marca ultimo cambio y evolucion`() {
        val dia1 = LocalDate.of(2026, 12, 1)
        val dia2 = LocalDate.of(2026, 12, 8)
        val dia3 = LocalDate.of(2026, 12, 15)
        val resumenes = resumirTestsTiempo(
            listOf(
                resultado("c", 75.0, dia3),
                resultado("a", 60.0, dia1),
                resultado("b", 90.0, dia2)
            )
        )
        assertEquals(1, resumenes.size)
        val plancha = resumenes.single()
        assertEquals("Plancha", plancha.nombreVisible)
        assertEquals(90.0, plancha.mejor.segundos, 0.001)
        assertEquals(dia2, plancha.mejor.fecha)
        assertEquals(75.0, plancha.ultimo.segundos, 0.001)
        assertEquals(90.0, plancha.anterior!!.segundos, 0.001)
        assertEquals(-15.0, plancha.cambioUltimoSegundos!!, 0.001)
        assertEquals(-15.0, plancha.diferenciaConMejorSegundos, 0.001)
        assertFalse(plancha.ultimoEsMejorMarca)
        assertEquals(3, plancha.totalResultados)
        // Evolución ordenada del más antiguo al más reciente.
        assertEquals(
            listOf(60.0, 90.0, 75.0),
            plancha.historial.map { it.segundos }
        )
    }

    @Test
    fun `con un solo resultado no se inventa comparativa`() {
        val resumen = resumirTestsTiempo(
            listOf(resultado("a", 45.0, LocalDate.of(2026, 12, 21)))
        ).single()
        assertNull(resumen.anterior)
        assertNull(resumen.cambioUltimoSegundos)
        assertTrue(resumen.ultimoEsMejorMarca)
        assertEquals(0.0, resumen.diferenciaConMejorSegundos, 0.001)
    }

    @Test
    fun `la mejor marca empatada es la primera vez que se consiguio`() {
        val resumen = resumirTestsTiempo(
            listOf(
                resultado("a", 90.0, LocalDate.of(2026, 12, 1)),
                resultado("b", 90.0, LocalDate.of(2026, 12, 8))
            )
        ).single()
        assertEquals("a", resumen.mejor.id)
        assertEquals(0.0, resumen.cambioUltimoSegundos!!, 0.001)
    }

    @Test
    fun `cada test tiene su historial y el personalizado se agrupa por nombre`() {
        val dia = LocalDate.of(2026, 12, 21)
        val resumenes = resumirTestsTiempo(
            listOf(
                resultado("a", 60.0, dia),
                resultado(
                    "b", 40.0, dia,
                    tipo = TipoTestTiempo.PASEO_GRANJERO, pesoKg = 48.0
                ),
                resultado(
                    "c", 30.0, dia,
                    tipo = TipoTestTiempo.PERSONALIZADO,
                    nombrePersonalizado = "Colgado de la barra"
                ),
                resultado(
                    "d", 35.0, dia.plusDays(1),
                    tipo = TipoTestTiempo.PERSONALIZADO,
                    nombrePersonalizado = "  colgado   de la barra "
                ),
                resultado(
                    "e", 20.0, dia,
                    tipo = TipoTestTiempo.PERSONALIZADO,
                    nombrePersonalizado = "Sentadilla con pausa"
                )
            )
        )
        // Plancha, granjero y dos personalizados distintos.
        assertEquals(4, resumenes.size)
        val colgado = resumenes.first {
            it.nombreVisible.lowercase().contains("colgado")
        }
        assertEquals(2, colgado.totalResultados)
        assertEquals(35.0, colgado.mejor.segundos, 0.001)
        // Primero el test con el resultado más reciente.
        assertEquals(colgado.clave, resumenes.first().clave)
        val granjero = resumenes.first {
            it.tipo == TipoTestTiempo.PASEO_GRANJERO
        }
        assertEquals(48.0, granjero.ultimo.pesoKg!!, 0.001)
    }

    @Test
    fun `resultados invalidos no crean marcas inventadas`() {
        val dia = LocalDate.of(2026, 12, 21)
        assertTrue(resumirTestsTiempo(emptyList()).isEmpty())
        assertTrue(
            resumirTestsTiempo(
                listOf(
                    resultado("a", 0.0, dia),
                    resultado("b", -10.0, dia),
                    resultado("c", Double.NaN, dia)
                )
            ).isEmpty()
        )
    }

    @Test
    fun `nueva mejor marca solo si supera el historial del mismo test`() {
        val dia = LocalDate.of(2026, 12, 21)
        val anteriores = listOf(
            resultado("a", 60.0, dia),
            resultado(
                "b", 120.0, dia,
                tipo = TipoTestTiempo.SENTADILLA_ISOMETRICA_PARED
            )
        )
        assertTrue(
            esNuevaMejorMarca(resultado("nuevo", 61.0, dia), anteriores)
        )
        // Empatar no supera la marca.
        assertFalse(
            esNuevaMejorMarca(resultado("nuevo", 60.0, dia), anteriores)
        )
        assertFalse(
            esNuevaMejorMarca(resultado("nuevo", 59.0, dia), anteriores)
        )
        // Sin historial previo, la primera marca también cuenta.
        assertTrue(
            esNuevaMejorMarca(
                resultado(
                    "nuevo", 30.0, dia,
                    tipo = TipoTestTiempo.DOMINADA_ISOMETRICA
                ),
                anteriores
            )
        )
    }

    @Test
    fun `validacion de resultados`() {
        val hoy = LocalDate.of(2026, 12, 21)
        // Válidos: plancha sin peso y granjero con peso.
        assertNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PLANCHA, null, 75.0, hoy, hoy
            )
        )
        assertNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PASEO_GRANJERO, null, 40.0, hoy, hoy,
                pesoKg = 48.0, notas = "con magnesio"
            )
        )
        assertNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PERSONALIZADO, "Colgado", 30.0, hoy, hoy,
                pesoKg = 10.0
            )
        )
        // Tiempo imposible.
        assertNotNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PLANCHA, null, 0.0, hoy, hoy
            )
        )
        assertNotNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PLANCHA, null, -5.0, hoy, hoy
            )
        )
        assertNotNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PLANCHA, null, Double.NaN, hoy, hoy
            )
        )
        assertNotNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PLANCHA, null, 90_000.0, hoy, hoy
            )
        )
        // Fecha futura.
        assertNotNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PLANCHA, null, 60.0, hoy.plusDays(1), hoy
            )
        )
        // Personalizado sin nombre o con nombre larguísimo.
        assertNotNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PERSONALIZADO, "  ", 30.0, hoy, hoy
            )
        )
        assertNotNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PERSONALIZADO, "x".repeat(61), 30.0, hoy, hoy
            )
        )
        // Peso donde no aplica o peso imposible.
        assertNotNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PLANCHA, null, 60.0, hoy, hoy, pesoKg = 10.0
            )
        )
        assertNotNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PASEO_GRANJERO, null, 40.0, hoy, hoy,
                pesoKg = 0.0
            )
        )
        assertNotNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PASEO_GRANJERO, null, 40.0, hoy, hoy,
                pesoKg = 2_000.0
            )
        )
        // Notas demasiado largas.
        assertNotNull(
            validarResultadoTestTiempo(
                TipoTestTiempo.PLANCHA, null, 60.0, hoy, hoy,
                notas = "x".repeat(501)
            )
        )
    }

    @Test
    fun `cronometro arranca pausa reanuda y detiene`() {
        val cronometro = CronometroTestTiempo()
        assertFalse(cronometro.corriendo)
        assertEquals(0.0, cronometro.transcurridoSegundos(1_000L), 0.001)

        cronometro.arrancar(1_000L)
        assertTrue(cronometro.corriendo)
        assertEquals(30.5, cronometro.transcurridoSegundos(31_500L), 0.001)

        // Pausa: el tiempo se queda quieto aunque pase el reloj.
        cronometro.pausar(31_500L)
        assertFalse(cronometro.corriendo)
        assertEquals(30.5, cronometro.transcurridoSegundos(90_000L), 0.001)

        // Reanudar suma sobre lo acumulado.
        cronometro.arrancar(90_000L)
        assertEquals(40.5, cronometro.transcurridoSegundos(100_000L), 0.001)

        // Detener devuelve el total y deja el cronómetro parado.
        assertEquals(45.0, cronometro.detener(104_500L), 0.001)
        assertFalse(cronometro.corriendo)
        assertEquals(45.0, cronometro.transcurridoSegundos(200_000L), 0.001)

        cronometro.reiniciar()
        assertEquals(0.0, cronometro.transcurridoSegundos(200_000L), 0.001)
        assertFalse(cronometro.tieneTiempo)
    }

    @Test
    fun `cronometro ignora dobles arranques y pausas sin correr`() {
        val cronometro = CronometroTestTiempo()
        cronometro.pausar(500L)
        assertEquals(0.0, cronometro.transcurridoSegundos(500L), 0.001)
        cronometro.arrancar(1_000L)
        // Un segundo arranque no reinicia el tramo.
        cronometro.arrancar(5_000L)
        assertEquals(10.0, cronometro.transcurridoSegundos(11_000L), 0.001)
    }
}
