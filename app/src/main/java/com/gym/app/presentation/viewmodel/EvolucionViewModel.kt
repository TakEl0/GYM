/**
 * @file EvolucionViewModel.kt
 * @brief ViewModel de evolución: fotos de control y tests de rendimiento.
 *
 * Las fotos viven solo en el móvil. El rendimiento se calcula desde el
 * historial de series efectivas y los tests de tiempo desde sus
 * resultados registrados; sin historial no se inventa nada.
 */
package com.gym.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.ControlEvolucion
import com.gym.app.domain.model.FotoEvolucion
import com.gym.app.domain.model.RegistroMedidas
import com.gym.app.domain.model.RegistroPeso
import com.gym.app.domain.model.RendimientoEjercicio
import com.gym.app.domain.model.RendimientoGrupoMuscular
import com.gym.app.domain.model.ResultadoTestTiempo
import com.gym.app.domain.model.ResumenTestTiempo
import com.gym.app.domain.model.TipoTestTiempo
import com.gym.app.domain.model.esNuevaMejorMarca
import com.gym.app.domain.model.formatearTiempo
import com.gym.app.domain.model.resumirTestsTiempo
import com.gym.app.domain.model.validarResultadoTestTiempo
import com.gym.app.domain.model.VistaFoto
import com.gym.app.domain.model.agruparControles
import com.gym.app.domain.model.calcularRendimiento
import com.gym.app.domain.model.calcularRendimientoPorGrupo
import com.gym.app.domain.usecase.evolucion.ComparacionEstructural
import com.gym.app.domain.usecase.evolucion.ComparadorEstructural
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado inmutable de la pantalla de evolución. */
data class EstadoEvolucion(
    val controles: List<ControlEvolucion> = emptyList(),
    val rendimiento: List<RendimientoEjercicio> = emptyList(),
    val rendimientoPorGrupo: List<RendimientoGrupoMuscular> = emptyList(),
    val testsTiempo: List<ResumenTestTiempo> = emptyList(),
    val comparacionEstructural: ComparacionEstructural? = null,
    val analizandoEstructural: Boolean = false,
    val vistaSeleccionada: VistaFoto = VistaFoto.FRENTE,
    val cargando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null
)

/** Gestiona fotos de control (solo en el móvil) y tests de rendimiento y de tiempo. */
class EvolucionViewModel(
    private val contenedor: ContenedorDependencias
) : ViewModel() {

    private val _estado = MutableStateFlow(EstadoEvolucion())
    val estado: StateFlow<EstadoEvolucion> = _estado.asStateFlow()

    private var fotos: List<FotoEvolucion> = emptyList()
    private var resultadosTestTiempo: List<ResultadoTestTiempo> = emptyList()
    private var pesos: List<RegistroPeso> = emptyList()
    private var medidas: List<RegistroMedidas> = emptyList()

    init {
        cargar()
    }

    /** Carga fotos, peso, medidas y rendimiento desde los repositorios locales. */
    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                pesos = contenedor.repositorioPeso.obtenerHistorial()
                val series = contenedor.repositorioSerieRealizada.historialCompleto()
                val ejercicios = contenedor.repositorioEjercicio
                    .observarEjercicios().first()
                val nombres = ejercicios.associate { it.id to it.nombre }
                val grupos = ejercicios.associate { it.id to it.grupoMuscularPrincipal }
                _estado.update {
                    it.copy(
                        rendimiento = calcularRendimiento(series, nombres),
                        rendimientoPorGrupo = calcularRendimientoPorGrupo(series, grupos),
                        cargando = false
                    )
                }
            } catch (_: Exception) {
                _estado.update {
                    it.copy(cargando = false, error = "No se pudo cargar la evolución.")
                }
            }
            recalcularControles()
        }
        viewModelScope.launch {
            try {
                contenedor.repositorioFotosEvolucion.observarTodas()
                    .collect { lista ->
                        fotos = lista
                        recalcularControles()
                    }
            } catch (excepcion: Exception) {
                if (excepcion is kotlinx.coroutines.CancellationException) {
                    throw excepcion
                }
                _estado.update {
                    it.copy(error = "No se pudieron cargar tus fotos de evolución.")
                }
            }
        }
        viewModelScope.launch {
            try {
                contenedor.repositorioMedidas.observarHistorial()
                    .collect { lista ->
                        medidas = lista
                        recalcularControles()
                    }
            } catch (excepcion: Exception) {
                if (excepcion is kotlinx.coroutines.CancellationException) {
                    throw excepcion
                }
                _estado.update {
                    it.copy(error = "No se pudieron cargar tus medidas.")
                }
            }
        }
        viewModelScope.launch {
            try {
                contenedor.repositorioTestsTiempo.observarTodos()
                    .collect { lista ->
                        resultadosTestTiempo = lista
                        _estado.update {
                            it.copy(testsTiempo = resumirTestsTiempo(lista))
                        }
                    }
            } catch (excepcion: Exception) {
                if (excepcion is kotlinx.coroutines.CancellationException) {
                    throw excepcion
                }
                _estado.update {
                    it.copy(error = "No se pudieron cargar tus tests de tiempo.")
                }
            }
        }
    }

    private fun recalcularControles() {
        _estado.update {
            it.copy(controles = agruparControles(fotos, pesos, medidas))
        }
    }

    /** Cambia la vista (frente/perfil/espalda) de la próxima foto. */
    fun seleccionarVista(vista: VistaFoto) {
        _estado.update { it.copy(vistaSeleccionada = vista, mensaje = null) }
    }

    /**
     * Registra una foto ya copiada al almacenamiento interno del móvil
     * con la vista seleccionada y la fecha de hoy.
     */
    fun registrarFoto(nombreArchivo: String) {
        val vista = _estado.value.vistaSeleccionada
        viewModelScope.launch {
            try {
                contenedor.repositorioFotosEvolucion.guardar(
                    FotoEvolucion(
                        id = UUID.randomUUID().toString(),
                        fecha = LocalDate.now(),
                        vista = vista,
                        nombreArchivo = nombreArchivo
                    )
                )
                _estado.update {
                    it.copy(
                        mensaje = "Foto de ${vista.nombreVisible.lowercase()} " +
                            "guardada en tu móvil. No se ha subido a ningún sitio.",
                        error = null
                    )
                }
            } catch (_: Exception) {
                _estado.update { it.copy(error = "No se pudo guardar la foto.") }
            }
        }
    }

    /**
     * Compara estructuralmente dos fotos de la misma vista (antes y
     * después) detectando la pose en el móvil. Las fotos no salen del
     * dispositivo; si no se detecta el cuerpo completo en alguna, se
     * dice en claro y no se inventa ninguna medida.
     */
    fun analizarComparacionEstructural(antes: FotoEvolucion, despues: FotoEvolucion) {
        if (_estado.value.analizandoEstructural) return
        viewModelScope.launch {
            _estado.update {
                it.copy(analizandoEstructural = true, error = null, mensaje = null)
            }
            try {
                val poseAntes = contenedor.detectorPoseFoto
                    .detectarEnFoto(antes.nombreArchivo)
                val poseDespues = contenedor.detectorPoseFoto
                    .detectarEnFoto(despues.nombreArchivo)
                val analisisAntes = poseAntes?.let { ComparadorEstructural.analizar(it) }
                val analisisDespues = poseDespues?.let { ComparadorEstructural.analizar(it) }
                if (analisisAntes == null || analisisDespues == null) {
                    _estado.update {
                        it.copy(
                            analizandoEstructural = false,
                            comparacionEstructural = null,
                            error = "No se ha podido medir el cuerpo completo en " +
                                "alguna de las dos fotos. Prueba con fotos de cuerpo " +
                                "entero, de frente a la cámara y con buena luz."
                        )
                    }
                } else {
                    _estado.update {
                        it.copy(
                            analizandoEstructural = false,
                            comparacionEstructural = ComparadorEstructural.comparar(
                                vista = antes.vista,
                                antes = analisisAntes,
                                despues = analisisDespues
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                _estado.update {
                    it.copy(
                        analizandoEstructural = false,
                        error = "No se pudo analizar las fotos en el móvil."
                    )
                }
            }
        }
    }

    /**
     * Registra el resultado de un test de tiempo (del cronómetro de la
     * app o anotado a mano) con la fecha de hoy. Valida antes de
     * guardar y avisa en claro si es nueva mejor marca del test.
     *
     * @param tipo Tipo de test realizado.
     * @param nombrePersonalizado Nombre libre si el test es personalizado.
     * @param segundos Tiempo aguantado, en segundos.
     * @param pesoKg Peso usado si el test admite carga, o null.
     * @param notas Notas opcionales.
     */
    fun registrarTestTiempo(
        tipo: TipoTestTiempo,
        nombrePersonalizado: String?,
        segundos: Double,
        pesoKg: Double? = null,
        notas: String? = null
    ) {
        val hoy = LocalDate.now()
        val motivo = validarResultadoTestTiempo(
            tipo = tipo,
            nombrePersonalizado = nombrePersonalizado,
            segundos = segundos,
            fecha = hoy,
            hoy = hoy,
            pesoKg = pesoKg,
            notas = notas
        )
        if (motivo != null) {
            _estado.update { it.copy(error = motivo, mensaje = null) }
            return
        }
        val resultado = ResultadoTestTiempo(
            id = UUID.randomUUID().toString(),
            tipo = tipo,
            nombrePersonalizado = nombrePersonalizado?.trim()
                ?.takeIf { it.isNotEmpty() },
            segundos = segundos,
            fecha = hoy,
            creadoEpochMs = System.currentTimeMillis(),
            pesoKg = pesoKg,
            notas = notas?.trim()?.takeIf { it.isNotEmpty() }
        )
        val esMejor = esNuevaMejorMarca(resultado, resultadosTestTiempo)
        val habiaHistorial = resultadosTestTiempo.any {
            it.claveHistorial == resultado.claveHistorial
        }
        viewModelScope.launch {
            try {
                contenedor.repositorioTestsTiempo.guardar(resultado)
                _estado.update {
                    it.copy(
                        mensaje = when {
                            esMejor && habiaHistorial ->
                                "¡Nueva mejor marca en " +
                                    "${resultado.nombreVisible.lowercase()}: " +
                                    "${formatearTiempo(segundos)}! " +
                                    "Guardado en tu móvil."
                            esMejor ->
                                "Primera marca de " +
                                    "${resultado.nombreVisible.lowercase()}: " +
                                    "${formatearTiempo(segundos)}. " +
                                    "Guardado en tu móvil."
                            else ->
                                "Resultado de " +
                                    "${resultado.nombreVisible.lowercase()} " +
                                    "guardado: ${formatearTiempo(segundos)}."
                        },
                        error = null
                    )
                }
            } catch (_: Exception) {
                _estado.update {
                    it.copy(error = "No se pudo guardar el resultado del test.")
                }
            }
        }
    }

    /** Elimina un resultado de test de tiempo del historial. */
    fun eliminarTestTiempo(resultado: ResultadoTestTiempo) {
        viewModelScope.launch {
            try {
                contenedor.repositorioTestsTiempo.eliminar(resultado)
                _estado.update {
                    it.copy(
                        mensaje = "Resultado de " +
                            "${resultado.nombreVisible.lowercase()} eliminado.",
                        error = null
                    )
                }
            } catch (_: Exception) {
                _estado.update {
                    it.copy(error = "No se pudo eliminar el resultado.")
                }
            }
        }
    }

    /** Elimina una foto del móvil (registro y archivo). */
    fun eliminarFoto(foto: FotoEvolucion) {
        viewModelScope.launch {
            try {
                contenedor.repositorioFotosEvolucion.eliminar(foto)
                _estado.update { it.copy(mensaje = "Foto eliminada del móvil.") }
            } catch (_: Exception) {
                _estado.update { it.copy(error = "No se pudo eliminar la foto.") }
            }
        }
    }
}
