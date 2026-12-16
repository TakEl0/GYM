/**
 * @file EvolucionTest.kt
 * @brief Pruebas de evolución: controles con fotos y tests de rendimiento.
 */
package com.gym.app.domain.model

import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de agrupación de controles y cálculo de rendimiento. */
class EvolucionTest {

    private fun foto(fecha: LocalDate, vista: VistaFoto) = FotoEvolucion(
        id = "$fecha-$vista",
        fecha = fecha,
        vista = vista,
        nombreArchivo = "$fecha-$vista.jpg"
    )

    private fun serie(
        ejercicioId: String,
        pesoKg: Double,
        repeticiones: Int,
        fecha: LocalDate,
        tipo: TipoSerie = TipoSerie.EFECTIVA
    ) = SerieRealizada(
        id = "$ejercicioId-$pesoKg-$repeticiones-$fecha-$tipo",
        sesionId = "s1",
        ejercicioId = ejercicioId,
        numeroSerie = 1,
        pesoKg = pesoKg,
        repeticiones = repeticiones,
        fecha = fecha.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        tipo = tipo
    )

    @Test
    fun `los controles agrupan fotos por fecha con peso y medidas de ese dia`() {
        val enero = LocalDate.of(2026, 1, 5)
        val febrero = LocalDate.of(2026, 2, 2)
        val controles = agruparControles(
            fotos = listOf(
                foto(enero, VistaFoto.FRENTE),
                foto(enero, VistaFoto.PERFIL),
                foto(febrero, VistaFoto.FRENTE)
            ),
            pesos = listOf(
                RegistroPeso(enero, 90.0),
                RegistroPeso(febrero, 87.5)
            ),
            medidas = listOf(
                RegistroMedidas(enero, cinturaCm = 95.0),
                RegistroMedidas(febrero, cinturaCm = 92.0)
            )
        )
        assertEquals(2, controles.size)
        // Del más reciente al más antiguo.
        assertEquals(febrero, controles[0].fecha)
        assertEquals(87.5, controles[0].pesoKg!!, 0.001)
        assertEquals(92.0, controles[0].medidas!!.cinturaCm!!, 0.001)
        assertEquals(2, controles[1].fotos.size)
        assertEquals(-2.5, cambioPesoEntreControles(controles[1], controles[0])!!, 0.001)
        assertEquals(28L, diasEntreControles(controles[1], controles[0]))
    }

    @Test
    fun `sin peso previo el control no inventa peso`() {
        val controles = agruparControles(
            fotos = listOf(foto(LocalDate.of(2026, 1, 5), VistaFoto.ESPALDA)),
            pesos = listOf(RegistroPeso(LocalDate.of(2026, 2, 1), 90.0)),
            medidas = emptyList()
        )
        assertNull(controles[0].pesoKg)
        assertNull(controles[0].medidas)
    }

    @Test
    fun `el peso del control es el ultimo registro anterior si no hay de ese dia`() {
        val controles = agruparControles(
            fotos = listOf(foto(LocalDate.of(2026, 1, 10), VistaFoto.FRENTE)),
            pesos = listOf(
                RegistroPeso(LocalDate.of(2026, 1, 5), 90.0),
                RegistroPeso(LocalDate.of(2026, 1, 20), 88.0)
            ),
            medidas = emptyList()
        )
        assertEquals(90.0, controles[0].pesoKg!!, 0.001)
    }

    @Test
    fun `rendimiento con 1RM real estimado y reps maximas`() {
        val dia1 = LocalDate.of(2026, 1, 5)
        val dia2 = LocalDate.of(2026, 2, 2)
        val rendimiento = calcularRendimiento(
            series = listOf(
                serie("press-banca", 100.0, 1, dia1),
                serie("press-banca", 80.0, 10, dia1),
                serie("press-banca", 85.0, 8, dia2),
                serie("press-banca", 60.0, 15, dia2, TipoSerie.CALENTAMIENTO),
                serie("sentadilla", 120.0, 5, dia2)
            ),
            nombres = mapOf("press-banca" to "Press banca"),
            zona = ZoneOffset.UTC
        )
        val banca = rendimiento.first { it.ejercicioId == "press-banca" }
        assertEquals("Press banca", banca.nombre)
        assertEquals(100.0, banca.unRMRealKg!!, 0.001)
        // El estimado sale de 80x10 o 85x8, por encima del 1RM real.
        assertTrue(banca.unRMEstimadoKg > 100.0)
        // Las 15 reps de calentamiento no cuentan como reps máximas.
        assertEquals(10, banca.repeticionesMaximas)
        assertEquals(80.0, banca.pesoRepeticionesMaximasKg, 0.001)
        assertEquals(3, banca.totalSeriesEfectivas)
        // Evolución: un punto por día de entreno.
        assertEquals(2, banca.evolucion.size)
        assertEquals(dia1, banca.evolucion[0].fecha)
        assertEquals(dia2, banca.evolucion[1].fecha)

        val sentadilla = rendimiento.first { it.ejercicioId == "sentadilla" }
        assertNull(sentadilla.unRMRealKg)
        assertEquals("sentadilla", sentadilla.nombre)
    }

    @Test
    fun `rendimiento por grupo muscular con volumen y evolucion por dia`() {
        val dia1 = LocalDate.of(2026, 1, 5)
        val dia2 = LocalDate.of(2026, 1, 12)
        val grupos = calcularRendimientoPorGrupo(
            series = listOf(
                serie("press-banca", 80.0, 10, dia1),
                serie("aperturas", 20.0, 12, dia2),
                serie("sentadilla", 100.0, 5, dia1),
                serie("sentadilla", 60.0, 15, dia2, TipoSerie.CALENTAMIENTO),
                serie("misterio", 50.0, 8, dia2)
            ),
            grupos = mapOf(
                "press-banca" to "PECHO",
                "aperturas" to "PECHO",
                "sentadilla" to "CUADRICEPS"
            ),
            zona = ZoneOffset.UTC
        )
        val pecho = grupos.first { it.grupo == "PECHO" }
        assertEquals(80.0 * 10 + 20.0 * 12, pecho.volumenTotalKg, 0.001)
        assertEquals(2, pecho.totalSeriesEfectivas)
        assertEquals(2, pecho.evolucionVolumen.size)
        assertEquals(dia1, pecho.evolucionVolumen[0].fecha)
        assertEquals(800.0, pecho.evolucionVolumen[0].volumenKg, 0.001)
        // El calentamiento no suma volumen a cuádriceps.
        val cuadriceps = grupos.first { it.grupo == "CUADRICEPS" }
        assertEquals(500.0, cuadriceps.volumenTotalKg, 0.001)
        // Ejercicio sin grupo conocido: OTROS, sin perder su volumen.
        assertEquals(400.0, grupos.first { it.grupo == "OTROS" }.volumenTotalKg, 0.001)
        // Ordenado por volumen descendente.
        assertEquals("PECHO", grupos[0].grupo)
    }

    @Test
    fun `sin series efectivas no hay rendimiento inventado`() {
        val rendimiento = calcularRendimiento(
            series = listOf(
                serie("curl", 10.0, 12, LocalDate.of(2026, 1, 5), TipoSerie.CALENTAMIENTO)
            ),
            zona = ZoneOffset.UTC
        )
        assertTrue(rendimiento.isEmpty())
    }
}
