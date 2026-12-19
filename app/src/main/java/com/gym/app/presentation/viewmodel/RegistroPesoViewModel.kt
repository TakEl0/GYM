/**
 * @file RegistroPesoViewModel.kt
 * @brief ViewModel de la pantalla de registro de peso corporal.
 * Expone el estado inmutable del registro de peso mediante StateFlow y
 * delega las operaciones de guardado y consulta en el repositorio de peso.
 */
package com.gym.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.RegistroPeso
import com.gym.app.domain.model.TendenciaPeso
import com.gym.app.domain.model.calcularTendenciaPeso
import com.gym.app.domain.model.RegistroMedidas
import com.gym.app.domain.model.leerDecimalControl
import com.gym.app.domain.model.validarRegistroMedidas
import com.gym.app.domain.model.validarRegistroPeso
import com.gym.app.domain.repository.RepositorioMedidas
import com.gym.app.domain.repository.RepositorioPeso
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * @data class EstadoRegistroPeso
 * @brief Estado inmutable de la pantalla de registro de peso.
 * @property historial Lista de registros de peso (del más reciente al más antiguo).
 * @property ultimoRegistro Último registro de peso disponible.
 * @property tendencia Evolución calculada desde el historial: cambio total,
 * cambio de 30 días, media de 7 días y registros ordenados para la gráfica.
 * @property pesoActual Peso en kilogramos actualmente escrito en el campo.
 * @property grasaActual Porcentaje de grasa actualmente escrito (puede ser null).
 * @property cargando Indica si los datos están en proceso de carga.
 * @property mensajeGuardado Mensaje informativo tras guardar un registro.
 * @property error Mensaje de error si algo falla (null en caso normal).
 */
data class EstadoRegistroPeso(
    val historial: List<RegistroPeso> = emptyList(),
    val ultimoRegistro: RegistroPeso? = null,
    val tendencia: TendenciaPeso = TendenciaPeso(),
    val pesoActual: String = "",
    val grasaActual: String = "",
    val historialMedidas: List<RegistroMedidas> = emptyList(),
    val cinturaActual: String = "",
    val pechoActual: String = "",
    val brazoActual: String = "",
    val musloActual: String = "",
    val caderaActual: String = "",
    val cargando: Boolean = false,
    /** Fecha del control que se está anotando: hoy o un día pasado. */
    val fechaSeleccionada: LocalDate = LocalDate.now(),
    val guardando: Boolean = false,
    val mensajeGuardado: String? = null,
    val error: String? = null
)

/**
 * @class RegistroPesoViewModel
 * @brief Gestiona el estado de la pantalla de registro de peso.
 * Inyecta el repositorio de peso para cargar el historial y guardar nuevas
 * mediciones, actualizando el StateFlow de forma reactiva.
 * Si no se proporciona un repositorio, se utiliza la implementación simulada
 * de la capa de datos para facilitar el desarrollo.
 */
class RegistroPesoViewModel(
    private val repositorioPeso: RepositorioPeso,
    private val repositorioMedidas: RepositorioMedidas? = null
) : ViewModel() {

    /**
     * @brief Constructor secundario que resuelve el repositorio real de peso
     * desde el [ContenedorDependencias] (inyección manual).
     * @param contenedor Contenedor de dependencias de la aplicación.
     */
    constructor(contenedor: ContenedorDependencias) : this(
        contenedor.repositorioPeso,
        contenedor.repositorioMedidas
    )

    private val _estado = MutableStateFlow(EstadoRegistroPeso())
    val estado: StateFlow<EstadoRegistroPeso> = _estado.asStateFlow()

    /** Formato de fecha para mostrar en la interfaz (p. ej. 16/08/2026). */
    private val formatoFecha = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.getDefault())

    /**
     * @brief Inicializa la carga del historial de peso.
     * Recupera el historial completo y el último registro desde el repositorio.
     */
    fun cargarHistorial() {
        repositorioMedidas?.let { repo ->
            viewModelScope.launch {
                try {
                    repo.observarHistorial().collect { medidas ->
                        _estado.update { it.copy(historialMedidas = medidas) }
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
        }
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                val historial = repositorioPeso.obtenerHistorial()
                val ultimo = repositorioPeso.obtenerUltimoRegistro()
                _estado.update {
                    it.copy(
                        historial = historial,
                        ultimoRegistro = ultimo,
                        tendencia = calcularTendenciaPeso(historial),
                        cargando = false
                    )
                }
            } catch (excepcion: Exception) {
                _estado.update {
                    it.copy(cargando = false, error = "No se pudo cargar el historial de peso.")
                }
            }
        }
    }

    /**
     * @brief Actualiza el peso escrito por el usuario en el campo de texto.
     * @param valor Peso en kilogramos como texto sin procesar.
     */
    fun actualizarPeso(valor: String) {
        _estado.update { it.copy(pesoActual = valor, mensajeGuardado = null) }
    }

    /**
     * @brief Actualiza el porcentaje de grasa escrito por el usuario.
     * @param valor Porcentaje de grasa como texto sin procesar.
     */
    fun actualizarGrasa(valor: String) {
        _estado.update { it.copy(grasaActual = valor, mensajeGuardado = null) }
    }

    /**
     * @brief Guarda un nuevo registro de peso con la fecha actual.
     * Valida los campos introducidos y delega el guardado en el repositorio.
     * La coma decimal se normaliza a punto para admitir la notación
     * habitual en castellano (p. ej. "81,5").
     */
    fun guardarRegistro() {
        val estadoActual = _estado.value
        if (estadoActual.guardando) return
        val peso = leerDecimalControl(estadoActual.pesoActual)
        val grasaEscrita = estadoActual.grasaActual.isNotBlank()
        val grasa = if (grasaEscrita) {
            leerDecimalControl(estadoActual.grasaActual)
        } else {
            null
        }
        val fecha = estadoActual.fechaSeleccionada
        val motivo = validarRegistroPeso(
            fecha = fecha,
            pesoKg = peso,
            grasaPorcentaje = grasa,
            grasaEscrita = grasaEscrita
        )
        if (motivo != null || peso == null) {
            _estado.update {
                it.copy(error = motivo ?: "Introduce un peso válido en kilogramos.")
            }
            return
        }
        val corregia = estadoActual.historial.any { it.fecha == fecha }
        _estado.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            try {
                repositorioPeso.guardarRegistro(
                    RegistroPeso(
                        fecha = fecha,
                        pesoKg = peso,
                        grasaCorporalPorcentaje = grasa,
                        notaComentario = null
                    )
                )
                val historial = repositorioPeso.obtenerHistorial()
                val ultimo = repositorioPeso.obtenerUltimoRegistro()
                _estado.update {
                    it.copy(
                        historial = historial,
                        ultimoRegistro = ultimo,
                        tendencia = calcularTendenciaPeso(historial),
                        pesoActual = "",
                        grasaActual = "",
                        guardando = false,
                        mensajeGuardado = if (corregia) {
                            "Peso del ${formatearFecha(fecha)} corregido: " +
                                "sustituye al que había ese día."
                        } else {
                            "Peso del ${formatearFecha(fecha)} guardado."
                        },
                        error = null
                    )
                }
            } catch (excepcion: Exception) {
                _estado.update {
                    it.copy(
                        guardando = false,
                        error = "No se pudo guardar el registro de peso."
                    )
                }
            }
        }
    }

    /**
     * @brief Elimina el registro de peso de una fecha y recalcula la
     * tendencia con lo que queda.
     * @param registro Registro a eliminar.
     */
    fun eliminarRegistroPeso(registro: RegistroPeso) {
        if (_estado.value.guardando) return
        _estado.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            try {
                repositorioPeso.eliminarRegistro(registro.fecha)
                val historial = repositorioPeso.obtenerHistorial()
                val ultimo = repositorioPeso.obtenerUltimoRegistro()
                _estado.update {
                    it.copy(
                        historial = historial,
                        ultimoRegistro = ultimo,
                        tendencia = calcularTendenciaPeso(historial),
                        guardando = false,
                        mensajeGuardado = "Peso del " +
                            "${formatearFecha(registro.fecha)} eliminado.",
                        error = null
                    )
                }
            } catch (excepcion: Exception) {
                _estado.update {
                    it.copy(
                        guardando = false,
                        error = "No se pudo eliminar el registro de peso."
                    )
                }
            }
        }
    }

    /**
     * @brief Formatea una fecha con el formato dd/MM/yyyy para mostrar en la UI.
     * @param fecha Fecha a formatear.
     * @return Cadena de texto formateada.
     */
    fun formatearFecha(fecha: LocalDate): String = fecha.format(formatoFecha)

    /**
     * @brief Mueve la fecha del control atrás o adelante sin pasar de
     * hoy: un control se anota el día que se tomó, nunca en el futuro.
     * @param dias Días a mover (negativo hacia atrás).
     */
    fun moverFecha(dias: Long) {
        _estado.update { estado ->
            val destino = estado.fechaSeleccionada.plusDays(dias)
            val hoy = LocalDate.now()
            estado.copy(
                fechaSeleccionada = if (destino.isAfter(hoy)) hoy else destino,
                mensajeGuardado = null,
                error = null
            )
        }
    }

    /** @brief Vuelve la fecha del control a hoy. */
    fun fechaHoy() {
        _estado.update {
            it.copy(
                fechaSeleccionada = LocalDate.now(),
                mensajeGuardado = null,
                error = null
            )
        }
    }

    /** @brief Verdadero si ya hay un registro de peso en la fecha elegida. */
    fun hayPesoEnFechaSeleccionada(): Boolean =
        _estado.value.historial.any { it.fecha == _estado.value.fechaSeleccionada }

    /** @brief Verdadero si ya hay un control de medidas en la fecha elegida. */
    fun hayMedidasEnFechaSeleccionada(): Boolean =
        _estado.value.historialMedidas.any {
            it.fecha == _estado.value.fechaSeleccionada
        }

    /** Actualiza un campo de medida corporal escrito por el usuario. */
    fun actualizarMedida(campo: String, valor: String) {
        _estado.update { estado ->
            when (campo) {
                "cintura" -> estado.copy(cinturaActual = valor, mensajeGuardado = null)
                "pecho" -> estado.copy(pechoActual = valor, mensajeGuardado = null)
                "brazo" -> estado.copy(brazoActual = valor, mensajeGuardado = null)
                "muslo" -> estado.copy(musloActual = valor, mensajeGuardado = null)
                "cadera" -> estado.copy(caderaActual = valor, mensajeGuardado = null)
                else -> estado
            }
        }
    }

    /**
     * Guarda el control de medidas en la fecha elegida con los campos
     * informados. Un único control por día: guardar otra vez ese día
     * lo corrige, no lo duplica. Nada se guarda a medias.
     */
    fun guardarMedidas() {
        val repo = repositorioMedidas ?: return
        val e = _estado.value
        if (e.guardando) return
        fun parse(texto: String): Double? =
            if (texto.isBlank()) null else leerDecimalControl(texto)
        val registro = RegistroMedidas(
            fecha = e.fechaSeleccionada,
            cinturaCm = parse(e.cinturaActual),
            pechoCm = parse(e.pechoActual),
            brazoCm = parse(e.brazoActual),
            musloCm = parse(e.musloActual),
            caderaCm = parse(e.caderaActual)
        )
        val textos = listOf(
            e.cinturaActual, e.pechoActual, e.brazoActual,
            e.musloActual, e.caderaActual
        )
        val valores = listOf(
            registro.cinturaCm, registro.pechoCm, registro.brazoCm,
            registro.musloCm, registro.caderaCm
        )
        if (textos.zip(valores).any { (texto, valor) ->
                texto.isNotBlank() && valor == null
            }
        ) {
            _estado.update {
                it.copy(error = "Alguna medida no es un número válido.")
            }
            return
        }
        val motivo = validarRegistroMedidas(registro)
        if (motivo != null) {
            _estado.update { it.copy(error = motivo) }
            return
        }
        val corregia = e.historialMedidas.any { it.fecha == registro.fecha }
        _estado.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            try {
                repo.guardar(registro)
                _estado.update {
                    it.copy(
                        cinturaActual = "", pechoActual = "", brazoActual = "",
                        musloActual = "", caderaActual = "",
                        guardando = false,
                        mensajeGuardado = if (corregia) {
                            "Medidas del ${formatearFecha(registro.fecha)} " +
                                "corregidas: sustituyen a las de ese día."
                        } else {
                            "Medidas del ${formatearFecha(registro.fecha)} " +
                                "guardadas."
                        },
                        error = null
                    )
                }
            } catch (excepcion: Exception) {
                _estado.update {
                    it.copy(
                        guardando = false,
                        error = "No se pudieron guardar las medidas."
                    )
                }
            }
        }
    }

    /** Elimina el control de medidas de una fecha. */
    fun eliminarMedidas(fecha: LocalDate) {
        val repo = repositorioMedidas ?: return
        if (_estado.value.guardando) return
        _estado.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            try {
                repo.eliminar(fecha)
                _estado.update {
                    it.copy(
                        guardando = false,
                        mensajeGuardado = "Medidas del " +
                            "${formatearFecha(fecha)} eliminadas.",
                        error = null
                    )
                }
            } catch (excepcion: Exception) {
                _estado.update {
                    it.copy(
                        guardando = false,
                        error = "No se pudieron eliminar las medidas."
                    )
                }
            }
        }
    }
}
