/**
 * @file MapaGimnasiosGYM.kt
 * @brief Mapa de gimnasios de cadenas con OpenStreetMap (osmdroid), sin coste.
 *
 * Pinta los clubes verificados de [CatalogoClubesGimnasio] sobre teselas de
 * OpenStreetMap con su atribución, filtro por cadena y distancia opcional: la
 * ubicación solo se pide si el usuario toca «Cerca de mí» y nunca es
 * obligatoria. Tocar un pin o una tarjeta permite poner ese club como
 * gimnasio, aplicando su preset de máquinas y material.
 */
package com.gym.app.presentation.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.gym.app.domain.model.CatalogoClubesGimnasio
import com.gym.app.domain.model.ClubGimnasio
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

/** Última ubicación conocida si hay permiso; null en caso contrario. */
private fun ultimaUbicacion(contexto: Context): GeoPoint? {
    val concedido = ContextCompat.checkSelfPermission(
        contexto, Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    if (!concedido) return null
    val gestor = contexto.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val ubicacion = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .firstNotNullOfOrNull { proveedor ->
            runCatching { gestor.getLastKnownLocation(proveedor) }.getOrNull()
        } ?: return null
    return GeoPoint(ubicacion.latitude, ubicacion.longitude)
}

/**
 * Sección «Mapa de gimnasios»: mapa OSM con pines, filtro por cadena,
 * distancia opcional y lista de clubes para poner uno como tu gimnasio.
 *
 * @param nombreGimnasioActual Nombre del gimnasio configurado, para marcarlo.
 * @param onPonerComoMiGimnasio Acción al elegir un club como gimnasio propio.
 */
@Composable
fun SeccionMapaGimnasios(
    nombreGimnasioActual: String?,
    onPonerComoMiGimnasio: (ClubGimnasio) -> Unit
) {
    val contexto = LocalContext.current
    var cadenaFiltro by remember { mutableStateOf<String?>(null) }
    var ambitoFiltro by remember { mutableStateOf<String?>(null) }
    var ubicacion by remember { mutableStateOf<GeoPoint?>(null) }
    var clubSeleccionado by remember { mutableStateOf<ClubGimnasio?>(null) }
    var avisoUbicacion by remember { mutableStateOf<String?>(null) }

    val pedirUbicacion = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            ubicacion = ultimaUbicacion(contexto)
            avisoUbicacion = if (ubicacion == null) {
                "Permiso dado, pero aún no hay ubicación conocida. Prueba en unos segundos."
            } else null
        } else {
            avisoUbicacion = "Sin ubicación también funciona: ordeno por cercanía a Elche."
        }
    }

    val visibles = CatalogoClubesGimnasio.ordenar(
        CatalogoClubesGimnasio.filtrar(cadena = cadenaFiltro, ambito = ambitoFiltro),
        ubicacion?.latitude, ubicacion?.longitude
    )

    Column(Modifier.padding(horizontal = 16.dp)) {
        TituloSeccionPremium(texto = "Mapa de gimnasios")
        Text(
            "${CatalogoClubesGimnasio.clubes.size} clubes de cadena verificados en Elche, " +
                "provincia de Alicante, Valencia y Castellón. Toca un pin y ponlo como tu " +
                "gimnasio: se aplica su preset de máquinas y material.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = cadenaFiltro == null,
                    onClick = { cadenaFiltro = null },
                    label = { Text("Todas") }
                )
            }
            items(CatalogoClubesGimnasio.cadenas()) { cadena ->
                FilterChip(
                    selected = cadenaFiltro == cadena,
                    onClick = { cadenaFiltro = if (cadenaFiltro == cadena) null else cadena },
                    label = { Text(cadena) }
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FilterChip(
                    selected = ambitoFiltro == null,
                    onClick = { ambitoFiltro = null },
                    label = { Text("Toda la Comunidad") }
                )
            }
            items(CatalogoClubesGimnasio.ambitos()) { ambito ->
                FilterChip(
                    selected = ambitoFiltro == ambito,
                    onClick = { ambitoFiltro = if (ambitoFiltro == ambito) null else ambito },
                    label = { Text(ambito) }
                )
            }
        }
        Text(
            "Mostrando ${visibles.size} de ${CatalogoClubesGimnasio.clubes.size} clubes",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp)
        )
        Spacer(Modifier.height(8.dp))

        val mapa = remember {
            Configuration.getInstance().userAgentValue = contexto.packageName
            MapView(contexto).apply {
                setTileSource(TileSourceFactory.MAPNIK)
                setMultiTouchControls(true)
                controller.setZoom(11.0)
                // Centro inicial: Elche, donde entrena Manu.
                controller.setCenter(GeoPoint(38.2699, -0.7126))
            }
        }
        DisposableEffect(mapa) {
            mapa.onResume()
            onDispose { mapa.onPause() }
        }
        TarjetaPremium(
            modifier = Modifier.fillMaxWidth(),
            relleno = PaddingValues(0.dp)
        ) {
            Column {
                AndroidView(
                    factory = { mapa },
                    modifier = Modifier.fillMaxWidth().height(320.dp),
                    update = { vista ->
                        vista.overlays.removeAll { it is Marker }
                        visibles.forEach { club ->
                            val marcador = Marker(vista).apply {
                                position = GeoPoint(club.latitud, club.longitud)
                                title = club.nombre
                                snippet = "${club.direccion}\n${club.horario}"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                setOnMarkerClickListener { _, _ ->
                                    clubSeleccionado = club
                                    true
                                }
                            }
                            vista.overlays.add(marcador)
                        }
                        ubicacion?.let { punto ->
                            vista.controller.animateTo(punto)
                        }
                        vista.invalidate()
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        CatalogoClubesGimnasio.ATRIBUCION_OSM,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        val actual = ultimaUbicacion(contexto)
                        if (actual != null) {
                            ubicacion = actual
                            avisoUbicacion = null
                        } else {
                            pedirUbicacion.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    }) { Text("Cerca de mí") }
                }
            }
        }
        avisoUbicacion?.let {
            Spacer(Modifier.height(8.dp))
            AvisoPremium(texto = it, tipo = TipoAvisoPremium.INFO)
        }
        Spacer(Modifier.height(8.dp))

        if (visibles.isEmpty()) {
            EstadoVacioGYM(
                icono = Icons.Filled.LocationOn,
                titulo = "Ningún club con esos filtros",
                mensaje = "No hay clubes de esa cadena en esa zona. Quita los filtros " +
                    "para ver todos los clubes verificados.",
                textoAccion = "Quitar filtros",
                alPulsarAccion = {
                    cadenaFiltro = null
                    ambitoFiltro = null
                }
            )
            Spacer(Modifier.height(8.dp))
        }

        visibles.forEach { club ->
            val distancia = ubicacion?.let {
                CatalogoClubesGimnasio.distanciaKm(it.latitude, it.longitude, club.latitud, club.longitud)
            }
            val esActual = nombreGimnasioActual == club.nombre ||
                (club.id == "fitness-park-elche-aljub" &&
                    nombreGimnasioActual == "Fitness Park Elche - Aljub")
            TarjetaPremium(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                relleno = PaddingValues(14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            club.nombre,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (esActual) {
                            ChipPremium(
                                texto = "Tu gimnasio",
                                colorFondo = MaterialTheme.colorScheme.tertiaryContainer,
                                colorTexto = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        } else if (clubSeleccionado?.id == club.id) {
                            ChipPremium(
                                texto = "En el mapa",
                                colorFondo = MaterialTheme.colorScheme.primaryContainer,
                                colorTexto = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Text(
                        "${club.cadena} · ${club.ciudad} · ${club.ambito}" +
                            (distancia?.let { " · a %.1f km".format(it) } ?: ""),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(club.direccion, style = MaterialTheme.typography.bodySmall)
                    Text(
                        club.horario,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CatalogoClubesGimnasio.presetDe(club)?.let { preset ->
                        Text(
                            "Preset: ${preset.marcas.joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { onPonerComoMiGimnasio(club) },
                        enabled = !esActual,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            if (esActual) "Ya es tu gimnasio" else "Poner como mi gimnasio",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (!esActual) {
                        Text(
                            "Al ponerlo se aplica su preset de máquinas y material; " +
                                "luego ajustas máquina a máquina.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        }
    }
}
