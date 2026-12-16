/**
 * @file ClienteHuaweiSalud.kt
 * @brief Conector Huawei Health Service Kit: OAuth HUAWEI ID + lectura REST.
 *
 * Lee de la nube de Huawei Health los datos del reloj (pasos, calorías,
 * distancia, pulso, SpO2, estrés, peso y sueño) tras vincular la cuenta con
 * OAuth 2.0 de HUAWEI ID. Solo lectura; nunca escribe en la cuenta Huawei.
 *
 * Credenciales: App ID y App secret vienen de local.properties vía
 * BuildConfig, nunca del repo. Sin credenciales (aprobación de Huawei aún
 * pendiente) el estado es SIN_CREDENCIALES y la interfaz lo explica sin
 * fingir que funciona. Los tokens del usuario se guardan cifrados en el
 * móvil (EncryptedSharedPreferences) y no salen de él salvo hacia Huawei.
 *
 * En claro: Huawei solo comparte datos generados después de vincular la
 * cuenta; no hay historial anterior a la autorización.
 */
package com.gym.app.data.salud

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.gym.app.BuildConfig
import com.gym.app.domain.model.EstadoHuawei
import com.gym.app.domain.model.ResumenSalud
import com.gym.app.domain.usecase.salud.TiposDatoHuawei
import com.gym.app.domain.usecase.salud.TokensHuawei
import com.gym.app.domain.usecase.salud.URL_BASE_HUAWEI
import com.gym.app.domain.usecase.salud.URL_TOKEN_HUAWEI
import com.gym.app.domain.usecase.salud.construirResumenHuawei
import com.gym.app.domain.usecase.salud.extraerCodigoCallbackHuawei
import com.gym.app.domain.usecase.salud.minutosSuenoHuawei
import com.gym.app.domain.usecase.salud.parsearTokensHuawei
import com.gym.app.domain.usecase.salud.urlAutorizacionHuawei
import com.gym.app.domain.usecase.salud.valoresMuestraHuawei
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * @brief Cliente Huawei Health Service Kit de GYM.
 * @param contexto Contexto de aplicación.
 */
class ClienteHuaweiSalud(private val contexto: Context) {

    private val appId: String get() = BuildConfig.HUAWEI_APP_ID
    private val appSecret: String get() = BuildConfig.HUAWEI_APP_SECRET
    private val redirectUri: String get() = BuildConfig.HUAWEI_REDIRECT_URI

    /** True si la compilación lleva credenciales Huawei configuradas. */
    val tieneCredenciales: Boolean get() = appId.isNotBlank() && appSecret.isNotBlank()

    private val preferencias by lazy {
        val masterKey = MasterKey.Builder(contexto)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            contexto,
            "huawei_salud_seguro",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    /** Estado del conector sin tocar la red. */
    fun estado(): EstadoHuawei = when {
        !tieneCredenciales -> EstadoHuawei.SIN_CREDENCIALES
        leerTokens() == null -> EstadoHuawei.SIN_CONECTAR
        else -> EstadoHuawei.CONECTADO
    }

    /**
     * @brief URL de autorización para abrir en el navegador, o null sin
     * credenciales. Guarda el estado anti-CSRF para validar el callback.
     */
    fun urlParaConectar(): String? {
        if (!tieneCredenciales) return null
        val estado = UUID.randomUUID().toString()
        preferencias.edit().putString(CLAVE_ESTADO_OAUTH, estado).apply()
        return urlAutorizacionHuawei(appId, redirectUri, estado)
    }

    /**
     * @brief Procesa el callback OAuth recibido por deep link.
     * @param uriCallback URI completa del callback.
     * @return True si la cuenta quedó vinculada.
     */
    suspend fun procesarCallback(uriCallback: String): Boolean {
        if (!tieneCredenciales) return false
        val estadoEsperado = preferencias.getString(CLAVE_ESTADO_OAUTH, null) ?: return false
        val codigo = extraerCodigoCallbackHuawei(uriCallback, estadoEsperado) ?: return false
        val tokens = pedirTokens(
            mapOf(
                "grant_type" to "authorization_code",
                "code" to codigo,
                "client_id" to appId,
                "client_secret" to appSecret,
                "redirect_uri" to redirectUri
            )
        ) ?: return false
        guardarTokens(tokens)
        preferencias.edit().remove(CLAVE_ESTADO_OAUTH).apply()
        return true
    }

    /** Desvincula la cuenta Huawei borrando los tokens del móvil. */
    fun desconectar() {
        preferencias.edit()
            .remove(CLAVE_ACCESS)
            .remove(CLAVE_REFRESH)
            .remove(CLAVE_CADUCA)
            .apply()
    }

    /**
     * @brief Lee el resumen de hoy/anoche desde la nube de Huawei.
     * @return Resumen listo para fusionar; vacío sin conexión o sin datos.
     */
    suspend fun leerResumen(): ResumenSalud {
        val token = tokenValido() ?: return ResumenSalud()
        val zona = ZoneId.systemDefault()
        val inicioHoyMs = LocalDate.now(zona).atStartOfDay(zona).toInstant().toEpochMilli()
        val ahoraMs = System.currentTimeMillis()
        val haceDosDiasMs = ahoraMs - 2L * 24 * 60 * 60 * 1000

        val muestrasHoy = polymerize(
            token, inicioHoyMs, ahoraMs,
            listOf(
                TiposDatoHuawei.PASOS, TiposDatoHuawei.CALORIAS,
                TiposDatoHuawei.DISTANCIA, TiposDatoHuawei.PULSO
            )
        )
        val muestrasRecientes = polymerize(
            token, haceDosDiasMs, ahoraMs,
            listOf(TiposDatoHuawei.SPO2, TiposDatoHuawei.ESTRES, TiposDatoHuawei.PESO)
        )
        val suenoJson = peticionGet(
            "$URL_BASE_HUAWEI/healthRecords" +
                "?startTime=${haceDosDiasMs * 1_000_000}" +
                "&endTime=${ahoraMs * 1_000_000}" +
                "&dataType=${TiposDatoHuawei.SUENO}",
            token
        )

        return construirResumenHuawei(
            pasos = valoresMuestraHuawei(muestrasHoy, TiposDatoHuawei.PASOS),
            calorias = valoresMuestraHuawei(muestrasHoy, TiposDatoHuawei.CALORIAS),
            distanciaMetros = valoresMuestraHuawei(muestrasHoy, TiposDatoHuawei.DISTANCIA),
            pulso = valoresMuestraHuawei(muestrasHoy, TiposDatoHuawei.PULSO),
            spo2 = valoresMuestraHuawei(muestrasRecientes, TiposDatoHuawei.SPO2),
            estres = valoresMuestraHuawei(muestrasRecientes, TiposDatoHuawei.ESTRES),
            peso = valoresMuestraHuawei(muestrasRecientes, TiposDatoHuawei.PESO),
            minutosSueno = suenoJson?.let { minutosSuenoHuawei(it) }
        )
    }

    /** Access token válido, refrescándolo si caducó; null si no hay vínculo. */
    private suspend fun tokenValido(): String? {
        val tokens = leerTokens() ?: return null
        if (!tokens.caducado(System.currentTimeMillis())) return tokens.accessToken
        val refresh = tokens.refreshToken ?: return null
        val nuevos = pedirTokens(
            mapOf(
                "grant_type" to "refresh_token",
                "refresh_token" to refresh,
                "client_id" to appId,
                "client_secret" to appSecret
            ),
            refreshAnterior = refresh
        ) ?: return null
        guardarTokens(nuevos)
        return nuevos.accessToken
    }

    private suspend fun pedirTokens(
        parametros: Map<String, String>,
        refreshAnterior: String? = null
    ): TokensHuawei? {
        val cuerpo = parametros.entries.joinToString("&") { (clave, valor) ->
            "$clave=${URLEncoder.encode(valor, "UTF-8")}"
        }
        val respuesta = peticionPost(URL_TOKEN_HUAWEI, cuerpo, "application/x-www-form-urlencoded", null)
            ?: return null
        return parsearTokensHuawei(respuesta, System.currentTimeMillis(), refreshAnterior)
    }

    /** Consulta sampleSet:polymerize para varios tipos de dato. */
    private suspend fun polymerize(
        token: String,
        inicioMs: Long,
        finMs: Long,
        tipos: List<String>
    ): String {
        val cuerpo = buildString {
            append("{\"startTime\":").append(inicioMs)
            append(",\"endTime\":").append(finMs)
            append(",\"polymerizeWith\":[")
            tipos.forEachIndexed { indice, tipo ->
                if (indice > 0) append(',')
                append("{\"dataTypeName\":\"").append(tipo).append("\"}")
            }
            append("]}")
        }
        return peticionPost("$URL_BASE_HUAWEI/sampleSet:polymerize", cuerpo, "application/json", token)
            ?: ""
    }

    private suspend fun peticionGet(url: String, token: String): String? =
        peticion(url, "GET", null, null, token)

    private suspend fun peticionPost(
        url: String,
        cuerpo: String,
        tipoContenido: String,
        token: String?
    ): String? = peticion(url, "POST", cuerpo, tipoContenido, token)

    private suspend fun peticion(
        url: String,
        metodo: String,
        cuerpo: String?,
        tipoContenido: String?,
        token: String?
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val conexion = URL(url).openConnection() as HttpURLConnection
            conexion.requestMethod = metodo
            conexion.connectTimeout = 15_000
            conexion.readTimeout = 15_000
            if (token != null) {
                conexion.setRequestProperty("Authorization", "Bearer $token")
                conexion.setRequestProperty("x-client-id", appId)
            }
            if (cuerpo != null) {
                conexion.doOutput = true
                if (tipoContenido != null) {
                    conexion.setRequestProperty("Content-Type", tipoContenido)
                }
                OutputStreamWriter(conexion.outputStream, "UTF-8").use { it.write(cuerpo) }
            }
            val codigo = conexion.responseCode
            val flujo = if (codigo in 200..299) conexion.inputStream else conexion.errorStream
            val texto = flujo?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            if (codigo in 200..299) texto else null
        }.getOrNull()
    }

    private fun leerTokens(): TokensHuawei? {
        val access = preferencias.getString(CLAVE_ACCESS, null) ?: return null
        return TokensHuawei(
            accessToken = access,
            refreshToken = preferencias.getString(CLAVE_REFRESH, null),
            caducaEnMillis = preferencias.getLong(CLAVE_CADUCA, 0L)
        )
    }

    private fun guardarTokens(tokens: TokensHuawei) {
        preferencias.edit()
            .putString(CLAVE_ACCESS, tokens.accessToken)
            .putString(CLAVE_REFRESH, tokens.refreshToken)
            .putLong(CLAVE_CADUCA, tokens.caducaEnMillis)
            .apply()
    }

    private companion object {
        const val CLAVE_ACCESS = "huawei_access_token"
        const val CLAVE_REFRESH = "huawei_refresh_token"
        const val CLAVE_CADUCA = "huawei_token_caduca"
        const val CLAVE_ESTADO_OAUTH = "huawei_estado_oauth"
    }
}
