/**
 * @file CopiaSeguridadViewModel.kt
 * @brief ViewModel de la pantalla de copia de seguridad local.
 *
 * Flujo en dos pasos, sin sorpresas:
 * - Exportar: construye el JSON completo y se lo entrega a la pantalla,
 *   que lo guarda donde el usuario elija (SAF) o lo comparte.
 * - Importar: primero se lee y valida el archivo y se enseña el resumen;
 *   solo tras la confirmación explícita del usuario se restaura, y la
 *   restauración es atómica (si falla, quedan los datos que había).
 * Nunca se borra ni se reemplaza nada sin esa confirmación.
 */
package com.gym.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.CopiaSeguridad
import com.gym.app.domain.model.ResumenCopiaSeguridad
import com.gym.app.domain.repository.RepositorioCopiaSeguridad
import com.gym.app.domain.usecase.copia.FormatoCopiaSeguridad
import com.gym.app.domain.usecase.copia.ResultadoLecturaCopia
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * @brief Estado de la pantalla de copia de seguridad.
 * @property trabajando True mientras se exporta, se lee o se restaura.
 * @property mensaje Mensaje de éxito en lenguaje llano, si lo hay.
 * @property error Motivo de error en lenguaje llano, si lo hay.
 * @property resumenPendiente Resumen de la copia leída y validada que
 * espera la confirmación explícita del usuario; null si no hay ninguna.
 */
data class EstadoCopiaSeguridad(
    val trabajando: Boolean = false,
    val mensaje: String? = null,
    val error: String? = null,
    val resumenPendiente: ResumenCopiaSeguridad? = null
)

/**
 * @brief ViewModel de copia de seguridad.
 * @param repositorio Puerto de copia local (inyectable para pruebas).
 */
class CopiaSeguridadViewModel(
    private val repositorio: RepositorioCopiaSeguridad
) : ViewModel() {

    /** Constructor desde el contenedor de dependencias de la app. */
    constructor(contenedor: ContenedorDependencias) :
        this(contenedor.repositorioCopiaSeguridad)

    private val _estado = MutableStateFlow(EstadoCopiaSeguridad())
    val estado: StateFlow<EstadoCopiaSeguridad> = _estado.asStateFlow()

    /** Copia validada que espera confirmación; nunca se restaura sola. */
    private var copiaPendiente: CopiaSeguridad? = null

    /**
     * Construye el texto JSON de la copia completa.
     * @param alListo Recibe el JSON y el resumen de lo exportado cuando
     * está listo; la pantalla decide si guardarlo o compartirlo.
     */
    fun exportar(alListo: (textoJson: String, resumen: ResumenCopiaSeguridad) -> Unit) {
        if (_estado.value.trabajando) return
        _estado.update { it.copy(trabajando = true, mensaje = null, error = null) }
        viewModelScope.launch {
            try {
                val copia = repositorio.exportar(System.currentTimeMillis())
                val texto = FormatoCopiaSeguridad.codificar(copia)
                _estado.update { it.copy(trabajando = false) }
                alListo(texto, FormatoCopiaSeguridad.resumenDe(copia))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _estado.update {
                    it.copy(
                        trabajando = false,
                        error = "No se pudo crear la copia: " +
                            (error.message ?: "error inesperado") +
                            ". Tus datos siguen como estaban."
                    )
                }
            }
        }
    }

    /**
     * Avisa de que el archivo de copia quedó guardado o compartido.
     * @param resumen Resumen de lo exportado, para el mensaje.
     */
    fun copiaGuardada(resumen: ResumenCopiaSeguridad) {
        _estado.update {
            it.copy(
                mensaje = "Copia creada con ${resumen.totalRegistros} " +
                    "registros. Guárdala donde quieras: es tuya y no se " +
                    "ha subido a ningún sitio.",
                error = null
            )
        }
    }

    /**
     * Avisa de un fallo al guardar o compartir el archivo ya creado.
     * @param motivo Motivo en lenguaje llano.
     */
    fun falloAlGuardar(motivo: String) {
        _estado.update { it.copy(error = motivo, mensaje = null) }
    }

    /**
     * Lee y valida el archivo elegido, sin tocar ningún dato. Si es una
     * copia válida, deja su resumen esperando confirmación explícita.
     * @param texto Contenido del archivo elegido por el usuario.
     */
    fun analizarImportacion(texto: String) {
        if (_estado.value.trabajando) return
        _estado.update { it.copy(mensaje = null, error = null) }
        when (val resultado = FormatoCopiaSeguridad.decodificar(
            texto = texto,
            versionBaseDatosActual = repositorio.versionBaseDatos
        )) {
            is ResultadoLecturaCopia.Valida -> {
                copiaPendiente = resultado.copia
                _estado.update { it.copy(resumenPendiente = resultado.resumen) }
            }
            is ResultadoLecturaCopia.Invalida -> {
                copiaPendiente = null
                _estado.update {
                    it.copy(resumenPendiente = null, error = resultado.motivo)
                }
            }
        }
    }

    /** Descarta la copia pendiente sin tocar ningún dato. */
    fun cancelarImportacion() {
        copiaPendiente = null
        _estado.update { it.copy(resumenPendiente = null) }
    }

    /**
     * Restaura la copia pendiente tras la confirmación explícita del
     * usuario. La restauración es atómica: si falla, quedan los datos
     * que había y se explica en claro.
     */
    fun confirmarRestauracion() {
        val copia = copiaPendiente ?: return
        if (_estado.value.trabajando) return
        _estado.update { it.copy(trabajando = true, mensaje = null, error = null) }
        viewModelScope.launch {
            try {
                repositorio.restaurar(copia)
                copiaPendiente = null
                _estado.update {
                    it.copy(
                        trabajando = false,
                        resumenPendiente = null,
                        mensaje = "Copia restaurada. Tus datos son ahora " +
                            "los de la copia; cierra y abre las pantallas " +
                            "para verlos actualizados."
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _estado.update {
                    it.copy(
                        trabajando = false,
                        error = "No se pudo restaurar la copia: " +
                            (error.message ?: "error inesperado") +
                            ". No se ha perdido nada: tus datos siguen " +
                            "como estaban antes de intentarlo."
                    )
                }
            }
        }
    }

    /** Limpia el mensaje o el error mostrado. */
    fun limpiarAvisos() {
        _estado.update { it.copy(mensaje = null, error = null) }
    }
}
