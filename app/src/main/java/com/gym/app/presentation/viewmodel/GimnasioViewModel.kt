/**
 * @file GimnasioViewModel.kt
 * @brief ViewModel de la pantalla de Gimnasio de la aplicación GYM.
 * Observa el gimnasio del usuario y el catálogo de ejercicios, permite guardar el
 * gimnasio, importar su maquinaria desde el [CatalogoMaquinaria] y consultar
 * alternativas cuando una máquina no está disponible.
 */
package com.gym.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.CatalogoClubesGimnasio
import com.gym.app.domain.model.CatalogoMaquinaria
import com.gym.app.domain.model.ClubGimnasio
import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.Gimnasio
import com.gym.app.domain.model.MaterialSuelto
import com.gym.app.domain.model.OpcionSustitucion
import com.gym.app.domain.model.PresetCadena
import com.gym.app.domain.model.PresetsCadenaGimnasio
import com.gym.app.domain.repository.RepositorioEjercicio
import com.gym.app.domain.repository.RepositorioGimnasio
import com.gym.app.domain.usecase.gimnasio.AlternativasCatalogoCasoUso
import com.gym.app.domain.usecase.gimnasio.AlternativasMaquinaCasoUso
import com.gym.app.domain.usecase.gimnasio.GuardarGimnasioCasoUso
import java.util.UUID
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * @data class EstadoGimnasio
 * @brief Estado inmutable de la pantalla de Gimnasio.
 * @property gimnasio Gimnasio configurado por el usuario (null si aún no existe).
 * @property ejercicios Catálogo de ejercicios disponibles.
 * @property alternativas Ejercicios alternativos sugeridos para la máquina
 * seleccionada (lista vacía si aún no se ha consultado).
 * @property consultandoAlternativas Indica si la consulta de alternativas está en curso.
 * @property alternativasCatalogo Opciones reales para la máquina del catálogo
 * consultada con «Ver alternativas» (otra marca en el parque o ejercicios
 * similares ejecutables con lo marcado).
 * @property maquinaAlternativasNombre Nombre de la máquina del catálogo cuyas
 * alternativas se están enseñando (null si el diálogo está cerrado).
 * @property cargando Indica si los datos están en proceso de carga.
 * @property error Mensaje de error si alguna operación falló (null en caso normal).
 * @property mensajeGuardado Confirmación visible de la última acción guardada
 * (null si aún no se ha guardado nada o si la última acción falló).
 */
data class EstadoGimnasio(
    val gimnasio: Gimnasio? = null,
    val ejercicios: List<Ejercicio> = emptyList(),
    val alternativas: List<Ejercicio> = emptyList(),
    val consultandoAlternativas: Boolean = false,
    val alternativasCatalogo: List<OpcionSustitucion> = emptyList(),
    val maquinaAlternativasNombre: String? = null,
    val cargando: Boolean = true,
    val error: String? = null,
    val mensajeGuardado: String? = null
)

/**
 * @class GimnasioViewModel
 * @brief Gestiona el estado de la pantalla de Gimnasio.
 *
 * Observa en paralelo el [Gimnasio] del usuario y el catálogo de [Ejercicio].
 * Las operaciones de guardado del gimnasio, importación de maquinaria desde el
 * [CatalogoMaquinaria] y consulta de alternativas delegan en sus respectivos
 * casos de uso, que se construyen internamente sobre el repositorio de gimnasio
 * inyectado para mantener la coherencia de la fuente de datos.
 *
 * Constructores según el patrón del proyecto: primario inyectable (fakes por
 * defecto para pruebas) y secundario que resuelve las dependencias desde el
 * [ContenedorDependencias]. El dispatcher de los casos de uso internos es
 * inyectable para permitir pruebas deterministas con TestDispatcher.
 */
class GimnasioViewModel(
    private val repositorioGimnasio: RepositorioGimnasio,
    private val repositorioEjercicio: RepositorioEjercicio,
    private val dispatcherOperaciones: CoroutineDispatcher = Dispatchers.IO
) : ViewModel() {

    /** Caso de uso de guardado del gimnasio, sobre el repositorio inyectado. */
    private val guardarGimnasioCasoUso = GuardarGimnasioCasoUso(repositorioGimnasio, dispatcherOperaciones)

    /** Caso de uso de alternativas de máquina, sobre el repositorio inyectado. */
    private val alternativasMaquinaCasoUso = AlternativasMaquinaCasoUso(repositorioGimnasio, dispatcherOperaciones)

    /** Caso de uso de alternativas del catálogo según el parque marcado. */
    private val alternativasCatalogoCasoUso = AlternativasCatalogoCasoUso()

    /**
     * @brief Constructor secundario que resuelve las dependencias reales desde
     * el [ContenedorDependencias] (inyección manual).
     * @param contenedor Contenedor de dependencias de la aplicación.
     */
    constructor(contenedor: ContenedorDependencias) : this(
        repositorioGimnasio = contenedor.repositorioGimnasio,
        repositorioEjercicio = contenedor.repositorioEjercicio
    )

    private val _estado = MutableStateFlow(EstadoGimnasio())
    val estado: StateFlow<EstadoGimnasio> = _estado.asStateFlow()

    init {
        iniciarObservacion()
    }

    /**
     * @brief Inicia la observación reactiva del gimnasio y del catálogo de ejercicios.
     * Cada emisión de cualquiera de los dos flujos actualiza el estado combinado.
     */
    fun iniciarObservacion() {
        viewModelScope.launch {
            try {
                repositorioGimnasio.observarGimnasio()
                    .combine(repositorioEjercicio.observarEjercicios()) { gimnasio, ejercicios ->
                        gimnasio to ejercicios
                    }
                    .collect { (gimnasio, ejercicios) ->
                        _estado.update {
                            it.copy(
                                gimnasio = gimnasio,
                                ejercicios = ejercicios,
                                cargando = false
                            )
                        }
                    }
            } catch (excepcion: Exception) {
                if (excepcion is kotlinx.coroutines.CancellationException) {
                    throw excepcion
                }
                _estado.update {
                    it.copy(
                        cargando = false,
                        error = "No se pudo cargar tu gimnasio."
                    )
                }
            }
        }
    }

    /**
     * @brief Guarda o actualiza el gimnasio con el nombre y la dirección indicados.
     * Si ya existe un gimnasio configurado se conserva su parque de máquinas.
     * @param nombre Nombre comercial del gimnasio (no puede estar vacío).
     * @param direccion Dirección física del gimnasio (puede ser null).
     */
    fun guardarGimnasio(nombre: String, direccion: String?) {
        viewModelScope.launch {
            val gimnasioActual = _estado.value.gimnasio
            val nuevoGimnasio = Gimnasio(
                id = gimnasioActual?.id ?: UUID.randomUUID().toString(),
                nombre = nombre.trim(),
                direccion = direccion?.trim(),
                maquinas = gimnasioActual?.maquinas ?: emptyList()
            )
            guardarGimnasioCasoUso.ejecutar(nuevoGimnasio)
                .onSuccess {
                    _estado.update {
                        it.copy(
                            error = null,
                            mensajeGuardado = "Gimnasio guardado: ${nuevoGimnasio.nombre}. " +
                                "Ahora marca las máquinas que tenéis."
                        )
                    }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            mensajeGuardado = null,
                            error = excepcion.message ?: "No se pudo guardar el gimnasio."
                        )
                    }
                }
        }
    }

    /**
     * @brief Importa desde el [CatalogoMaquinaria] las máquinas seleccionadas al
     * gimnasio del usuario.
     *
     * Si el gimnasio aún no está configurado, se crea uno por defecto con el nombre
     * genérico "Mi gimnasio" que el usuario puede renombrar después desde el
     * formulario de guardado. Las máquinas ya importadas con anterioridad se
     * ignoran para evitar duplicados (el identificador del catálogo es estable).
     *
     * @param idsSeleccionados Identificadores de catálogo de las máquinas a importar.
     */
    fun importarMaquinasDelCatalogo(idsSeleccionados: List<String>) {
        if (idsSeleccionados.isEmpty()) return
        viewModelScope.launch {
            val gimnasioActual = _estado.value.gimnasio
                ?: Gimnasio(
                    id = UUID.randomUUID().toString(),
                    nombre = "Mi gimnasio",
                    maquinas = emptyList()
                )
            val idsExistentes = gimnasioActual.maquinas.map { it.id }.toSet()
            val nuevasMaquinas = CatalogoMaquinaria.maquinas
                .filter { it.id in idsSeleccionados && it.id !in idsExistentes }
                .map { CatalogoMaquinaria.aMaquina(it) }
            if (nuevasMaquinas.isEmpty()) return@launch
            val gimnasioActualizado = gimnasioActual.copy(
                maquinas = gimnasioActual.maquinas + nuevasMaquinas
            )
            guardarGimnasioCasoUso.ejecutar(gimnasioActualizado)
                .onSuccess {
                    _estado.update {
                        it.copy(
                            error = null,
                            mensajeGuardado = if (nuevasMaquinas.size == 1) {
                                "1 máquina importada a tu parque."
                            } else {
                                "${nuevasMaquinas.size} máquinas importadas a tu parque."
                            }
                        )
                    }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            mensajeGuardado = null,
                            error = excepcion.message ?: "No se pudieron importar las máquinas."
                        )
                    }
                }
        }
    }

    /** Aplica un preset de cadena: nombre del centro y máquinas de sus marcas. */
    fun aplicarPresetCadena(preset: PresetCadena) {
        viewModelScope.launch {
            val actual = _estado.value.gimnasio
            val ids = PresetsCadenaGimnasio.idsPreseleccionados(preset)
            val materialPrevio = actual?.maquinas.orEmpty().filter { it.id.startsWith("material-") }
            val maquinas = CatalogoMaquinaria.maquinas.filter { it.id in ids }
                .map { CatalogoMaquinaria.aMaquina(it) } + materialPrevio
            val gimnasio = Gimnasio(
                id = actual?.id ?: UUID.randomUUID().toString(),
                nombre = preset.nombre,
                direccion = actual?.direccion,
                maquinas = maquinas
            )
            guardarGimnasioCasoUso.ejecutar(gimnasio)
                .onSuccess {
                    _estado.update {
                        it.copy(
                            error = null,
                            mensajeGuardado = "Cadena aplicada: ${preset.nombre}. " +
                                "Se han preseleccionado ${maquinas.size} máquinas y material; " +
                                "ajusta abajo las que no tengáis."
                        )
                    }
                }
                .onFailure { e ->
                    _estado.update {
                        it.copy(mensajeGuardado = null, error = e.message ?: "No se pudo aplicar el preset.")
                    }
                }
        }
    }

    /**
     * Pone un club del mapa como gimnasio del usuario: nombre y dirección del
     * club y preset de máquinas de su cadena, conservando el material suelto
     * ya marcado. El usuario ajusta después máquina a máquina con la imagen.
     */
    fun aplicarClub(club: ClubGimnasio) {
        val preset = CatalogoClubesGimnasio.presetDe(club)
        if (preset == null) {
            // Antes esto volvía en silencio y el botón parecía no responder.
            _estado.update {
                it.copy(
                    mensajeGuardado = null,
                    error = "«${club.nombre}» no tiene preset de máquinas en el catálogo, " +
                        "así que no se ha cambiado tu gimnasio."
                )
            }
            return
        }
        viewModelScope.launch {
            val actual = _estado.value.gimnasio
            val ids = PresetsCadenaGimnasio.idsPreseleccionados(preset)
            val materialPrevio = actual?.maquinas.orEmpty().filter { it.id.startsWith("material-") }
            val maquinas = CatalogoMaquinaria.maquinas.filter { it.id in ids }
                .map { CatalogoMaquinaria.aMaquina(it) } + materialPrevio
            val gimnasio = Gimnasio(
                id = actual?.id ?: UUID.randomUUID().toString(),
                nombre = club.nombre,
                direccion = club.direccion,
                maquinas = maquinas
            )
            guardarGimnasioCasoUso.ejecutar(gimnasio)
                .onSuccess {
                    _estado.update {
                        it.copy(
                            error = null,
                            mensajeGuardado = "Tu gimnasio ahora es ${club.nombre}. " +
                                "Se ha aplicado su preset de máquinas; ajusta abajo lo que no tengáis."
                        )
                    }
                }
                .onFailure { e ->
                    _estado.update {
                        it.copy(mensajeGuardado = null, error = e.message ?: "No se pudo poner ese gimnasio.")
                    }
                }
        }
    }

    /** Marca o desmarca una máquina del catálogo: «la tenemos / no la tenemos». */
    fun alternarMaquinaCatalogo(idCatalogo: String, laTenemos: Boolean) {
        viewModelScope.launch {
            val actual = _estado.value.gimnasio ?: Gimnasio(
                id = UUID.randomUUID().toString(), nombre = "Mi gimnasio", maquinas = emptyList()
            )
            val maquinas = if (laTenemos) {
                val entrada = CatalogoMaquinaria.maquinas.firstOrNull { it.id == idCatalogo }
                if (entrada == null || actual.maquinas.any { it.id == idCatalogo }) actual.maquinas
                else actual.maquinas + CatalogoMaquinaria.aMaquina(entrada)
            } else {
                actual.maquinas.filterNot { it.id == idCatalogo }
            }
            guardarGimnasioCasoUso.ejecutar(actual.copy(maquinas = maquinas))
                .onSuccess { _estado.update { it.copy(error = null) } }
                .onFailure { e -> _estado.update { it.copy(error = e.message ?: "No se pudo guardar la selección.") } }
        }
    }

    /** Marca material suelto con cantidad; cantidad 0 lo retira del parque. */
    fun guardarMaterial(material: MaterialSuelto, cantidad: Int) {
        viewModelScope.launch {
            val actual = _estado.value.gimnasio ?: Gimnasio(
                id = UUID.randomUUID().toString(), nombre = "Mi gimnasio", maquinas = emptyList()
            )
            val sinMaterial = actual.maquinas.filterNot { it.id == material.id }
            val maquinas = if (cantidad > 0) {
                sinMaterial + PresetsCadenaGimnasio.materialAMaquina(material, cantidad)
            } else sinMaterial
            guardarGimnasioCasoUso.ejecutar(actual.copy(maquinas = maquinas))
                .onSuccess { _estado.update { it.copy(error = null) } }
                .onFailure { e -> _estado.update { it.copy(error = e.message ?: "No se pudo guardar el material.") } }
        }
    }

    /**
     * @brief Consulta los ejercicios alternativos para una máquina concreta.
     * @param maquinaId Identificador de la máquina a sustituir.
     */
    fun consultarAlternativas(maquinaId: String) {
        viewModelScope.launch {
            _estado.update { it.copy(consultandoAlternativas = true, error = null) }
            alternativasMaquinaCasoUso.ejecutar(maquinaId, _estado.value.ejercicios)
                .onSuccess { alternativas ->
                    _estado.update {
                        it.copy(alternativas = alternativas, consultandoAlternativas = false)
                    }
                }
                .onFailure { excepcion ->
                    _estado.update {
                        it.copy(
                            alternativas = emptyList(),
                            consultandoAlternativas = false,
                            error = excepcion.message ?: "No se pudieron consultar las alternativas."
                        )
                    }
                }
        }
    }

    /**
     * @brief Cierra el panel de alternativas de la máquina.
     */
    fun cerrarAlternativas() {
        _estado.update { it.copy(alternativas = emptyList()) }
    }

    /**
     * @brief «Ver alternativas» de una máquina del catálogo: misma máquina de
     * otra marca libre en el parque marcado y ejercicios similares del mismo
     * músculo ejecutables con las máquinas o el material marcados. La
     * respuesta siempre se ve: el diálogo se abre con el resultado, aunque
     * sea «sin alternativas con tu parque actual».
     * @param idCatalogo Identificador de la entrada del catálogo consultada.
     */
    fun verAlternativasCatalogo(idCatalogo: String) {
        val entrada = CatalogoMaquinaria.maquinas.firstOrNull { it.id == idCatalogo }
        if (entrada == null) {
            _estado.update {
                it.copy(error = "Esa máquina ya no está en el catálogo; vuelve a abrir Gimnasio.")
            }
            return
        }
        val opciones = alternativasCatalogoCasoUso.ejecutar(
            entrada = entrada,
            parque = _estado.value.gimnasio?.maquinas.orEmpty(),
            catalogoEjercicios = _estado.value.ejercicios
        )
        _estado.update {
            it.copy(
                alternativasCatalogo = opciones,
                maquinaAlternativasNombre = entrada.nombre,
                error = null
            )
        }
    }

    /** Cierra el diálogo de alternativas del catálogo. */
    fun cerrarAlternativasCatalogo() {
        _estado.update {
            it.copy(alternativasCatalogo = emptyList(), maquinaAlternativasNombre = null)
        }
    }

    /**
     * @brief Descarta los avisos (error y confirmación) mostrados en la pantalla.
     */
    fun limpiarError() {
        _estado.update { it.copy(error = null, mensajeGuardado = null) }
    }
}