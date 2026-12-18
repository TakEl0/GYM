/**
 * @file RutinasViewModel.kt
 * @brief ViewModel de la pantalla de Rutinas de la aplicación GYM.
 * Observa las rutinas configuradas, permite crearlas y editarlas a mano
 * ([GuardarRutinaCasoUso]), duplicarlas y eliminarlas, construir
 * automáticamente una rutina PPL para el día elegido mediante
 * [ConstruirRutinaCasoUso] y calcula la estimación del 1RM con
 * [CalcularUnRMCasoUso] (fórmulas de Epley y Brzycki).
 */
package com.gym.app.presentation.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.data.parser.BorradorRutinaImportada
import com.gym.app.data.parser.ParserDocumentosNaturvitia
import com.gym.app.data.parser.ParserRutinaGenerica
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.BloqueRutina
import com.gym.app.domain.model.CalculoUnRM
import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.Gimnasio
import com.gym.app.domain.model.Rutina
import com.gym.app.domain.repository.RepositorioEjercicio
import com.gym.app.domain.repository.RepositorioGimnasio
import com.gym.app.domain.repository.RepositorioRutina
import com.gym.app.domain.usecase.entrenamiento.CalcularUnRMCasoUso
import com.gym.app.domain.usecase.entrenamiento.DuplicarRutinaCasoUso
import com.gym.app.domain.usecase.entrenamiento.EliminarRutinaCasoUso
import com.gym.app.domain.usecase.entrenamiento.GuardarRutinaCasoUso
import java.util.UUID
import com.gym.app.domain.usecase.entrenamiento.ConstruirRutinaCasoUso
import com.gym.app.domain.usecase.gimnasio.AlternativasMaquinaCasoUso
import kotlinx.coroutines.Dispatchers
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
 * @data class EstadoRutinas
 * @brief Estado inmutable de la pantalla de Rutinas.
 * @property rutinas Rutinas de entrenamiento configuradas por el usuario.
 * @property gimnasio Gimnasio del usuario (para conocer la maquinaria disponible).
 * @property ejercicios Catálogo de ejercicios (para resolver nombres de bloques).
 * @property calculoUnRM Estimación del 1RM calculada (null si aún no se calculó).
 * @property construyendo Indica si la construcción de una rutina está en curso.
 * @property guardando Indica si se está guardando, duplicando o eliminando una rutina.
 * @property cargando Indica si los datos están en proceso de carga.
 * @property mensaje Confirmación de la última operación (null si no hay).
 * @property error Mensaje de error si alguna operación falló (null en caso normal).
 */
data class EstadoRutinas(
    val rutinas: List<Rutina> = emptyList(),
    val gimnasio: Gimnasio? = null,
    val ejercicios: List<Ejercicio> = emptyList(),
    val calculoUnRM: Double? = null,
    val construyendo: Boolean = false,
    val guardando: Boolean = false,
    val cargando: Boolean = true,
    val mensaje: String? = null,
    val error: String? = null
)

/**
 * @class RutinasViewModel
 * @brief Gestiona el estado de la pantalla de Rutinas.
 *
 * Observa en paralelo las rutinas configuradas, el gimnasio (para conocer las
 * máquinas disponibles) y el catálogo de ejercicios. La construcción de una
 * rutina PPL delega en [ConstruirRutinaCasoUso] y persiste el resultado con
 * [RepositorioRutina.guardarRutina]. El cálculo de 1RM delega en
 * [CalcularUnRMCasoUso] y materializa el valor con [CalculoUnRM.calcular].
 *
 * Constructores según el patrón del proyecto: primario inyectable (fakes por
 * defecto para pruebas) y secundario que resuelve las dependencias desde el
 * [ContenedorDependencias].
 */
class RutinasViewModel(
    private val repositorioRutina: RepositorioRutina,
    private val repositorioGimnasio: RepositorioGimnasio,
    private val repositorioEjercicio: RepositorioEjercicio,
    private val construirRutinaCasoUso: ConstruirRutinaCasoUso = ConstruirRutinaCasoUso(
        AlternativasMaquinaCasoUso(repositorioGimnasio)
    ),
    private val calcularUnRMCasoUso: CalcularUnRMCasoUso = CalcularUnRMCasoUso(),
    private val guardarRutinaCasoUso: GuardarRutinaCasoUso =
        GuardarRutinaCasoUso(repositorioRutina),
    private val eliminarRutinaCasoUso: EliminarRutinaCasoUso =
        EliminarRutinaCasoUso(repositorioRutina),
    private val duplicarRutinaCasoUso: DuplicarRutinaCasoUso =
        DuplicarRutinaCasoUso(repositorioRutina)
) : ViewModel() {

    /**
     * @brief Constructor secundario que resuelve las dependencias reales desde
     * el [ContenedorDependencias] (inyección manual).
     * @param contenedor Contenedor de dependencias de la aplicación.
     */
    constructor(contenedor: ContenedorDependencias) : this(
        repositorioRutina = contenedor.repositorioRutina,
        repositorioGimnasio = contenedor.repositorioGimnasio,
        repositorioEjercicio = contenedor.repositorioEjercicio,
        construirRutinaCasoUso = contenedor.construirRutinaCasoUso,
        calcularUnRMCasoUso = contenedor.calcularUnRMCasoUso,
        guardarRutinaCasoUso = contenedor.guardarRutinaCasoUso,
        eliminarRutinaCasoUso = contenedor.eliminarRutinaCasoUso,
        duplicarRutinaCasoUso = contenedor.duplicarRutinaCasoUso
    )

    private val _estado = MutableStateFlow(EstadoRutinas())
    val estado: StateFlow<EstadoRutinas> = _estado.asStateFlow()

    init {
        iniciarObservacion()
    }

    /**
     * @brief Inicia la observación reactiva de las rutinas, del gimnasio y del
     * catálogo de ejercicios. Cada emisión de cualquiera de los flujos actualiza
     * el estado combinado.
     */
    fun iniciarObservacion() {
        viewModelScope.launch {
            repositorioRutina.observarRutinas()
                .combine(repositorioGimnasio.observarGimnasio()) { rutinas, gimnasio ->
                    rutinas to gimnasio
                }
                .combine(repositorioEjercicio.observarEjercicios()) { par, ejercicios ->
                    Triple(par.first, par.second, ejercicios)
                }
                .catch { excepcion ->
                    if (excepcion is CancellationException) throw excepcion
                    _estado.update {
                        it.copy(
                            cargando = false,
                            error = "No se pudieron cargar tus rutinas."
                        )
                    }
                }
                .collect { (rutinas, gimnasio, ejercicios) ->
                    _estado.update {
                        it.copy(
                            rutinas = rutinas,
                            gimnasio = gimnasio,
                            ejercicios = ejercicios,
                            cargando = false
                        )
                    }
                }
        }
    }

    /**
     * @brief Construye automáticamente la rutina PPL para el día indicado y la
     * persiste en el repositorio de rutinas.
     *
     * Necesita que el gimnasio esté configurado (para conocer las máquinas
     * disponibles) y el catálogo de ejercicios cargado. Si el caso de uso devuelve
     * `null` (día de descanso o sin ejercicios suficientes) se informa del motivo
     * mediante el campo de error del estado.
     * @param diaSemana Día de la semana (1 = lunes ... 7 = domingo).
     */
    fun construirRutina(diaSemana: Int) {
        if (_estado.value.construyendo || _estado.value.guardando) return
        val gimnasio = _estado.value.gimnasio
        val ejercicios = _estado.value.ejercicios
        if (gimnasio == null) {
            _estado.update {
                it.copy(error = "Configura primero tu gimnasio y su maquinaria.")
            }
            return
        }
        viewModelScope.launch {
            _estado.update { it.copy(construyendo = true, error = null) }
            construirRutinaCasoUso.ejecutar(diaSemana, gimnasio.maquinas, ejercicios)
                .onSuccess { rutina ->
                    if (rutina != null) {
                        // Si guardar la rutina construida falla, se dice: antes
                        // la excepción dejaba «construyendo» para siempre.
                        runCatching { repositorioRutina.guardarRutina(rutina) }
                            .onSuccess {
                                _estado.update {
                                    it.copy(
                                        construyendo = false,
                                        mensaje = "Rutina «${rutina.nombre}» " +
                                            "construida y guardada."
                                    )
                                }
                            }
                            .onFailure { excepcion ->
                                _estado.update {
                                    it.copy(
                                        construyendo = false,
                                        error = excepcion.message
                                            ?: "La rutina se construyó pero " +
                                            "no se pudo guardar."
                                    )
                                }
                            }
                    } else {
                        _estado.update {
                            it.copy(
                                construyendo = false,
                                error = "No se pudo construir la rutina para ese día " +
                                    "(descanso o ejercicios insuficientes)."
                            )
                        }
                    }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            construyendo = false,
                            error = excepcion.message ?: "No se pudo construir la rutina."
                        )
                    }
                }
        }
    }

    /**
     * @brief Calcula la estimación del 1RM a partir del peso y las repeticiones.
     * @param pesoKg Carga levantada en kilogramos (debe ser mayor que 0).
     * @param repeticiones Repeticiones ejecutadas (debe estar en 1..35).
     */
    fun calcularUnRM(pesoKg: Double, repeticiones: Int) {
        viewModelScope.launch {
            calcularUnRMCasoUso.ejecutar(pesoKg, repeticiones)
                .onSuccess { calculo ->
                    val valorEstimado = CalculoUnRM.calcular(calculo.pesoKg, calculo.repeticiones)
                    _estado.update { it.copy(calculoUnRM = valorEstimado, error = null) }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            calculoUnRM = null,
                            error = excepcion.message ?: "Datos de 1RM no válidos."
                        )
                    }
                }
        }
    }

    /**
     * @brief Guarda una rutina creada o editada a mano en el editor.
     * La validación la hace [GuardarRutinaCasoUso]; si falla, el motivo se
     * muestra en el estado y el editor puede corregirlo sin perder datos.
     * @param rutina Rutina del editor (id vacío si es nueva).
     * @param alTerminar Se invoca con `true` si se guardó, para cerrar el editor.
     */
    fun guardarRutina(rutina: Rutina, alTerminar: (Boolean) -> Unit = {}) {
        if (_estado.value.guardando || _estado.value.construyendo) return
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, error = null, mensaje = null) }
            guardarRutinaCasoUso.ejecutar(rutina)
                .onSuccess { guardada ->
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = "Rutina «${guardada.nombre}» guardada."
                        )
                    }
                    alTerminar(true)
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            guardando = false,
                            error = excepcion.message ?: "No se pudo guardar la rutina."
                        )
                    }
                    alTerminar(false)
                }
        }
    }

    /**
     * @brief Elimina una rutina (la interfaz pide confirmación antes).
     * Las sesiones ya entrenadas con ella se conservan.
     * @param rutina Rutina a eliminar.
     */
    fun eliminarRutina(rutina: Rutina) {
        if (_estado.value.guardando || _estado.value.construyendo) return
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, error = null, mensaje = null) }
            eliminarRutinaCasoUso.ejecutar(rutina.id)
                .onSuccess {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = "Rutina «${rutina.nombre}» eliminada."
                        )
                    }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            guardando = false,
                            error = excepcion.message ?: "No se pudo eliminar la rutina."
                        )
                    }
                }
        }
    }

    /**
     * @brief Duplica una rutina como copia independiente editable.
     * @param rutina Rutina original a duplicar.
     */
    fun duplicarRutina(rutina: Rutina) {
        if (_estado.value.guardando || _estado.value.construyendo) return
        viewModelScope.launch {
            _estado.update { it.copy(guardando = true, error = null, mensaje = null) }
            duplicarRutinaCasoUso.ejecutar(rutina)
                .onSuccess { copia ->
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = "Rutina duplicada como «${copia.nombre}»."
                        )
                    }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            guardando = false,
                            error = excepcion.message ?: "No se pudo duplicar la rutina."
                        )
                    }
                }
        }
    }

    /**
     * @brief Crea un ejercicio nuevo en el catálogo desde el editor de rutinas,
     * para poder montar una rutina aunque el catálogo esté vacío. Si ya existe
     * un ejercicio con ese nombre (sin distinguir mayúsculas), se reutiliza.
     * @param nombre Nombre del ejercicio.
     * @param grupoMuscular Grupo muscular principal (texto libre).
     * @param alTerminar Se invoca con el ejercicio creado o reutilizado,
     * o con `null` si el nombre estaba vacío o la creación falló.
     */
    fun crearEjercicio(
        nombre: String,
        grupoMuscular: String,
        alTerminar: (Ejercicio?) -> Unit
    ) {
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.isEmpty()) {
            _estado.update {
                it.copy(error = "Escribe el nombre del ejercicio para crearlo.")
            }
            alTerminar(null)
            return
        }
        val existente = _estado.value.ejercicios.firstOrNull {
            it.nombre.equals(nombreLimpio, ignoreCase = true)
        }
        if (existente != null) {
            alTerminar(existente)
            return
        }
        val ejercicio = Ejercicio(
            id = UUID.randomUUID().toString(),
            nombre = nombreLimpio,
            grupoMuscularPrincipal = grupoMuscular.trim().ifEmpty { "General" }
        )
        viewModelScope.launch {
            runCatching { repositorioEjercicio.guardarEjercicio(ejercicio) }
                .onSuccess { alTerminar(ejercicio) }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            error = excepcion.message
                                ?: "No se pudo crear el ejercicio."
                        )
                    }
                    alTerminar(null)
                }
        }
    }


    /**
     * @brief Importa una rutina desde un PDF de cualquier entrenador.
     *
     * Extrae el texto con PDFBox, lo parsea con [ParserRutinaGenerica] y
     * resuelve cada ejercicio contra el catálogo (creando los que falten).
     * Si el PDF trae un solo día, NO guarda nada: entrega la rutina a
     * [alRevisar] para abrirla en el editor y que el usuario la revise.
     * Si trae varios días, los guarda todos y avisa con un mensaje.
     * @param context Contexto para leer el PDF.
     * @param uri URI del PDF elegido.
     * @param alRevisar Recibe la rutina única para revisar, o null si se
     * guardaron varias o hubo error.
     */
    fun importarRutinaPdf(context: Context, uri: Uri, alRevisar: (Rutina?) -> Unit) {
        if (_estado.value.guardando || _estado.value.construyendo) {
            alRevisar(null)
            return
        }
        _estado.update { it.copy(guardando = true, error = null, mensaje = null) }
        viewModelScope.launch {
            try {
                val texto = withContext(Dispatchers.IO) {
                    ParserDocumentosNaturvitia.extraerTextoPdf(context, uri)
                }
                val borradores = ParserRutinaGenerica.parsear(texto)
                if (borradores.isEmpty()) {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            error = "No se han detectado ejercicios en ese PDF. " +
                                "Revisa que traiga series y repeticiones (p. ej. 4x10)."
                        )
                    }
                    alRevisar(null)
                    return@launch
                }
                val rutinas = borradores.map { borrador -> convertirBorrador(borrador) }
                if (rutinas.size == 1) {
                    _estado.update { it.copy(guardando = false) }
                    alRevisar(rutinas.first())
                } else {
                    rutinas.forEach { guardarRutinaCasoUso.ejecutar(it).getOrThrow() }
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = "Rutina importada: ${rutinas.size} días guardados. " +
                                "Revísalos y edítalos si hace falta."
                        )
                    }
                    alRevisar(null)
                }
            } catch (excepcion: Exception) {
                _estado.update {
                    it.copy(
                        guardando = false,
                        error = excepcion.message ?: "No se pudo importar el PDF."
                    )
                }
                alRevisar(null)
            }
        }
    }

    /** Convierte un borrador en [Rutina], creando ejercicios que falten. */
    private suspend fun convertirBorrador(borrador: BorradorRutinaImportada): Rutina {
        val catalogo = _estado.value.ejercicios.toMutableList()
        val bloques = borrador.ejercicios.map { importado ->
            val ejercicio = catalogo.firstOrNull {
                it.nombre.equals(importado.nombre, ignoreCase = true)
            } ?: Ejercicio(
                id = UUID.randomUUID().toString(),
                nombre = importado.nombre,
                grupoMuscularPrincipal = "General"
            ).also { nuevo ->
                repositorioEjercicio.guardarEjercicio(nuevo)
                catalogo += nuevo
            }
            BloqueRutina(
                id = UUID.randomUUID().toString(),
                ejercicioId = ejercicio.id,
                serie = importado.series,
                repeticiones = importado.repeticiones,
                pesoKg = importado.pesoKg,
                descansoSegundos = importado.descansoSegundos
            )
        }
        return Rutina(
            id = UUID.randomUUID().toString(),
            nombre = borrador.nombre,
            descripcion = "Importada desde PDF",
            diasSemana = listOfNotNull(borrador.diaSemana),
            bloques = bloques
        )
    }

    /**
     * @brief Descarta el mensaje de confirmación mostrado en la pantalla.
     */
    fun limpiarMensaje() {
        _estado.update { it.copy(mensaje = null) }
    }

    /**
     * @brief Descarta el mensaje de error mostrado en la pantalla.
     */
    fun limpiarError() {
        _estado.update { it.copy(error = null) }
    }
}