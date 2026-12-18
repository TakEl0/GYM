/**
 * @file TecnicaViewModel.kt
 * @brief Estado y acciones de la pantalla de técnica por vídeo.
 *
 * Flujo: elegir ejercicio del catálogo (o escribir su nombre), elegir un
 * vídeo grabado de la galería y analizar. La detección de pose y las reglas
 * corren en el móvil; solo se guarda el resumen, nunca el vídeo.
 */
package com.gym.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.PatronMovimiento
import com.gym.app.domain.model.ResumenTecnicaSerie
import com.gym.app.domain.usecase.tecnica.AnalizarTecnicaCasoUso
import com.gym.app.domain.usecase.tecnica.ClasificadorPatronMovimiento
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * @data class EstadoTecnica
 * @brief Estado observable de la pantalla de técnica.
 */
data class EstadoTecnica(
    val ejercicios: List<Ejercicio> = emptyList(),
    val nombreEjercicio: String = "",
    val patron: PatronMovimiento = PatronMovimiento.GENERAL,
    val detectorDisponible: Boolean = false,
    val analizando: Boolean = false,
    val ultimoResumen: ResumenTecnicaSerie? = null,
    val historial: List<ResumenTecnicaSerie> = emptyList(),
    val mensaje: String? = null
)

/**
 * @class TecnicaViewModel
 * @brief Orquesta catálogo, detector de pose, motor de reglas e historial.
 * @param contenedor Contenedor de dependencias de la aplicación.
 */
class TecnicaViewModel(
    private val contenedor: ContenedorDependencias
) : ViewModel() {

    private val analizarTecnica = AnalizarTecnicaCasoUso()

    private val _estado = MutableStateFlow(
        EstadoTecnica(
            detectorDisponible = contenedor.detectorPuntosCorporales.estaDisponible
        )
    )
    val estado: StateFlow<EstadoTecnica> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                contenedor.repositorioEjercicio.observarEjercicios()
                    .collect { ejercicios ->
                        _estado.update { it.copy(ejercicios = ejercicios) }
                    }
            } catch (excepcion: Exception) {
                if (excepcion is kotlinx.coroutines.CancellationException) {
                    throw excepcion
                }
                _estado.update {
                    it.copy(
                        mensaje = "No se pudo cargar el catálogo de ejercicios."
                    )
                }
            }
        }
        viewModelScope.launch {
            try {
                contenedor.repositorioAnalisisTecnica.observarHistorial()
                    .collect { historial ->
                        _estado.update { it.copy(historial = historial) }
                    }
            } catch (excepcion: Exception) {
                if (excepcion is kotlinx.coroutines.CancellationException) {
                    throw excepcion
                }
                _estado.update {
                    it.copy(
                        mensaje = "No se pudo cargar tu historial de técnica."
                    )
                }
            }
        }
    }

    /** Elige un ejercicio del catálogo y deduce su patrón. */
    fun seleccionarEjercicio(ejercicio: Ejercicio) {
        _estado.update {
            it.copy(
                nombreEjercicio = ejercicio.nombre,
                patron = ClasificadorPatronMovimiento.clasificar(ejercicio),
                mensaje = null
            )
        }
    }

    /** Nombre libre (ejercicio que no está en el catálogo) y su patrón. */
    fun cambiarNombreEjercicio(nombre: String) {
        _estado.update {
            it.copy(
                nombreEjercicio = nombre,
                patron = ClasificadorPatronMovimiento.clasificarPorNombre(nombre)
            )
        }
    }

    /**
     * @brief Analiza un vídeo elegido de la galería y guarda el resumen.
     * Si el detector no está disponible o algo falla, se dice en claro.
     */
    fun analizarVideo(uriVideo: String) {
        val nombre = _estado.value.nombreEjercicio.trim()
        if (nombre.isEmpty()) {
            _estado.update { it.copy(mensaje = "Elige primero el ejercicio.") }
            return
        }
        if (!_estado.value.detectorDisponible) {
            _estado.update {
                it.copy(
                    mensaje = "El modelo de detección no está en esta " +
                        "compilación; no se puede analizar el vídeo todavía."
                )
            }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(analizando = true, mensaje = null) }
            runCatching {
                val fotogramas = contenedor.detectorPuntosCorporales
                    .detectarEnVideo(uriVideo)
                val resumen = analizarTecnica(
                    ejercicioNombre = nombre,
                    patron = _estado.value.patron,
                    fotogramas = fotogramas
                )
                contenedor.repositorioAnalisisTecnica.guardar(resumen)
                resumen
            }.onSuccess { resumen ->
                _estado.update {
                    it.copy(analizando = false, ultimoResumen = resumen)
                }
            }.onFailure { error ->
                _estado.update {
                    it.copy(
                        analizando = false,
                        mensaje = "No se ha podido analizar el vídeo: " +
                            (error.message ?: "error desconocido")
                    )
                }
            }
        }
    }

    /**
     * @brief Guarda el resumen de una serie en directo en el historial,
     * igual que un análisis grabado. El vídeo en directo nunca se guardó.
     */
    fun guardarResumenDirecto(resumen: ResumenTecnicaSerie) {
        viewModelScope.launch {
            runCatching { contenedor.repositorioAnalisisTecnica.guardar(resumen) }
                .onSuccess {
                    _estado.update { it.copy(ultimoResumen = resumen, mensaje = null) }
                }
                .onFailure { error ->
                    _estado.update {
                        it.copy(
                            mensaje = "No se ha podido guardar el resumen: " +
                                (error.message ?: "error desconocido")
                        )
                    }
                }
        }
    }

    /** Elimina un análisis del historial. */
    fun eliminarAnalisis(id: String) {
        viewModelScope.launch {
            runCatching { contenedor.repositorioAnalisisTecnica.eliminar(id) }
                .onFailure { error ->
                    // La pantalla enseña «mensaje» como aviso de error:
                    // borrar nunca falla en silencio.
                    _estado.update {
                        it.copy(
                            mensaje = "No se ha podido borrar el análisis: " +
                                (error.message ?: "error desconocido")
                        )
                    }
                }
        }
    }
}
