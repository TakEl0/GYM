/**
 * @file SesionTecnicaDirecto.kt
 * @brief Sesión de técnica en directo: conteo y avisos repetición a repetición.
 *
 * La cámara entrega fotogramas de pose uno a uno y esta sesión los acumula,
 * juzgándolos con exactamente el mismo motor y las mismas reglas versionadas
 * que el análisis de vídeo grabado ([AnalizarTecnicaCasoUso]). Así el directo
 * y el grabado nunca discrepan: una repetición cuenta y avisa igual en ambos.
 *
 * Sin dependencias de Android: entra [FotogramaPose] y sale [EstadoDirecto],
 * así se prueba con poses sintéticas. Los fotogramas viven solo en memoria
 * durante la sesión; no se guarda imagen ni vídeo alguno.
 */
package com.gym.app.domain.usecase.tecnica

import com.gym.app.domain.model.ArticulacionPrincipal
import com.gym.app.domain.model.FotogramaPose
import com.gym.app.domain.model.PatronMovimiento
import com.gym.app.domain.model.RepeticionTecnica
import com.gym.app.domain.model.ResumenTecnicaSerie

/**
 * @data class EstadoDirecto
 * @brief Lo que la pantalla enseña tras procesar cada fotograma en directo.
 * @param repeticionesCompletadas Repeticiones ya contadas en la sesión.
 * @param ultimaRepeticion Última repetición juzgada, con sus avisos, o null
 * si aún no se ha completado ninguna.
 * @param enRepeticion Verdadero si la articulación principal está ahora
 * mismo por debajo de la posición de partida (en pleno recorrido).
 * @param cuerpoVisible Verdadero si el último fotograma veía el cuerpo con
 * confianza suficiente para medir.
 * @param fotogramasFiables Fotogramas fiables acumulados en la sesión.
 */
data class EstadoDirecto(
    val repeticionesCompletadas: Int = 0,
    val ultimaRepeticion: RepeticionTecnica? = null,
    val enRepeticion: Boolean = false,
    val cuerpoVisible: Boolean = false,
    val fotogramasFiables: Int = 0
)

/**
 * @class SesionTecnicaDirecto
 * @brief Acumula fotogramas de la cámara y cuenta/juzga en directo.
 * @param ejercicioNombre Nombre del ejercicio, tal cual en el catálogo.
 * @param patron Patrón con cuyas reglas se juzga (todos los ejercicios: el
 * que no encaja en un patrón usa el general, sin inventar técnica).
 */
class SesionTecnicaDirecto(
    private val ejercicioNombre: String,
    private val patron: PatronMovimiento
) {

    private val analizar = AnalizarTecnicaCasoUso()
    private val configuracion = ReglasTecnica.configuracion(patron)
    private val fotogramas = mutableListOf<FotogramaPose>()
    private var ultimoResumen: ResumenTecnicaSerie? = null

    /**
     * @brief Procesa un fotograma de la cámara y devuelve el estado en vivo.
     *
     * Solo se acumulan fotogramas fiables y con instante creciente (el
     * detector en directo puede entregar resultados fuera de orden si se
     * satura; esos se descartan para no romper el conteo por histéresis).
     * El reanálisis completo en cada fotograma es barato: una serie son
     * cientos de fotogramas y el motor es aritmética de ángulos.
     */
    fun procesar(fotograma: FotogramaPose): EstadoDirecto {
        val cuerpoVisible = fotograma.esFiable
        if (cuerpoVisible &&
            (fotogramas.isEmpty() || fotograma.instanteMs > fotogramas.last().instanteMs)
        ) {
            fotogramas += fotograma
            ultimoResumen = analizar(ejercicioNombre, patron, fotogramas)
        }
        val resumen = ultimoResumen
        return EstadoDirecto(
            repeticionesCompletadas = resumen?.totalRepeticiones ?: 0,
            ultimaRepeticion = resumen?.repeticiones?.lastOrNull(),
            enRepeticion = cuerpoVisible && enPlenoRecorrido(fotograma),
            cuerpoVisible = cuerpoVisible,
            fotogramasFiables = fotogramas.size
        )
    }

    /**
     * @brief Resumen final de la sesión, para guardarlo en el historial igual
     * que un análisis de vídeo grabado. Sin fotogramas fiables, el resumen lo
     * dice en claro en su nota; no se inventa ninguna repetición.
     * @param fechaHoraEpochMs Cuándo se cierra la sesión (inyectable en tests).
     */
    fun resumenFinal(
        fechaHoraEpochMs: Long = System.currentTimeMillis()
    ): ResumenTecnicaSerie = analizar(
        ejercicioNombre = ejercicioNombre,
        patron = patron,
        fotogramas = fotogramas,
        fechaHoraEpochMs = fechaHoraEpochMs
    )

    /** Verdadero si la articulación principal está bajo la posición de partida. */
    private fun enPlenoRecorrido(fotograma: FotogramaPose): Boolean {
        val angulo = when (configuracion.articulacionPrincipal) {
            ArticulacionPrincipal.RODILLA -> GeometriaPose.anguloRodilla(fotograma)
            ArticulacionPrincipal.CADERA -> GeometriaPose.anguloCadera(fotograma)
            ArticulacionPrincipal.CODO -> GeometriaPose.anguloCodo(fotograma)
            ArticulacionPrincipal.HOMBRO -> GeometriaPose.anguloHombro(fotograma)
        } ?: return false
        return angulo < configuracion.umbralAltoGrados
    }
}
