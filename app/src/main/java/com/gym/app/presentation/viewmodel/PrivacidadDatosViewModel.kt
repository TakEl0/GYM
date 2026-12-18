/**
 * @file PrivacidadDatosViewModel.kt
 * @brief ViewModel de «Tus datos y privacidad».
 *
 * Tres cosas, sin sorpresas:
 * - Enseñar cuántos registros hay de verdad en el móvil, por tipo.
 * - Exportar esos datos en un CSV legible que el usuario guarda donde
 *   quiera (la copia que restaura la app sigue siendo el JSON).
 * - Borrar todo lo local, solo tras la confirmación fuerte de escribir
 *   BORRAR, dejando la app como recién instalada (también se reinicia
 *   el onboarding, conservando el tema elegido).
 */
package com.gym.app.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.PreferenciasGYM
import com.gym.app.domain.model.ResumenCopiaSeguridad
import com.gym.app.domain.repository.RepositorioBorradorSesion
import com.gym.app.domain.repository.RepositorioCopiaSeguridad
import com.gym.app.domain.repository.RepositorioPreferencias
import com.gym.app.domain.usecase.copia.FormatoCopiaSeguridad
import com.gym.app.domain.usecase.datos.DatosLocalesGYM
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * @brief Estado de la pantalla de datos y privacidad.
 * @property trabajando True mientras se cuenta, se exporta o se borra.
 * @property resumen Conteos reales de lo guardado; null hasta contar.
 * @property mensaje Mensaje de éxito en lenguaje llano, si lo hay.
 * @property error Motivo de error en lenguaje llano, si lo hay.
 * @property borradoHecho True tras borrar todo (la pantalla lo enseña).
 */
data class EstadoPrivacidadDatos(
    val trabajando: Boolean = false,
    val resumen: ResumenCopiaSeguridad? = null,
    val mensaje: String? = null,
    val error: String? = null,
    val borradoHecho: Boolean = false
)

/**
 * @brief ViewModel de datos y privacidad.
 * @param repositorioDatos Puerto de datos locales (conteos y borrado).
 * @param repositorioPreferencias Preferencias, para reiniciar el
 * onboarding tras el borrado conservando el tema.
 * @param repositorioBorradorSesion Borrador del entreno sin terminar,
 * que el borrado total también se lleva (opcional en pruebas).
 */
class PrivacidadDatosViewModel(
    private val repositorioDatos: RepositorioCopiaSeguridad,
    private val repositorioPreferencias: RepositorioPreferencias,
    private val repositorioBorradorSesion: RepositorioBorradorSesion? = null
) : ViewModel() {

    /** Constructor desde el contenedor de dependencias de la app. */
    constructor(contenedor: ContenedorDependencias) : this(
        contenedor.repositorioCopiaSeguridad,
        contenedor.repositorioPreferencias,
        contenedor.repositorioBorradorSesion
    )

    private val _estado = MutableStateFlow(EstadoPrivacidadDatos())
    val estado: StateFlow<EstadoPrivacidadDatos> = _estado.asStateFlow()

    init {
        contarDatos()
    }

    /** Cuenta los registros reales guardados en el móvil, por tipo. */
    fun contarDatos() {
        if (_estado.value.trabajando) return
        _estado.update { it.copy(trabajando = true) }
        viewModelScope.launch {
            try {
                val copia = repositorioDatos.exportar(System.currentTimeMillis())
                _estado.update {
                    it.copy(
                        trabajando = false,
                        resumen = FormatoCopiaSeguridad.resumenDe(copia)
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _estado.update {
                    it.copy(
                        trabajando = false,
                        error = "No se pudieron contar tus datos: " +
                            (error.message ?: "error inesperado") + "."
                    )
                }
            }
        }
    }

    /**
     * Construye el CSV legible con los datos actuales.
     * @param alListo Recibe el texto CSV y el nombre de archivo sugerido;
     * la pantalla decide dónde guardarlo.
     */
    fun exportarCsv(alListo: (textoCsv: String, nombreArchivo: String) -> Unit) {
        if (_estado.value.trabajando) return
        _estado.update { it.copy(trabajando = true, mensaje = null, error = null) }
        viewModelScope.launch {
            try {
                val ahora = System.currentTimeMillis()
                val copia = repositorioDatos.exportar(ahora)
                val texto = DatosLocalesGYM.generarCsv(copia)
                _estado.update {
                    it.copy(
                        trabajando = false,
                        resumen = FormatoCopiaSeguridad.resumenDe(copia)
                    )
                }
                alListo(texto, DatosLocalesGYM.nombreArchivoCsv(ahora))
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _estado.update {
                    it.copy(
                        trabajando = false,
                        error = "No se pudo crear el archivo CSV: " +
                            (error.message ?: "error inesperado") +
                            ". Tus datos siguen como estaban."
                    )
                }
            }
        }
    }

    /** Avisa de que el CSV quedó guardado donde el usuario eligió. */
    fun csvGuardado() {
        _estado.update {
            it.copy(
                mensaje = "Archivo CSV guardado con tus datos. Es tuyo: " +
                    "no se ha subido a ningún sitio.",
                error = null
            )
        }
    }

    /** Avisa de un fallo al guardar el CSV ya creado. */
    fun falloAlGuardar(motivo: String) {
        _estado.update { it.copy(error = motivo, mensaje = null) }
    }

    /**
     * Borra todos los datos locales si la confirmación escrita es la
     * palabra exacta. Sin esa palabra no se toca nada, aunque se llame.
     * @param confirmacionEscrita Lo que el usuario escribió en el diálogo.
     */
    fun borrarTodo(confirmacionEscrita: String) {
        if (_estado.value.trabajando) return
        if (!DatosLocalesGYM.esConfirmacionBorrado(confirmacionEscrita)) {
            _estado.update {
                it.copy(
                    error = "No se ha borrado nada: para confirmar hay " +
                        "que escribir BORRAR tal cual.",
                    mensaje = null
                )
            }
            return
        }
        _estado.update { it.copy(trabajando = true, mensaje = null, error = null) }
        viewModelScope.launch {
            try {
                val resultado = repositorioDatos.borrarTodosLosDatosLocales()
                // El entreno sin terminar también se borra: si quedara el
                // borrador, Inicio ofrecería continuar un entreno cuyas
                // series ya no existen.
                repositorioBorradorSesion?.limpiarBorrador()
                // Como recién instalada: onboarding de nuevo, mismo tema.
                val temaActual = repositorioPreferencias
                    .observarPreferencias().first().modoTema
                repositorioPreferencias.guardarPreferencias(
                    PreferenciasGYM(modoTema = temaActual)
                )
                val copiaVacia = repositorioDatos.exportar(System.currentTimeMillis())
                _estado.update {
                    it.copy(
                        trabajando = false,
                        borradoHecho = true,
                        resumen = FormatoCopiaSeguridad.resumenDe(copiaVacia),
                        mensaje = "Datos borrados de este móvil: " +
                            "${resultado.registrosBorrados} registros y " +
                            "${resultado.fotosBorradas} fotos de " +
                            "evolución. La app queda como recién " +
                            "instalada. Lo que vive fuera (Health " +
                            "Connect, Huawei, copias que guardaste) " +
                            "no se ha tocado."
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _estado.update {
                    it.copy(
                        trabajando = false,
                        error = "No se pudo completar el borrado: " +
                            (error.message ?: "error inesperado") +
                            ". Vuelve a intentarlo; si sigue fallando, " +
                            "desinstalar la app borra también sus datos."
                    )
                }
            }
        }
    }
}
