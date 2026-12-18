/**
 * @file EntrenadorViewModel.kt
 * @brief ViewModel de la pantalla del entrenador IA.
 *
 * Recoge los datos reales registrados en local (sesiones, series, rutinas,
 * adherencia, agua, peso, medidas, técnica) y el resumen de Health Connect
 * si hay permiso, y se los pasa al motor de reglas explicables. Ningún dato
 * se inventa: lo que no consta, no entra en el análisis.
 */
package com.gym.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.DatosEntrenador
import com.gym.app.domain.model.RecomendacionEntrenador
import com.gym.app.domain.model.ResumenSalud
import com.gym.app.domain.usecase.entrenador.analizarEntrenador
import com.gym.app.domain.usecase.salud.fusionarResumenesSalud
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * @brief Estado de la pantalla del entrenador.
 * @property recomendaciones Recomendaciones calculadas, por prioridad.
 * @property cargando True mientras se recogen los datos.
 * @property error Mensaje visible si el análisis falla; nulo si fue bien.
 * @property registroExternoDisponible True solo cuando Muse pueda
 * registrar vía Supabase (Fase 3); hoy siempre false, en claro.
 */
data class EstadoEntrenador(
    val recomendaciones: List<RecomendacionEntrenador> = emptyList(),
    val cargando: Boolean = true,
    val error: String? = null,
    val registroExternoDisponible: Boolean = false
)

/**
 * @brief ViewModel del entrenador IA.
 * @param contenedor Contenedor de dependencias de la aplicación.
 */
class EntrenadorViewModel(
    private val contenedor: ContenedorDependencias
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoEntrenador())
    val estado: StateFlow<EstadoEntrenador> = _estado.asStateFlow()

    init {
        refrescar()
    }

    /** Recoge los datos registrados y recalcula las recomendaciones. */
    fun refrescar() {
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
                val hoy = LocalDate.now()
                val sesiones = contenedor.repositorioSesionEntrenamiento
                    .observarSesiones(hoy.minusYears(2), hoy.plusDays(1)).first()
                val series = contenedor.repositorioSerieRealizada.historialCompleto()
                val ejercicios = contenedor.repositorioEjercicio
                    .observarEjercicios().first()
                val rutinas = contenedor.repositorioRutina.observarRutinas().first()
                val lunes = hoy.minusDays((hoy.dayOfWeek.value - 1).toLong())
                val adherencia = contenedor.repositorioAdherencia
                    .observarRango(lunes, lunes.plusDays(6)).first()
                val aguaHoy = contenedor.repositorioAgua.observarTotalHoy().first()
                val pesos = contenedor.repositorioPeso.obtenerHistorial()
                val medidas = contenedor.repositorioMedidas.observarHistorial().first()
                val tecnica = contenedor.repositorioAnalisisTecnica
                    .observarHistorial().first()
                val saludHealthConnect = runCatching {
                    if (contenedor.clienteHealthConnect.permisosConcedidos().isEmpty()) {
                        ResumenSalud()
                    } else {
                        contenedor.clienteHealthConnect.leerResumen()
                    }
                }.getOrDefault(ResumenSalud())
                // Huawei rellena los huecos (reloj Huawei sin puente): sueño y
                // pasos del entrenador salen de ahí si Health Connect no los trae.
                val saludHuawei = runCatching {
                    contenedor.clienteHuaweiSalud.leerResumen()
                }.getOrDefault(ResumenSalud())
                val salud = fusionarResumenesSalud(saludHealthConnect, saludHuawei)

                val datos = DatosEntrenador(
                    hoy = hoy,
                    sesiones = sesiones,
                    series = series,
                    nombresEjercicio = ejercicios.associate { it.id to it.nombre },
                    rutinas = rutinas,
                    adherenciaSemana = adherencia,
                    aguaHoyMl = aguaHoy,
                    objetivoAguaMl = contenedor.repositorioAgua.objetivoDiarioMl,
                    pesos = pesos,
                    medidas = medidas,
                    analisisTecnica = tecnica,
                    salud = salud
                )
                _estado.update {
                    it.copy(
                        recomendaciones = analizarEntrenador(datos),
                        cargando = false,
                        registroExternoDisponible =
                            contenedor.registroExternoEntrenador.estaDisponible
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                // Sin esto, un fallo al leer dejaba «cargando» pegado y
                // la pantalla parecía no responder al reanalizar.
                _estado.update {
                    it.copy(
                        cargando = false,
                        error = "No se ha podido completar el análisis: " +
                            (error.message ?: "error desconocido") +
                            ". Pulsa «Volver a analizar» para reintentarlo."
                    )
                }
            }
        }
    }
}
