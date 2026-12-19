/**
 * @file HistorialSesionesTest.kt
 * @brief Pruebas del historial de sesiones: rango semanal inclusivo (el fallo
 * del domingo), detalle agrupado por ejercicio y borrado con sus series.
 */
package com.gym.app.domain.usecase.entrenamiento

import com.gym.app.data.repository.RepositorioSerieRealizadaFake
import com.gym.app.data.repository.RepositorioSesionEntrenamientoFake
import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.RangoSemanaSesiones
import com.gym.app.domain.model.SerieRealizada
import com.gym.app.domain.model.SesionEntrenamiento
import com.gym.app.domain.model.TipoSerie
import com.gym.app.domain.repository.RepositorioEjercicio
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * @class HistorialSesionesTest
 * @brief Verifica que el domingo cuenta, que el detalle agrupa y suma bien y
 * que eliminar una sesión no deja series huérfanas.
 */
class HistorialSesionesTest {

    /** Zona fija para que las fechas del test no dependan de la máquina. */
    private val zona: ZoneId = ZoneId.of("Europe/Madrid")

    @Test
    fun `el rango semanal incluye el domingo a cualquier hora`() {
        // Lunes 2026-12-21 a domingo 2026-12-27 (semana de la prueba en Aljub).
        val lunes = LocalDate.of(2026, 12, 21)
        val domingo = LocalDate.of(2026, 12, 27)
        val (inicio, fin) = RangoSemanaSesiones.limitesEpoch(lunes, domingo, zona)

        val domingoPorLaManana = domingo.atTime(11, 30).atZone(zona)
            .toInstant().toEpochMilli()
        val domingoUltimoInstante = domingo.atTime(LocalTime.MAX).atZone(zona)
            .toInstant().toEpochMilli()
        val lunesSiguiente = domingo.plusDays(1).atStartOfDay(zona)
            .toInstant().toEpochMilli()

        assertTrue(domingoPorLaManana in inicio..fin)
        assertTrue(domingoUltimoInstante in inicio..fin)
        assertTrue(lunesSiguiente > fin)
        assertEquals(lunes, RangoSemanaSesiones.inicioSemana(domingo))
        assertEquals(domingo, RangoSemanaSesiones.finSemana(lunes))
    }

    @Test
    fun `desplazar semana nunca entra en una semana futura`() {
        val hoy = LocalDate.of(2026, 12, 21) // lunes
        val actual = RangoSemanaSesiones.inicioSemana(hoy)
        assertEquals(actual, RangoSemanaSesiones.desplazarSemana(actual, 1, hoy))
        assertEquals(
            actual.minusWeeks(1),
            RangoSemanaSesiones.desplazarSemana(actual, -1, hoy)
        )
        assertEquals(
            actual,
            RangoSemanaSesiones.desplazarSemana(actual.minusWeeks(3), 5, hoy)
        )
        assertTrue(RangoSemanaSesiones.esSemanaActual(actual, hoy))
    }

    /** Catálogo mínimo en memoria para resolver nombres en el detalle. */
    private fun catalogo(vararg ejercicios: Ejercicio): RepositorioEjercicio =
        object : RepositorioEjercicio {
            override fun observarEjercicios(): Flow<List<Ejercicio>> =
                flowOf(ejercicios.toList())

            override suspend fun guardarEjercicio(ejercicio: Ejercicio) = Unit
            override suspend fun guardarVarios(ejercicios: List<Ejercicio>) = Unit
        }

    private fun serie(
        id: String,
        ejercicioId: String,
        numero: Int,
        peso: Double,
        reps: Int,
        fecha: Long,
        tipo: TipoSerie = TipoSerie.EFECTIVA,
        rpe: Double? = null
    ) = SerieRealizada(
        id = id,
        sesionId = "sesion-1",
        ejercicioId = ejercicioId,
        numeroSerie = numero,
        pesoKg = peso,
        repeticiones = reps,
        fecha = fecha,
        tipo = tipo,
        rpe = rpe
    )

    @Test
    fun `detalle agrupa por ejercicio en orden de ejecucion y suma solo efectivas`() =
        runTest {
            val series = RepositorioSerieRealizadaFake()
            // Prensa: calentamiento + 2 efectivas. Jalón después, sin catálogo.
            series.guardarSerie(
                serie("s1", "prensa", 1, 40.0, 12, 1_000, TipoSerie.CALENTAMIENTO)
            )
            series.guardarSerie(serie("s2", "prensa", 2, 100.0, 10, 2_000, rpe = 8.0))
            series.guardarSerie(serie("s3", "prensa", 3, 110.0, 8, 3_000, rpe = 9.0))
            series.guardarSerie(serie("s4", "jalon", 1, 50.0, 12, 4_000))

            val detalle = ObtenerDetalleSesionCasoUso(
                series,
                catalogo(Ejercicio("prensa", "Prensa de piernas", "CUADRICEPS")),
                Dispatchers.Unconfined
            ).ejecutar("sesion-1").getOrThrow()

            assertEquals(2, detalle.ejercicios.size)
            assertEquals("Prensa de piernas", detalle.ejercicios[0].nombre)
            // Sin catálogo se enseña el id, no se inventa un nombre.
            assertEquals("jalon", detalle.ejercicios[1].nombre)
            assertEquals(3, detalle.ejercicios[0].series.size)
            // Volumen prensa: 100×10 + 110×8 = 1880 (calentamiento fuera).
            assertEquals(1880.0, detalle.ejercicios[0].volumenKg, 0.001)
            assertEquals("s3", detalle.ejercicios[0].mejorSerieId)
            assertEquals(1880.0 + 600.0, detalle.volumenTotalKg, 0.001)
            assertEquals(3, detalle.seriesEfectivas)
            assertEquals(1, detalle.seriesCalentamiento)
            assertEquals(30, detalle.repeticionesTotales)
            assertEquals(8.5, detalle.rpeMedio!!, 0.001)
        }

    @Test
    fun `detalle de sesion manual sin series es vacio valido, no error`() = runTest {
        val detalle = ObtenerDetalleSesionCasoUso(
            RepositorioSerieRealizadaFake(),
            dispatcher = Dispatchers.Unconfined
        ).ejecutar("sesion-manual").getOrThrow()

        assertTrue(detalle.sinSeries)
        assertEquals(0.0, detalle.volumenTotalKg, 0.001)
        assertNull(detalle.rpeMedio)
    }

    @Test
    fun `eliminar sesion borra tambien sus series y no toca otras sesiones`() =
        runTest {
            val sesiones = RepositorioSesionEntrenamientoFake()
            val series = RepositorioSerieRealizadaFake()
            val hoy = LocalDate.now()
            sesiones.guardarSesion(
                SesionEntrenamiento(
                    id = "sesion-1", userId = "u", fecha = System.currentTimeMillis(),
                    nombreRutina = "Pierna", serieRealizadas = 2,
                    duracionMinutos = 60, completo = true
                )
            )
            sesiones.guardarSesion(
                SesionEntrenamiento(
                    id = "sesion-2", userId = "u", fecha = System.currentTimeMillis(),
                    nombreRutina = "Pecho", serieRealizadas = 1,
                    duracionMinutos = 45, completo = true
                )
            )
            series.guardarSerie(serie("s1", "prensa", 1, 100.0, 10, 1_000))
            series.guardarSerie(
                serie("s2", "prensa", 1, 90.0, 10, 1_000).copy(sesionId = "sesion-2")
            )

            val resultado = EliminarSesionHistorialCasoUso(
                sesiones, series, Dispatchers.Unconfined
            ).ejecutar("sesion-1")

            assertTrue(resultado.isSuccess)
            val restantes = sesiones.observarSesiones(
                hoy.minusDays(1), hoy.plusDays(1)
            ).first()
            assertEquals(listOf("sesion-2"), restantes.map { it.id })
            assertTrue(series.observarPorSesion("sesion-1").first().isEmpty())
            assertEquals(1, series.observarPorSesion("sesion-2").first().size)
        }

    @Test
    fun `eliminar sin id falla con mensaje claro y no borra nada`() = runTest {
        val sesiones = RepositorioSesionEntrenamientoFake()
        sesiones.guardarSesion(
            SesionEntrenamiento(
                id = "sesion-1", userId = "u", fecha = System.currentTimeMillis(),
                nombreRutina = "Pierna", serieRealizadas = 0,
                duracionMinutos = 60, completo = true
            )
        )

        val resultado = EliminarSesionHistorialCasoUso(
            sesiones, RepositorioSerieRealizadaFake(), Dispatchers.Unconfined
        ).ejecutar("  ")

        assertTrue(resultado.isFailure)
        assertEquals(
            EliminarSesionHistorialCasoUso.MENSAJE_ID_VACIO,
            resultado.exceptionOrNull()?.message
        )
        val hoy = LocalDate.now()
        assertEquals(
            1,
            sesiones.observarSesiones(hoy.minusDays(1), hoy.plusDays(1)).first().size
        )
    }
}
