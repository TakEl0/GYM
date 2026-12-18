/**
 * @file PantallaPerfilGYM.kt
 * @brief Pantalla de perfil de usuario de la aplicación GYM en Jetpack Compose.
 * Muestra los datos reales del usuario (nombre y correo de la sesión activa),
 * permite EDITAR el nombre y los objetivos nutricionales (peso objetivo, altura,
 * edad, sexo, factor de actividad y objetivo) y ofrece el botón de "Cerrar sesión".
 * Toda la lógica de negocio reside en el [PerfilViewModel] y en los casos de uso
 * de la capa de dominio; no se muestran datos inventados.
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.ModoTema
import com.gym.app.domain.model.PerfilUsuario
import com.gym.app.domain.model.PreferenciasGYM
import com.gym.app.presentation.viewmodel.CampoPerfil
import com.gym.app.presentation.viewmodel.PerfilViewModel
import kotlinx.coroutines.launch

/**
 * @brief Pantalla de perfil de usuario de GYM.
 * Observa el perfil real del usuario mediante el [PerfilViewModel], permite
 * editar el nombre y los objetivos nutricionales y cerrar la sesión.
 * @param contenedor Contenedor de dependencias de la aplicación.
 */
@Composable
fun PantallaPerfilGYM(contenedor: ContenedorDependencias) {
    val alcance = rememberCoroutineScope()
    var cerrandoSesion by remember { mutableStateOf(false) }
    val correoSesion = remember {
        contenedor.obtenerSesionActualCasoUso.ejecutar()?.user?.email
    }
    val usuarioId = remember {
        contenedor.obtenerSesionActualCasoUso.ejecutar()?.user?.id ?: ""
    }

    // El ViewModel se construye solo si disponemos de un identificador de usuario;
    // de lo contrario se muestra la tarjeta con el correo y el cierre de sesión.
    if (usuarioId.isBlank()) {
        PerfilSinUsuario(
            correoSesion = correoSesion,
            cerrandoSesion = cerrandoSesion,
            onCerrarSesion = {
                cerrandoSesion = true
                alcance.launch { contenedor.cerrarSesionCasoUso.ejecutar() }
            }
        )
        return
    }

    val viewModel: PerfilViewModel = viewModel {
        PerfilViewModel(usuarioId, correoSesion.orEmpty(), contenedor)
    }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    // Éxito y error se muestran como aviso dentro de la pantalla (abajo),
    // no como mensaje fugaz que puede pasar desapercibido.

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            EncabezadoPantallaPremium(
                titulo = "Perfil",
                subtitulo = "Tu cuenta, tus datos y tus objetivos",
                inicialAvatar = estado.nombreEditado.ifBlank { estado.perfil?.nombre }
            )
            Spacer(modifier = Modifier.height(20.dp))

            // Confirmación o error dentro de la pantalla, junto a la acción:
            // guardar nunca parece que no ha hecho nada.
            estado.mensajeExito?.let { mensaje ->
                AvisoPremium(texto = mensaje, tipo = TipoAvisoPremium.EXITO)
                Spacer(modifier = Modifier.height(16.dp))
            }
            estado.error?.let { error ->
                AvisoPremium(texto = error, tipo = TipoAvisoPremium.ERROR)
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Tarjeta con el nombre real (editable), alias (editable) y correo.
            TarjetaDatosUsuario(
                correoSesion = correoSesion,
                nombreUsuario = estado.perfil?.nombre,
                nombreEditado = estado.nombreEditado,
                onNombreCambiado = viewModel::actualizarNombre,
                aliasEditado = estado.aliasEditado,
                onAliasCambiado = viewModel::actualizarAlias
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Botón para guardar el nombre y el alias editados.
            // Siempre pulsable salvo mientras guarda: si falta el nombre o el
            // alias no vale, al pulsar se explica arriba en lenguaje llano en
            // vez de dejar un botón apagado sin motivo.
            Button(
                onClick = viewModel::guardarPerfilCompleto,
                enabled = !estado.guardando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                if (estado.guardando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Guardar nombre y alias")
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Datos antropométricos y objetivos editables.
            TituloSeccionPremium(texto = "Datos y objetivos")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Estos datos se usan para calcular tu metabolismo (Mifflin-St Jeor) y tus objetivos diarios.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            val perfil = estado.perfil
            if (perfil == null) {
                AvisoPremium(
                    texto = "Tu perfil aún se está cargando en el móvil. " +
                        "Puedes guardar tu nombre y tu alias igualmente; " +
                        "los objetivos aparecerán en cuanto cargue.",
                    tipo = TipoAvisoPremium.INFO
                )
            } else {
                if (!perfil.esCompleto) {
                    AvisoPremium(
                        texto = "Te faltan datos de objetivos por completar. " +
                            "No pasa nada: tu nombre y tu alias se guardan " +
                            "igual, y esto solo sirve para calcular tus " +
                            "calorías y macros.",
                        tipo = TipoAvisoPremium.INFO
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
                FormularioObjetivos(
                    perfil = perfil,
                    guardando = estado.guardando,
                    onCampoCambiado = viewModel::actualizarCampo,
                    onGuardar = viewModel::guardarObjetivos
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Apariencia: claro, oscuro o el modo del sistema.
            SelectorTema(contenedor = contenedor)

            Spacer(modifier = Modifier.height(24.dp))

            // Cierre de sesión.
            OutlinedButton(
                onClick = {
                    cerrandoSesion = true
                    alcance.launch { contenedor.cerrarSesionCasoUso.ejecutar() }
                },
                enabled = !cerrandoSesion,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(
                    imageVector = Icons.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(if (cerrandoSesion) "Cerrando sesión…" else "Cerrar sesión")
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * @brief Variante de la pantalla de perfil cuando no hay identificador de usuario.
 * Muestra únicamente el correo y el cierre de sesión.
 */
@Composable
private fun PerfilSinUsuario(
    correoSesion: String?,
    cerrandoSesion: Boolean,
    onCerrarSesion: () -> Unit
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            EncabezadoPantallaPremium(
                titulo = "Perfil",
                subtitulo = "Tu cuenta, tus datos y tus objetivos"
            )
            Spacer(modifier = Modifier.height(20.dp))
            AvisoPremium(
                texto = "No hemos podido identificar tu sesión en este móvil, " +
                    "así que el nombre y el alias no se pueden editar aquí. " +
                    "Cierra sesión y vuelve a entrar para recuperar tu perfil.",
                tipo = TipoAvisoPremium.INFO
            )
            Spacer(modifier = Modifier.height(16.dp))
            TarjetaDatosUsuario(
                correoSesion = correoSesion,
                nombreUsuario = null,
                nombreEditado = "",
                onNombreCambiado = {},
                aliasEditado = "",
                onAliasCambiado = {},
                editable = false
            )
            Spacer(modifier = Modifier.height(24.dp))
            OutlinedButton(
                onClick = onCerrarSesion,
                enabled = !cerrandoSesion,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(
                    imageVector = Icons.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(if (cerrandoSesion) "Cerrando sesión…" else "Cerrar sesión")
            }
        }
    }
}

/**
 * @brief Tarjeta con el avatar, el nombre editable, el alias editable y el correo.
 * @param correoSesion Correo electrónico de la sesión activa (puede ser null).
 * @param nombreUsuario Nombre real del usuario observado del perfil (puede ser null).
 * @param nombreEditado Texto actual del campo de edición del nombre.
 * @param onNombreCambiado Callback al cambiar el texto del nombre.
 * @param aliasEditado Texto actual del campo de edición del alias.
 * @param onAliasCambiado Callback al cambiar el texto del alias.
 */
@Composable
private fun TarjetaDatosUsuario(
    correoSesion: String?,
    nombreUsuario: String?,
    nombreEditado: String,
    onNombreCambiado: (String) -> Unit,
    aliasEditado: String,
    onAliasCambiado: (String) -> Unit,
    editable: Boolean = true
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(RadioTarjetaPremium),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(MaterialTheme.colorScheme.secondary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                val inicial = (nombreUsuario ?: "G").trim().firstOrNull()?.uppercase() ?: "G"
                Text(
                    text = inicial,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                // El campo se muestra siempre, también vacío: antes, sin
                // nombre guardado, no había dónde escribirlo y el botón de
                // guardar quedaba apagado sin explicación.
                OutlinedTextField(
                    value = nombreEditado,
                    onValueChange = onNombreCambiado,
                    label = { Text("Nombre y apellidos") },
                    placeholder = { Text(nombreUsuario ?: "Tu nombre") },
                    singleLine = true,
                    enabled = editable,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = correoSesion ?: "Sesión iniciada",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = aliasEditado,
                    onValueChange = onAliasCambiado,
                    label = { Text("Alias (nombre de usuario)") },
                    placeholder = { Text("Ej. manu_gym") },
                    supportingText = {
                        Text(
                            "Opcional. De 2 a 24 caracteres: letras, números, " +
                                "guiones o guiones bajos, sin espacios. Es el " +
                                "nombre que se verá en Comunidad."
                        )
                    },
                    singleLine = true,
                    enabled = editable,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/**
 * @brief Formulario de objetivos y datos antropométricos del usuario.
 * Muestra campos numéricos (peso, altura, edad) y selectores (sexo, factor de
 * actividad y objetivo) conectados al estado del ViewModel.
 * @param perfil Perfil actual del usuario.
 * @param guardando Indica si hay una operación de guardado en curso.
 * @param onCampoCambiado Callback al modificar un campo.
 * @param onGuardar Callback para guardar los objetivos.
 */
@Composable
private fun FormularioObjetivos(
    perfil: PerfilUsuario,
    guardando: Boolean,
    onCampoCambiado: (CampoPerfil, String) -> Unit,
    onGuardar: () -> Unit
) {
    Column {
        CampoNumerico(
            etiqueta = "Peso objetivo (kg)",
            valor = perfil.pesoObjetivoKg?.toString().orEmpty(),
            onValorCambiado = { onCampoCambiado(CampoPerfil.PESO, it) }
        )
        Spacer(modifier = Modifier.height(8.dp))
        CampoNumerico(
            etiqueta = "Altura (cm)",
            valor = perfil.alturaCm?.toString().orEmpty(),
            onValorCambiado = { onCampoCambiado(CampoPerfil.ALTURA, it) }
        )
        Spacer(modifier = Modifier.height(8.dp))
        CampoNumerico(
            etiqueta = "Edad (años)",
            valor = perfil.edad?.toString().orEmpty(),
            onValorCambiado = { onCampoCambiado(CampoPerfil.EDAD, it) }
        )
        Spacer(modifier = Modifier.height(8.dp))
        MenuDesplegable(
            etiqueta = "Sexo",
            opciones = listOf(PerfilUsuario.SEXO_HOMBRE, PerfilUsuario.SEXO_MUJER),
            seleccion = perfil.sexo.orEmpty(),
            onSeleccion = { onCampoCambiado(CampoPerfil.SEXO, it) }
        )
        Spacer(modifier = Modifier.height(8.dp))
        MenuDesplegable(
            etiqueta = "Factor de actividad",
            opciones = listOf("SEDENTARIO", "LIGERO", "MODERADO", "FUERTE"),
            seleccion = perfil.factorActividad.orEmpty(),
            onSeleccion = { onCampoCambiado(CampoPerfil.FACTOR_ACTIVIDAD, it) }
        )
        Spacer(modifier = Modifier.height(8.dp))
        MenuDesplegable(
            etiqueta = "Objetivo nutricional",
            opciones = listOf(
                PerfilUsuario.OBJETIVO_VOLUMEN,
                PerfilUsuario.OBJETIVO_DEFINICION,
                PerfilUsuario.OBJETIVO_MANTENIMIENTO
            ),
            seleccion = perfil.objetivo.orEmpty(),
            onSeleccion = { onCampoCambiado(CampoPerfil.OBJETIVO, it) }
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onGuardar,
            enabled = !guardando,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            if (guardando) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Guardar objetivos")
            }
        }
    }
}

/**
 * @brief Campo de texto numérico con etiqueta para el formulario de objetivos.
 */
@Composable
private fun CampoNumerico(
    etiqueta: String,
    valor: String,
    onValorCambiado: (String) -> Unit
) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValorCambiado,
        label = { Text(etiqueta) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth()
    )
}

/**
 * @brief Menú desplegable (ExposedDropdownMenuBox) para seleccionar entre opciones.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MenuDesplegable(
    etiqueta: String,
    opciones: List<String>,
    seleccion: String,
    onSeleccion: (String) -> Unit
) {
    var expandido by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expandido,
        onExpandedChange = { expandido = !expandido }
    ) {
        OutlinedTextField(
            value = seleccion,
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )
        ExposedDropdownMenu(
            expanded = expandido,
            onDismissRequest = { expandido = false }
        ) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(opcion) },
                    onClick = {
                        onSeleccion(opcion)
                        expandido = false
                    }
                )
            }
        }
    }
}
/**
 * @brief Selector de apariencia: sistema, claro u oscuro.
 * La elección se guarda en local y se aplica al instante en toda la app.
 * @param contenedor Contenedor de dependencias de la aplicación.
 */
@Composable
private fun SelectorTema(contenedor: ContenedorDependencias) {
    val alcance = rememberCoroutineScope()
    val preferencias by contenedor.repositorioPreferencias
        .observarPreferencias()
        .collectAsStateWithLifecycle(initialValue = PreferenciasGYM())
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TituloSeccionPremium(texto = "Apariencia")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                ModoTema.SISTEMA to "Sistema",
                ModoTema.CLARO to "Claro",
                ModoTema.OSCURO to "Oscuro"
            ).forEach { (modo, etiqueta) ->
                FilterChip(
                    selected = preferencias.modoTema == modo,
                    onClick = {
                        alcance.launch {
                            contenedor.repositorioPreferencias.guardarPreferencias(
                                preferencias.copy(modoTema = modo)
                            )
                        }
                    },
                    label = { Text(etiqueta) }
                )
            }
        }
    }
}
