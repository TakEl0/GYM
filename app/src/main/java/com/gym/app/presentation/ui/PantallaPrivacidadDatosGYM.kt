/**
 * @file PantallaPrivacidadDatosGYM.kt
 * @brief Pantalla «Tus datos y privacidad».
 *
 * En lenguaje llano y con los datos delante: dónde vive todo, qué sale
 * del móvil (hoy ningún dato personal), cuántos registros hay de verdad
 * por tipo, exportación legible en CSV y borrado total local con
 * confirmación fuerte (escribir BORRAR). Sin cuenta no hay nadie a
 * quien pedirle el borrado: lo hace el usuario, aquí, cuando quiera.
 */
package com.gym.app.presentation.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.ResumenCopiaSeguridad
import com.gym.app.domain.usecase.datos.DatosLocalesGYM
import com.gym.app.domain.usecase.datos.PALABRA_CONFIRMACION_BORRADO
import com.gym.app.presentation.viewmodel.PrivacidadDatosViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * @brief Pantalla de datos y privacidad.
 * @param contenedor Contenedor de dependencias.
 * @param alVolver Acción para volver atrás.
 */
@Composable
fun PantallaPrivacidadDatosGYM(
    contenedor: ContenedorDependencias,
    alVolver: () -> Unit = {}
) {
    val viewModel: PrivacidadDatosViewModel =
        viewModel { PrivacidadDatosViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()

    var textoCsvParaGuardar by remember { mutableStateOf<String?>(null) }
    var mostrarBorrado by remember { mutableStateOf(false) }
    var confirmacion by remember { mutableStateOf("") }

    val lanzadorGuardarCsv = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val texto = textoCsvParaGuardar
        textoCsvParaGuardar = null
        if (uri == null || texto == null) {
            // El usuario canceló el selector: no pasa nada.
            return@rememberLauncherForActivityResult
        }
        alcance.launch {
            val guardado = withContext(Dispatchers.IO) {
                runCatching {
                    contexto.contentResolver.openOutputStream(uri, "wt")
                        ?.use { salida ->
                            // BOM para que Excel lea bien las tildes.
                            salida.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                            salida.write(texto.toByteArray(Charsets.UTF_8))
                        }
                        ?: error("No se pudo abrir el archivo elegido.")
                }.isSuccess
            }
            if (guardado) {
                viewModel.csvGuardado()
            } else {
                viewModel.falloAlGuardar(
                    "No se pudo guardar el CSV en el sitio elegido. " +
                        "Prueba con otra carpeta."
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        EncabezadoPantallaPremium(
            titulo = "Tus datos y privacidad",
            subtitulo = "Sin letra pequeña: qué guarda MMG Performance, " +
                "dónde, qué sale del móvil y cómo llevártelo o " +
                "borrarlo todo."
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (estado.trabajando) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = "Trabajando con tus datos…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
        estado.mensaje?.let { mensaje ->
            AvisoPremium(texto = mensaje, tipo = TipoAvisoPremium.EXITO)
            Spacer(modifier = Modifier.height(16.dp))
        }
        estado.error?.let { error ->
            AvisoPremium(texto = error, tipo = TipoAvisoPremium.ERROR)
            Spacer(modifier = Modifier.height(16.dp))
        }

        DatosLocalesGYM.apartadosPrivacidad.forEach { apartado ->
            TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = apartado.titulo,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = apartado.texto,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
        TituloSeccionPremium(texto = "Lo que hay guardado ahora mismo")
        Spacer(modifier = Modifier.height(8.dp))
        val resumen = estado.resumen
        if (resumen == null) {
            AvisoPremium(
                texto = if (estado.trabajando) {
                    "Contando tus registros en el móvil…"
                } else {
                    "Todavía no se ha podido contar lo que hay guardado. " +
                        "Sal de esta pantalla y vuelve a entrar para " +
                        "reintentarlo; no se ha tocado ningún dato."
                },
                tipo = TipoAvisoPremium.INFO
            )
        } else {
            TarjetaConteosDatos(resumen = resumen)
        }
        Spacer(modifier = Modifier.height(16.dp))

        TituloSeccionPremium(texto = "Llevarte tus datos en un archivo legible")
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Un CSV que se abre en Excel o LibreOffice: peso, " +
                "medidas, agua, adherencia, sesiones, series, comidas, " +
                "rutinas, tests de tiempo y técnica. Para restaurar la " +
                "app entera en otro móvil, la copia completa está en " +
                "Herramientas → Copia de seguridad.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                viewModel.exportarCsv { texto, nombreArchivo ->
                    textoCsvParaGuardar = texto
                    lanzadorGuardarCsv.launch(nombreArchivo)
                }
            },
            enabled = !estado.trabajando,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Save,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text("Guardar mis datos en CSV")
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "Borrar todo lo de este móvil",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Borra perfil, rutinas, sesiones, comidas, peso, " +
                "medidas, fotos de evolución y todo lo demás que MMG Performance " +
                "guarda aquí. No hay vuelta atrás: si quieres conservar " +
                "algo, crea antes la copia de seguridad. Lo que vive " +
                "fuera de la app (Health Connect, Huawei, copias que " +
                "guardaste) no se toca, y tu sesión no se cierra.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = {
                confirmacion = ""
                mostrarBorrado = true
            },
            enabled = !estado.trabajando,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.DeleteForever,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text("Borrar todos mis datos de este móvil")
        }

        Spacer(modifier = Modifier.height(24.dp))
        OutlinedButton(
            onClick = alVolver,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Volver")
        }
        Spacer(modifier = Modifier.height(16.dp))
    }

    if (mostrarBorrado) {
        val total = estado.resumen?.totalRegistros
        AlertDialog(
            onDismissRequest = { mostrarBorrado = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("¿Borrar todo, de verdad?") },
            text = {
                Column {
                    Text(
                        text = "Se borrarán " +
                            (if (total != null) "$total registros y " else "") +
                            "las fotos de evolución de este móvil. " +
                            "No se puede deshacer. Para confirmar, " +
                            "escribe $PALABRA_CONFIRMACION_BORRADO:"
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = confirmacion,
                        onValueChange = { confirmacion = it },
                        label = { Text("Escribe $PALABRA_CONFIRMACION_BORRADO") },
                        supportingText = {
                            Text(
                                "El botón «Sí, borrar todo» se activa " +
                                    "cuando escribas " +
                                    "$PALABRA_CONFIRMACION_BORRADO tal cual."
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        mostrarBorrado = false
                        viewModel.borrarTodo(confirmacion)
                    },
                    enabled = DatosLocalesGYM.esConfirmacionBorrado(confirmacion)
                ) {
                    Text(
                        text = "Sí, borrar todo",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarBorrado = false }) {
                    Text("Cancelar, no tocar nada")
                }
            }
        )
    }
}

/** Conteos reales por tipo de dato, solo los que tienen registros. */
@Composable
private fun TarjetaConteosDatos(resumen: ResumenCopiaSeguridad) {
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = "${resumen.totalRegistros} registros en este móvil",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            val conDatos = resumen.conteos.filter { it.cantidad > 0 }
            if (conDatos.isEmpty()) {
                Text(
                    text = "Todavía no hay nada guardado: la app está " +
                        "como recién instalada.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                conDatos.forEach { conteo ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = conteo.etiqueta,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = conteo.cantidad.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }
    }
}
