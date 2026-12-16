/**
 * @file OverlayPoseDirecto.kt
 * @brief Dibujo de los puntos corporales sobre la vista previa de la cámara.
 *
 * La vista previa (PreviewView en modo FILL_CENTER) recorta la imagen para
 * llenar la pantalla, así que un punto normalizado (0..1) de la imagen
 * analizada no cae en el mismo sitio de la pantalla sin corregir el recorte.
 * [mapearPuntoOverlay] hace esa corrección y el espejo de la cámara frontal;
 * es lógica pura y se prueba sin Android.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.gym.app.domain.model.FotogramaPose
import com.gym.app.domain.model.PuntoCorporal

/**
 * @brief Mapea un punto normalizado de la imagen analizada a píxeles de la
 * vista previa con recorte FILL_CENTER.
 * @param x Posición horizontal normalizada en la imagen (0..1).
 * @param y Posición vertical normalizada en la imagen (0..1).
 * @param anchoVista Ancho de la vista previa en píxeles.
 * @param altoVista Alto de la vista previa en píxeles.
 * @param anchoImagen Ancho de la imagen analizada, ya girada a vertical.
 * @param altoImagen Alto de la imagen analizada, ya girada a vertical.
 * @param espejo Verdadero con cámara frontal: la vista previa se ve en
 * espejo pero la imagen analizada no, así que la x se invierte.
 * @return Coordenadas en píxeles dentro de la vista (pueden caer fuera si el
 * punto quedó en la zona recortada; el lienzo lo recorta solo).
 */
fun mapearPuntoOverlay(
    x: Double,
    y: Double,
    anchoVista: Float,
    altoVista: Float,
    anchoImagen: Int,
    altoImagen: Int,
    espejo: Boolean
): Offset {
    if (anchoVista <= 0f || altoVista <= 0f || anchoImagen <= 0 || altoImagen <= 0) {
        return Offset.Zero
    }
    val xEfectiva = if (espejo) 1.0 - x else x
    // FILL_CENTER: escala hasta cubrir la vista y centra el recorte.
    val escala = maxOf(anchoVista / anchoImagen, altoVista / altoImagen)
    val anchoEscalado = anchoImagen * escala
    val altoEscalado = altoImagen * escala
    val desplazamientoX = (anchoVista - anchoEscalado) / 2f
    val desplazamientoY = (altoVista - altoEscalado) / 2f
    return Offset(
        x = desplazamientoX + (xEfectiva * anchoEscalado).toFloat(),
        y = desplazamientoY + (y * altoEscalado).toFloat()
    )
}

/** Conexiones del esqueleto que se dibujan (índices oficiales de MediaPipe). */
private val CONEXIONES_ESQUELETO: List<Pair<Int, Int>> = listOf(
    11 to 12, 11 to 13, 13 to 15, 12 to 14, 14 to 16,
    11 to 23, 12 to 24, 23 to 24,
    23 to 25, 25 to 27, 27 to 29, 27 to 31,
    24 to 26, 26 to 28, 28 to 30, 28 to 32
)

/**
 * @brief Lienzo con el esqueleto detectado sobre la vista previa.
 * Solo dibuja puntos vistos con confianza; si el cuerpo no se ve, no dibuja
 * nada y la pantalla ya avisa en texto de que hay que colocarse en cuadro.
 * @param fotograma Último fotograma de pose, o null si aún no hay detección.
 * @param anchoImagen Ancho de la imagen analizada, ya girada a vertical.
 * @param altoImagen Alto de la imagen analizada, ya girada a vertical.
 * @param espejo Verdadero con cámara frontal.
 */
@Composable
fun OverlayPoseDirecto(
    fotograma: FotogramaPose?,
    anchoImagen: Int,
    altoImagen: Int,
    espejo: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val puntos = fotograma?.puntos ?: return@Canvas
        fun posicion(punto: PuntoCorporal): Offset = mapearPuntoOverlay(
            x = punto.x,
            y = punto.y,
            anchoVista = size.width,
            altoVista = size.height,
            anchoImagen = anchoImagen,
            altoImagen = altoImagen,
            espejo = espejo
        )
        CONEXIONES_ESQUELETO.forEach { (desde, hasta) ->
            val a = puntos.getOrNull(desde)
            val b = puntos.getOrNull(hasta)
            if (a != null && b != null &&
                a.visibilidad >= FotogramaPose.VISIBILIDAD_MINIMA &&
                b.visibilidad >= FotogramaPose.VISIBILIDAD_MINIMA
            ) {
                drawLine(
                    color = Color(0xFF7FD4C1),
                    start = posicion(a),
                    end = posicion(b),
                    strokeWidth = 6f
                )
            }
        }
        puntos.forEach { punto ->
            if (punto.visibilidad >= FotogramaPose.VISIBILIDAD_MINIMA) {
                drawCircle(
                    color = Color.White,
                    radius = 7f,
                    center = posicion(punto)
                )
                drawCircle(
                    color = Color(0xFF0E5A6D),
                    radius = 4f,
                    center = posicion(punto)
                )
            }
        }
    }
}
