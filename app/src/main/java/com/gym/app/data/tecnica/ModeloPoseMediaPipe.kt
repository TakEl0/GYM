/**
 * @file ModeloPoseMediaPipe.kt
 * @brief Modelo ligero de Pose Landmarker compartido por grabado y directo.
 *
 * El modelo oficial (~5,8 MB) se descarga una sola vez en el móvil la
 * primera vez que se analiza técnica —grabada o en directo— y queda en
 * local; a partir de ahí todo funciona sin conexión. Lo único que viaja por
 * la red es el modelo de Google, nunca vídeo del usuario.
 */
package com.gym.app.data.tecnica

import android.content.Context
import java.io.File
import java.net.URI
import java.nio.ByteBuffer

/** Acceso al modelo de pose guardado en el almacenamiento interno. */
internal object ModeloPoseMediaPipe {

    /** Modelo ligero oficial de Pose Landmarker, guardado en local. */
    const val NOMBRE_MODELO: String = "pose_landmarker_lite.task"

    /** URL oficial del modelo ligero en el almacenamiento de Google. */
    const val URL_MODELO: String =
        "https://storage.googleapis.com/mediapipe-models/pose_landmarker/" +
            "pose_landmarker_lite/float16/1/pose_landmarker_lite.task"

    /**
     * Descarga el modelo oficial si aún no está en el móvil.
     * Debe llamarse fuera del hilo principal.
     * @return Bytes del modelo listos para MediaPipe.
     */
    fun obtener(context: Context): ByteBuffer {
        val archivo = File(context.filesDir, NOMBRE_MODELO)
        if (!archivo.exists() || archivo.length() == 0L) {
            URI(URL_MODELO).toURL().openStream().use { entrada ->
                archivo.outputStream().use { salida -> entrada.copyTo(salida) }
            }
        }
        val bytes = archivo.readBytes()
        return ByteBuffer.allocateDirect(bytes.size).apply {
            put(bytes)
            flip()
        }
    }
}
