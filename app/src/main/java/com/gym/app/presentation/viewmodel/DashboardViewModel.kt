/**
 * @file DashboardViewModel.kt
 * @brief ViewModel del Inicio: sesión de hoy y semana reales.
 *
 * Antes leía solo los entrenamientos importados: «Sesión hoy» salía vacía
 * aunque hubiera rutina prevista hoy, y «Esta semana» contaba todos los
 * entrenos completos de la historia. Ahora cruza rutinas por día de semana
 * y sesiones reales de la semana (lunes a domingo) con [AgendaEntrenos],
 * dejando el importado de hoy como respaldo.
 */
package com.gym.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.AgendaEntrenos
import com.gym.app.domain.model.Entrenamiento
import com.gym.app.domain.repository.RepositorioEntrenamiento
import com.gym.app.domain.repository.RepositorioRutina
import com.gym.app.domain.repository.RepositorioSesionEntrenamiento
import java.time.LocalDate
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * @data class EstadoDashboard
 * @brief Estado inmutable del panel de control.
 * @property entrenamientoDeHoy Rutina que toca hoy (puede ser null).
 * @property sesionesCompletadas Sesiones reales completadas esta semana.
 * @property totalSesionesSemana Sesiones previstas esta semana por rutina.
 * @property cargando Indica si los datos están en proceso de carga.
 * @property error Mensaje de error si la carga falló (null en caso normal).
 */
data class EstadoDashboard(
    val entrenamientoDeHoy: Entrenamiento? = null,
    val rutinaHoyId: String? = null,
    val sesionesCompletadas: Int = 0,
    val totalSesionesSemana: Int = 0,
    val cargando: Boolean = false,
    val error: String? = null
)

/**
 * @class DashboardViewModel
 * @brief Observa rutinas y sesiones de la semana para el Inicio.
 * Recargar cancela la observación anterior en vez de acumular colectores.
 */
class DashboardViewModel(
    private val repositorioEntrenamiento: RepositorioEntrenamiento,
    private val repositorioRutina: RepositorioRutina,
    private val repositorioSesion: RepositorioSesionEntrenamiento,
    private val hoy: () -> LocalDate = { LocalDate.now() }
) : ViewModel() {

    /** Constructor desde el contenedor de dependencias de la app. */
    constructor(contenedor: ContenedorDependencias) : this(
        contenedor.repositorioEntrenamiento,
        contenedor.repositorioRutina,
        contenedor.repositorioSesionEntrenamiento
    )

    private val _estado = MutableStateFlow(EstadoDashboard())
    val estado: StateFlow<EstadoDashboard> = _estado.asStateFlow()

    private var trabajo: Job? = null

    /** @brief Carga y observa la sesión de hoy y el resumen de la semana. */
    fun cargarDatos() {
        trabajo?.cancel()
        trabajo = viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val fechaHoy = hoy()
                val lunes = AgendaEntrenos.inicioSemana(fechaHoy)
                val importadoDeHoy = try {
                    repositorioEntrenamiento.obtenerEntrenamientoDeHoy()
                } catch (excepcion: Exception) {
                    if (excepcion is kotlinx.coroutines.CancellationException) throw excepcion
                    null
                }
                combine(
                    repositorioRutina.observarRutinas(),
                    repositorioSesion.observarSesiones(lunes, lunes.plusDays(6))
                ) { rutinas, sesiones -> rutinas to sesiones }
                    .collect { (rutinas, sesiones) ->
                        val resumen = AgendaEntrenos.resumenSemana(
                            hoy = fechaHoy,
                            sesiones = sesiones,
                            rutinas = rutinas,
                            importadoDeHoy = importadoDeHoy
                        )
                        _estado.update {
                            it.copy(
                                entrenamientoDeHoy = resumen.entrenamientoDeHoy,
                                rutinaHoyId = resumen.rutinaHoyId,
                                sesionesCompletadas = resumen.sesionesCompletadas,
                                totalSesionesSemana = resumen.sesionesPrevistas,
                                cargando = false
                            )
                        }
                    }
            } catch (excepcion: Exception) {
                if (excepcion is kotlinx.coroutines.CancellationException) throw excepcion
                _estado.update {
                    it.copy(
                        cargando = false,
                        error = "No se pudieron cargar los datos del entrenamiento."
                    )
                }
            }
        }
    }
}
