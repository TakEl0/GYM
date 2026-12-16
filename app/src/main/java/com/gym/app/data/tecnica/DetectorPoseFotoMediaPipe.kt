/**
 * @file DetectorPoseFotoMediaPipe.kt
 * @brief Detector de pose en una foto de evolución, con MediaPipe en el móvil.
 *
 * Lee la foto privada de evolución, respeta su orientación EXIF, la
 * reduce solo para el análisis (la foto guardada sigue a máxima
 * resolución) y devuelve los 33 puntos corporales. La imagen nunca
 * sale del dispositivo ni se guarda copia alguna.
 */
package com.gym.app.data.tecnica

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.gym.app.data.repository.RepositorioFotosEvolucionRoom
import com.gym.app.domain.model.FotogramaPose
import com.gym.app.domain.model.PuntoCorporal
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * @class DetectorPoseFotoMediaPipe
 * @brief Pose de una foto de control para la comparación estructural.
 * @param context Contexto de aplicación para la carpeta privada y el modelo.
 */
class DetectorPoseFotoMediaPipe(private val context: Context) {

    /**
     * @brief Detecta la pose en la foto privada [nombreArchivo].
     * @return Fotograma con los 33 puntos, o null si la foto no existe,
     * no se puede leer o no se detecta una persona completa.
     */
    suspend fun detectarEnFoto(nombreArchivo: String): FotogramaPose? =
        withContext(Dispatchers.Default) {
            val archivo = File(
                RepositorioFotosEvolucionRoom.carpetaEvolucion(context),
                nombreArchivo
            )
            if (!archivo.exists()) return@withContext null
            val bitmap = cargarOrientado(archivo) ?: return@withContext null
            val opciones = PoseLandmarker.PoseLandmarkerOptions.builder()
                .setBaseOptions(
                    BaseOptions.builder()
                        .setModelAssetBuffer(ModeloPoseMediaPipe.obtener(context))
                        .build()
                )
                .setRunningMode(RunningMode.IMAGE)
                .setNumPoses(1)
                .setMinPoseDetectionConfidence(0.5f)
                .setMinPosePresenceConfidence(0.5f)
                .build()
            val detector = PoseLandmarker.createFromOptions(context, opciones)
            try {
                val resultado = detector.detect(BitmapImageBuilder(bitmap).build())
                val puntos = resultado.landmarks().firstOrNull()
                if (puntos.isNullOrEmpty()) {
                    null
                } else {
                    FotogramaPose(
                        instanteMs = 0L,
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
            } finally {
                runCatching { detector.close() }
                bitmap.recycle()
            }
        }

    /**
     * Carga la foto muestreada (lado máximo ~1600 px, suficiente para
     * pose) y la gira según su EXIF para que hombros y caderas salgan
     * donde están de verdad.
     */
    private fun cargarOrientado(archivo: File): Bitmap? {
        val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(archivo.absolutePath, limites)
        if (limites.outWidth <= 0 || limites.outHeight <= 0) return null
        var muestra = 1
        while (limites.outWidth / (muestra * 2) >= LADO_MAXIMO_PX ||
            limites.outHeight / (muestra * 2) >= LADO_MAXIMO_PX
        ) {
            muestra *= 2
        }
        val original = BitmapFactory.decodeFile(
            archivo.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = muestra }
        ) ?: return null
        val orientacion = runCatching {
            ExifInterface(archivo.absolutePath)
                .getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        val grados = when (orientacion) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (grados == 0f) return original
        val matriz = Matrix().apply { postRotate(grados) }
        val girado = Bitmap.createBitmap(
            original, 0, 0, original.width, original.height, matriz, true
        )
        if (girado !== original) original.recycle()
        return girado
    }

    companion object {
        /** Lado máximo de la copia de análisis; la foto guardada no se toca. */
        const val LADO_MAXIMO_PX: Int = 1600
    }
}
