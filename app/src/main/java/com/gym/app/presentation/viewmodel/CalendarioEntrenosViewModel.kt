/**
 * @file CalendarioEntrenosViewModel.kt
 * @brief ViewModel de la Agenda: sesiones reales, rutinas previstas e importados.
 *
 * La agenda cruza las sesiones de verdad registradas, las rutinas previstas
 * por día de semana y los entrenamientos importados, con la lógica pura de
 * [AgendaEntrenos]. Antes solo leía los importados, así que entrenar en vivo
 * no dejaba rastro en el calendario.
 */
package com.gym.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.AgendaEntrenos
import com.gym.app.domain.model.DiaAgenda
import com.gym.app.domain.model.Entrenamiento
import com.gym.app.domain.model.Rutina
import com.gym.app.domain.model.SesionEntrenamiento
import com.gym.app.domain.repository.RepositorioRutina
import com.gym.app.domain.repository.RepositorioSesionEntrenamiento
import com.gym.app.domain.usecase.entrenamiento.ObservarEntrenamientosCalendarioCasoUso
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * @data class EstadoCalendarioEntrenos
 * @brief Estado inmutable de la Agenda.
 * @property mesVisible Mes calendario que se está mostrando.
 * @property entrenamientos Entrenamientos importados del mes visible.
 * @property sesiones Sesiones reales registradas en el mes visible.
 * @property rutinas Rutinas del usuario (para las previstas por día).
 * @property diaSeleccionado Día seleccionado por el usuario (o null).
 * @property cargando Indica si se están cargando los datos del mes.
 * @property error Mensaje de error si la carga falla (null en caso normal).
 */
data class EstadoCalendarioEntrenos(
    val mesVisible: YearMonth = YearMonth.now(),
    val entrenamientos: List<Entrenamiento> = emptyList(),
    val sesiones: List<SesionEntrenamiento> = emptyList(),
    val rutinas: List<Rutina> = emptyList(),
    val diaSeleccionado: LocalDate? = null,
    val cargando: Boolean = false,
    val error: String? = null
) {
    /** Sesiones reales hechas en el mes visible. */
    val sesionesHechasMes: Int
        get() = sesiones.count { it.completo }

    /** Días del mes con punto: hechas, importados y previstas desde hoy. */
    fun fechasConActividad(hoy: LocalDate = LocalDate.now()): Set<LocalDate> =
        AgendaEntrenos.fechasConActividad(mesVisible, sesiones, rutinas, entrenamientos, hoy)

    /** Todo lo que la agenda sabe de un día concreto. */
    fun diaAgenda(fecha: LocalDate): DiaAgenda =
        AgendaEntrenos.diaAgenda(fecha, sesiones, rutinas, entrenamientos)
}

/**
 * @class CalendarioEntrenosViewModel
 * @brief Gestiona la Agenda observando sesiones, rutinas e importados del mes.
 * Cambiar de mes cancela la observación anterior: antes cada navegación
 * dejaba un colector vivo acumulando emisiones de meses viejos.
 */
class CalendarioEntrenosViewModel(
    private val observarEntrenamientosCalendario: ObservarEntrenamientosCalendarioCasoUso,
    private val repositorioSesion: RepositorioSesionEntrenamiento,
    private val repositorioRutina: RepositorioRutina
) : ViewModel() {

    /** Constructor desde el contenedor de dependencias de la app. */
    constructor(contenedor: ContenedorDependencias) : this(
        contenedor.observarEntrenamientosCalendarioCasoUso,
        contenedor.repositorioSesionEntrenamiento,
        contenedor.repositorioRutina
    )

    private val _estado = MutableStateFlow(
        EstadoCalendarioEntrenos(diaSeleccionado = LocalDate.now())
    )
    val estado: StateFlow<EstadoCalendarioEntrenos> = _estado.asStateFlow()

    private var trabajoMes: Job? = null

    init {
        cargarMes(_estado.value.mesVisible)
    }

    /**
     * @brief Carga y observa sesiones, rutinas e importados del mes indicado.
     * @param mes Mes calendario a mostrar.
     */
    fun cargarMes(mes: YearMonth) {
        trabajoMes?.cancel()
        trabajoMes = viewModelScope.launch {
            _estado.update { it.copy(mesVisible = mes, cargando = true, error = null) }
            try {
                val inicio = mes.atDay(1).atStartOfDay(ZoneId.systemDefault())
                    .toInstant().toEpochMilli()
                val fin = mes.atEndOfMonth().atTime(23, 59, 59)
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                combine(
                    observarEntrenamientosCalendario(inicio, fin),
                    repositorioSesion.observarSesiones(mes.atDay(1), mes.atEndOfMonth()),
                    repositorioRutina.observarRutinas()
                ) { importados, sesiones, rutinas ->
                    Triple(importados, sesiones, rutinas)
                }.collect { (importados, sesiones, rutinas) ->
                    _estado.update {
                        it.copy(
                            mesVisible = mes,
                            entrenamientos = importados,
                            sesiones = sesiones,
                            rutinas = rutinas,
                            cargando = false
                        )
                    }
                }
            } catch (excepcion: Exception) {
                if (excepcion is kotlinx.coroutines.CancellationException) throw excepcion
                _estado.update {
                    it.copy(
                        cargando = false,
                        error = "No se pudieron cargar los entrenamientos del mes."
                    )
                }
            }
        }
    }

    /**
     * @brief Navega al mes siguiente o anterior respecto al visible.
     * @param desplazamiento Número de meses a desplazar (positivo = siguiente).
     */
    fun cambiarMes(desplazamiento: Int) {
        cargarMes(_estado.value.mesVisible.plusMonths(desplazamiento.toLong()))
    }

    /**
     * @brief Selecciona un día concreto del mes para ver su detalle.
     * @param fecha Día seleccionado por el usuario.
     */
    fun seleccionarDia(fecha: LocalDate) {
        _estado.update { it.copy(diaSeleccionado = fecha) }
    }

    /** @brief Vuelve al mes actual y selecciona hoy de un toque. */
    fun irAHoy() {
        val hoy = LocalDate.now()
        _estado.update { it.copy(diaSeleccionado = hoy) }
        cargarMes(YearMonth.from(hoy))
    }

    /**
     * @brief Entrenamientos importados de un día (compatibilidad).
     * @param fecha Día a consultar.
     */
    fun entrenamientosDelDia(fecha: LocalDate): List<Entrenamiento> =
        _estado.value.diaAgenda(fecha).entrenosImportados

    /** @brief Día completo de agenda: hechas, previstas e importados. */
    fun diaAgenda(fecha: LocalDate): DiaAgenda = _estado.value.diaAgenda(fecha)
}
