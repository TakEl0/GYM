/**
 * @file EntrenoEnVivoPulidoTest.kt
 * @brief Pruebas del pulido del entrenamiento en vivo: series de
 * calentamiento aparte, RPE por serie y resumen con récords.
 */
package com.gym.app.domain.usecase.entrenamiento

import com.gym.app.data.repository.RepositorioSerieRealizadaFake
import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.SerieRealizada
import com.gym.app.domain.model.TipoSerie
import com.gym.app.domain.repository.RepositorioEjercicio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de calentamiento, RPE y récords del entreno en vivo. */
class EntrenoEnVivoPulidoTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Test
    fun `el calentamiento se numera aparte de las efectivas`() = runTest(dispatcher) {
        val repo = RepositorioSerieRealizadaFake()
        val registrar = RegistrarSerieCasoUso(repo, dispatcher)

        val c1 = registrar.ejecutar("s1", "ej", 40.0, 10, TipoSerie.CALENTAMIENTO)
            .getOrThrow()
        val c2 = registrar.ejecutar("s1", "ej", 60.0, 6, TipoSerie.CALENTAMIENTO)
            .getOrThrow()
        val e1 = registrar.ejecutar("s1", "ej", 80.0, 8, TipoSerie.EFECTIVA, rpe = 8.0)
            .getOrThrow()

        assertEquals(1, c1.numeroSerie)
        assertEquals(2, c2.numeroSerie)
        assertEquals(1, e1.numeroSerie)
        assertTrue(c1.esCalentamiento)
        assertEquals(8.0, e1.rpe!!, 0.0)
    }

    @Test
    fun `un RPE fuera de 1 a 10 se rechaza`() = runTest(dispatcher) {
        val registrar = RegistrarSerieCasoUso(RepositorioSerieRealizadaFake(), dispatcher)
        assertTrue(registrar.ejecutar("s1", "ej", 80.0, 8, rpe = 11.0).isFailure)
        assertTrue(registrar.ejecutar("s1", "ej", 80.0, 8, rpe = 0.5).isFailure)
        assertTrue(registrar.ejecutar("s1", "ej", 80.0, 8, rpe = 9.5).isSuccess)
    }

    @Test
    fun `el resumen excluye el calentamiento y detecta el record de peso`() =
        runTest(dispatcher) {
            val repo = RepositorioSerieRealizadaFake()
            // Historial anterior: récord en 90 kg.
            repo.guardarSerie(serie("vieja", "s0", 90.0, 5, fecha = 1L))
            // Sesión de hoy: calentamiento pesado que no debe contar y
            // efectiva de 95 kg que supera el récord.
            repo.guardarSerie(
                serie("c1", "s1", 100.0, 2, fecha = 2L, tipo = TipoSerie.CALENTAMIENTO)
            )
            repo.guardarSerie(serie("e1", "s1", 95.0, 5, fecha = 3L, rpe = 9.0))
            repo.guardarSerie(serie("e2", "s1", 85.0, 8, fecha = 4L, rpe = 8.0))

            val resumen = CalcularResumenSesionCasoUso(
                repo, RepositorioEjercicioFalso(), dispatcher
            ).ejecutar("s1").getOrThrow()

            assertEquals(95.0 * 5 + 85.0 * 8, resumen.volumenTotalKg, 0.0)
            assertEquals(2, resumen.seriesTotales)
            assertEquals(1, resumen.seriesCalentamiento)
            assertEquals(8.5, resumen.rpeMedio!!, 0.0)
            val ejercicio = resumen.ejerciciosConUnRM.single()
            assertEquals(95.0, ejercicio.mejorSeriePesoKg, 0.0)
            assertTrue(ejercicio.esRecordPeso)
            assertEquals(90.0, ejercicio.pesoRecordAnterior!!, 0.0)
        }

    @Test
    fun `sin historial no se inventa record`() = runTest(dispatcher) {
        val repo = RepositorioSerieRealizadaFake()
        repo.guardarSerie(serie("e1", "s1", 60.0, 10, fecha = 1L))

        val resumen = CalcularResumenSesionCasoUso(
            repo, RepositorioEjercicioFalso(), dispatcher
        ).ejecutar("s1").getOrThrow()

        assertFalse(resumen.ejerciciosConUnRM.single().esRecordPeso)
        assertEquals(null, resumen.rpeMedio)
    }

    @Test
    fun `editar puede pasar una serie a calentamiento y quitar el RPE`() =
        runTest(dispatcher) {
            val repo = RepositorioSerieRealizadaFake()
            repo.guardarSerie(serie("e1", "s1", 80.0, 8, fecha = 1L, rpe = 9.0))
            val editar = EditarSerieCasoUso(repo, dispatcher)

            editar.ejecutar(
                "e1", 50.0, 10,
                tipo = TipoSerie.CALENTAMIENTO, limpiarRpe = true
            ).getOrThrow()

            val serie = repo.obtenerPorId("e1")!!
            assertTrue(serie.esCalentamiento)
            assertEquals(null, serie.rpe)
            assertEquals(50.0, serie.pesoKg, 0.0)
        }

    private fun serie(
        id: String,
        sesionId: String,
        pesoKg: Double,
        repeticiones: Int,
        fecha: Long,
        tipo: TipoSerie = TipoSerie.EFECTIVA,
        rpe: Double? = null
    ) = SerieRealizada(
        id = id,
        sesionId = sesionId,
        ejercicioId = "ej",
        numeroSerie = 1,
        pesoKg = pesoKg,
        repeticiones = repeticiones,
        fecha = fecha,
        tipo = tipo,
        rpe = rpe
    )

    /** Catálogo mínimo con el ejercicio de las pruebas. */
    private class RepositorioEjercicioFalso : RepositorioEjercicio {
        override fun observarEjercicios(): Flow<List<Ejercicio>> =
            MutableStateFlow(
                listOf(
                    Ejercicio(
                        id = "ej",
                        nombre = "Press banca",
                        grupoMuscularPrincipal = "Pecho",
                        maquinaId = null
                    )
                )
            )

        override suspend fun guardarEjercicio(ejercicio: Ejercicio) = Unit
        override suspend fun guardarVarios(ejercicios: List<Ejercicio>) = Unit
    }
}
