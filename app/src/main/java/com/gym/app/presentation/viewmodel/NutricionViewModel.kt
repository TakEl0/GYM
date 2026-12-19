/**
 * @file NutricionViewModel.kt
 * @brief ViewModel de la pantalla de Nutrición de la aplicación GYM.
 * Combina de forma reactiva el plan de comidas del día, las ingestas realmente
 * consumidas y el resumen nutricional (planificado frente a consumido), y expone
 * la acción de rebalanceo intra-día del método Naturvitia mediante
 * [RebalancearComidasPendientesCasoUso].
 */
package com.gym.app.presentation.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.data.parser.BorradorDietaImportada
import com.gym.app.data.parser.ParserDietaGenerica
import com.gym.app.data.parser.ParserDocumentosNaturvitia
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.AjusteToma
import com.gym.app.domain.model.EstadoAdherencia
import com.gym.app.domain.model.IngestaRegistrada
import com.gym.app.domain.model.PlanComida
import com.gym.app.domain.model.ResumenNutricional
import com.gym.app.domain.model.ResumenSemanalAdherencia
import com.gym.app.domain.model.TotalesComidaReal
import com.gym.app.domain.model.momentoDiaComidaReal
import com.gym.app.domain.model.moverFechaNutricion
import com.gym.app.domain.model.referenciaFechaNutricion
import com.gym.app.domain.model.nombreTomaComidaReal
import com.gym.app.domain.model.totalesComidaReal
import com.gym.app.domain.model.validarComidaReal
import com.gym.app.domain.model.calcularResumenSemanalAdherencia
import com.gym.app.domain.model.rangoSemanaLunesDomingo
import com.gym.app.domain.repository.RepositorioAdherencia
import com.gym.app.domain.repository.RepositorioAgua
import com.gym.app.domain.repository.RepositorioIngesta
import com.gym.app.domain.repository.RepositorioPlanComida
import com.gym.app.domain.usecase.importacion.ImportarDietaGenericaCasoUso
import com.gym.app.domain.usecase.nutricion.CalcularResumenNutricionalAvanzadoCasoUso
import com.gym.app.domain.usecase.nutricion.RebalancearComidasPendientesCasoUso
import java.time.LocalDate
import java.time.LocalTime
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * @data class EstadoNutricion
 * @brief Estado inmutable de la pantalla de Nutrición.
 * @property planHoy Plan de comidas del día (puede ser null si no existe).
 * @property ingestasHoy Ingestas realmente consumidas hoy.
 * @property resumen Resumen nutricional planificado frente a consumido (null si
 * no hay plan para hoy).
 * @property ajustesRebalanceo Ajustes propuestos por el motor de rebalanceo.
 * @property rebalanceando Indica si el rebalanceo está en curso.
 * @property cargando Indica si los datos están en proceso de carga.
 * @property error Mensaje de error si alguna operación falló (null en caso normal).
 */
data class EstadoNutricion(
    val planHoy: PlanComida? = null,
    val ingestasHoy: List<IngestaRegistrada> = emptyList(),
    val resumen: ResumenNutricional? = null,
    val ajustesRebalanceo: List<AjusteToma> = emptyList(),
    val rebalanceando: Boolean = false,
    val aguaHoyMl: Int = 0,
    val objetivoAguaMl: Int = 2500,
    /** Adherencia de hoy por tipo de ingesta (solo tomas ya marcadas). */
    val adherenciaHoy: Map<String, EstadoAdherencia> = emptyMap(),
    /**
     * Resumen de adherencia de la semana actual (lunes a domingo): conteos
     * cumple/libre/no cumple y porcentaje de cumplimiento sin penalizar la libre.
     */
    val resumenSemanalAdherencia: ResumenSemanalAdherencia = ResumenSemanalAdherencia(),
    val cargando: Boolean = true,
    val error: String? = null,
    /** Borradores de dieta de un PDF pendientes de revisión (vacío si no hay). */
    val borradoresDietaImportada: List<BorradorDietaImportada> = emptyList(),
    /** Importación/guardado de la dieta genérica en curso. */
    val importandoDieta: Boolean = false,
    /** Mensaje de éxito de la importación de dieta (null en reposo). */
    val mensajeDieta: String? = null,
    /** Totales de lo realmente comido hoy (también sin plan importado). */
    val totalesComidaReal: TotalesComidaReal = TotalesComidaReal(),
    /** Guardado o borrado de una comida real en curso (anti doble toque). */
    val guardandoComida: Boolean = false,
    /** Confirmación visible de la última comida registrada o borrada. */
    val mensajeComida: String? = null,
    /**
     * Día que se está mirando y corrigiendo: hoy por defecto, se puede
     * ir hacia atrás (agua, adherencia y comida de ayer se anotan en
     * ayer) y nunca pasar de hoy.
     */
    val fechaSeleccionada: LocalDate = LocalDate.now()
) {
    /** True si el día mirado es hoy (el caso normal al abrir). */
    val esHoy: Boolean
        get() = fechaSeleccionada == LocalDate.now()

    /** True si la semana del día mirado es la semana actual. */
    val esSemanaActual: Boolean
        get() = rangoSemanaLunesDomingo(fechaSeleccionada) ==
            rangoSemanaLunesDomingo(LocalDate.now())
}

/**
 * @class NutricionViewModel
 * @brief Gestiona el estado de la pantalla de Nutrición de la aplicación GYM.
 *
 * Observa en paralelo el [PlanComida] de hoy (fuente de verdad de lo planificado)
 * y las [IngestaRegistrada] del día (lo realmente consumido). Con ambos datos
 * construye el [ResumenNutricional] mediante
 * [CalcularResumenNutricionalAvanzadoCasoUso]; si este caso de uso fallara, se
 * calcula la suma directamente como red de seguridad.
 *
 * La acción "Rebalancear" invoca [RebalancearComidasPendientesCasoUso] con el
 * plan y las ingestas actuales y expone los [AjusteToma] propuestos para que la
 * interfaz los muestre al usuario.
 *
 * Los constructores siguen el patrón del proyecto: un constructor primario con
 * dependencias inyectables (con fakes por defecto para pruebas) y un constructor
 * secundario que resuelve las dependencias reales desde el
 * [ContenedorDependencias].
 */
class NutricionViewModel(
    private val repositorioPlanComida: RepositorioPlanComida,
    private val repositorioIngesta: RepositorioIngesta,
    private val repositorioAgua: RepositorioAgua? = null,
    private val repositorioAdherencia: RepositorioAdherencia? = null,
    private val rebalancearComidasPendientesCasoUso: RebalancearComidasPendientesCasoUso =
        RebalancearComidasPendientesCasoUso(),
    private val calcularResumenNutricionalAvanzadoCasoUso: CalcularResumenNutricionalAvanzadoCasoUso =
        CalcularResumenNutricionalAvanzadoCasoUso()
) : ViewModel() {

    /**
     * @brief Constructor secundario que resuelve las dependencias reales desde
     * el [ContenedorDependencias] (inyección manual).
     * @param contenedor Contenedor de dependencias de la aplicación.
     */
    constructor(contenedor: ContenedorDependencias) : this(
        repositorioPlanComida = contenedor.repositorioPlanComida,
        repositorioIngesta = contenedor.repositorioIngesta,
        repositorioAgua = contenedor.repositorioAgua,
        repositorioAdherencia = contenedor.repositorioAdherencia,
        rebalancearComidasPendientesCasoUso = contenedor.rebalancearComidasPendientesCasoUso,
        calcularResumenNutricionalAvanzadoCasoUso = contenedor.calcularResumenNutricionalAvanzadoCasoUso
    )

    private val _estado = MutableStateFlow(EstadoNutricion())
    val estado: StateFlow<EstadoNutricion> = _estado.asStateFlow()

    /** Hoy de verdad: ancla de la importación de dieta y tope del selector. */
    private val fechaHoy: LocalDate = LocalDate.now()

    /** Día mirado ahora mismo (hoy o pasado, nunca futuro). */
    private val fechaDia: LocalDate
        get() = _estado.value.fechaSeleccionada

    /** Colectores del día mirado; al cambiar de día se cancelan y se relanzan. */
    private val trabajosObservacion = mutableListOf<Job>()

    init {
        iniciarObservacion()
    }

    /**
     * @brief Mueve el día mirado (negativo hacia atrás, día o semana)
     * sin pasar nunca de hoy y relanza la observación de ese día: agua,
     * adherencia, plan, comida real y resumen semanal pasan a ser los
     * de ese día, y lo que se anote cae en ese día, no en hoy.
     */
    fun cambiarFecha(dias: Long) {
        val destino = moverFechaNutricion(fechaDia, dias, LocalDate.now())
        if (destino == fechaDia) return
        _estado.update {
            it.copy(
                fechaSeleccionada = destino,
                cargando = true,
                ajustesRebalanceo = emptyList(),
                error = null,
                mensajeComida = null
            )
        }
        iniciarObservacion()
    }

    /** @brief Vuelve al día de hoy desde un día pasado. */
    fun irAHoy() {
        if (fechaDia == LocalDate.now()) return
        _estado.update {
            it.copy(
                fechaSeleccionada = LocalDate.now(),
                cargando = true,
                ajustesRebalanceo = emptyList(),
                error = null,
                mensajeComida = null
            )
        }
        iniciarObservacion()
    }

    /**
     * @brief Inicia la observación reactiva del día mirado: agua,
     * adherencia del día y de su semana (lunes a domingo), plan e
     * ingestas. Al cambiar de día los colectores anteriores se cancelan
     * antes de relanzar, para que un día viejo no pise los datos del
     * nuevo ni se acumulen colectores.
     */
    fun iniciarObservacion() {
        val fecha = fechaDia
        trabajosObservacion.forEach { it.cancel() }
        trabajosObservacion.clear()
        // Cada flujo lleva su red: si una lectura local falla, se dice en
        // pantalla y la carga termina, en vez de morir en silencio y dejar
        // la pantalla «cargando» o con datos viejos sin explicación.
        repositorioAgua?.let { repo ->
            trabajosObservacion += viewModelScope.launch {
                repo.observarTotalEnFecha(fecha)
                    .catch { excepcion ->
                        if (excepcion is CancellationException) throw excepcion
                        _estado.update {
                            it.copy(error = "No se pudo leer el agua de ese día.")
                        }
                    }
                    .collect { total ->
                        _estado.update {
                            it.copy(
                                aguaHoyMl = total,
                                objetivoAguaMl = repo.objetivoDiarioMl
                            )
                        }
                    }
            }
        }
        repositorioAdherencia?.let { repo ->
            trabajosObservacion += viewModelScope.launch {
                repo.observarDia(fecha)
                    .catch { excepcion ->
                        if (excepcion is CancellationException) throw excepcion
                        _estado.update {
                            it.copy(
                                error = "No se pudo leer cómo han ido " +
                                    "tus comidas de ese día."
                            )
                        }
                    }
                    .collect { marcas ->
                        _estado.update { estado ->
                            estado.copy(
                                adherenciaHoy = marcas.associate {
                                    it.tipoIngesta to it.estado
                                }
                            )
                        }
                    }
            }
            // Resumen semanal: marcas de lunes a domingo de la semana
            // del día mirado (mirando ayer de la semana pasada, su semana).
            val (lunes, domingo) = rangoSemanaLunesDomingo(fecha)
            trabajosObservacion += viewModelScope.launch {
                repo.observarRango(lunes, domingo)
                    .catch { excepcion ->
                        if (excepcion is CancellationException) throw excepcion
                        _estado.update {
                            it.copy(
                                error = "No se pudo leer la adherencia " +
                                    "de esa semana."
                            )
                        }
                    }
                    .collect { marcas ->
                        _estado.update { estado ->
                            estado.copy(
                                resumenSemanalAdherencia =
                                    calcularResumenSemanalAdherencia(marcas)
                            )
                        }
                    }
            }
        }
        trabajosObservacion += viewModelScope.launch {
            repositorioPlanComida.observarPlanDeHoy(fecha)
                .combine(repositorioIngesta.observarIngestasDelDia(fecha)) { plan, ingestas ->
                    plan to ingestas
                }
                .catch { excepcion ->
                    if (excepcion is CancellationException) throw excepcion
                    _estado.update {
                        it.copy(
                            cargando = false,
                            error = "No se pudo cargar tu plan de comidas de ese día."
                        )
                    }
                }
                .collect { (plan, ingestas) ->
                    val resumen = plan?.let { construirResumen(it, ingestas) }
                    _estado.update { estado ->
                        estado.copy(
                            planHoy = plan,
                            ingestasHoy = ingestas,
                            totalesComidaReal = totalesComidaReal(ingestas),
                            resumen = resumen,
                            cargando = false,
                            error = null
                        )
                    }
                }
        }
    }

    /**
     * @brief Invoca el motor de rebalanceo intra-día con el plan de hoy y las
     * ingestas consumidas. Si no existe plan de hoy, la acción no hace nada.
     * Los ajustes propuestos se guardan en [EstadoNutricion.ajustesRebalanceo].
     */
    fun rebalancear() {
        if (_estado.value.rebalanceando) return
        if (!_estado.value.esHoy) {
            _estado.update {
                it.copy(
                    error = "El rebalanceo ajusta las tomas que quedan hoy; " +
                        "en un día pasado no hay nada que rebalancear. " +
                        "Vuelve a hoy para usarlo."
                )
            }
            return
        }
        val plan = _estado.value.planHoy
        if (plan == null) {
            _estado.update {
                it.copy(
                    error = "Sin plan de comidas de hoy no hay nada que " +
                        "rebalancear. Importa tu dieta primero."
                )
            }
            return
        }
        val ingestas = _estado.value.ingestasHoy
        viewModelScope.launch {
            _estado.update { it.copy(rebalanceando = true, error = null) }
            rebalancearComidasPendientesCasoUso.ejecutar(plan, ingestas)
                .onSuccess { ajustes ->
                    _estado.update { it.copy(ajustesRebalanceo = ajustes, rebalanceando = false) }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            rebalanceando = false,
                            error = excepcion.message ?: "No se pudo rebalancear el plan de comidas."
                        )
                    }
                }
        }
    }

    /** Suma un vaso de agua (250 ml por defecto) al registro de hoy. */
    fun registrarAgua(mililitros: Int = 250) {
        val repo = repositorioAgua
        if (repo == null) {
            _estado.update {
                it.copy(error = "El registro de agua no está disponible.")
            }
            return
        }
        if (mililitros <= 0) {
            _estado.update {
                it.copy(error = "Los mililitros de agua deben ser positivos.")
            }
            return
        }
        viewModelScope.launch {
            // Antes el fallo se tragaba en silencio: tocabas +250 ml y no
            // pasaba nada ni se decía por qué.
            val fecha = fechaDia
            runCatching { repo.registrarEnFecha(fecha, mililitros) }
                .onSuccess { _estado.update { it.copy(error = null) } }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            error = excepcion.message
                                ?: "No se pudo guardar el agua."
                        )
                    }
                }
        }
    }

    /**
     * @brief Deshace el último vaso de agua registrado hoy, para corregir
     * el toque accidental sin dejar el total falseado todo el día.
     */
    fun deshacerUltimoAgua() {
        val repo = repositorioAgua
        if (repo == null) {
            _estado.update {
                it.copy(error = "El registro de agua no está disponible.")
            }
            return
        }
        viewModelScope.launch {
            val fecha = fechaDia
            runCatching { repo.deshacerUltimoEnFecha(fecha) }
                .onSuccess { deshecho ->
                    _estado.update {
                        it.copy(
                            error = if (deshecho) {
                                null
                            } else {
                                "Ese día todavía no hay agua registrada que deshacer."
                            }
                        )
                    }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            error = excepcion.message
                                ?: "No se pudo deshacer el último vaso."
                        )
                    }
                }
        }
    }

    /** @brief Descarta el mensaje de error mostrado en la pantalla. */
    fun limpiarError() {
        _estado.update { it.copy(error = null) }
    }

    /**
     * @brief Marca cómo ha ido una toma de hoy: cumple, libre o no cumple.
     * Pulsar de nuevo el estado ya marcado quita la marca (toggle), para poder
     * corregir un toque sin dejar un estado falso guardado.
     * @param tipoIngesta Tipo de toma (DESAYUNO, COMIDA, CENA...).
     * @param estadoAdherencia Estado elegido por el usuario.
     */
    fun marcarAdherencia(tipoIngesta: String, estadoAdherencia: EstadoAdherencia) {
        val repo = repositorioAdherencia
        if (repo == null) {
            _estado.update {
                it.copy(
                    error = "El registro de adherencia no está disponible."
                )
            }
            return
        }
        val yaMarcado = _estado.value.adherenciaHoy[tipoIngesta] == estadoAdherencia
        val fecha = fechaDia
        viewModelScope.launch {
            runCatching {
                if (yaMarcado) {
                    repo.desmarcar(fecha, tipoIngesta)
                } else {
                    repo.marcar(fecha, tipoIngesta, estadoAdherencia)
                }
            }.onFailure { excepcion ->
                _estado.update {
                    it.copy(
                        error = excepcion.message
                            ?: "No se pudo guardar cómo ha ido la comida."
                    )
                }
            }
        }
    }


    /**
     * @brief Registra una comida realmente consumida hoy, escrita a mano.
     * Valida antes de guardar (coma decimal admitida): si algo no cuadra
     * se dice en pantalla y no se guarda nada a medias. Al guardar, la
     * lista y los totales se actualizan solos por el flujo reactivo y el
     * resumen planificado frente a consumido deja de trabajar con cero.
     * @return true si la comida validó y se mandó guardar (la interfaz
     * puede limpiar el formulario); false si hay que corregir algo.
     */
    fun registrarComidaReal(
        nombre: String,
        tipoIngesta: String,
        kcalTexto: String,
        proteinasTexto: String,
        carbohidratosTexto: String,
        grasasTexto: String
    ): Boolean {
        if (_estado.value.guardandoComida) return false
        val validada = validarComidaReal(
            nombre, tipoIngesta, kcalTexto,
            proteinasTexto, carbohidratosTexto, grasasTexto
        ).getOrElse { excepcion ->
            _estado.update {
                it.copy(error = excepcion.message ?: "Revisa los datos de la comida.")
            }
            return false
        }
        guardarComidaReal(
            IngestaRegistrada(
                id = UUID.randomUUID().toString(),
                userId = "local_user",
                nombre = validada.nombre,
                kcal = validada.kcal,
                proteinasG = validada.proteinasG,
                carbohidratosG = validada.carbohidratosG,
                grasasG = validada.grasasG,
                tipoIngesta = validada.tipoIngesta,
                fecha = fechaDia,
                momentoDia = momentoDiaComidaReal(LocalTime.now()),
                origen = IngestaRegistrada.ORIGEN_MANUAL
            ),
            mensaje = "Comida registrada: ${validada.nombre}."
        )
        return true
    }

    /**
     * @brief Registra como comida real la toma del plan de hoy tal cual
     * está pautada (un toque cuando se ha comido lo del plan). Si esa
     * toma ya está registrada no se duplica en silencio: se avisa y, si
     * fue un error, se borra desde «Lo que has comido hoy».
     */
    fun registrarTomaPlanComoComida(tipoIngesta: String) {
        if (_estado.value.guardandoComida) return
        val toma = _estado.value.planHoy?.tomaPorTipo(tipoIngesta)
        if (toma == null) {
            _estado.update {
                it.copy(
                    error = "Esa toma no está en el plan de " +
                        referenciaFechaNutricion(fechaDia, LocalDate.now()) +
                        "; registra la comida a mano."
                )
            }
            return
        }
        if (_estado.value.ingestasHoy.any { it.tipoIngesta == tipoIngesta }) {
            _estado.update {
                it.copy(
                    error = "${nombreTomaComidaReal(tipoIngesta)} ya está " +
                        "registrada " +
                        referenciaFechaNutricion(fechaDia, LocalDate.now()) +
                        ". Si fue un error, bórrala en la lista de comidas " +
                        "de ese día y vuelve a registrarla."
                )
            }
            return
        }
        if (toma.kcal <= 0.0) {
            _estado.update {
                it.copy(
                    error = "La toma del plan no trae kcal calculadas; " +
                        "registra la comida a mano con sus kcal."
                )
            }
            return
        }
        guardarComidaReal(
            IngestaRegistrada(
                id = UUID.randomUUID().toString(),
                userId = "local_user",
                nombre = nombreTomaComidaReal(tipoIngesta) + " del plan",
                kcal = toma.kcal,
                proteinasG = toma.proteinasG,
                carbohidratosG = toma.carbohidratosG,
                grasasG = toma.grasasG,
                tipoIngesta = tipoIngesta,
                fecha = fechaDia,
                momentoDia = momentoDiaComidaReal(LocalTime.now()),
                origen = IngestaRegistrada.ORIGEN_IMPORTADA
            ),
            mensaje = "${nombreTomaComidaReal(tipoIngesta)} del plan " +
                "registrada como comida."
        )
    }

    /** Guarda una comida real con anti doble toque y error visible. */
    private fun guardarComidaReal(ingesta: IngestaRegistrada, mensaje: String) {
        _estado.update { it.copy(guardandoComida = true, error = null) }
        viewModelScope.launch {
            runCatching { repositorioIngesta.registrarIngesta(ingesta) }
                .onSuccess {
                    _estado.update {
                        it.copy(guardandoComida = false, mensajeComida = mensaje)
                    }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            guardandoComida = false,
                            error = excepcion.message
                                ?: "No se pudo guardar la comida."
                        )
                    }
                }
        }
    }

    /**
     * @brief Borra una comida registrada hoy (error de registro o de
     * cantidades). Los totales y el resumen se recalculan solos.
     */
    fun eliminarComidaReal(id: String) {
        if (_estado.value.guardandoComida) return
        val nombre = _estado.value.ingestasHoy
            .firstOrNull { it.id == id }?.nombre
        _estado.update { it.copy(guardandoComida = true, error = null) }
        viewModelScope.launch {
            runCatching { repositorioIngesta.eliminarIngesta(id) }
                .onSuccess {
                    _estado.update {
                        it.copy(
                            guardandoComida = false,
                            mensajeComida = if (nombre != null) {
                                "Comida borrada: $nombre."
                            } else {
                                "Comida borrada."
                            }
                        )
                    }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            guardandoComida = false,
                            error = excepcion.message
                                ?: "No se pudo borrar la comida."
                        )
                    }
                }
        }
    }

    /** @brief Descarta la confirmación de comida registrada o borrada. */
    fun limpiarMensajeComida() {
        _estado.update { it.copy(mensajeComida = null) }
    }

    /**
     * @brief Descarta los ajustes de rebalanceo mostrados actualmente en pantalla.
     * Se invoca cuando el usuario cierra el panel de resultados del rebalanceo.
     */
    fun descartarAjustes() {
        _estado.update { it.copy(ajustesRebalanceo = emptyList()) }
    }

    /**
     * @brief Lee un PDF de dieta de cualquier profesional y deja el
     * resultado como borrador para revisar. NO guarda nada todavía.
     * @param context Contexto para leer el PDF.
     * @param uri URI del PDF elegido.
     */
    fun importarPdfDieta(context: Context, uri: Uri) {
        _estado.update {
            it.copy(importandoDieta = true, error = null, mensajeDieta = null)
        }
        viewModelScope.launch {
            try {
                val texto = withContext(Dispatchers.IO) {
                    ParserDocumentosNaturvitia.extraerTextoPdf(context, uri)
                }
                val borradores = ParserDietaGenerica.parsear(texto)
                if (borradores.isEmpty()) {
                    _estado.update {
                        it.copy(
                            importandoDieta = false,
                            error = "No se han detectado tomas con alimentos en ese PDF. " +
                                "Revisa que traiga desayuno, comida, cena… con cantidades."
                        )
                    }
                } else {
                    _estado.update {
                        it.copy(
                            importandoDieta = false,
                            borradoresDietaImportada = borradores
                        )
                    }
                }
            } catch (excepcion: Exception) {
                _estado.update {
                    it.copy(
                        importandoDieta = false,
                        error = excepcion.message ?: "No se pudo leer el PDF de dieta."
                    )
                }
            }
        }
    }

    /**
     * @brief Edita un alimento del borrador en revisión (nombre y gramos).
     * Gramaje vacío o no numérico deja el alimento sin gramaje, como venía.
     */
    fun editarAlimentoImportado(
        indiceDia: Int,
        indiceToma: Int,
        indiceAlimento: Int,
        nombre: String,
        gramosTexto: String
    ) {
        _estado.update { estado ->
            val dias = estado.borradoresDietaImportada.mapIndexed { d, dia ->
                if (d != indiceDia) {
                    dia
                } else {
                    dia.copy(
                        tomas = dia.tomas.mapIndexed { t, toma ->
                            if (t != indiceToma) {
                                toma
                            } else {
                                toma.copy(
                                    alimentos = toma.alimentos.mapIndexed { a, alimento ->
                                        if (a != indiceAlimento) {
                                            alimento
                                        } else {
                                            alimento.copy(
                                                nombre = nombre,
                                                cantidadGramos = gramosTexto
                                                    .replace(',', '.')
                                                    .toDoubleOrNull()
                                                    ?.takeIf { it > 0.0 }
                                            )
                                        }
                                    }
                                )
                            }
                        }
                    )
                }
            }
            estado.copy(borradoresDietaImportada = dias)
        }
    }

    /** @brief Quita un alimento del borrador en revisión. */
    fun eliminarAlimentoImportado(indiceDia: Int, indiceToma: Int, indiceAlimento: Int) {
        _estado.update { estado ->
            val dias = estado.borradoresDietaImportada.mapIndexed { d, dia ->
                if (d != indiceDia) {
                    dia
                } else {
                    dia.copy(
                        tomas = dia.tomas.mapIndexed { t, toma ->
                            if (t != indiceToma) {
                                toma
                            } else {
                                toma.copy(
                                    alimentos = toma.alimentos.filterIndexed { a, _ ->
                                        a != indiceAlimento
                                    }
                                )
                            }
                        }
                    )
                }
            }
            estado.copy(borradoresDietaImportada = dias)
        }
    }

    /** @brief Descarta el borrador de dieta sin guardar nada. */
    fun descartarDietaImportada() {
        _estado.update { it.copy(borradoresDietaImportada = emptyList()) }
    }

    /**
     * @brief Guarda la dieta revisada, reemplazando el plan de cada fecha
     * afectada. Solo se llama tras la revisión del usuario.
     */
    fun confirmarDietaImportada() {
        if (_estado.value.importandoDieta) return
        val borradores = _estado.value.borradoresDietaImportada
        if (borradores.isEmpty()) return
        _estado.update { it.copy(importandoDieta = true, error = null) }
        viewModelScope.launch {
            ImportarDietaGenericaCasoUso(repositorioPlanComida)
                .ejecutar(borradores, fechaHoy)
                .onSuccess { planes ->
                    _estado.update {
                        it.copy(
                            importandoDieta = false,
                            borradoresDietaImportada = emptyList(),
                            mensajeDieta = "Dieta importada: ${planes.size} día(s) guardados. " +
                                "La lista de la compra ya puede salir de esta pauta."
                        )
                    }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            importandoDieta = false,
                            error = excepcion.message
                                ?: "No se pudo guardar la dieta importada."
                        )
                    }
                }
        }
    }

    /** @brief Descarta el mensaje de éxito de la importación de dieta. */
    fun limpiarMensajeDieta() {
        _estado.update { it.copy(mensajeDieta = null) }
    }

    /**
     * @brief Construye el [ResumenNutricional] del día a partir del plan (objetivos)
     * y de las ingestas consumidas.
     *
     * Se delega en [CalcularResumenNutricionalAvanzadoCasoUso] construyendo
     * previamente el resumen de objetivos con los totales planificados del
     * [PlanComida]. Si el caso de uso devuelve error, se calcula la suma directa
     * de las ingestas como red de seguridad para no dejar la pantalla sin datos.
     *
     * @param plan Plan de comidas de hoy (fuente de los objetivos).
     * @param ingestas Ingestas realmente consumidas en el día.
     * @return [ResumenNutricional] con consumidos, objetivos y restantes.
     */
    private suspend fun construirResumen(
        plan: PlanComida,
        ingestas: List<IngestaRegistrada>
    ): ResumenNutricional {
        val objetivos = ResumenNutricional(
            kcalConsumidas = 0.0,
            kcalObjetivo = plan.kcalTotales,
            kcalRestantes = plan.kcalTotales,
            proteinasConsumidasG = 0.0,
            proteinasObjetivoG = plan.proteinasTotalesG,
            carbohidratosConsumidosG = 0.0,
            carbohidratosObjetivoG = plan.carbohidratosTotalesG,
            grasasConsumidasG = 0.0,
            grasasObjetivoG = plan.grasasTotalesG
        )
        return calcularResumenNutricionalAvanzadoCasoUso.ejecutar(objetivos, ingestas)
            .getOrElse {
                // Red de seguridad: suma directa de las ingestas consumidas.
                ResumenNutricional(
                    kcalConsumidas = ingestas.sumOf { ingesta -> ingesta.kcal },
                    kcalObjetivo = plan.kcalTotales,
                    kcalRestantes = plan.kcalTotales - ingestas.sumOf { ingesta -> ingesta.kcal },
                    proteinasConsumidasG = ingestas.sumOf { ingesta -> ingesta.proteinasG },
                    proteinasObjetivoG = plan.proteinasTotalesG,
                    carbohidratosConsumidosG = ingestas.sumOf { ingesta -> ingesta.carbohidratosG },
                    carbohidratosObjetivoG = plan.carbohidratosTotalesG,
                    grasasConsumidasG = ingestas.sumOf { ingesta -> ingesta.grasasG },
                    grasasObjetivoG = plan.grasasTotalesG
                )
            }
    }
}