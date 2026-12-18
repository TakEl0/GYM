/**
 * @file ComponentesBorradorSesionGYM.kt
 * @brief Aviso en Inicio del entreno sin terminar que se puede retomar.
 *
 * Si la app se cerró a mitad de sesión (o se salió sin finalizar), el
 * entreno no se pierde: aquí se enseña con su rutina, sus series y hace
 * cuánto fue, con «Continuar entreno» para retomarlo tal cual y
 * «Descartar» con confirmación para tirarlo de verdad.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gym.app.di.ContenedorDependencias
import kotlinx.coroutines.launch

/**
 * @brief Tarjeta «Entreno sin terminar» del inicio, si hay uno guardado.
 *
 * Sin borrador no pinta nada. Las series se cuentan de la sesión real
 * guardada en local; descartar pide confirmación porque borra esas
 * series, y si el descarte falla se dice en la propia tarjeta con
 * reintento, sin que el aviso desaparezca como si nada.
 *
 * @param contenedor Contenedor de dependencias de la aplicación.
 * @param alNavegar Navegación por ruta para continuar el entreno.
 */
@Composable
internal fun TarjetaEntrenoSinTerminar(
    contenedor: ContenedorDependencias,
    alNavegar: (String) -> Unit
) {
    val borrador by contenedor.repositorioBorradorSesion
        .observarBorrador()
        .collectAsStateWithLifecycle(initialValue = null)
    val borradorActual = borrador ?: return

    val flujoSeries = remember(borradorActual.sesionId) {
        contenedor.repositorioSerieRealizada
            .observarPorSesion(borradorActual.sesionId)
    }
    val series by flujoSeries.collectAsStateWithLifecycle(initialValue = null)

    var confirmarDescarte by remember { mutableStateOf(false) }
    var descartando by remember { mutableStateOf(false) }
    var errorDescarte by remember { mutableStateOf<String?>(null) }
    val alcance = rememberCoroutineScope()

    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.FitnessCenter,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Entreno sin terminar",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = borradorActual.nombreRutina,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            val numeroSeries = series?.size
            Text(
                text = when {
                    numeroSeries == null ->
                        "Última actividad ${borradorActual.textoAntiguedad(System.currentTimeMillis())}. " +
                            "Tus series están guardadas en el móvil."
                    numeroSeries == 0 ->
                        "Sin series todavía, última actividad " +
                            "${borradorActual.textoAntiguedad(System.currentTimeMillis())}. " +
                            "Puedes continuarlo o descartarlo."
                    else ->
                        "$numeroSeries serie(s) guardada(s), última actividad " +
                            "${borradorActual.textoAntiguedad(System.currentTimeMillis())}. " +
                            "Continúalo donde lo dejaste."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            errorDescarte?.let { mensaje ->
                Spacer(modifier = Modifier.height(10.dp))
                AvisoPremium(texto = mensaje, tipo = TipoAvisoPremium.ERROR)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        alNavegar(
                            "${RutasSegundoNivelGYM.SESION_ACTIVA}/" +
                                borradorActual.rutinaId
                        )
                    },
                    enabled = !descartando,
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Continuar entreno",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = { confirmarDescarte = true },
                    enabled = !descartando,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = if (descartando) "Descartando…" else "Descartar",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
    Spacer(modifier = Modifier.height(16.dp))

    if (confirmarDescarte) {
        AlertDialog(
            onDismissRequest = { confirmarDescarte = false },
            title = { Text("¿Descartar este entreno?") },
            text = {
                Text(
                    text = "Se borrarán las series guardadas de " +
                        "«${borradorActual.nombreRutina}» y no quedará en " +
                        "tu historial. Esto no se puede deshacer."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmarDescarte = false
                        if (!descartando) {
                            descartando = true
                            errorDescarte = null
                            alcance.launch {
                                contenedor.descartarBorradorSesionCasoUso
                                    .ejecutar()
                                    .onFailure {
                                        errorDescarte =
                                            "No se pudo descartar el entreno. " +
                                                "Vuelve a intentarlo."
                                    }
                                descartando = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text(
                        "Descartar",
                        color = MaterialTheme.colorScheme.onError
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmarDescarte = false }) {
                    Text(
                        "Seguir luego",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        )
    }
}
