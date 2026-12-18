/**
 * @file PantallaSaludGYM.kt
 * @brief Pantalla de salud: conexión con Health Connect y resumen.
 *
 * Muestra sueño, pasos, frecuencia cardíaca, peso y entrenamientos leídos
 * de Health Connect con permiso por tipo de dato. Si Health Connect no está
 * disponible o necesita actualización, lo explica en claro y la app sigue
 * funcionando igual sin él.
 *
 * Huawei, en claro: Huawei Health no sincroniza con Health Connect de forma
 * oficial, así que GYM trae su propio conector oficial Huawei Health
 * Service Kit (OAuth HUAWEI ID, solo lectura). Sin credenciales aprobadas
 * por Huawei la tarjeta lo dice y no finge funcionar; la alternativa de
 * puente de terceros (Health Sync, de pago tras prueba) sigue explicada.
 */
package com.gym.app.presentation.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.EstadoHealthConnect
import com.gym.app.domain.model.EstadoHuawei
import com.gym.app.domain.model.ResumenSalud
import com.gym.app.domain.usecase.salud.formatearDuracion
import com.gym.app.domain.usecase.salud.formatearPasos
import com.gym.app.presentation.viewmodel.SaludViewModel

/**
 * @brief Pantalla de salud con Health Connect.
 * @param contenedor Contenedor de dependencias.
 * @param alVolver Acción para volver atrás.
 */
@Composable
fun PantallaSaludGYM(
    contenedor: ContenedorDependencias,
    alVolver: () -> Unit = {}
) {
    val viewModel: SaludViewModel = viewModel { SaludViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current

    val lanzadorPermisos = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) {
        viewModel.refrescar()
    }

    // Resultado visible de acciones que antes podían fallar en silencio
    // (abrir Play Store o el navegador de Huawei, desvincular).
    var avisoAccion by remember { mutableStateOf<Pair<String, TipoAvisoPremium>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        EncabezadoPantallaPremium(
            titulo = "Salud",
            subtitulo = "Tu sueño, pasos, pulsaciones, peso y " +
                "entrenamientos desde Health Connect, el almacén de " +
                "salud de tu móvil. Tú decides qué compartes, dato a dato."
        )
        Spacer(modifier = Modifier.height(16.dp))

        avisoAccion?.let { (texto, tipo) ->
            AvisoPremium(texto = texto, tipo = tipo)
            Spacer(modifier = Modifier.height(16.dp))
        }
        estado.error?.let { mensajeError ->
            AvisoPremium(texto = mensajeError, tipo = TipoAvisoPremium.ERROR)
            Spacer(modifier = Modifier.height(16.dp))
        }
        if (estado.cargando) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = "Leyendo tu salud en el móvil…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // Mientras lee no se enseña el estado anterior (el inicial
        // dice «no disponible» aunque Health Connect esté bien).
        if (!estado.cargando) {
            when (estado.estadoHealthConnect) {
                EstadoHealthConnect.NO_DISPONIBLE -> TarjetaAvisoSalud(
                    titulo = "Health Connect no está disponible en este móvil",
                    texto = "Necesita Android 8 o superior con la app Health Connect " +
                        "(en Android 14 ya viene integrada). MMG Performance funciona igual sin " +
                        "él: tus entrenos, dieta y peso se guardan en el móvil."
                )

                EstadoHealthConnect.ACTUALIZACION_NECESARIA -> {
                    TarjetaAvisoSalud(
                        titulo = "Health Connect necesita actualizarse",
                        texto = "Instala o actualiza Health Connect desde Play Store y " +
                            "vuelve aquí para conectar. Mientras tanto, MMG Performance funciona " +
                            "igual sin él."
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val abierto = runCatching {
                                contexto.startActivity(
                                    Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse(
                                            "market://details?id=com.google.android.apps.healthdata"
                                        )
                                    )
                                )
                            }.isSuccess
                            avisoAccion = if (abierto) {
                                null
                            } else {
                                "No se ha podido abrir Play Store en este " +
                                    "móvil. Busca «Health Connect» en Play " +
                                    "Store, actualízalo y vuelve aquí." to
                                    TipoAvisoPremium.ERROR
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Abrir Health Connect en Play Store")
                    }
                }

                EstadoHealthConnect.DISPONIBLE -> {
                    if (estado.permisosConcedidos.isEmpty()) {
                        TarjetaAvisoSalud(
                            titulo = "Conecta tu salud",
                            texto = "Al conectar, Android te enseñará qué datos pide MMG Performance " +
                                "(sueño, pasos, pulsaciones, peso y entrenamientos) y " +
                                "podrás aceptar solo los que quieras. Tus sesiones de " +
                                "MMG Performance se escribirán en Health Connect para que aparezcan " +
                                "en tu sistema de salud."
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { lanzadorPermisos.launch(viewModel.permisosAPedir) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text("Conectar con Health Connect")
                        }
                    } else {
                        ChipPremium(
                            texto = "Health Connect conectado · " +
                                "${estado.permisosConcedidos.size} de " +
                                "${estado.totalPermisos} permisos",
                            colorFondo = MaterialTheme.colorScheme.tertiaryContainer,
                            colorTexto = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        TarjetaResumenSalud(estado.resumen)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { lanzadorPermisos.launch(viewModel.permisosAPedir) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Text("Revisar permisos")
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            when (estado.estadoHuawei) {
                EstadoHuawei.SIN_CREDENCIALES -> TarjetaAvisoSalud(
                    titulo = "Reloj Huawei: conector en preparación",
                    texto = "MMG Performance ya trae el conector oficial Huawei Health Service " +
                        "Kit para leer pasos, calorías, distancia, pulso, SpO2, " +
                        "estrés, peso y sueño de tu reloj sin puentes de pago. " +
                        "Falta la aprobación de Huawei a la solicitud de la app: " +
                        "en cuanto llegue, aquí aparecerá el botón para vincular " +
                        "tu cuenta. Mientras tanto, la vía que funciona hoy es un " +
                        "puente de terceros, por ejemplo Health Sync: Huawei " +
                        "Health -> Health Sync -> Health Connect -> MMG Performance. Es de " +
                        "pago tras la prueba y es decisión tuya."
                )

                EstadoHuawei.SIN_CONECTAR -> {
                    TarjetaAvisoSalud(
                        titulo = "Conecta tu reloj Huawei",
                        texto = "Vincula tu cuenta HUAWEI ID y MMG Performance leerá pasos, " +
                            "calorías, distancia, pulso, SpO2, estrés, peso y " +
                            "sueño de Huawei Health, solo lectura. En claro: " +
                            "Huawei solo comparte los datos generados después de " +
                            "vincular la cuenta, sin historial anterior."
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val url = viewModel.urlConectarHuawei()
                            val abierto = url != null && runCatching {
                                contexto.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                )
                            }.isSuccess
                            avisoAccion = if (abierto) {
                                "Se ha abierto el navegador para vincular tu " +
                                    "cuenta Huawei. Al terminar, vuelve a esta " +
                                    "pantalla: tus datos aparecerán aquí." to
                                    TipoAvisoPremium.INFO
                            } else {
                                "No se ha podido abrir la vinculación de " +
                                    "Huawei en este móvil. Inténtalo de nuevo " +
                                    "en un rato; tus datos no se han tocado." to
                                    TipoAvisoPremium.ERROR
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Vincular cuenta Huawei")
                    }
                }

                EstadoHuawei.CONECTADO -> {
                    TarjetaAvisoSalud(
                        titulo = "Huawei conectado",
                        texto = "Tu reloj Huawei alimenta la tarjeta de salud y al " +
                            "entrenador IA. Recuerda: solo hay datos desde que " +
                            "vinculaste la cuenta, Huawei no comparte el historial " +
                            "anterior."
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (estado.permisosConcedidos.isEmpty()) {
                        TarjetaResumenSalud(estado.resumen)
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.desconectarHuawei()
                            avisoAccion = "Huawei desvinculado. MMG Performance " +
                                "ya no lee datos de tu reloj; lo registrado " +
                                "en la app sigue guardado." to
                                TipoAvisoPremium.EXITO
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Desvincular Huawei")
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = alVolver,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Volver")
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

/**
 * @brief Tarjeta con el resumen de salud leído de Health Connect.
 * @param resumen Resumen con los datos disponibles (null = sin dato).
 */
@Composable
fun TarjetaResumenSalud(resumen: ResumenSalud) {
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            TituloSeccionPremium(texto = "Tu salud")
            Spacer(modifier = Modifier.height(8.dp))
            if (resumen.vacio) {
                Text(
                    text = "Todavía no hay datos en Health Connect. Cuando tu " +
                        "reloj o tus apps escriban sueño, pasos o entrenamientos, " +
                        "aparecerán aquí.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FilaDatoSalud(
                    "Sueño anoche",
                    resumen.minutosSuenoAnoche?.let { formatearDuracion(it) }
                )
                FilaDatoSalud(
                    "Pasos hoy",
                    resumen.pasosHoy?.let { formatearPasos(it) }
                )
                FilaDatoSalud(
                    "Pulsaciones hoy",
                    resumen.frecuenciaCardiacaMediaHoy?.let { media ->
                        val ultima = resumen.frecuenciaCardiacaUltima
                        if (ultima != null) "media $media ppm · última $ultima ppm"
                        else "media $media ppm"
                    } ?: resumen.frecuenciaCardiacaUltima?.let { "última $it ppm" }
                )
                FilaDatoSalud(
                    "Peso",
                    resumen.pesoUltimoKg?.let { "%.1f kg".format(it) }
                )
                FilaDatoSalud(
                    "Calorías activas hoy",
                    resumen.caloriasHoyKcal?.let { "%.0f kcal".format(it) }
                )
                FilaDatoSalud(
                    "Distancia hoy",
                    resumen.distanciaHoyMetros?.let {
                        if (it >= 1000) "%.2f km".format(it / 1000) else "%.0f m".format(it)
                    }
                )
                FilaDatoSalud(
                    "SpO2",
                    resumen.spo2Ultimo?.let { "%.0f %%".format(it) }
                )
                FilaDatoSalud(
                    "Estrés",
                    resumen.estresUltimo?.let { "%.0f / 100".format(it) }
                )
                FilaDatoSalud(
                    "Entrenamientos (7 días)",
                    resumen.entrenamientosSemana?.let { total ->
                        val minutos = resumen.minutosEntrenamientoSemana ?: 0
                        "$total · ${formatearDuracion(minutos)}"
                    }
                )
            }
        }
    }
}

/**
 * @brief Fila etiqueta/valor de un dato de salud; se omite si no hay dato.
 * @param etiqueta Nombre del dato.
 * @param valor Valor formateado, o null si no hay dato.
 */
@Composable
private fun FilaDatoSalud(etiqueta: String, valor: String?) {
    if (valor == null) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = valor,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * @brief Tarjeta de aviso en lenguaje llano.
 * @param titulo Título del aviso.
 * @param texto Explicación.
 */
@Composable
private fun TarjetaAvisoSalud(titulo: String, texto: String) {
    TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = titulo,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = texto,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
