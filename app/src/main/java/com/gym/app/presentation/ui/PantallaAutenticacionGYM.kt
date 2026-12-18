/**
 * @file PantallaAutenticacionGYM.kt
 * @brief Pantalla de autenticación de MMG Performance en Jetpack Compose.
 * Ofrece dos modos conmutables (iniciar sesión y registro) con campos de correo,
 * contraseña y nombre, indicador de carga y manejo de errores visible, todo ello
 * coherente con el tema oscuro azulado de la aplicación (TemaGYM).
 */
package com.gym.app.presentation.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gym.app.di.ContenedorDependencias
import com.gym.app.presentation.viewmodel.AutenticacionViewModel
import com.gym.app.presentation.viewmodel.EstadoAutenticacion
import com.gym.app.presentation.viewmodel.ModoAutenticacion

/**
 * @brief Pantalla de autenticación de MMG Performance.
 * Crea el [AutenticacionViewModel] a partir del [ContenedorDependencias] y
 * muestra el formulario correspondiente al modo activo (inicio de sesión o
 * registro), junto con el estado reactivo de carga y errores.
 * @param contenedor Contenedor de dependencias de la aplicación.
 * @param viewModelInyectado ViewModel opcional para pruebas de interfaz
 * (si se omite, se crea internamente a partir del contenedor).
 */
@Composable
fun PantallaAutenticacionGYM(
    contenedor: ContenedorDependencias,
    viewModelInyectado: AutenticacionViewModel? = null
) {
    val viewModel: AutenticacionViewModel = viewModelInyectado
        ?: viewModel { AutenticacionViewModel(contenedor) }
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(40.dp))
            CabeceraMarca()
            Spacer(modifier = Modifier.height(28.dp))
            TarjetaPremium(modifier = Modifier.fillMaxWidth()) {
                Column {
                    SelectorModo(
                        modoActual = estado.modo,
                        onModoCambiado = viewModel::cambiarModo
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    FormularioAutenticacion(
                        estado = estado,
                        onEmailChanged = viewModel::actualizarEmail,
                        onPasswordChanged = viewModel::actualizarPassword,
                        onNombreChanged = viewModel::actualizarNombre,
                        onAccionPrincipal = {
                            if (estado.modo == ModoAutenticacion.REGISTRO) {
                                viewModel.registrar()
                            } else {
                                viewModel.iniciarSesion()
                            }
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            AvisoPremium(
                texto = "Tus entrenos, tu peso y tus comidas se guardan " +
                    "en tu móvil.",
                tipo = TipoAvisoPremium.INFO
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * @brief Cabecera con el escudo y el nombre de MMG Performance.
 * Usa el mismo logotipo chocolate y dorado del icono del lanzador.
 */
@Composable
private fun CabeceraMarca() {
    LogotipoMMG(tamano = 112.dp)
    Spacer(modifier = Modifier.height(16.dp))
    Text(
        text = "MMG Performance",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(4.dp))
    Text(
        text = "Entrena. Aliméntate. Progresa.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * @brief Selector de modo de la pantalla (inicio de sesión / registro).
 * @param modoActual Modo activo en el estado del ViewModel.
 * @param onModoCambiado Callback invocado al pulsar una de las pestañas.
 */
@Composable
private fun SelectorModo(
    modoActual: ModoAutenticacion,
    onModoCambiado: (ModoAutenticacion) -> Unit
) {
    TabRow(
        selectedTabIndex = indiceDelModo(modoActual),
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.primary
    ) {
        Tab(
            selected = modoActual == ModoAutenticacion.INICIAR_SESION,
            onClick = { onModoCambiado(ModoAutenticacion.INICIAR_SESION) },
            text = { Text("Iniciar sesión") }
        )
        Tab(
            selected = modoActual == ModoAutenticacion.REGISTRO,
            onClick = { onModoCambiado(ModoAutenticacion.REGISTRO) },
            text = { Text("Registro") }
        )
    }
}

/**
 * @brief Convierte un [ModoAutenticacion] en el índice de pestaña correspondiente.
 * @param modo Modo a convertir.
 * @return 0 para inicio de sesión y 1 para registro.
 */
private fun indiceDelModo(modo: ModoAutenticacion): Int =
    if (modo == ModoAutenticacion.REGISTRO) 1 else 0

/**
 * @brief Formulario de autenticación con campos, errores y botón principal.
 * El campo de contraseña incluye un icono conmutador que permite mostrar u
 * ocultar el texto introducido (alternando entre `PasswordVisualTransformation`
 * y `VisualTransformation.None`) para ambos modos (inicio de sesión y registro).
 * @param estado Estado inmutable de la autenticación.
 * @param onEmailChanged Callback al editar el campo de correo.
 * @param onPasswordChanged Callback al editar el campo de contraseña.
 * @param onNombreChanged Callback al editar el campo de nombre.
 * @param onAccionPrincipal Callback al pulsar el botón principal.
 */
@Composable
private fun FormularioAutenticacion(
    estado: EstadoAutenticacion,
    onEmailChanged: (String) -> Unit,
    onPasswordChanged: (String) -> Unit,
    onNombreChanged: (String) -> Unit,
    onAccionPrincipal: () -> Unit
) {
    // Estado local que controla si el texto de la contraseña es visible.
    var contrasenaVisible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = estado.email,
        onValueChange = onEmailChanged,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("campoEmail"),
        label = { Text("Correo electrónico") },
        placeholder = { Text("usuario@ejemplo.com") },
        singleLine = true,
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.AlternateEmail,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
        },
        enabled = !estado.cargando,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next
        ),
        shape = RoundedCornerShape(12.dp),
        colors = coloresCampoTexto()
    )
    Spacer(modifier = Modifier.height(12.dp))

    if (estado.modo == ModoAutenticacion.REGISTRO) {
        OutlinedTextField(
            value = estado.nombre,
            onValueChange = onNombreChanged,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("campoNombre"),
            label = { Text("Nombre completo") },
            placeholder = { Text("Ej. Alex García") },
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
            },
            enabled = !estado.cargando,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                imeAction = ImeAction.Next
            ),
            shape = RoundedCornerShape(12.dp),
            colors = coloresCampoTexto()
        )
        Spacer(modifier = Modifier.height(12.dp))
    }

    OutlinedTextField(
        value = estado.password,
        onValueChange = onPasswordChanged,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("campoPassword"),
        label = { Text("Contraseña") },
        placeholder = { Text("Mínimo 8 caracteres") },
        singleLine = true,
        visualTransformation = if (contrasenaVisible) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            // Botón conmutador de visibilidad: "Mostrar contraseña" cuando el
            // texto está oculto y "Ocultar contraseña" cuando está visible.
            IconButton(
                onClick = { contrasenaVisible = !contrasenaVisible },
                modifier = Modifier.testTag("botonAlternarContrasena")
            ) {
                Icon(
                    imageVector = if (contrasenaVisible) {
                        Icons.Filled.VisibilityOff
                    } else {
                        Icons.Filled.Visibility
                    },
                    contentDescription = if (contrasenaVisible) {
                        "Ocultar contraseña"
                    } else {
                        "Mostrar contraseña"
                    },
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
        },
        enabled = !estado.cargando,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(
            onDone = { if (!estado.cargando) onAccionPrincipal() }
        ),
        shape = RoundedCornerShape(12.dp),
        colors = coloresCampoTexto()
    )
    Spacer(modifier = Modifier.height(16.dp))

    estado.error?.let { mensajeError ->
        AvisoPremium(
            texto = mensajeError,
            tipo = TipoAvisoPremium.ERROR
        )
        Spacer(modifier = Modifier.height(12.dp))
    }

    if (estado.exitoLogin) {
        AvisoPremium(
            texto = "Operación completada correctamente.",
            tipo = TipoAvisoPremium.EXITO
        )
        Spacer(modifier = Modifier.height(12.dp))
    }

    val esRegistro = estado.modo == ModoAutenticacion.REGISTRO
    Button(
        onClick = onAccionPrincipal,
        enabled = !estado.cargando,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(16.dp)
    ) {
        if (estado.cargando) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp
            )
        } else {
            Text(
                text = if (esRegistro) "Registrarme" else "Iniciar sesión",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * @brief Devuelve los colores personalizados de los campos de texto.
 * Ajusta el tema oscuro azulado a los campos de entrada del formulario,
 * replicando el estilo visual del resto de pantallas de la aplicación.
 * @return Objeto TextFieldColors con los colores del tema.
 */
@Composable
private fun coloresCampoTexto(): androidx.compose.material3.TextFieldColors =
    OutlinedTextFieldDefaults.colors(
        focusedTextColor = MaterialTheme.colorScheme.onSurface,
        unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
        focusedLabelColor = MaterialTheme.colorScheme.secondary,
        unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        cursorColor = MaterialTheme.colorScheme.primary,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface
    )