/**
 * @file MotorEntrenadorIATest.kt
 * @brief Tests de las reglas explicables del entrenador IA.
 *
 * Cada regla se prueba con datos registrados sintéticos: se cumple y
 * recomienda enseñando el dato, o no se cumple y calla. Sin datos, pide
 * registrar en vez de inventar.
 */
package com.gym.app.domain.usecase.entrenador

import com.gym.app.domain.model.AdherenciaComida
import com.gym.app.domain.model.DatosEntrenador
import com.gym.app.domain.model.EstadoAdherencia
import com.gym.app.domain.model.EstadoReglaTecnica
import com.gym.app.domain.model.PatronMovimiento
import com.gym.app.domain.model.RegistroPeso
import com.gym.app.domain.model.RepeticionTecnica
import com.gym.app.domain.model.ResultadoReglaTecnica
import com.gym.app.domain.model.ResumenSalud
import com.gym.app.domain.model.ResumenTecnicaSerie
import com.gym.app.domain.model.Rutina
import com.gym.app.domain.model.SerieRealizada
import com.gym.app.domain.model.SesionEntrenamiento
import com.gym.app.domain.model.TipoRecomendacionEntrenador
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotorEntrenadorIATest {

    private val hoy: LocalDate = LocalDate.of(2026, 12, 21)

    private fun millis(fecha: LocalDate): Long =
        fecha.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun serie(
        sesion: String,
        ejercicio: String = "prensa",
        peso: Double = 180.0,
        reps: Int = 10,
        fecha: LocalDate,
        rpe: Double? = null
    ) = SerieRealizada(
        id = "$sesion-$ejercicio-$peso-$reps-${fecha.toEpochDay()}",
        sesionId = sesion,
        ejercicioId = ejercicio,
        numeroSerie = 1,
        pesoKg = peso,
        repeticiones = reps,
        fecha = millis(fecha),
        rpe = rpe
    )

    @Test
    fun `sin datos pide registrar y no inventa`() {
        val recomendaciones = analizarEntrenador(DatosEntrenador(hoy = hoy))
        assertEquals(1, recomendaciones.size)
        assertEquals(
            TipoRecomendacionEntrenador.SIN_DATOS,
            recomendaciones.first().tipo
        )
        assertTrue(recomendaciones.first().datoRespaldo.isNotBlank())
    }

    @Test
    fun `sube carga si dos sesiones salieron comodas con RPE bajo`() {
        val series = listOf(
            serie("s1", fecha = hoy.minusDays(7), rpe = 6.0),
            serie("s1", fecha = hoy.minusDays(7), rpe = 7.0),
            serie("s2", fecha = hoy.minusDays(2), rpe = 6.0),
            serie("s2", fecha = hoy.minusDays(2), rpe = 7.0)
        )
        val recomendaciones = analizarEntrenador(
            DatosEntrenador(
                hoy = hoy,
                series = series,
                nombresEjercicio = mapOf("prensa" to "Prensa de piernas")
            )
        )
        val subir = recomendaciones.first {
            it.tipo == TipoRecomendacionEntrenador.SUBIR_CARGA
        }
        assertTrue(subir.titulo.contains("Prensa de piernas"))
        assertTrue(subir.datoRespaldo.contains("180 kg"))
    }

    @Test
    fun `no sube carga si el RPE fue alto`() {
        val series = listOf(
            serie("s1", fecha = hoy.minusDays(7), rpe = 9.0),
            serie("s1", fecha = hoy.minusDays(7), rpe = 9.0),
            serie("s2", fecha = hoy.minusDays(2), rpe = 8.0),
            serie("s2", fecha = hoy.minusDays(2), rpe = 9.0)
        )
        val recomendaciones = analizarEntrenador(
            DatosEntrenador(hoy = hoy, series = series)
        )
        assertTrue(
            recomendaciones.none {
                it.tipo == TipoRecomendacionEntrenador.SUBIR_CARGA
            }
        )
    }

    @Test
    fun `detecta estancamiento en cuatro sesiones repartidas`() {
        val series = listOf(
            serie("s1", fecha = hoy.minusDays(28), peso = 100.0, reps = 8),
            serie("s2", fecha = hoy.minusDays(21), peso = 100.0, reps = 8),
            serie("s3", fecha = hoy.minusDays(14), peso = 100.0, reps = 8),
            serie("s4", fecha = hoy.minusDays(7), peso = 100.0, reps = 8)
        )
        val recomendaciones = analizarEntrenador(
            DatosEntrenador(
                hoy = hoy,
                series = series,
                nombresEjercicio = mapOf("prensa" to "Prensa de piernas")
            )
        )
        assertTrue(
            recomendaciones.any {
                it.tipo == TipoRecomendacionEntrenador.ESTANCAMIENTO
            }
        )
    }

    @Test
    fun `celebra record reciente frente al maximo anterior`() {
        val series = listOf(
            serie("s1", fecha = hoy.minusDays(20), peso = 170.0),
            serie("s2", fecha = hoy.minusDays(1), peso = 185.0)
        )
        val recomendaciones = analizarEntrenador(
            DatosEntrenador(
                hoy = hoy,
                series = series,
                nombresEjercicio = mapOf("prensa" to "Prensa de piernas")
            )
        )
        val record = recomendaciones.first {
            it.tipo == TipoRecomendacionEntrenador.RECORD
        }
        assertTrue(record.datoRespaldo.contains("170 kg"))
    }

    @Test
    fun `avisa de semana floja de adherencia con el conteo real`() {
        val marcas = (0..6).map { dia ->
            AdherenciaComida(
                fechaDia = hoy.minusDays(dia.toLong()).toString(),
                tipoIngesta = "COMIDA",
                estado = if (dia < 2) {
                    EstadoAdherencia.CUMPLE
                } else {
                    EstadoAdherencia.NO_CUMPLE
                }
            )
        }
        val recomendaciones = analizarEntrenador(
            DatosEntrenador(hoy = hoy, adherenciaSemana = marcas)
        )
        val adherencia = recomendaciones.first {
            it.tipo == TipoRecomendacionEntrenador.ADHERENCIA
        }
        assertTrue(adherencia.datoRespaldo.contains("2 cumple"))
    }

    @Test
    fun `avisa de sueno corto registrado en Health Connect`() {
        val recomendaciones = analizarEntrenador(
            DatosEntrenador(
                hoy = hoy,
                salud = ResumenSalud(minutosSuenoAnoche = 300)
            )
        )
        val descanso = recomendaciones.first {
            it.tipo == TipoRecomendacionEntrenador.DESCANSO
        }
        assertTrue(descanso.datoRespaldo.contains("5 h 0 min"))
    }

    @Test
    fun `avisa de aviso de tecnica repetido`() {
        fun analisis(id: String, diasAtras: Long) = ResumenTecnicaSerie(
            id = id,
            ejercicioNombre = "Sentadilla",
            patron = PatronMovimiento.SENTADILLA,
            fechaHoraEpochMs = millis(hoy.minusDays(diasAtras)),
            repeticiones = listOf(
                RepeticionTecnica(
                    numero = 1,
                    instanteInicioMs = 0,
                    instanteFinMs = 1000,
                    anguloPrincipalMinimoGrados = 100.0,
                    anguloPrincipalMaximoGrados = 170.0,
                    inclinacionTroncoMaximaGrados = 30.0,
                    duracionMs = 1000,
                    resultados = listOf(
                        ResultadoReglaTecnica(
                            reglaId = "profundidad",
                            estado = EstadoReglaTecnica.A_REVISAR,
                            valorMedido = 100.0,
                            mensaje = "Baja un poco más"
                        )
                    )
                )
            ),
            fotogramasAnalizados = 30,
            versionReglas = 1,
            notaGeneral = "A revisar profundidad"
        )
        val recomendaciones = analizarEntrenador(
            DatosEntrenador(
                hoy = hoy,
                analisisTecnica = listOf(analisis("a1", 3), analisis("a2", 1))
            )
        )
        assertTrue(
            recomendaciones.any {
                it.tipo == TipoRecomendacionEntrenador.TECNICA
            }
        )
    }

    @Test
    fun `sugiere la sesion que toca hoy segun la rutina`() {
        val rutina = Rutina(
            id = "r1",
            nombre = "Pierna",
            diasSemana = listOf(hoy.dayOfWeek.value)
        )
        val recomendaciones = analizarEntrenador(
            DatosEntrenador(hoy = hoy, rutinas = listOf(rutina))
        )
        val proxima = recomendaciones.first {
            it.tipo == TipoRecomendacionEntrenador.PROXIMA_SESION
        }
        assertTrue(proxima.titulo.contains("Pierna"))
    }

    @Test
    fun `muestra cambio de peso claro sin diagnosticar`() {
        val pesos = listOf(
            RegistroPeso(hoy.minusDays(40), 90.0),
            RegistroPeso(hoy.minusDays(30), 89.5),
            RegistroPeso(hoy.minusDays(10), 88.0),
            RegistroPeso(hoy, 87.5)
        )
        val recomendaciones = analizarEntrenador(
            DatosEntrenador(hoy = hoy, pesos = pesos)
        )
        val evolucion = recomendaciones.first {
            it.tipo == TipoRecomendacionEntrenador.EVOLUCION
        }
        assertTrue(evolucion.titulo.contains("bajado"))
    }

    @Test
    fun `toda recomendacion ensena su dato`() {
        val sesion = SesionEntrenamiento(
            id = "s1",
            userId = "u1",
            fecha = millis(hoy.minusDays(1)),
            nombreRutina = "Pierna",
            completo = true
        )
        val recomendaciones = analizarEntrenador(
            DatosEntrenador(
                hoy = hoy,
                sesiones = listOf(sesion),
                aguaHoyMl = 500,
                objetivoAguaMl = 2500
            )
        )
        assertTrue(recomendaciones.isNotEmpty())
        assertTrue(recomendaciones.all { it.datoRespaldo.isNotBlank() })
    }
}
