/**
 * @file MainActivity.kt
 * @brief Actividad principal de la aplicación Android GYM.
 * Configura el contenedor de dependencias, aplica el tema claro/oscuro con
 * la paleta de Manu según la preferencia guardada (por defecto, el modo del
 * sistema) y lanza la navegación condicional por sesión.
 */
package com.gym.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.gym.app.di.ContenedorDependencias
import com.gym.app.domain.model.PreferenciasGYM
import com.gym.app.presentation.ui.NavegacionGYM
import com.gym.app.presentation.ui.theme.TemaGYM
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import kotlinx.coroutines.launch

/**
 * @class MainActivity
 * @brief Actividad de entrada que inicializa el contenedor de dependencias,
 * aplica el tema de Material Design 3 y carga la navegación principal.
 */
class MainActivity : ComponentActivity() {

    /**
     * Contenedor de dependencias de la aplicación, creado de forma perezosa con
     * el contexto de aplicación para resolver repositorios y casos de uso.
     */
    private val contenedorDependencias: ContenedorDependencias by lazy {
        ContenedorDependencias(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PDFBoxResourceLoader.init(applicationContext)
        procesarCallbackHuawei(intent)
        setContent {
            val preferencias by contenedorDependencias.repositorioPreferencias
                .observarPreferencias()
                .collectAsStateWithLifecycle(initialValue = PreferenciasGYM())
            TemaGYM(modoTema = preferencias.modoTema) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NavegacionGYM(contenedor = contenedorDependencias)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        procesarCallbackHuawei(intent)
    }

    /**
     * @brief Si el intent es el callback OAuth de Huawei (gym://huawei-oauth),
     * intercambia el código por tokens y vincula la cuenta.
     */
    private fun procesarCallbackHuawei(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme == "gym" && uri.host == "huawei-oauth") {
            lifecycleScope.launch {
                contenedorDependencias.clienteHuaweiSalud.procesarCallback(uri.toString())
            }
        }
    }
}
