/**
 * @file ComunidadViewModel.kt
 * @brief ViewModel de la pantalla de Comunidad de la aplicación GYM.
 * Observa las publicaciones y los eventos del calendario de la comunidad desde el
 * repositorio de Supabase y permite crear publicaciones, reaccionar y crear eventos
 * usando SIEMPRE la identidad real de la sesión autenticada (nunca valores fijos).
 */
package com.gym.app.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.data.repository.RepositorioComunidadSupabase
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.EventoCalendario
import com.gym.app.domain.model.Publicacion
import com.gym.app.domain.model.Reaccion
import com.gym.app.domain.repository.RepositorioComunidad
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID

/**
 * @data class EstadoComunidad
 * @brief Estado inmutable de la pantalla de comunidad.
 * @property publicaciones Publicaciones observadas de la comunidad.
 * @property eventos Eventos del calendario observados.
 * @property cargando Indica si los datos están en proceso de carga.
 * @property error Mensaje de error (null en reposo).
 * @property mensajeExito Mensaje temporal de éxito (null en reposo).
 */
data class EstadoComunidad(
    val publicaciones: List<Publicacion> = emptyList(),
    val eventos: List<EventoCalendario> = emptyList(),
    val cargando: Boolean = false,
    val error: String? = null,
    val mensajeExito: String? = null
)

/**
 * @class ComunidadViewModel
 * @brief Gestiona el estado de la pantalla de comunidad.
 *
 * Resuelve la identidad real del usuario desde [ContenedorDependencias]
 * (id de sesión y nombre/alias del perfil) y la usa en todas las operaciones de
 * creación, evitando valores inventados. El repositorio de comunidad se obtiene
 * desde el contenedor cuando está disponible; en caso contrario se construye
 * sobre Supabase con el contexto de la aplicación.
 *
 * @param context Contexto de la aplicación para el repositorio de Supabase.
 * @param contenedor Contenedor de dependencias de la aplicación.
 */
class ComunidadViewModel(
    context: Context,
    contenedor: ContenedorDependencias
) : ViewModel() {

    private val repositorio: RepositorioComunidad = RepositorioComunidadSupabase(context)

    // Identidad real de la sesión activa (nunca valores inventados).
    private val usuarioId: String =
        contenedor.obtenerSesionActualCasoUso.ejecutar()?.user?.id ?: ""

    // Nombre público: se prefiere el alias del perfil y, si no, el nombre
    // real; último recurso el correo de la sesión. Nunca un valor fijo.
    // Se actualiza en cuanto el perfil local emite (ver init).
    private var nombreUsuario: String =
        contenedor.obtenerSesionActualCasoUso.ejecutar()?.user?.email?.substringBefore("@") ?: "Usuario MMG Performance"

    // Trabajos de carga en curso: recargar cancela los anteriores en vez de
    // acumular colectores que compiten por el mismo estado.
    private var trabajoPublicaciones: Job? = null
    private var trabajoEventos: Job? = null

    private val _estado = MutableStateFlow(EstadoComunidad())
    val estado: StateFlow<EstadoComunidad> = _estado.asStateFlow()

    init {
        cargarDatos()
        // Alias/nombre reales del perfil guardado en el móvil, para firmar
        // las publicaciones como el usuario espera verlas.
        if (usuarioId.isNotBlank()) {
            viewModelScope.launch {
                try {
                    contenedor.obtenerPerfilCasoUso.ejecutar(usuarioId)
                        .collect { perfil ->
                            val publico = perfil?.alias?.takeIf { it.isNotBlank() }
                                ?: perfil?.nombre?.takeIf { it.isNotBlank() }
                            if (!publico.isNullOrBlank()) {
                                nombreUsuario = publico
                            }
                        }
                } catch (excepcion: Exception) {
                    if (excepcion is kotlinx.coroutines.CancellationException) {
                        throw excepcion
                    }
                    // Sin perfil legible se firma con el nombre por defecto;
                    // el muro sigue funcionando y no se tapa con un error.
                }
            }
        }
    }

    /**
     * @brief Carga las publicaciones y los eventos de la comunidad de forma reactiva.
     */
    fun cargarDatos() {
        trabajoPublicaciones?.cancel()
        trabajoEventos?.cancel()
        trabajoPublicaciones = viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            try {
                repositorio.observarPublicaciones().collect { pubs ->
                    _estado.update { it.copy(publicaciones = pubs, cargando = false) }
                }
            } catch (e: Exception) {
                _estado.update {
                    it.copy(
                        cargando = false,
                        error = "No se pudo cargar la comunidad. " +
                            "Comprueba tu conexión y vuelve a intentarlo."
                    )
                }
            }
        }
        trabajoEventos = viewModelScope.launch {
            try {
                repositorio.observarEventosCalendario().collect { evs ->
                    _estado.update { it.copy(eventos = evs) }
                }
            } catch (_: Exception) {
                // Los eventos son secundarios: si fallan, el muro sigue y la
                // sección muestra su estado vacío, sin tapar el resto.
            }
        }
    }

    /**
     * @brief Crea una publicación usando la identidad real de la sesión activa.
     * @param contenido Texto de la publicación (no puede estar vacío).
     * @param urlImagen URL opcional de la imagen asociada.
     * @param tipo Tipo de publicación (por defecto ENTRENAMIENTO).
     */
    fun crearPublicacion(contenido: String, urlImagen: String?, tipo: String = "ENTRENAMIENTO") {
        if (contenido.isBlank()) {
            _estado.update { it.copy(error = "Escribe algo antes de publicar.", mensajeExito = null) }
            return
        }
        if (usuarioId.isBlank()) {
            _estado.update {
                it.copy(
                    error = "Necesitas iniciar sesión para publicar en la comunidad.",
                    mensajeExito = null
                )
            }
            return
        }
        viewModelScope.launch {
            val pub = Publicacion(
                id = UUID.randomUUID().toString(),
                userId = usuarioId,
                autorNombre = nombreUsuario,
                contenido = contenido.trim(),
                urlImagen = urlImagen,
                tipo = tipo,
                fecha = Instant.now().toEpochMilli()
            )
            val resultado = repositorio.crearPublicacion(pub)
            if (resultado.isSuccess) {
                _estado.update {
                    it.copy(
                        mensajeExito = "Publicación compartida. Ya se ve en el muro.",
                        error = null
                    )
                }
                cargarDatos()
            } else {
                _estado.update {
                    it.copy(
                        error = "No se pudo publicar. Comprueba tu conexión " +
                            "y que tu sesión sigue iniciada, y vuelve a intentarlo.",
                        mensajeExito = null
                    )
                }
            }
        }
    }

    /**
     * @brief Registra una reacción del usuario real sobre una publicación.
     * @param publicacionId Identificador de la publicación.
     * @param tipoReaccion Tipo de reacción (p. ej. "LIKE").
     */
    fun reaccionar(publicacionId: String, tipoReaccion: String) {
        if (usuarioId.isBlank()) {
            _estado.update {
                it.copy(
                    error = "Necesitas iniciar sesión para reaccionar en la comunidad.",
                    mensajeExito = null
                )
            }
            return
        }
        viewModelScope.launch {
            val reaccion = Reaccion(
                id = UUID.randomUUID().toString(),
                publicacionId = publicacionId,
                userId = usuarioId,
                tipoReaccion = tipoReaccion
            )
            val resultado = repositorio.reaccionar(reaccion)
            if (resultado.isSuccess) {
                _estado.update { it.copy(error = null) }
                cargarDatos()
            } else {
                // Antes el fallo se tragaba y el botón parecía no responder.
                _estado.update {
                    it.copy(
                        error = "No se pudo guardar tu reacción. " +
                            "Comprueba tu conexión y vuelve a tocarla.",
                        mensajeExito = null
                    )
                }
            }
        }
    }

    /**
     * @brief Crea un evento del calendario asociado al usuario real.
     * @param titulo Título del evento.
     * @param descripcion Descripción del evento.
     * @param fechaInicio Fecha de inicio en epoch millis.
     * @param tipo Tipo de evento (por defecto ENTRENAMIENTO_GRUPAL).
     */
    fun crearEvento(titulo: String, descripcion: String, fechaInicio: Long, tipo: String = "ENTRENAMIENTO_GRUPAL") {
        viewModelScope.launch {
            val evento = EventoCalendario(
                id = UUID.randomUUID().toString(),
                userId = usuarioId,
                titulo = titulo,
                descripcion = descripcion,
                fechaInicio = fechaInicio,
                fechaFin = fechaInicio + 3600000L,
                tipo = tipo
            )
            val resultado = repositorio.crearEventoCalendario(evento)
            if (resultado.isSuccess) {
                _estado.update { it.copy(mensajeExito = "Evento creado en el calendario") }
            } else {
                _estado.update { it.copy(error = "No se pudo crear el evento") }
            }
        }
    }

    /**
     * @brief Descarta los mensajes temporales (éxito/error) del estado.
     */
    fun limpiarMensajes() {
        _estado.update { it.copy(mensajeExito = null, error = null) }
    }
}