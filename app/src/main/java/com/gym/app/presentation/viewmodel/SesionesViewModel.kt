/**
 * @file SesionesViewModel.kt
 * @brief ViewModel de la pantalla de Sesiones (historial) de la aplicación GYM.
 * Observa las sesiones de la semana elegida (navegable hacia atrás, nunca a
 * semanas futuras), permite registrar una sesión manual, desplegar el detalle
 * real de una sesión (sus series por ejercicio) y eliminar una sesión del
 * historial con sus series.
 */
package com.gym.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.RangoSemanaSesiones
import com.gym.app.domain.model.SesionEntrenamiento
import com.gym.app.domain.model.instanteRegistroSesionManual
import com.gym.app.domain.model.referenciaFechaSesionManual
import com.gym.app.domain.model.validarRegistroSesionManual
import com.gym.app.domain.repository.RepositorioEjercicio
import com.gym.app.domain.repository.RepositorioSerieRealizada
import com.gym.app.domain.repository.RepositorioSesionEntrenamiento
import com.gym.app.domain.usecase.entrenamiento.DetalleSesion
import com.gym.app.domain.usecase.entrenamiento.EliminarSesionHistorialCasoUso
import com.gym.app.domain.usecase.entrenamiento.ObservarSesionesEntrenamientoCasoUso
import com.gym.app.domain.usecase.entrenamiento.ObtenerDetalleSesionCasoUso
import com.gym.app.domain.usecase.entrenamiento.RegistrarSesionEntrenamientoCasoUso
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * @data class EstadoSesiones
 * @brief Estado inmutable de la pantalla de Sesiones.
 * @property sesiones Sesiones de la semana observada, de la más reciente a la
 * más antigua (el último entreno, arriba, sin hacer scroll en el gimnasio).
 * @property inicioSemana Fecha de inicio (lunes) de la semana observada.
 * @property finSemana Fecha de fin (domingo) de la semana observada.
 * @property esSemanaActual True si se está viendo la semana actual.
 * @property registrando Indica si el registro de una sesión está en curso.
 * @property cargando Indica si los datos están en proceso de carga.
 * @property error Mensaje de error si alguna operación falló (null en caso normal).
 * @property mensajeGuardado Confirmación visible de la última acción guardada
 * (registro o borrado), o null si no hay nada que confirmar.
 * @property sesionExpandidaId Sesión cuyo detalle está desplegado, o null.
 * @property cargandoDetalle True mientras se leen las series del detalle.
 * @property detalle Detalle de la sesión expandida, o null si aún no cargó.
 * @property errorDetalle Error al cargar el detalle, visible dentro de la fila.
 * @property eliminandoId Sesión que se está eliminando (protege el doble toque).
 */
data class EstadoSesiones(
    val sesiones: List<SesionEntrenamiento> = emptyList(),
    val inicioSemana: LocalDate = RangoSemanaSesiones.inicioSemana(LocalDate.now()),
    val finSemana: LocalDate = RangoSemanaSesiones.finSemana(
        RangoSemanaSesiones.inicioSemana(LocalDate.now())
    ),
    val esSemanaActual: Boolean = true,
    val registrando: Boolean = false,
    val cargando: Boolean = true,
    val error: String? = null,
    val mensajeGuardado: String? = null,
    val sesionExpandidaId: String? = null,
    val cargandoDetalle: Boolean = false,
    val detalle: DetalleSesion? = null,
    val errorDetalle: String? = null,
    val eliminandoId: String? = null
) {
    /**
     * @brief Número de sesiones completadas en la semana observada.
     */
    val sesionesCompletadas: Int
        get() = sesiones.count { it.completo }
}

/**
 * @class SesionesViewModel
 * @brief Gestiona el estado de la pantalla de Sesiones (historial).
 *
 * Observa las [SesionEntrenamiento] de la semana elegida mediante
 * [ObservarSesionesEntrenamientoCasoUso], con navegación a semanas anteriores
 * y vuelta a la actual (nunca a una futura). El detalle de una sesión se lee
 * con [ObtenerDetalleSesionCasoUso] y el borrado con
 * [EliminarSesionHistorialCasoUso], que también borra sus series para que no
 * queden huérfanas. Todos los fallos se enseñan en el estado; ninguno se traga.
 *
 * Constructores según el patrón del proyecto: primario inyectable (fakes por
 * defecto para pruebas) y secundario que resuelve las dependencias desde el
 * [ContenedorDependencias], incluyendo el identificador del usuario autenticado
 * para asociar las sesiones al perfil correcto.
 */
class SesionesViewModel(
    private val repositorioSesionEntrenamiento: RepositorioSesionEntrenamiento,
    private val userId: String? = null,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
    repositorioSerieRealizada: RepositorioSerieRealizada? = null,
    repositorioEjercicio: RepositorioEjercicio? = null
) : ViewModel() {

    /** Caso de uso de observación de sesiones, sobre el repositorio inyectado. */
    private val observarSesionesEntrenamientoCasoUso =
        ObservarSesionesEntrenamientoCasoUso(repositorioSesionEntrenamiento)

    /** Caso de uso de registro de sesiones, sobre el repositorio inyectado. */
    private val registrarSesionEntrenamientoCasoUso =
        RegistrarSesionEntrenamientoCasoUso(repositorioSesionEntrenamiento, dispatcher)

    /** Caso de uso de detalle, o null si no hay repositorio de series. */
    private val obtenerDetalleSesionCasoUso = repositorioSerieRealizada?.let {
        ObtenerDetalleSesionCasoUso(it, repositorioEjercicio, dispatcher)
    }

    /** Caso de uso de borrado de una sesión del historial con sus series. */
    private val eliminarSesionHistorialCasoUso = EliminarSesionHistorialCasoUso(
        repositorioSesionEntrenamiento,
        repositorioSerieRealizada,
        dispatcher
    )

    /** Trabajo de observación de la semana actual en pantalla. */
    private var trabajoObservacion: Job? = null

    /**
     * @brief Constructor secundario que resuelve las dependencias reales desde
     * el [ContenedorDependencias] (inyección manual). El identificador de usuario
     * se obtiene de la sesión activa de Supabase; si no hay sesión, queda null.
     * @param contenedor Contenedor de dependencias de la aplicación.
     */
    constructor(contenedor: ContenedorDependencias) : this(
        repositorioSesionEntrenamiento = contenedor.repositorioSesionEntrenamiento,
        userId = contenedor.obtenerSesionActualCasoUso.ejecutar()?.user?.id,
        repositorioSerieRealizada = contenedor.repositorioSerieRealizada,
        repositorioEjercicio = contenedor.repositorioEjercicio
    )

    private val _estado = MutableStateFlow(EstadoSesiones())
    val estado: StateFlow<EstadoSesiones> = _estado.asStateFlow()

    init {
        iniciarObservacion()
    }

    /**
     * @brief Inicia (o reinicia) la observación reactiva de la semana en pantalla.
     *
     * Cancela la observación anterior para que una emisión de la semana vieja
     * no pise la nueva al navegar, y ordena de la sesión más reciente a la más
     * antigua. Un fallo de lectura se enseña; no deja «cargando» para siempre.
     */
    fun iniciarObservacion() {
        trabajoObservacion?.cancel()
        val semana = _estado.value.inicioSemana
        val (inicioEpoch, finEpoch) = RangoSemanaSesiones.limitesEpoch(
            semana,
            RangoSemanaSesiones.finSemana(semana)
        )
        trabajoObservacion = viewModelScope.launch {
            try {
                observarSesionesEntrenamientoCasoUso.ejecutar(inicioEpoch, finEpoch)
                    .collect { sesiones ->
                        _estado.update { actual ->
                            // Si el usuario ya navegó a otra semana, esta
                            // emisión es vieja y no debe pisar la nueva.
                            if (actual.inicioSemana != semana) {
                                actual
                            } else {
                                actual.copy(
                                    sesiones = sesiones.sortedByDescending { it.fecha },
                                    cargando = false
                                )
                            }
                        }
                    }
            } catch (excepcion: Exception) {
                if (excepcion is kotlinx.coroutines.CancellationException) {
                    throw excepcion
                }
                _estado.update {
                    it.copy(
                        cargando = false,
                        error = "No se pudieron cargar tus sesiones."
                    )
                }
            }
        }
    }

    /**
     * @brief Navega a la semana anterior del historial.
     */
    fun irSemanaAnterior() = cambiarSemana(-1)

    /**
     * @brief Navega a la semana siguiente, sin pasar de la semana actual.
     */
    fun irSemanaSiguiente() = cambiarSemana(1)

    /**
     * @brief Vuelve directamente a la semana actual.
     */
    fun irSemanaActual() {
        val actual = RangoSemanaSesiones.inicioSemana(LocalDate.now())
        if (_estado.value.inicioSemana == actual) return
        aplicarSemana(actual)
    }

    /**
     * @brief Desplaza la semana observada y reobserva su rango.
     * @param desplazamiento Semanas a mover (negativo = hacia atrás).
     */
    private fun cambiarSemana(desplazamiento: Long) {
        val destino = RangoSemanaSesiones.desplazarSemana(
            _estado.value.inicioSemana,
            desplazamiento
        )
        if (destino == _estado.value.inicioSemana) return
        aplicarSemana(destino)
    }

    /**
     * @brief Aplica una semana nueva: limpia detalle y avisos y reobserva.
     * @param lunes Lunes de la semana a mostrar.
     */
    private fun aplicarSemana(lunes: LocalDate) {
        _estado.update {
            it.copy(
                sesiones = emptyList(),
                inicioSemana = lunes,
                finSemana = RangoSemanaSesiones.finSemana(lunes),
                esSemanaActual = RangoSemanaSesiones.esSemanaActual(lunes),
                cargando = true,
                error = null,
                mensajeGuardado = null,
                sesionExpandidaId = null,
                detalle = null,
                errorDetalle = null,
                cargandoDetalle = false
            )
        }
        iniciarObservacion()
    }

    /**
     * @brief Despliega o repliega el detalle (series por ejercicio) de una sesión.
     *
     * Al desplegar se leen las series reales; si la lectura falla, el error se
     * enseña dentro de la fila y se puede reintentar tocando de nuevo. Sin
     * repositorio de series (pruebas antiguas) se explica en vez de fingir un
     * detalle vacío.
     *
     * @param sesionId Identificador de la sesión tocada.
     */
    fun alternarDetalle(sesionId: String) {
        if (_estado.value.sesionExpandidaId == sesionId &&
            _estado.value.errorDetalle == null
        ) {
            _estado.update {
                it.copy(sesionExpandidaId = null, detalle = null, cargandoDetalle = false)
            }
            return
        }
        val casoUso = obtenerDetalleSesionCasoUso
        if (casoUso == null) {
            _estado.update {
                it.copy(
                    sesionExpandidaId = sesionId,
                    detalle = null,
                    cargandoDetalle = false,
                    errorDetalle = "El detalle de series no está disponible ahora mismo."
                )
            }
            return
        }
        _estado.update {
            it.copy(
                sesionExpandidaId = sesionId,
                detalle = null,
                errorDetalle = null,
                cargandoDetalle = true
            )
        }
        viewModelScope.launch {
            casoUso.ejecutar(sesionId)
                .onSuccess { detalle ->
                    _estado.update { actual ->
                        if (actual.sesionExpandidaId != sesionId) {
                            actual
                        } else {
                            actual.copy(detalle = detalle, cargandoDetalle = false)
                        }
                    }
                }
                .onFailure {
                    _estado.update { actual ->
                        if (actual.sesionExpandidaId != sesionId) {
                            actual
                        } else {
                            actual.copy(
                                cargandoDetalle = false,
                                errorDetalle = "No se pudieron cargar las series " +
                                    "de esta sesión. Toca de nuevo para reintentar."
                            )
                        }
                    }
                }
        }
    }

    /**
     * @brief Elimina una sesión del historial junto con sus series.
     *
     * Protegido contra el doble toque mientras el borrado está en curso. Si
     * falla, la sesión sigue en la lista y el error se enseña arriba; si sale
     * bien, queda una confirmación visible con el nombre de la rutina.
     *
     * @param sesion Sesión a eliminar (para el mensaje de confirmación).
     */
    fun eliminarSesion(sesion: SesionEntrenamiento) {
        if (_estado.value.eliminandoId != null) return
        _estado.update {
            it.copy(eliminandoId = sesion.id, error = null, mensajeGuardado = null)
        }
        viewModelScope.launch {
            eliminarSesionHistorialCasoUso.ejecutar(sesion.id)
                .onSuccess {
                    _estado.update { actual ->
                        actual.copy(
                            eliminandoId = null,
                            sesionExpandidaId = if (
                                actual.sesionExpandidaId == sesion.id
                            ) {
                                null
                            } else {
                                actual.sesionExpandidaId
                            },
                            detalle = if (actual.sesionExpandidaId == sesion.id) {
                                null
                            } else {
                                actual.detalle
                            },
                            mensajeGuardado = "Sesión eliminada del historial: " +
                                "${sesion.nombreRutina}."
                        )
                    }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            eliminandoId = null,
                            error = excepcion.message
                                ?: "No se pudo eliminar la sesión."
                        )
                    }
                }
        }
    }

    /**
     * @brief Registra una sesión manual en el día elegido (hoy o pasado).
     *
     * Protegido contra el doble toque y validado antes de guardar: fecha
     * futura o cifras imposibles se rechazan enseñando el motivo, sin
     * guardar nada a medias. Al guardar se navega a la semana del día
     * elegido para que la sesión se vea donde ha caído, no parezca que se
     * ha perdido ni falsee la semana actual.
     *
     * @param nombreRutina Nombre de la rutina ejecutada.
     * @param serieRealizadas Series totales realizadas en la sesión.
     * @param duracionMinutos Duración de la sesión en minutos.
     * @param completo Indica si la sesión se finalizó por completo.
     * @param fecha Día del entreno (hoy por defecto, nunca futuro).
     */
    fun registrarSesion(
        nombreRutina: String,
        serieRealizadas: Int,
        duracionMinutos: Int,
        completo: Boolean,
        fecha: LocalDate = LocalDate.now()
    ) {
        if (_estado.value.registrando) return
        val hoy = LocalDate.now()
        val errorValidacion = validarRegistroSesionManual(
            serieRealizadas = serieRealizadas,
            duracionMinutos = duracionMinutos,
            fecha = fecha,
            hoy = hoy
        )
        if (errorValidacion != null) {
            _estado.update {
                it.copy(error = errorValidacion, mensajeGuardado = null)
            }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(registrando = true, error = null, mensajeGuardado = null) }
            val sesion = SesionEntrenamiento(
                id = UUID.randomUUID().toString(),
                // Si no hay sesión activa (modo desarrollo con fakes) se usa un
                // identificador genérico para no bloquear el registro.
                userId = userId ?: USUARIO_SIN_SESION,
                fecha = instanteRegistroSesionManual(
                    fecha = fecha,
                    hoy = hoy,
                    ahoraMillis = System.currentTimeMillis()
                ),
                nombreRutina = nombreRutina.trim().ifBlank { "Entreno manual" },
                serieRealizadas = serieRealizadas,
                duracionMinutos = duracionMinutos,
                completo = completo
            )
            registrarSesionEntrenamientoCasoUso.ejecutar(sesion)
                .onSuccess {
                    val semanaDestino = RangoSemanaSesiones.inicioSemana(fecha)
                    val mensaje = "Sesión registrada " +
                        "${referenciaFechaSesionManual(fecha, hoy)}: " +
                        "${sesion.nombreRutina} " +
                        "(${sesion.serieRealizadas} series · ${sesion.duracionMinutos} min)."
                    _estado.update {
                        it.copy(
                            registrando = false,
                            error = null,
                            mensajeGuardado = mensaje
                        )
                    }
                    if (_estado.value.inicioSemana != semanaDestino) {
                        aplicarSemana(semanaDestino)
                        _estado.update { it.copy(mensajeGuardado = mensaje) }
                    }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            registrando = false,
                            mensajeGuardado = null,
                            error = excepcion.message ?: "No se pudo registrar la sesión."
                        )
                    }
                }
        }
    }

    /**
     * @brief Descarta los avisos (error y confirmación) mostrados en la pantalla.
     */
    fun limpiarError() {
        _estado.update { it.copy(error = null, mensajeGuardado = null) }
    }

    companion object {
        /** Identificador genérico usado cuando no existe una sesión activa. */
        private const val USUARIO_SIN_SESION: String = "usuario_sin_sesion"
    }
}
