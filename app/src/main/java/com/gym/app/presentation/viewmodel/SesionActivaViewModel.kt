/**
 * @file SesionActivaViewModel.kt
 * @brief ViewModel de la sesión de entrenamiento en vivo de la aplicación GYM.
 * Gestiona el estado de la sesión activa: rutina cargada, ejercicios resueltos
 * a su máquina real, series registradas en vivo, cronómetro total de la sesión,
 * cronómetro de descanso con avisos y finalización con resumen estadístico.
 */
package com.gym.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.BorradorSesionActiva
import com.gym.app.domain.model.EjercicioConMaquina
import com.gym.app.domain.model.OpcionSustitucion
import com.gym.app.domain.model.Rutina
import com.gym.app.domain.model.SerieRealizada
import com.gym.app.domain.model.SustitucionSesionGuardada
import com.gym.app.domain.model.TipoSerie
import com.gym.app.domain.repository.RepositorioBorradorSesion
import com.gym.app.domain.repository.RepositorioEjercicio
import com.gym.app.domain.repository.RepositorioGimnasio
import com.gym.app.domain.repository.RepositorioSerieRealizada
import com.gym.app.domain.usecase.gimnasio.AprenderMapeoManualCasoUso
import com.gym.app.domain.usecase.gimnasio.SugerirSustitucionesCasoUso
import com.gym.app.domain.usecase.entrenamiento.CalcularCargaSugeridaCasoUso
import com.gym.app.domain.usecase.entrenamiento.CalcularResumenSesionCasoUso
import com.gym.app.domain.usecase.entrenamiento.EditarSerieCasoUso
import com.gym.app.domain.usecase.entrenamiento.EliminarSerieCasoUso
import com.gym.app.domain.usecase.entrenamiento.FinalizarSesionActivaCasoUso
import com.gym.app.domain.usecase.entrenamiento.ObtenerRutinaPorIdCasoUso
import com.gym.app.domain.usecase.entrenamiento.PrepararSesionActivaCasoUso
import com.gym.app.domain.usecase.entrenamiento.RegistrarSerieCasoUso
import com.gym.app.domain.usecase.entrenamiento.ResumenSesion
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * @data class EstadoSesionActiva
 * @brief Estado inmutable de la sesión de entrenamiento en vivo.
 *
 * @property rutina Rutina que se está ejecutando (null mientras carga o si falla).
 * @property ejercicios Ejercicios de la sesión resueltos con su máquina real.
 * @property series Series registradas en vivo durante la sesión (flujo reactivo).
 * @property sesionId Identificador único de la sesión activa (generado al iniciar).
 * @property segundosTranscurridos Cronómetro total de la sesión en segundos.
 * @property descansoRestante Segundos restantes del descanso (0 = sin descanso activo).
 * @property descansoTotal Duración configurada del descanso actual en segundos.
 * @property descansoActivo Indica si el cronómetro de descanso está corriendo.
 * @property descansoTerminado Indica si el descanso llegó a 0 (aviso sonoro/vibración).
 * @property ejercicioActualId Ejercicio sobre el que se registró la última serie.
 * @property cargando Indica si la sesión se está preparando.
 * @property finalizada Indica si la sesión se finalizó y se calculó el resumen.
 * @property resumen Resumen estadístico de la sesión (volumen, series y 1RM).
 * @property cargasSugeridas Carga sugerida por ejercicio para el diálogo de serie.
 * @property sustitucionParaEjercicioId Ejercicio para el que se están ofreciendo
 * sustituciones rápidas (máquina ocupada), o null si el diálogo está cerrado.
 * @property opcionesSustitucion Opciones calculadas para ese ejercicio.
 * @property consultandoSustituciones Indica si se están calculando las opciones.
 * @property guardandoSerie Indica si se está guardando, editando o borrando
 * una serie; mientras tanto los botones de serie no aceptan otro toque, para
 * que un doble toque en el gimnasio no duplique la serie.
 * @property finalizando Indica si se está cerrando la sesión; evita que un
 * doble toque en «Finalizar» la persista dos veces.
 * @property sesionReanudada Indica si la sesión se retomó de un entreno
 * sin terminar guardado en el móvil (la app se cerró a mitad).
 * @property error Mensaje de error si alguna operación falló (null en caso normal).
 */
data class EstadoSesionActiva(
    val rutina: Rutina? = null,
    val ejercicios: List<EjercicioConMaquina> = emptyList(),
    val series: List<SerieRealizada> = emptyList(),
    val sesionId: String? = null,
    val segundosTranscurridos: Long = 0L,
    val descansoRestante: Int = 0,
    val descansoTotal: Int = 0,
    val descansoActivo: Boolean = false,
    val descansoTerminado: Boolean = false,
    val ejercicioActualId: String? = null,
    val cargando: Boolean = true,
    val finalizada: Boolean = false,
    val resumen: ResumenSesion? = null,
    val cargasSugeridas: Map<String, Double> = emptyMap(),
    val sustitucionParaEjercicioId: String? = null,
    val opcionesSustitucion: List<OpcionSustitucion> = emptyList(),
    val consultandoSustituciones: Boolean = false,
    val guardandoSerie: Boolean = false,
    val finalizando: Boolean = false,
    val sesionReanudada: Boolean = false,
    val error: String? = null
) {

    /** Series efectivas completadas (el calentamiento no cuenta). */
    val seriesCompletadas: Int get() = series.count { !it.esCalentamiento }

    /** Número total de series planificadas (Σ series de los bloques de la rutina). */
    val seriesTotales: Int get() = ejercicios.sumOf { it.bloque.serie }

    /** Número de ejercicios que ya han completado todas sus series prescritas. */
    val ejerciciosCompletados: Int get() = ejercicios.count { ejercicio ->
        series.count {
            it.ejercicioId in ejercicio.idsParaSeries && !it.esCalentamiento
        } >= ejercicio.bloque.serie
    }

    /** Número total de ejercicios de la sesión. */
    val totalEjercicios: Int get() = ejercicios.size
}

/**
 * @class SesionActivaViewModel
 * @brief Gestiona el estado de la sesión de entrenamiento en vivo.
 *
 * # Responsabilidades
 * - **Iniciar sesión**: carga la rutina por id, prepara los ejercicios (resolviendo
 *   cada bloque a su máquina real), genera el id de sesión y arranca el cronómetro
 *   total junto con la observación reactiva de las series.
 * - **Registrar series**: persiste la serie con [RegistrarSerieCasoUso], arranca el
 *   descanso con el tiempo prescrito del bloque y mantiene las series en vivo vía
 *   [RepositorioSerieRealizada.observarPorSesion].
 * - **Editar y eliminar series**: delegan en sus casos de uso; el flujo reactivo
 *   actualiza la lista de series automáticamente.
 * - **Descanso**: cronómetro de cuenta atrás con saltar, ajustar (+/− segundos),
 *   pausar/reanudar y aviso cuando llega a cero (la interfaz reproduce el aviso).
 * - **Finalizar sesión**: persiste la sesión resumida con [FinalizarSesionActivaCasoUso],
 *   calcula el [ResumenSesion] y marca el estado como finalizado.
 *
 * Constructores según el patrón del proyecto: primario inyectable (casos de uso,
 * repositorio, identificador de usuario y dispatcher para pruebas) y secundario
 * que resuelve las dependencias reales desde el [ContenedorDependencias].
 *
 * @property obtenerRutinaPorIdCasoUso Consulta de la rutina por su identificador.
 * @property prepararSesionActivaCasoUso Preparación de los ejercicios de la sesión.
 * @property registrarSerieCasoUso Registro de una serie realizada.
 * @property editarSerieCasoUso Edición de la carga/reps de una serie.
 * @property eliminarSerieCasoUso Eliminación de una serie con renumeración.
 * @property finalizarSesionActivaCasoUso Finalización y persistencia de la sesión.
 * @property calcularCargaSugeridaCasoUso Consulta del último kg usado por ejercicio.
 * @property calcularResumenSesionCasoUso Cálculo del resumen estadístico final.
 * @property repositorioSerieRealizada Puerto para observar las series en vivo.
 * @property repositorioGimnasio Parque de máquinas para la sustitución rápida
 * (opcional; sin él no se ofrecen sustituciones).
 * @property repositorioEjercicio Catálogo de ejercicios para buscar similares.
 * @property sugerirSustitucionesCasoUso Cálculo de opciones de sustitución.
 * @property aprenderMapeoManualCasoUso Persiste la máquina elegida para que la
 * próxima sesión ya salga esa máquina en este gimnasio.
 * @property userId Identificador del usuario autenticado (null en modo desarrollo).
 * @property repositorioBorradorSesion Borrador local para retomar el entreno
 * si la app se cierra a mitad (opcional; sin él la sesión vive solo en memoria).
 * @property ahoraMs Reloj en epoch millis, inyectable para pruebas. Los
 * cronómetros se calculan desde marcas de tiempo, no contando ticks: con la
 * pantalla apagada o la app en segundo plano no se descuadran.
 * @property dispatcher Dispatcher para las operaciones suspendidas (por defecto IO).
 */
class SesionActivaViewModel(
    private val obtenerRutinaPorIdCasoUso: ObtenerRutinaPorIdCasoUso,
    private val prepararSesionActivaCasoUso: PrepararSesionActivaCasoUso,
    private val registrarSerieCasoUso: RegistrarSerieCasoUso,
    private val editarSerieCasoUso: EditarSerieCasoUso,
    private val eliminarSerieCasoUso: EliminarSerieCasoUso,
    private val finalizarSesionActivaCasoUso: FinalizarSesionActivaCasoUso,
    private val calcularCargaSugeridaCasoUso: CalcularCargaSugeridaCasoUso,
    private val calcularResumenSesionCasoUso: CalcularResumenSesionCasoUso,
    private val repositorioSerieRealizada: RepositorioSerieRealizada,
    private val repositorioGimnasio: RepositorioGimnasio? = null,
    private val repositorioEjercicio: RepositorioEjercicio? = null,
    private val sugerirSustitucionesCasoUso: SugerirSustitucionesCasoUso =
        SugerirSustitucionesCasoUso(),
    private val aprenderMapeoManualCasoUso: AprenderMapeoManualCasoUso? = null,
    private val escribirEntrenamientoSalud: (suspend (String, java.time.Instant, java.time.Instant) -> Boolean)? = null,
    private val userId: String? = null,
    private val repositorioBorradorSesion: RepositorioBorradorSesion? = null,
    private val ahoraMs: () -> Long = System::currentTimeMillis,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    /**
     * @brief Constructor secundario que resuelve las dependencias reales desde el
     * [ContenedorDependencias] (inyección manual). El identificador de usuario se
     * obtiene de la sesión activa de Supabase; si no hay sesión, queda `null` y se
     * usará el valor por defecto "usuario_sin_sesion" al finalizar.
     * @param contenedor Contenedor de dependencias de la aplicación.
     */
    constructor(contenedor: ContenedorDependencias) : this(
        obtenerRutinaPorIdCasoUso = contenedor.obtenerRutinaPorIdCasoUso,
        prepararSesionActivaCasoUso = contenedor.prepararSesionActivaCasoUso,
        registrarSerieCasoUso = contenedor.registrarSerieCasoUso,
        editarSerieCasoUso = contenedor.editarSerieCasoUso,
        eliminarSerieCasoUso = contenedor.eliminarSerieCasoUso,
        finalizarSesionActivaCasoUso = contenedor.finalizarSesionActivaCasoUso,
        calcularCargaSugeridaCasoUso = contenedor.calcularCargaSugeridaCasoUso,
        calcularResumenSesionCasoUso = contenedor.calcularResumenSesionCasoUso,
        repositorioSerieRealizada = contenedor.repositorioSerieRealizada,
        repositorioGimnasio = contenedor.repositorioGimnasio,
        repositorioEjercicio = contenedor.repositorioEjercicio,
        sugerirSustitucionesCasoUso = contenedor.sugerirSustitucionesCasoUso,
        aprenderMapeoManualCasoUso = contenedor.aprenderMapeoManualCasoUso,
        escribirEntrenamientoSalud = { titulo, inicio, fin ->
            contenedor.clienteHealthConnect.escribirEntrenamiento(titulo, inicio, fin)
        },
        userId = contenedor.obtenerSesionActualCasoUso.ejecutar()?.user?.id,
        repositorioBorradorSesion = contenedor.repositorioBorradorSesion
    )

    private val _estado = MutableStateFlow(EstadoSesionActiva())
    val estado: StateFlow<EstadoSesionActiva> = _estado.asStateFlow()

    /** Job del ticker del cronómetro total de la sesión. */
    private var tickerTotalJob: Job? = null

    /** Job del ticker de cuenta atrás del descanso. */
    private var tickerDescansoJob: Job? = null

    /** Job de observación reactiva de las series de la sesión. */
    private var jobObservacionSeries: Job? = null

    /** Indica si el inicio de la sesión ya está en curso (anti doble entrada). */
    private var iniciandoSesion: Boolean = false

    /**
     * Indica si la sesión ya se persistió al finalizar. Si el cálculo del
     * resumen falla después, reintentar solo recalcula el resumen: no se
     * vuelve a guardar la sesión ni a escribirla en Salud.
     */
    private var sesionPersistida: Boolean = false

    /**
     * Inicio virtual del cronómetro total en epoch millis. Al retomar un
     * entreno se recoloca para que el tiempo con la app cerrada no cuente.
     */
    private var inicioVirtualMs: Long? = null

    /** Fin del descanso en curso en epoch millis (null sin descanso corriendo). */
    private var finDescansoMs: Long? = null

    /** Borrador vigente de esta sesión, para ir actualizándolo en local. */
    private var borradorActual: BorradorSesionActiva? = null

    /**
     * @brief Inicia la sesión de entrenamiento en vivo para la rutina indicada.
     *
     * Carga la rutina, prepara los ejercicios (resolviendo cada bloque a su máquina
     * real), genera el id de sesión con UUID, arranca el cronómetro total, observa
     * las series de la sesión en vivo y calcula las cargas sugeridas por ejercicio.
     * Si la rutina no existe o la preparación falla, informa del error en el estado.
     *
     * @param rutinaId Identificador de la rutina a ejecutar.
     */
    fun iniciarSesion(rutinaId: String) {
        // Protección: si la sesión ya está en curso (o iniciándose) no se
        // reinicia; tras un error sí se puede reintentar.
        if (_estado.value.sesionId != null || iniciandoSesion) return
        iniciandoSesion = true
        _estado.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch(dispatcher) {
            val rutina = try {
                obtenerRutinaPorIdCasoUso.ejecutar(rutinaId)
            } catch (excepcion: Exception) {
                iniciandoSesion = false
                _estado.update {
                    it.copy(
                        cargando = false,
                        error = excepcion.message ?: MENSAJE_PREPARACION_FALLIDA
                    )
                }
                return@launch
            }
            if (rutina == null) {
                iniciandoSesion = false
                _estado.update {
                    it.copy(cargando = false, error = MENSAJE_RUTINA_NO_ENCONTRADA)
                }
                return@launch
            }
            // Borrador de un entreno sin terminar: si es de esta rutina se
            // retoma tal cual (mismo id de sesión, series y cronómetro);
            // si es de otra rutina con series, no se pisa en silencio.
            val borrador = leerBorradorValido()
            if (borrador != null && borrador.rutinaId != rutinaId) {
                val seriesPrevias = runCatching {
                    repositorioSerieRealizada
                        .observarPorSesion(borrador.sesionId).first().size
                }.getOrDefault(1)
                if (seriesPrevias > 0) {
                    iniciandoSesion = false
                    _estado.update {
                        it.copy(
                            cargando = false,
                            error = "Tienes un entreno sin terminar de " +
                                "\u00ab${borrador.nombreRutina}\u00bb con " +
                                "$seriesPrevias serie(s). Continúalo o " +
                                "descártalo desde Inicio antes de empezar otro."
                        )
                    }
                    return@launch
                }
                // Sin series no hay nada que proteger: se limpia y a empezar.
                runCatching { repositorioBorradorSesion?.limpiarBorrador() }
            }
            val borradorARetomar = borrador?.takeIf { it.rutinaId == rutinaId }

            val resultadoPreparacion =
                prepararSesionActivaCasoUso.ejecutar(rutina)
            if (resultadoPreparacion.isFailure) {
                iniciandoSesion = false
                _estado.update {
                    it.copy(
                        cargando = false,
                        error = resultadoPreparacion.exceptionOrNull()?.message
                            ?: MENSAJE_PREPARACION_FALLIDA
                    )
                }
                return@launch
            }
            val preparacion = resultadoPreparacion.getOrThrow()

            iniciandoSesion = false
            val ahora = ahoraMs()
            val sesionId: String
            val ejercicios: List<EjercicioConMaquina>
            var avisoBorrador: String? = null
            if (borradorARetomar != null) {
                sesionId = borradorARetomar.sesionId
                inicioVirtualMs = borradorARetomar.inicioVirtualAlRetomar(ahora)
                ejercicios = reaplicarSustituciones(
                    preparacion.ejercicios,
                    borradorARetomar.sustituciones
                )
                borradorActual = borradorARetomar.conActividad(
                    ahoraEpochMs = ahora,
                    segundosTranscurridos = borradorARetomar.segundosContados
                )
            } else {
                sesionId = UUID.randomUUID().toString()
                inicioVirtualMs = ahora
                ejercicios = preparacion.ejercicios
                borradorActual = BorradorSesionActiva(
                    rutinaId = rutina.id,
                    sesionId = sesionId,
                    nombreRutina = rutina.nombre,
                    inicioEpochMs = ahora,
                    ultimaActividadEpochMs = ahora
                )
            }
            // Guardar el hilo ya: si la app muere en el primer descanso,
            // el entreno se puede retomar. Si guardar falla se dice, pero
            // el entreno sigue: bloquearlo sería peor.
            borradorActual?.let { borradorVigente ->
                runCatching {
                    repositorioBorradorSesion?.guardarBorrador(borradorVigente)
                }.onFailure { avisoBorrador = MENSAJE_BORRADOR_NO_GUARDADO }
            }
            val ejercicioActual = borradorARetomar?.ejercicioActualId
                ?.takeIf { id ->
                    ejercicios.any { it.bloque.ejercicioId == id }
                }
            _estado.update {
                it.copy(
                    rutina = rutina,
                    ejercicios = ejercicios,
                    sesionId = sesionId,
                    segundosTranscurridos = borradorARetomar
                        ?.segundosContados ?: 0L,
                    ejercicioActualId = ejercicioActual,
                    sesionReanudada = borradorARetomar != null,
                    cargando = false,
                    error = avisoBorrador
                )
            }
            arrancarTickerTotal()
            observarSeriesDeLaSesion(sesionId)
            cargarCargasSugeridas()
        }
    }

    /**
     * @brief Registra una serie realizada en el ejercicio indicado.
     *
     * Delega en [RegistrarSerieCasoUso]; si el registro tiene éxito, arranca el
     * descanso con el tiempo prescrito del bloque de ese ejercicio y recuerda el
     * ejercicio actual para la barra inferior de descanso. El flujo reactivo de
     * series actualizará la lista en vivo al persistirse.
     *
     * @param ejercicioId Identificador del ejercicio ejecutado.
     * @param pesoKg Carga levantada en kilogramos (debe ser mayor que 0).
     * @param repeticiones Repeticiones ejecutadas (deben ser al menos 1).
     */
    fun registrarSerie(
        ejercicioId: String,
        pesoKg: Double,
        repeticiones: Int,
        tipo: TipoSerie = TipoSerie.EFECTIVA,
        rpe: Double? = null,
        alTerminar: (Boolean) -> Unit = {}
    ) {
        val sesionId = _estado.value.sesionId
        if (sesionId == null) {
            _estado.update { it.copy(error = MENSAJE_SIN_SESION) }
            alTerminar(false)
            return
        }
        // Doble toque con la mano sudada: la segunda pulsación no duplica.
        if (_estado.value.guardandoSerie || _estado.value.finalizando) return
        _estado.update { it.copy(guardandoSerie = true) }
        viewModelScope.launch(dispatcher) {
            val resultado = registrarSerieCasoUso.ejecutar(
                sesionId, ejercicioId, pesoKg, repeticiones, tipo, rpe
            )
            resultado.onSuccess {
                val bloque = _estado.value.ejercicios
                    .firstOrNull { it.bloque.ejercicioId == ejercicioId }
                    ?.bloque
                // El calentamiento no arranca el descanso largo: a seguir
                // aproximando; el descanso prescrito es para las efectivas.
                val descansoSegundos = if (tipo == TipoSerie.CALENTAMIENTO) {
                    0
                } else {
                    bloque?.descansoSegundos ?: 0
                }
                if (descansoSegundos <= 0) {
                    // Calentamiento: se cancela cualquier descanso previo
                    // para que no resucite el aviso al terminar.
                    tickerDescansoJob?.cancel()
                    finDescansoMs = null
                } else {
                    // Fin por marca de tiempo: apagar la pantalla o salir
                    // de la app no descuadra la cuenta atrás.
                    finDescansoMs = ahoraMs() + descansoSegundos * 1_000L
                }
                // El borrador se actualiza con cada serie: es el momento
                // en que el entreno ya vale algo si la app se cierra.
                val avisoBorrador = actualizarBorrador(
                    ejercicioActualId = ejercicioId
                )
                _estado.update {
                    it.copy(
                        descansoActivo = descansoSegundos > 0,
                        descansoRestante = descansoSegundos,
                        descansoTotal = descansoSegundos,
                        descansoTerminado = false,
                        ejercicioActualId = ejercicioId,
                        guardandoSerie = false,
                        error = avisoBorrador
                    )
                }
                if (descansoSegundos > 0) {
                    arrancarTickerDescanso()
                }
                alTerminar(true)
            }.onFailure { excepcion ->
                _estado.update {
                    it.copy(
                        guardandoSerie = false,
                        error = excepcion.message ?: MENSAJE_REGISTRO_FALLIDO
                    )
                }
                alTerminar(false)
            }
        }
    }

    /**
     * @brief Edita la carga y las repeticiones de una serie ya registrada.
     * Delega en [EditarSerieCasoUso]; el flujo reactivo actualiza la lista en vivo.
     * @param serieId Identificador de la serie a editar.
     * @param pesoKg Nueva carga en kilogramos.
     * @param repeticiones Nuevas repeticiones.
     */
    fun editarSerie(
        serieId: String,
        pesoKg: Double,
        repeticiones: Int,
        tipo: TipoSerie? = null,
        rpe: Double? = null,
        limpiarRpe: Boolean = false,
        alTerminar: (Boolean) -> Unit = {}
    ) {
        if (_estado.value.guardandoSerie || _estado.value.finalizando) return
        _estado.update { it.copy(guardandoSerie = true) }
        viewModelScope.launch(dispatcher) {
            editarSerieCasoUso.ejecutar(serieId, pesoKg, repeticiones, tipo, rpe, limpiarRpe)
                .onSuccess {
                    _estado.update { it.copy(guardandoSerie = false, error = null) }
                    alTerminar(true)
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            guardandoSerie = false,
                            error = excepcion.message ?: MENSAJE_EDICION_FALLIDA
                        )
                    }
                    alTerminar(false)
                }
        }
    }

    /**
     * @brief Repite la última serie efectiva del ejercicio con un toque:
     * mismo peso, repeticiones y RPE, arrancando el descanso prescrito.
     * Es lo que se hace en el gimnasio real entre serie y serie.
     * @param ejercicioId Ejercicio cuya última serie se repite.
     */
    fun repetirUltimaSerie(ejercicioId: String) {
        val ejercicio = _estado.value.ejercicios
            .firstOrNull { it.bloque.ejercicioId == ejercicioId }
        val ultima = _estado.value.series
            .filter {
                !it.esCalentamiento &&
                    (it.ejercicioId == ejercicioId ||
                        (ejercicio != null && it.ejercicioId in ejercicio.idsParaSeries))
            }
            .maxByOrNull { it.fecha }
        if (ultima == null) {
            _estado.update { it.copy(error = MENSAJE_SIN_SERIE_QUE_REPETIR) }
            return
        }
        registrarSerie(ejercicioId, ultima.pesoKg, ultima.repeticiones, TipoSerie.EFECTIVA, ultima.rpe)
    }

    /**
     * @brief Elimina una serie registrada y renumera las restantes de la sesión.
     * Delega en [EliminarSerieCasoUso]; el flujo reactivo actualiza la lista en vivo.
     * @param serieId Identificador de la serie a eliminar.
     */
    fun eliminarSerie(serieId: String, alTerminar: (Boolean) -> Unit = {}) {
        if (_estado.value.guardandoSerie || _estado.value.finalizando) return
        _estado.update { it.copy(guardandoSerie = true) }
        viewModelScope.launch(dispatcher) {
            eliminarSerieCasoUso.ejecutar(serieId)
                .onSuccess {
                    _estado.update { it.copy(guardandoSerie = false, error = null) }
                    alTerminar(true)
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            guardandoSerie = false,
                            error = excepcion.message ?: MENSAJE_ELIMINACION_FALLIDA
                        )
                    }
                    alTerminar(false)
                }
        }
    }

    /**
     * @brief Salta el descanso actual: detiene el ticker y limpia el descanso.
     */
    fun saltarDescanso() {
        tickerDescansoJob?.cancel()
        finDescansoMs = null
        _estado.update {
            it.copy(
                descansoActivo = false,
                descansoRestante = 0,
                descansoTerminado = false
            )
        }
    }

    /**
     * @brief Ajusta el descanso en el delta indicado (positivo añade tiempo,
     * negativo lo resta), sin permitir valores negativos. Afecta tanto al tiempo
     * restante como a la duración total configurada.
     * @param deltaSegundos Variación en segundos (+15, −15, ...).
     */
    fun ajustarDescanso(deltaSegundos: Int) {
        val actual = _estado.value
        // Sin descanso en curso no se crea uno fantasma con +15 s.
        if (actual.descansoRestante <= 0 && !actual.descansoTerminado) return
        if (actual.descansoTerminado) {
            // Tras el aviso, +15 s revive el descanso y lo pone a correr;
            // restar no hace nada (ya está a cero).
            if (deltaSegundos <= 0) return
            finDescansoMs = ahoraMs() + deltaSegundos * 1_000L
            _estado.update {
                it.copy(
                    descansoRestante = deltaSegundos,
                    descansoTotal = deltaSegundos,
                    descansoActivo = true,
                    descansoTerminado = false
                )
            }
            arrancarTickerDescanso()
            return
        }
        // Corriendo, se mueve el fin; en pausa, el restante guardado.
        val restante = if (actual.descansoActivo && finDescansoMs != null) {
            finDescansoMs = finDescansoMs!! + deltaSegundos * 1_000L
            restanteDescansoAhora()
        } else {
            (actual.descansoRestante + deltaSegundos).coerceAtLeast(0)
        }
        if (restante <= 0) {
            // Restar hasta cero termina el descanso con su aviso, en vez de
            // dejar la barra muerta o hacerla desaparecer sin decir nada.
            tickerDescansoJob?.cancel()
            finDescansoMs = null
            _estado.update {
                it.copy(
                    descansoRestante = 0,
                    descansoActivo = false,
                    descansoTerminado = true
                )
            }
            return
        }
        _estado.update {
            it.copy(
                descansoRestante = restante,
                descansoTotal = (it.descansoTotal + deltaSegundos)
                    .coerceAtLeast(restante)
            )
        }
    }

    /**
     * @brief Pausa o reanuda el cronómetro de descanso según su estado actual:
     * - Si está corriendo y queda tiempo, lo pausa (detiene el ticker).
     * - Si está pausado y queda tiempo, lo reanuda (relanza el ticker).
     * - Si no queda tiempo, no hace nada.
     */
    fun pausarReanudarDescanso() {
        val estadoActual = _estado.value
        if (estadoActual.descansoRestante <= 0 && finDescansoMs == null) return
        if (estadoActual.descansoActivo) {
            // Se congela el restante real según la marca de tiempo.
            val restante = restanteDescansoAhora()
            tickerDescansoJob?.cancel()
            finDescansoMs = null
            _estado.update {
                it.copy(descansoActivo = false, descansoRestante = restante)
            }
        } else {
            if (estadoActual.descansoRestante <= 0) return
            finDescansoMs = ahoraMs() +
                estadoActual.descansoRestante * 1_000L
            _estado.update { it.copy(descansoActivo = true) }
            arrancarTickerDescanso()
        }
    }

    /**
     * @brief Marca el aviso de descanso terminado como visto. Lo invoca la interfaz
     * tras reproducir el aviso sonoro y la vibración para poder ocultarlo.
     */
    fun marcarDescansoVisto() {
        _estado.update { it.copy(descansoTerminado = false) }
    }


    /**
     * @brief Pide las sustituciones rápidas para un ejercicio cuya máquina está
     * ocupada o no existe en el gimnasio: misma máquina de otra marca libre o
     * ejercicios similares con el mismo músculo, sin tocar la sesión ni el
     * descanso en curso.
     * @param ejercicioId Ejercicio (bloque) a sustituir.
     */
    fun pedirSustituciones(ejercicioId: String) {
        val objetivo = _estado.value.ejercicios
            .firstOrNull { it.bloque.ejercicioId == ejercicioId } ?: return
        val repoGimnasio = repositorioGimnasio
        val repoEjercicio = repositorioEjercicio
        if (repoGimnasio == null || repoEjercicio == null) {
            _estado.update { it.copy(error = MENSAJE_SIN_GIMNASIO) }
            return
        }
        _estado.update {
            it.copy(
                sustitucionParaEjercicioId = ejercicioId,
                opcionesSustitucion = emptyList(),
                consultandoSustituciones = true,
                error = null
            )
        }
        viewModelScope.launch(dispatcher) {
            runCatching {
                val maquinas = repoGimnasio.observarGimnasio().first()?.maquinas.orEmpty()
                val catalogo = repoEjercicio.observarEjercicios().first()
                sugerirSustitucionesCasoUso.ejecutar(
                    ejercicioActual = objetivo.ejercicio,
                    maquinaActual = objetivo.maquina,
                    maquinasGimnasio = maquinas,
                    catalogoEjercicios = catalogo,
                    ejerciciosEnSesionIds = _estado.value.ejercicios
                        .map { it.bloque.ejercicioId }.toSet()
                )
            }.onSuccess { opciones ->
                _estado.update {
                    it.copy(opcionesSustitucion = opciones, consultandoSustituciones = false)
                }
            }.onFailure { excepcion ->
                _estado.update {
                    it.copy(
                        consultandoSustituciones = false,
                        error = excepcion.message ?: MENSAJE_SUSTITUCION_FALLIDA
                    )
                }
            }
        }
    }

    /** @brief Cierra el diálogo de sustitución sin cambiar nada. */
    fun cerrarSustituciones() {
        _estado.update {
            it.copy(
                sustitucionParaEjercicioId = null,
                opcionesSustitucion = emptyList(),
                consultandoSustituciones = false
            )
        }
    }

    /**
     * @brief Aplica la opción elegida con un toque, sin perder nada:
     * - Misma máquina de otra marca: solo cambia la máquina del bloque y el
     *   mapeo ejercicio → máquina se aprende para este gimnasio, así la
     *   próxima sesión ya sale esa máquina.
     * - Ejercicio similar: el bloque pasa al ejercicio sustituto conservando
     *   series, repeticiones, peso orientativo y descanso prescritos; las
     *   series ya registradas quedan en el historial con su ejercicio real y
     *   siguen contando para el progreso del bloque.
     * El cronómetro de descanso en curso no se toca en ningún caso.
     * @param opcion Opción elegida por el usuario.
     */
    fun aplicarSustitucion(opcion: OpcionSustitucion) {
        val ejercicioId = _estado.value.sustitucionParaEjercicioId ?: return
        val objetivo = _estado.value.ejercicios
            .firstOrNull { it.bloque.ejercicioId == ejercicioId } ?: return

        val actualizado = when (opcion) {
            is OpcionSustitucion.MismaMaquinaOtraMarca ->
                objetivo.copy(maquina = opcion.maquina)

            is OpcionSustitucion.EjercicioSimilar -> objetivo.copy(
                bloque = objetivo.bloque.copy(ejercicioId = opcion.ejercicio.id),
                ejercicio = opcion.ejercicio,
                maquina = opcion.maquina,
                ejercicioOriginalId = objetivo.ejercicioOriginalId ?: objetivo.bloque.ejercicioId,
                nombreOriginal = objetivo.nombreOriginal ?: objetivo.ejercicio.nombre
            )
        }

        _estado.update { estado ->
            estado.copy(
                ejercicios = estado.ejercicios.map {
                    if (it.bloque.ejercicioId == ejercicioId) actualizado else it
                },
                ejercicioActualId = if (estado.ejercicioActualId == ejercicioId) {
                    actualizado.bloque.ejercicioId
                } else {
                    estado.ejercicioActualId
                },
                sustitucionParaEjercicioId = null,
                opcionesSustitucion = emptyList(),
                consultandoSustituciones = false,
                error = null
            )
        }

        // Aprender el mapeo solo cuando el ejercicio no cambia: si se cambia
        // de ejercicio por estar ocupada hoy, mañana la máquina original
        // puede estar libre y no debe quedar tapada por el sustituto.
        if (opcion is OpcionSustitucion.MismaMaquinaOtraMarca) {
            viewModelScope.launch(dispatcher) {
                // La sustitución ya está aplicada en pantalla; si aprenderla
                // para la próxima sesión falla, se dice en vez de callarlo.
                aprenderMapeoManualCasoUso?.ejecutar(
                    nombreEjercicio = objetivo.ejercicio.nombre,
                    maquinaId = opcion.maquina.id
                )?.onFailure {
                    _estado.update { estado ->
                        estado.copy(error = MENSAJE_APRENDIZAJE_FALLIDO)
                    }
                }
            }
        }
        if (opcion is OpcionSustitucion.EjercicioSimilar) {
            cargarCargaSugeridaDe(opcion.ejercicio.id, actualizado.bloque.pesoKg)
        }
        // La sustitución también va al borrador: si la app se cierra, al
        // retomar el bloque sigue siendo el sustituto y sus series cuentan.
        viewModelScope.launch(dispatcher) {
            val aviso = actualizarBorrador(
                ejercicioActualId = _estado.value.ejercicioActualId,
                sustituciones = _estado.value.ejercicios.mapNotNull { ejercicio ->
                    ejercicio.ejercicioOriginalId?.let { originalId ->
                        SustitucionSesionGuardada(
                            ejercicioOriginalId = originalId,
                            ejercicioSustitutoId = ejercicio.bloque.ejercicioId,
                            maquinaId = ejercicio.maquina?.id
                        )
                    }
                }
            )
            if (aviso != null) {
                _estado.update { it.copy(error = aviso) }
            }
        }
    }

    /** Carga la carga sugerida de un ejercicio sustituto desde su historial. */
    private fun cargarCargaSugeridaDe(ejercicioId: String, pesoBloque: Double?) {
        viewModelScope.launch(dispatcher) {
            val sugerida = runCatching {
                calcularCargaSugeridaCasoUso.ejecutar(ejercicioId)
            }.getOrNull() ?: pesoBloque ?: CARGA_SUGERIDA_DEFECTO
            _estado.update {
                it.copy(cargasSugeridas = it.cargasSugeridas + (ejercicioId to sugerida))
            }
        }
    }

    /**
     * @brief Finaliza la sesión activa.
     *
     * Calcula la duración en minutos a partir del cronómetro total (mínimo 1 minuto
     * si la sesión duró más de 0 segundos), persiste la sesión resumida con
     * [FinalizarSesionActivaCasoUso], calcula el [ResumenSesion] con
     * [CalcularResumenSesionCasoUso] y marca el estado como finalizado. Los
     * cronómetros se cancelan al finalizar.
     */
    fun finalizarSesion() {
        val estadoActual = _estado.value
        // Doble toque en «Finalizar»: la segunda pulsación no repite nada.
        if (estadoActual.finalizada || estadoActual.finalizando) return
        val sesionId = estadoActual.sesionId
        val rutina = estadoActual.rutina
        if (sesionId == null || rutina == null) {
            _estado.update { it.copy(error = MENSAJE_SIN_SESION) }
            return
        }
        if (estadoActual.ejercicios.isEmpty()) {
            _estado.update { it.copy(error = MENSAJE_SIN_EJERCICIOS) }
            return
        }
        // Por marca de tiempo, no por el último tick: con la pantalla
        // apagada el ticker puede llevar rato sin despertar.
        val segundos = maxOf(
            estadoActual.segundosTranscurridos,
            segundosTranscurridosAhora()
        )
        val duracionMinutos: Int = if (segundos > 0) {
            (segundos / SEGUNDOS_POR_MINUTO).coerceAtLeast(1L).toInt()
        } else {
            0
        }
        _estado.update {
            it.copy(
                finalizando = true,
                segundosTranscurridos = segundos,
                error = null
            )
        }
        viewModelScope.launch(dispatcher) {
            // Si un intento anterior ya guardó la sesión y solo falló el
            // resumen, se recalcula el resumen sin guardar otra vez.
            if (!sesionPersistida) {
                val guardado = finalizarSesionActivaCasoUso.ejecutar(
                    sesionId = sesionId,
                    nombreRutina = rutina.nombre,
                    userId = userId ?: USUARIO_SIN_SESION,
                    duracionMinutos = duracionMinutos
                )
                if (guardado.isFailure) {
                    _estado.update {
                        it.copy(
                            finalizando = false,
                            error = guardado.exceptionOrNull()?.message
                                ?: MENSAJE_FINALIZACION_FALLIDA
                        )
                    }
                    return@launch
                }
                sesionPersistida = true
                // El entreno ya está en el historial: el borrador sobra.
                // Si limpiarlo fallara, el aviso de Inicio ofrecería
                // continuarlo y finalizar otra vez guardaría la misma
                // sesión con el mismo id, sin duplicar el historial.
                runCatching { repositorioBorradorSesion?.limpiarBorrador() }
                    .onSuccess { borradorActual = null }
                // Escribe la sesión en Health Connect si hay permiso. Nunca
                // bloquea ni rompe el guardado local, que ya está hecho.
                if (segundos > 0) {
                    val fin = java.time.Instant.now()
                    runCatching {
                        escribirEntrenamientoSalud?.invoke(
                            rutina.nombre,
                            fin.minusSeconds(segundos),
                            fin
                        )
                    }
                }
            }
            calcularResumenSesionCasoUso.ejecutar(sesionId)
                .onSuccess { resumen ->
                    tickerTotalJob?.cancel()
                    tickerDescansoJob?.cancel()
                    _estado.update {
                        it.copy(
                            finalizada = true,
                            finalizando = false,
                            resumen = resumen,
                            error = null
                        )
                    }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            finalizando = false,
                            error = (excepcion.message ?: MENSAJE_RESUMEN_FALLIDO) +
                                " La sesión ya quedó guardada: pulsa Finalizar " +
                                "otra vez para ver el resumen."
                        )
                    }
                }
        }
    }

    /**
     * @brief Devuelve la carga sugerida (en kg) para el diálogo de registro de serie
     * de un ejercicio: el último peso usado si ya se calculó, el peso del bloque de
     * la rutina si está definido o un valor por defecto (20 kg) en caso contrario.
     * @param ejercicioId Identificador del ejercicio.
     * @return Carga sugerida en kilogramos.
     */
    fun cargaSugeridaDe(ejercicioId: String): Double? {
        val estadoActual = _estado.value
        return estadoActual.cargasSugeridas[ejercicioId]
            ?: estadoActual.ejercicios
                .firstOrNull { it.bloque.ejercicioId == ejercicioId }
                ?.bloque?.pesoKg
            ?: CARGA_SUGERIDA_DEFECTO
    }

    /**
     * @brief Descarta el mensaje de error mostrado en la pantalla.
     */
    fun limpiarError() {
        _estado.update { it.copy(error = null) }
    }

    /**
     * @brief Cancela los cronómetros y la observación de series al destruirse el
     * ViewModel, evitando fugas de corrutinas.
     */
    override fun onCleared() {
        tickerTotalJob?.cancel()
        tickerDescansoJob?.cancel()
        jobObservacionSeries?.cancel()
        super.onCleared()
    }

    /**
     * @brief Arranca el ticker del cronómetro total de la sesión: una corrutina que
     * incrementa [EstadoSesionActiva.segundosTranscurridos] cada segundo.
     *
     * Se lanza sobre el [dispatcher] inyectado (por defecto IO) en lugar de sobre
     * Main: el ticker solo actualiza un [StateFlow] (seguro entre hilos) y, en
     * pruebas, esa elección evita que el cronómetro quede enlazado al scheduler
     * virtual de `runTest` (que avanzaría el tiempo de forma indefinida).
     */
    private fun arrancarTickerTotal() {
        tickerTotalJob?.cancel()
        tickerTotalJob = viewModelScope.launch(dispatcher) {
            while (isActive) {
                delay(TICKER_INTERVALO_MS)
                // Desde la marca de inicio: si el sistema durmió la app
                // con la pantalla apagada, al despertar el cronómetro
                // marca el tiempo real, no los ticks que le faltaron.
                val segundos = segundosTranscurridosAhora()
                _estado.update { it.copy(segundosTranscurridos = segundos) }
            }
        }
    }

    /** Segundos del cronómetro total según la marca de inicio virtual. */
    private fun segundosTranscurridosAhora(): Long {
        val inicio = inicioVirtualMs ?: return _estado.value.segundosTranscurridos
        return ((ahoraMs() - inicio) / 1_000L).coerceAtLeast(0L)
    }

    /** Segundos de descanso que quedan según su marca de fin. */
    private fun restanteDescansoAhora(): Int {
        val fin = finDescansoMs ?: return _estado.value.descansoRestante
        val millis = fin - ahoraMs()
        if (millis <= 0L) return 0
        // Techo: quedan 59,2 s y se enseñan 60, como en cualquier cuenta atrás.
        return ((millis + 999L) / 1_000L).toInt()
    }

    /**
     * Lee el borrador guardado si es válido. Un borrador roto se limpia y
     * se trata como ausente: nunca debe bloquear empezar un entreno.
     */
    private suspend fun leerBorradorValido(): BorradorSesionActiva? {
        val repo = repositorioBorradorSesion ?: return null
        val borrador = runCatching { repo.leerBorrador() }.getOrNull()
            ?: return null
        if (!borrador.esValido) {
            runCatching { repo.limpiarBorrador() }
            return null
        }
        return borrador
    }

    /**
     * Actualiza el borrador en local con la actividad de ahora. Devuelve
     * el aviso a enseñar si no se pudo guardar, o null si todo fue bien
     * (o si no hay borrador que actualizar).
     */
    private suspend fun actualizarBorrador(
        ejercicioActualId: String? = null,
        sustituciones: List<SustitucionSesionGuardada>? = null
    ): String? {
        val repo = repositorioBorradorSesion ?: return null
        val borrador = borradorActual ?: return null
        val actualizado = borrador.conActividad(
            ahoraEpochMs = ahoraMs(),
            segundosTranscurridos = segundosTranscurridosAhora(),
            ejercicioActualId = ejercicioActualId,
            sustituciones = sustituciones
        )
        return runCatching { repo.guardarBorrador(actualizado) }
            .onSuccess { borradorActual = actualizado }
            .exceptionOrNull()
            ?.let { MENSAJE_BORRADOR_NO_GUARDADO }
    }

    /**
     * Reaplica sobre la preparación fresca las sustituciones guardadas en
     * el borrador, buscando el ejercicio sustituto en el catálogo y su
     * máquina en el parque. Lo que ya no exista se queda como estaba: las
     * series siguen guardadas y visibles en el historial de la sesión.
     */
    private suspend fun reaplicarSustituciones(
        ejercicios: List<EjercicioConMaquina>,
        guardadas: List<SustitucionSesionGuardada>
    ): List<EjercicioConMaquina> {
        if (guardadas.isEmpty()) return ejercicios
        val repoEjercicio = repositorioEjercicio ?: return ejercicios
        val catalogo = runCatching {
            repoEjercicio.observarEjercicios().first()
        }.getOrNull() ?: return ejercicios
        val maquinas = repositorioGimnasio?.let { repo ->
            runCatching {
                repo.observarGimnasio().first()?.maquinas.orEmpty()
            }.getOrNull()
        }.orEmpty()
        return ejercicios.map { ejercicio ->
            val guardada = guardadas.firstOrNull {
                it.ejercicioOriginalId == ejercicio.bloque.ejercicioId
            } ?: return@map ejercicio
            val sustituto = catalogo.firstOrNull {
                it.id == guardada.ejercicioSustitutoId
            } ?: return@map ejercicio
            ejercicio.copy(
                bloque = ejercicio.bloque.copy(
                    ejercicioId = sustituto.id
                ),
                ejercicio = sustituto,
                maquina = maquinas.firstOrNull { it.id == guardada.maquinaId },
                ejercicioOriginalId = ejercicio.bloque.ejercicioId,
                nombreOriginal = ejercicio.ejercicio.nombre
            )
        }
    }

    /**
     * @brief Arranca el ticker de cuenta atrás del descanso: decrementa
     * [EstadoSesionActiva.descansoRestante] cada segundo. Al llegar a 0 detiene el
     * cronómetro y marca [EstadoSesionActiva.descansoTerminado] para que la interfaz
     * reproduzca el aviso sonoro y la vibración.
     *
     * Al igual que el ticker total, se lanza sobre el [dispatcher] inyectado para
     * mantener los cronómetros desacoplados del scheduler de pruebas.
     */
    private fun arrancarTickerDescanso() {
        tickerDescansoJob?.cancel()
        tickerDescansoJob = viewModelScope.launch(dispatcher) {
            while (isActive) {
                delay(TICKER_INTERVALO_MS)
                val estadoActual = _estado.value
                if (!estadoActual.descansoActivo) break
                // Desde la marca de fin: pantalla apagada o app en segundo
                // plano no alargan el descanso contando ticks perdidos.
                val restante = restanteDescansoAhora()
                if (restante <= 0) {
                    finDescansoMs = null
                    _estado.update {
                        it.copy(
                            descansoRestante = 0,
                            descansoActivo = false,
                            descansoTerminado = true
                        )
                    }
                    break
                }
                _estado.update { it.copy(descansoRestante = restante) }
            }
        }
    }

    /**
     * @brief Observa las series de la sesión en vivo mediante el flujo reactivo del
     * repositorio. Cada emisión actualiza [EstadoSesionActiva.series].
     * @param sesionId Identificador de la sesión activa.
     */
    private fun observarSeriesDeLaSesion(sesionId: String) {
        jobObservacionSeries?.cancel()
        jobObservacionSeries = viewModelScope.launch(dispatcher) {
            try {
                repositorioSerieRealizada.observarPorSesion(sesionId).collect { series ->
                    _estado.update { it.copy(series = series) }
                }
            } catch (excepcion: Exception) {
                // Sin esto, un fallo de lectura tumbaba la corrutina en
                // silencio y las series dejaban de verse sin explicación.
                _estado.update {
                    it.copy(error = MENSAJE_LECTURA_SERIES_FALLIDA)
                }
            }
        }
    }

    /**
     * @brief Calcula y almacena la carga sugerida de cada ejercicio de la sesión
     * consultando el historial de series anteriores. Si no hay historial (o la
     * consulta falla), se usa el peso del bloque de la rutina o el valor por defecto.
     */
    private fun cargarCargasSugeridas() {
        viewModelScope.launch(dispatcher) {
            val cargas = _estado.value.ejercicios.associate { ejercicio ->
                val sugerida = runCatching {
                    calcularCargaSugeridaCasoUso.ejecutar(ejercicio.bloque.ejercicioId)
                }.getOrNull() ?: ejercicio.bloque.pesoKg ?: CARGA_SUGERIDA_DEFECTO
                ejercicio.bloque.ejercicioId to sugerida
            }
            _estado.update { it.copy(cargasSugeridas = cargas) }
        }
    }

    companion object {
        /** Intervalo del ticker de los cronómetros en milisegundos (1 segundo). */
        private const val TICKER_INTERVALO_MS: Long = 1_000L

        /** Segundos que tiene un minuto (para calcular la duración al finalizar). */
        private const val SEGUNDOS_POR_MINUTO: Long = 60L

        /** Carga sugerida por defecto cuando no hay historial ni peso en el bloque. */
        private const val CARGA_SUGERIDA_DEFECTO: Double = 20.0

        /** Identificador genérico usado cuando no existe una sesión de usuario activa. */
        private const val USUARIO_SIN_SESION: String = "usuario_sin_sesion"

        /** Mensaje de error cuando la rutina solicitada no existe. */
        private const val MENSAJE_RUTINA_NO_ENCONTRADA: String =
            "No se encontró la rutina solicitada."

        /** Mensaje de error cuando la preparación de la sesión falla. */
        private const val MENSAJE_PREPARACION_FALLIDA: String =
            "No se pudo preparar la sesión de entrenamiento."

        /** Mensaje de error cuando se opera sin una sesión activa. */
        private const val MENSAJE_SIN_SESION: String =
            "No hay una sesión activa en este momento."

        /** Mensaje de error cuando el registro de una serie falla. */
        private const val MENSAJE_REGISTRO_FALLIDO: String =
            "No se pudo registrar la serie."

        /** Mensaje de error cuando la edición de una serie falla. */
        private const val MENSAJE_EDICION_FALLIDA: String =
            "No se pudo editar la serie."

        /** Mensaje cuando se pide repetir sin serie efectiva previa. */
        private const val MENSAJE_SIN_SERIE_QUE_REPETIR: String =
            "Todavía no hay una serie efectiva que repetir en este ejercicio."

        /** Mensaje de error cuando la eliminación de una serie falla. */
        private const val MENSAJE_ELIMINACION_FALLIDA: String =
            "No se pudo eliminar la serie."

        /** Mensaje de error cuando la finalización de la sesión falla. */
        private const val MENSAJE_FINALIZACION_FALLIDA: String =
            "No se pudo finalizar la sesión."

        /** Mensaje cuando no hay gimnasio configurado para sustituir. */
        private const val MENSAJE_SIN_GIMNASIO: String =
            "Configura tu gimnasio para poder ofrecerte sustituciones."

        /** Mensaje de error cuando el cálculo de sustituciones falla. */
        private const val MENSAJE_SUSTITUCION_FALLIDA: String =
            "No se pudieron buscar sustituciones."

        /** Mensaje de error cuando el cálculo del resumen falla. */
        private const val MENSAJE_RESUMEN_FALLIDO: String =
            "No se pudo calcular el resumen de la sesión."

        /** Mensaje cuando se intenta finalizar una rutina sin ejercicios. */
        private const val MENSAJE_SIN_EJERCICIOS: String =
            "Esta rutina no tiene ejercicios: no hay sesión que finalizar."

        /** Mensaje cuando no se pudo aprender la máquina sustituta. */
        private const val MENSAJE_APRENDIZAJE_FALLIDO: String =
            "La máquina quedó cambiada en esta sesión, pero no se pudo " +
                "guardar para la próxima."

        /** Aviso cuando el borrador del entreno no se pudo guardar. */
        private const val MENSAJE_BORRADOR_NO_GUARDADO: String =
            "Ojo: no se pudo guardar el entreno en curso en el móvil. " +
                "Si la app se cierra antes de finalizar, puede que no " +
                "puedas retomarlo."

        /** Mensaje cuando falla la lectura reactiva de las series. */
        private const val MENSAJE_LECTURA_SERIES_FALLIDA: String =
            "No se pudieron leer las series guardadas. Sal y vuelve a " +
                "entrar si no aparecen."
    }
}