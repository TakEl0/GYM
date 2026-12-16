/**
 * @file DetectorPuntosMediaPipe.kt
 * @brief Detector de pose con MediaPipe Tasks Vision, en el móvil.
 *
 * Extrae fotogramas del vídeo grabado con MediaMetadataRetriever (sin
 * CameraX en esta primera versión: primero vídeo grabado, después directo)
 * y pasa cada fotograma por Pose Landmarker en modo VIDEO. El vídeo nunca
 * sale del dispositivo y no se guarda copia alguna.
 *
 * El modelo ligero oficial (~5,8 MB) se descarga una sola vez en el móvil
 * la primera vez que se analiza un vídeo y queda guardado en local; a partir
 * de ahí todo funciona sin conexión. Lo único que viaja por la red es el
 * modelo de Google, nunca el vídeo del usuario.
 */
package com.gym.app.data.tecnica

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.gym.app.domain.model.FotogramaPose
import com.gym.app.domain.model.PuntoCorporal
import com.gym.app.domain.repository.DetectorPuntosCorporales
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * @class DetectorPuntosMediaPipe
 * @brief Implementación MediaPipe de [DetectorPuntosCorporales].
 * @param context Contexto de aplicación para assets y ContentResolver.
 */
class DetectorPuntosMediaPipe(private val context: Context) : DetectorPuntosCorporales {

    /** Siempre disponible: el modelo se descarga en el primer análisis. */
    override val estaDisponible: Boolean = true

    /** Archivo local donde queda guardado el modelo tras descargarlo. */
    private val archivoModelo: java.io.File
        get() = java.io.File(context.filesDir, NOMBRE_MODELO)

    /**
     * Descarga el modelo oficial si aún no está en el móvil.
     * @return Bytes del modelo listos para MediaPipe.
     */
    private fun obtenerModelo(): java.nio.ByteBuffer {
        val archivo = archivoModelo
        if (!archivo.exists() || archivo.length() == 0L) {
            val url = java.net.URI(URL_MODELO).toURL()
            url.openStream().use { entrada ->
                archivo.outputStream().use { salida -> entrada.copyTo(salida) }
            }
        }
        val bytes = archivo.readBytes()
        return java.nio.ByteBuffer.allocateDirect(bytes.size).apply {
            put(bytes)
            flip()
        }
    }

    override suspend fun detectarEnVideo(uriVideo: String): List<FotogramaPose> =
        withContext(Dispatchers.Default) {
            val opciones = PoseLandmarker.PoseLandmarkerOptions.builder()
                .setBaseOptions(
                    BaseOptions.builder().setModelAssetBuffer(obtenerModelo()).build()
                )
                .setRunningMode(RunningMode.VIDEO)
                .setNumPoses(1)
                .setMinPoseDetectionConfidence(0.5f)
                .setMinPosePresenceConfidence(0.5f)
                .setMinTrackingConfidence(0.5f)
                .build()
            val detector = PoseLandmarker.createFromOptions(context, opciones)
            val recuperador = MediaMetadataRetriever()
            try {
                recuperador.setDataSource(context, Uri.parse(uriVideo))
                val duracionMs = recuperador
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                if (duracionMs <= 0L) return@withContext emptyList()

                val fotogramas = mutableListOf<FotogramaPose>()
                var instanteMs = 0L
                while (instanteMs <= duracionMs) {
                    val bitmap: Bitmap? = recuperador.getFrameAtTime(
                        instanteMs * 1000L,
                        MediaMetadataRetriever.OPTION_CLOSEST
                    )
                    if (bitmap != null) {
                        val imagen = BitmapImageBuilder(bitmap).build()
                        val resultado = detector.detectForVideo(imagen, instanteMs)
                        val puntos = resultado.landmarks().firstOrNull()
                        if (puntos != null && puntos.isNotEmpty()) {
                            fotogramas += FotogramaPose(
                                instanteMs = instanteMs,
                                puntos = puntos.map { punto ->
                                    PuntoCorporal(
                                        x = punto.x().toDouble(),
                                        y = punto.y().toDouble(),
                                        z = punto.z().toDouble(),
                                        visibilidad = punto.visibility()
                                            .map { it.toDouble() }
                                            .orElse(1.0)
                                    )
                                }
                            )
                        }
                        bitmap.recycle()
                    }
                    instanteMs += INTERVALO_FOTOGRAMA_MS
                }
                fotogramas
            } finally {
                runCatching { recuperador.release() }
                runCatching { detector.close() }
            }
        }

    companion object {
        /** Modelo ligero oficial de Pose Landmarker, guardado en local. */
        const val NOMBRE_MODELO: String = "pose_landmarker_lite.task"

        /** URL oficial del modelo ligero en el almacenamiento de Google. */
        const val URL_MODELO: String =
            "https://storage.googleapis.com/mediapipe-models/pose_landmarker/" +
                "pose_landmarker_lite/float16/1/pose_landmarker_lite.task"

        /** Muestreo del vídeo: ~10 fotogramas por segundo bastan para técnica. */
        const val INTERVALO_FOTOGRAMA_MS: Long = 100L
    }
}
