/**
 * @file RepositorioAnalisisTecnica.kt
 * @brief Puertos del análisis de técnica: detector de pose y persistencia.
 *
 * El detector vive tras una interfaz para que el motor de reglas no dependa
 * de MediaPipe ni de Android: la implementación real extrae puntos del vídeo
 * en el móvil y el vídeo nunca sale del dispositivo.
 */
package com.gym.app.domain.repository

import com.gym.app.domain.model.FotogramaPose
import com.gym.app.domain.model.ResumenTecnicaSerie
import kotlinx.coroutines.flow.Flow

/**
 * @interface DetectorPuntosCorporales
 * @brief Extrae los 33 puntos corporales de un vídeo grabado, en el móvil.
 */
interface DetectorPuntosCorporales {

    /** Verdadero si el detector está listo (modelo disponible en el móvil). */
    val estaDisponible: Boolean

    /**
     * @brief Detecta la pose fotograma a fotograma en un vídeo local.
     * @param uriVideo Uri del vídeo elegido por el usuario en su galería.
     * @return Fotogramas con pose, en orden temporal. Vacío si no se ve a nadie.
     */
    suspend fun detectarEnVideo(uriVideo: String): List<FotogramaPose>
}

/**
 * @interface RepositorioAnalisisTecnica
 * @brief Guarda en local los resúmenes de técnica (nunca el vídeo).
 */
interface RepositorioAnalisisTecnica {

    /** Guarda un resumen de serie analizada. */
    suspend fun guardar(resumen: ResumenTecnicaSerie)

    /** Historial de análisis, del más reciente al más antiguo. */
    fun observarHistorial(): Flow<List<ResumenTecnicaSerie>>

    /** Elimina un análisis por su id. */
    suspend fun eliminar(id: String)
}
