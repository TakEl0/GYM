/**
 * @file DetectorPuntosMediaPipe.kt
 * @brief Detector de pose con MediaPipe Tasks Vision, en el móvil.
 *
 * Extrae fotogramas del vídeo grabado con MediaMetadataRetriever (sin
 * CameraX en esta primera versión: primero vídeo grabado, después directo)
 * y pasa cada fotograma por Pose Landmarker en modo VIDEO. El vídeo nunca
 * sale del dispositivo y no se guarda copia alguna.
 *
 * El modelo `pose_landmarker_lite.task` se descarga en tiempo de compilación
 * a assets (ver app/build.gradle.kts); si no estuviera, [estaDisponible] es
 * falso y la pantalla lo dice en claro en vez de fingir un análisis.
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

    override val estaDisponible: Boolean
        get() = runCatching {
            context.assets.list("")?.contains(NOMBRE_MODELO) == true
        }.getOrDefault(false)

    override suspend fun detectarEnVideo(uriVideo: String): List<FotogramaPose> =
        withContext(Dispatchers.Default) {
            if (!estaDisponible) return@withContext emptyList()
            val opciones = PoseLandmarker.PoseLandmarkerOptions.builder()
                .setBaseOptions(
                    BaseOptions.builder().setModelAssetPath(NOMBRE_MODELO).build()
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
        /** Modelo ligero oficial de Pose Landmarker, en assets. */
        const val NOMBRE_MODELO: String = "pose_landmarker_lite.task"

        /** Muestreo del vídeo: ~10 fotogramas por segundo bastan para técnica. */
        const val INTERVALO_FOTOGRAMA_MS: Long = 100L
    }
}
