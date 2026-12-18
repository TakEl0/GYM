/**
 * @file CatalogoGimnasioGYM.kt
 * @brief Catálogo seleccionable por cadena y marca con ilustración por tipo.
 *
 * La imagen de cada máquina es una ilustración propia por tipo de máquina
 * (icono sobre fondo de la paleta), no la foto oficial del fabricante: sirve
 * para reconocerla y marcar «la tenemos / no la tenemos» sin fingir una foto
 * de catálogo con derechos.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gym.app.domain.model.CatalogoMaquinaria
import com.gym.app.domain.model.ClubGimnasio
import com.gym.app.domain.model.Gimnasio
import com.gym.app.domain.model.Maquina
import com.gym.app.domain.model.MaterialSuelto
import com.gym.app.domain.model.PresetCadena
import com.gym.app.domain.model.PresetsCadenaGimnasio

/** Emoji ilustrativo por tipo de máquina o material. */
private fun ilustracion(nombre: String): String = when {
    nombre.contains("prensa", true) -> "🦵"
    nombre.contains("polea", true) || nombre.contains("jalón", true) || nombre.contains("jalon", true) -> "🪢"
    nombre.contains("mancuerna", true) -> "🏋️"
    nombre.contains("barra", true) -> "🏋️"
    nombre.contains("goma", true) || nombre.contains("banda", true) -> "🎗️"
    nombre.contains("kettlebell", true) -> "🔔"
    nombre.contains("cajón", true) || nombre.contains("cajon", true) -> "📦"
    nombre.contains("cinta", true) || nombre.contains("cardio", true) -> "🏃"
    nombre.contains("bici", true) -> "🚴"
    nombre.contains("remo", true) -> "🚣"
    else -> "⚙️"
}

@Composable
fun SeccionCatalogoGimnasio(
    gimnasio: Gimnasio,
    onPreset: (PresetCadena) -> Unit,
    onAlternarMaquina: (String, Boolean) -> Unit,
    onGuardarMaterial: (MaterialSuelto, Int) -> Unit,
    onVerGuia: (Maquina) -> Unit,
    onVerAlternativas: (String) -> Unit = {},
    onPonerClubComoMiGimnasio: (ClubGimnasio) -> Unit = {}
) {
    var marcaFiltro by remember { mutableStateOf<String?>(null) }
    val idsTenemos = gimnasio.maquinas.map { it.id }.toSet()
    val marcas = CatalogoMaquinaria.maquinas.mapNotNull { it.marca }.distinct().sorted()
    val visibles = CatalogoMaquinaria.maquinas.filter { marcaFiltro == null || it.marca == marcaFiltro }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            SeccionMapaGimnasios(
                nombreGimnasioActual = gimnasio.nombre,
                onPonerComoMiGimnasio = onPonerClubComoMiGimnasio
            )
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                TituloSeccionPremium(texto = "Tu cadena")
                Text(
                    "Elige tu cadena y se preseleccionan las máquinas de las marcas que declara. Luego ajusta viendo cada máquina.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PresetsCadenaGimnasio.cadenas) { preset ->
                        FilterChip(
                            selected = gimnasio.nombre == preset.nombre,
                            onClick = { onPreset(preset) },
                            label = { Text(preset.nombre) }
                        )
                    }
                }
                PresetsCadenaGimnasio.cadenas.firstOrNull { it.nombre == gimnasio.nombre }?.let {
                    Spacer(Modifier.height(8.dp))
                    AvisoPremium(texto = it.nota, tipo = TipoAvisoPremium.INFO)
                }
                Spacer(Modifier.height(12.dp))
                TituloSeccionPremium(texto = "Máquinas por marca")
                Text(
                    "Ilustración por tipo de máquina, no foto oficial. Marca solo las que tengáis de verdad: la rutina y las sustituciones usarán solo esas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(selected = marcaFiltro == null, onClick = { marcaFiltro = null }, label = { Text("Todas") })
                    }
                    items(marcas) { marca ->
                        FilterChip(
                            selected = marcaFiltro == marca,
                            onClick = { marcaFiltro = marca },
                            label = { Text(marca) }
                        )
                    }
                }
            }
        }
        items(visibles, key = { it.id }) { entrada ->
            val tenemos = entrada.id in idsTenemos
            TarjetaPremium(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                relleno = PaddingValues(12.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(64.dp).background(
                            MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp)
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(ilustracion(entrada.nombre), style = MaterialTheme.typography.headlineMedium)
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(entrada.nombre, fontWeight = FontWeight.SemiBold)
                        Text(
                            listOfNotNull(entrada.marca, entrada.modelo).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        ChipPremium(
                            texto = if (tenemos) "La tenemos" else "No la tenemos",
                            colorFondo = if (tenemos) {
                                MaterialTheme.colorScheme.tertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            colorTexto = if (tenemos) {
                                MaterialTheme.colorScheme.onTertiaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            icono = if (tenemos) Icons.Filled.Check else null
                        )
                        Row {
                            TextButton(
                                onClick = { onVerGuia(CatalogoMaquinaria.aMaquina(entrada)) },
                                modifier = Modifier.semantics {
                                    contentDescription = "Ver guía de ${entrada.nombre}"
                                }
                            ) {
                                Text("Ver guía")
                            }
                            TextButton(
                                onClick = { onVerAlternativas(entrada.id) },
                                modifier = Modifier.semantics {
                                    contentDescription =
                                        "Ver alternativas a ${entrada.nombre} con tu parque"
                                }
                            ) {
                                Text(
                                    "Ver alternativas",
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    Switch(
                        checked = tenemos,
                        onCheckedChange = { onAlternarMaquina(entrada.id, it) },
                        modifier = Modifier.semantics {
                            contentDescription = if (tenemos) {
                                "Quitar ${entrada.nombre} de tu parque"
                            } else {
                                "Añadir ${entrada.nombre} a tu parque"
                            }
                        }
                    )
                }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                Spacer(Modifier.height(8.dp))
                TituloSeccionPremium(texto = "Material suelto")
                Text(
                    "Mancuernas, discos, gomas y demás, con cantidad.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        items(PresetsCadenaGimnasio.material, key = { it.id }) { material ->
            val registrada = gimnasio.maquinas.firstOrNull { it.id == material.id }
            val cantidad = registrada?.nombre?.substringAfterLast(" x", "")?.toIntOrNull()
                ?: if (registrada != null) 1 else 0
            TarjetaPremium(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                relleno = PaddingValues(12.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(64.dp).background(
                            MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(14.dp)
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(ilustracion(material.nombre), style = MaterialTheme.typography.headlineMedium)
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(material.nombre, fontWeight = FontWeight.SemiBold)
                        Text(
                            material.detalle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onGuardarMaterial(material, (cantidad - 1).coerceAtLeast(0)) },
                        enabled = cantidad > 0
                    ) {
                        Icon(
                            Icons.Filled.Close,
                            contentDescription = "Quitar uno de ${material.nombre}" +
                                if (cantidad == 0) " (ya hay cero)" else ""
                        )
                    }
                    Text(
                        "$cantidad",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(onClick = { onGuardarMaterial(material, cantidad + 1) }) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = "Añadir uno de ${material.nombre}"
                        )
                    }
                    if (cantidad > 0) {
                        Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChipPremium(
                    texto = "${gimnasio.maquinas.size} máquinas y material en tu parque",
                    colorFondo = MaterialTheme.colorScheme.primaryContainer,
                    colorTexto = MaterialTheme.colorScheme.onPrimaryContainer,
                    icono = Icons.Filled.FitnessCenter
                )
            }
        }
    }
}
