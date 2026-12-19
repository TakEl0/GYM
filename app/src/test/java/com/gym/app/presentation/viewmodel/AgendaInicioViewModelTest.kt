/**
 * @file AgendaInicioViewModelTest.kt
 * @brief Pruebas de Inicio y Agenda con rutinas y sesiones reales.
 */
package com.gym.app.presentation.viewmodel

import com.gym.app.data.repository.RepositorioSesionEntrenamientoFake
import com.gym.app.domain.model.BloqueRutina
import com.gym.app.domain.model.Entrenamiento
import com.gym.app.domain.model.Rutina
import com.gym.app.domain.model.SesionEntrenamiento
import com.gym.app.domain.repository.RepositorioEntrenamiento
import com.gym.app.domain.repository.RepositorioRutina
import com.gym.app.domain.usecase.entrenamiento.ObservarEntrenamientosCalendarioCasoUso
import com.gym.app.test.MainDispatcherRule
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** Rutinas en memoria para las pruebas de agenda. */
private class RepositorioRutinaAgendaFake(
    rutinas: List<Rutina>
) : RepositorioRutina {
    private val flujo = MutableStateFlow(rutinas)
    override fun observarRutinas(): Flow<List<Rutina>> = flujo
    override suspend fun guardarRutina(rutina: Rutina) {
        flujo.value = flujo.value.filter { it.id != rutina.id } + rutina
    }
    override suspend fun eliminarRutina(id: String) {
        flujo.value = flujo.value.filter { it.id != id }
    }
}

/** Entrenamientos importados vacíos: la agenda no depende de ellos. */
private class RepositorioEntrenamientoAgendaFake : RepositorioEntrenamiento {
    override fun observarEntrenamientos(userId: String?): Flow<List<Entrenamiento>> =
        flowOf(emptyList())
    override suspend fun obtenerEntrenamientoDeHoy(): Entrenamiento? = null
    override fun observarEntrenamientosEntre(inicio: Long, fin: Long): Flow<List<Entrenamiento>> =
        flowOf(emptyList())
    override suspend fun obtenerEntrenamientoEnFecha(fecha: Long): Entrenamiento? = null
    override suspend fun obtenerSesionesCompletadasSemana(): Int = 99
    override suspend fun obtenerTotalSesionesSemana(): Int = 99
    override suspend fun actualizarProgreso(entrenamientoId: String, ejerciciosRealizados: Int) = Unit
    override suspend fun guardarEntrenamiento(entrenamiento: Entrenamiento) = Unit
}

/**
 * @class AgendaInicioViewModelTest
 * @brief El lunes de la prueba, Inicio dice qué toca y la Agenda lo pinta,
 * aunque no haya ningún entrenamiento importado.
 */
class AgendaInicioViewModelTest {

    @get:Rule
    val reglaMain = MainDispatcherRule()

    private val lunes: LocalDate = LocalDate.of(2026, 12, 21)

    private fun epochDe(fecha: LocalDate): Long = fecha.atTime(LocalTime.NOON)
        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val rutinaLunes = Rutina(
        id = "rutina-lunes",
        nombre = "Empuje",
        diasSemana = listOf(1),
        bloques = listOf(
            BloqueRutina(id = "b1", ejercicioId = "press", serie = 4, repeticiones = 8)
        )
    )

    @Test
    fun `inicio enseña la rutina prevista hoy y la semana real`() {
        val sesiones = RepositorioSesionEntrenamientoFake()
        runBlocking {
            sesiones.guardarSesion(
                SesionEntrenamiento(
                    id = "domingo-anterior",
                    userId = "usuario-1",
                    fecha = epochDe(lunes.minusDays(1)),
                    nombreRutina = "Empuje",
                    completo = true
                )
            )
        }
        val viewModel = DashboardViewModel(
            repositorioEntrenamiento = RepositorioEntrenamientoAgendaFake(),
            repositorioRutina = RepositorioRutinaAgendaFake(listOf(rutinaLunes)),
            repositorioSesion = sesiones,
            hoy = { lunes }
        )

        viewModel.cargarDatos()

        val estado = viewModel.estado.value
        assertEquals("Empuje", estado.entrenamientoDeHoy?.nombre)
        assertEquals("rutina-lunes", estado.rutinaHoyId)
        // La sesión del domingo anterior no cuenta en esta semana y el
        // contador viejo de importados (99) ya no se usa.
        assertEquals(0, estado.sesionesCompletadas)
        assertEquals(1, estado.totalSesionesSemana)
    }

    @Test
    fun `agenda pinta la prevista de hoy y la sesion hecha`() {
        val sesiones = RepositorioSesionEntrenamientoFake()
        val hoy = LocalDate.now()
        val rutinaHoy = rutinaLunes.copy(diasSemana = listOf(hoy.dayOfWeek.value))
        runBlocking {
            sesiones.guardarSesion(
                SesionEntrenamiento(
                    id = "hoy",
                    userId = "usuario-1",
                    fecha = epochDe(hoy),
                    nombreRutina = "Empuje",
                    serieRealizadas = 4,
                    duracionMinutos = 45,
                    completo = true
                )
            )
        }
        val viewModel = CalendarioEntrenosViewModel(
            observarEntrenamientosCalendario = ObservarEntrenamientosCalendarioCasoUso(
                RepositorioEntrenamientoAgendaFake()
            ),
            repositorioSesion = sesiones,
            repositorioRutina = RepositorioRutinaAgendaFake(listOf(rutinaHoy))
        )
        viewModel.cargarMes(YearMonth.from(hoy))

        val estado = viewModel.estado.value
        assertEquals(1, estado.sesionesHechasMes)
        assertTrue(hoy in estado.fechasConActividad(hoy))
        val dia = viewModel.diaAgenda(hoy)
        assertEquals(1, dia.sesionesHechas.size)
        assertTrue(dia.previstasSinRegistrar.isEmpty())
    }
}
