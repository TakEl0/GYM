/**
 * @file DetectorPoseDirectoMediaPipe.kt
 * @brief Detector de pose en directo con MediaPipe Tasks Vision (LIVE_STREAM).
 *
 * Recibe fotogramas de la cámara (CameraX) ya girados a vertical, los pasa
 * por Pose Landmarker en el móvil y entrega los 33 puntos por callback. El
 * vídeo nunca sale del dispositivo ni se guarda: cada fotograma se analiza
 * en memoria y se descarta.
 */
package com.gym.app.data.tecnica

import android.content.Context
import android.graphics.Bitmap
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.gym.app.domain.model.FotogramaPose
import com.gym.app.domain.model.PuntoCorporal

/**
 * @class DetectorPoseDirectoMediaPipe
 * @brief Pose Landmarker en modo directo, con resultado asíncrono.
 * @param context Contexto de aplicación para el modelo local.
 * @param alDetectar Callback con cada fotograma de pose detectado. Se llama
 * desde un hilo interno de MediaPipe, no desde el principal.
 * @param alFallar Callback si el detector falla en directo, con el motivo.
 */
class DetectorPoseDirectoMediaPipe(
    context: Context,
    private val alDetectar: (FotogramaPose) -> Unit,
    private val alFallar: (String) -> Unit
) {

    private val detector: PoseLandmarker

    /** Último instante enviado: MediaPipe exige instantes crecientes. */
    @Volatile
    private var ultimoInstanteMs: Long = -1L

    init {
        val opciones = PoseLandmarker.PoseLandmarkerOptions.builder()
            .setBaseOptions(
                BaseOptions.builder()
                    .setModelAssetBuffer(ModeloPoseMediaPipe.obtener(context))
                    .build()
            )
            .setRunningMode(RunningMode.LIVE_STREAM)
            .setNumPoses(1)
            .setMinPoseDetectionConfidence(0.5f)
            .setMinPosePresenceConfidence(0.5f)
            .setMinTrackingConfidence(0.5f)
            .setResultListener { resultado, _ ->
                val puntos = resultado.landmarks().firstOrNull()
                if (!puntos.isNullOrEmpty()) {
                    alDetectar(
                        FotogramaPose(
                            instanteMs = resultado.timestampMs(),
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
                    )
                }
            }
            .setErrorListener { error ->
                alFallar(error.message ?: "error desconocido del detector")
            }
            .build()
        detector = PoseLandmarker.createFromOptions(context, opciones)
    }

    /**
     * @brief Envía un fotograma de cámara al detector, sin bloquear.
     * Si el instante no crece respecto al anterior se descarta: MediaPipe
     * rechaza instantes repetidos o hacia atrás en modo directo.
     * @param bitmap Fotograma ya girado a vertical.
     * @param instanteMs Milisegundos desde el inicio de la sesión.
     */
    fun detectar(bitmap: Bitmap, instanteMs: Long) {
        if (instanteMs <= ultimoInstanteMs) return
        ultimoInstanteMs = instanteMs
        runCatching {
            detector.detectAsync(BitmapImageBuilder(bitmap).build(), instanteMs)
        }.onFailure { error ->
            alFallar(error.message ?: "error desconocido del detector")
        }
    }

    /** Libera el detector. La sesión en directo no debe seguir tras cerrar. */
    fun cerrar() {
        runCatching { detector.close() }
    }
}
