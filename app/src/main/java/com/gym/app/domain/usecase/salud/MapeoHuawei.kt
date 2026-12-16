/**
 * @file MapeoHuawei.kt
 * @brief Lógica pura del conector Huawei Health Service Kit.
 *
 * Sin dependencias de Android: construye la URL de autorización OAuth de
 * HUAWEI ID, extrae el código del callback, parsea la respuesta de tokens y
 * mapea las respuestas REST de Health Service Kit (sampleSet:polymerize y
 * healthRecords) al [ResumenSalud] común. Así se prueba con tests unitarios
 * sin red ni cuenta Huawei.
 *
 * En claro: Huawei solo comparte los datos generados DESPUÉS de vincular la
 * cuenta; no hay historial anterior a la autorización. La interfaz lo dice.
 */
package com.gym.app.domain.usecase.salud

import com.gym.app.domain.model.ResumenSalud
import java.net.URLDecoder
import java.net.URLEncoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/** URL de autorización OAuth 2.0 de HUAWEI ID. */
const val URL_AUTORIZACION_HUAWEI = "https://oauth-login.cloud.huawei.com/oauth2/v3/authorize"

/** URL de intercambio/refresco de tokens OAuth 2.0 de HUAWEI ID. */
const val URL_TOKEN_HUAWEI = "https://oauth-login.cloud.huawei.com/oauth2/v3/token"

/** Base REST de Health Service Kit. */
const val URL_BASE_HUAWEI = "https://health-api.cloud.huawei.com/healthkit/v2"

/**
 * @brief Scopes de solo lectura que pide GYM a Huawei.
 *
 * Deben coincidir con los permisos aprobados en la consola de desarrollador
 * (ver docs/huawei-health-service-kit.md). Si se pide un scope no aprobado,
 * Huawei rechaza la conexión.
 */
val SCOPES_HUAWEI: List<String> = listOf(
    "openid",
    "https://www.huawei.com/healthkit/step.read",
    "https://www.huawei.com/healthkit/calories.read",
    "https://www.huawei.com/healthkit/distance.read",
    "https://www.huawei.com/healthkit/heartrate.read",
    "https://www.huawei.com/healthkit/oxygensaturation.read",
    "https://www.huawei.com/healthkit/stress.read",
    "https://www.huawei.com/healthkit/heightweight.read",
    "https://www.huawei.com/healthkit/sleep.read"
)

/** Tipos de dato atómicos de Health Service Kit que lee GYM. */
object TiposDatoHuawei {
    const val PASOS = "com.huawei.continuous.steps.delta"
    const val CALORIAS = "com.huawei.continuous.calories.burnt"
    const val DISTANCIA = "com.huawei.continuous.distance.delta"
    const val PULSO = "com.huawei.instantaneous.heart_rate"
    const val SPO2 = "com.huawei.instantaneous.spo2"
    const val ESTRES = "com.huawei.instantaneous.stress"
    const val PESO = "com.huawei.instantaneous.body_weight"
    const val SUENO = "com.huawei.health.record.sleep"
}

/**
 * @brief Tokens OAuth de HUAWEI ID guardados en el móvil (cifrados).
 * @property accessToken Token de acceso (caduca en ~1 hora).
 * @property refreshToken Token de refresco (caduca en ~180 días), si vino.
 * @property caducaEnMillis Instante de caducidad del access token (epoch ms).
 */
data class TokensHuawei(
    val accessToken: String,
    val refreshToken: String?,
    val caducaEnMillis: Long
) {
    /** True si el access token ya caducó o está a punto (margen de 1 minuto). */
    fun caducado(ahoraMillis: Long): Boolean = ahoraMillis >= caducaEnMillis - 60_000
}

/**
 * @brief Construye la URL de autorización OAuth de HUAWEI ID.
 * @param appId App ID de la consola de desarrollador de Huawei.
 * @param redirectUri URI de retorno registrada en la consola.
 * @param estado Valor anti-CSRF que debe volver intacto en el callback.
 * @return URL lista para abrir en el navegador.
 */
fun urlAutorizacionHuawei(appId: String, redirectUri: String, estado: String): String {
    fun codificar(valor: String): String = URLEncoder.encode(valor, "UTF-8")
    return URL_AUTORIZACION_HUAWEI +
        "?response_type=code" +
        "&client_id=" + codificar(appId) +
        "&redirect_uri=" + codificar(redirectUri) +
        "&scope=" + codificar(SCOPES_HUAWEI.joinToString(" ")) +
        "&access_type=offline" +
        "&state=" + codificar(estado)
}

/**
 * @brief Extrae el código de autorización del callback OAuth.
 * @param uriCallback URI completa recibida en el deep link.
 * @param estadoEsperado Estado anti-CSRF enviado al autorizar.
 * @return Código de autorización, o null si falta o el estado no coincide.
 */
fun extraerCodigoCallbackHuawei(uriCallback: String, estadoEsperado: String): String? {
    val consulta = uriCallback.substringAfter('?', "")
    if (consulta.isEmpty()) return null
    val parametros = consulta.split('&')
        .mapNotNull { par ->
            val clave = par.substringBefore('=', "")
            val valor = par.substringAfter('=', "")
            if (clave.isEmpty()) null
            else clave to runCatching { URLDecoder.decode(valor, "UTF-8") }.getOrDefault(valor)
        }
        .toMap()
    if (parametros["state"] != estadoEsperado) return null
    return parametros["code"]?.takeIf { it.isNotBlank() }
}

/**
 * @brief Parsea la respuesta JSON del endpoint de tokens de HUAWEI ID.
 * @param json Cuerpo de la respuesta.
 * @param ahoraMillis Instante actual (epoch ms) para calcular la caducidad.
 * @param refreshAnterior Refresh token previo, si la respuesta no trae uno nuevo.
 * @return Tokens, o null si la respuesta no trae access token.
 */
fun parsearTokensHuawei(
    json: String,
    ahoraMillis: Long,
    refreshAnterior: String? = null
): TokensHuawei? {
    val objeto = runCatching { Json.parseToJsonElement(json) as? JsonObject }.getOrNull()
        ?: return null
    val access = (objeto["access_token"] as? JsonPrimitive)?.content
        ?.takeIf { it.isNotBlank() } ?: return null
    val refresh = (objeto["refresh_token"] as? JsonPrimitive)?.content
        ?.takeIf { it.isNotBlank() } ?: refreshAnterior
    val segundos = (objeto["expires_in"] as? JsonPrimitive)?.longOrNull ?: 3600L
    return TokensHuawei(access, refresh, ahoraMillis + segundos * 1000)
}

private val jsonTolerante = Json { ignoreUnknownKeys = true }

/**
 * @brief Extrae los valores numéricos de muestra de una respuesta
 * sampleSet:polymerize para un tipo de dato.
 *
 * La respuesta agrupa sampleSets por tipo de dato; cada samplePoint trae
 * value[] con floatValue/intValue. El parseo es tolerante: recorre el árbol
 * buscando sampleSets cuyo dataTypeName coincida y recoge sus valores.
 *
 * @param json Cuerpo de la respuesta REST.
 * @param tipoDato Tipo de dato Huawei buscado.
 * @return Valores en orden de aparición (vacío si no hay datos).
 */
fun valoresMuestraHuawei(json: String, tipoDato: String): List<Double> {
    val raiz = runCatching { jsonTolerante.parseToJsonElement(json) }.getOrNull()
        ?: return emptyList()
    val valores = mutableListOf<Double>()
    fun recorrer(elemento: JsonElement) {
        when (elemento) {
            is JsonObject -> {
                val tipo = (elemento["dataTypeName"] as? JsonPrimitive)?.content
                if (tipo == tipoDato) {
                    val puntos = elemento["samplePoints"] as? JsonArray
                    puntos?.forEach { punto ->
                        val valoresPunto = (punto as? JsonObject)?.get("value") as? JsonArray
                        valoresPunto?.forEach { valor ->
                            val objetoValor = valor as? JsonObject ?: return@forEach
                            val numero = (objetoValor["floatValue"] as? JsonPrimitive)?.doubleOrNull
                                ?: (objetoValor["intValue"] as? JsonPrimitive)?.doubleOrNull
                            if (numero != null) valores.add(numero)
                        }
                    }
                }
                elemento.values.forEach { recorrer(it) }
            }
            is JsonArray -> elemento.forEach { recorrer(it) }
            else -> Unit
        }
    }
    recorrer(raiz)
    return valores
}

/**
 * @brief Minutos de sueño de la última noche desde healthRecords.
 *
 * Cada registro de sueño trae startTime/endTime en nanosegundos epoch; se
 * suma la duración de los registros que terminan en las 12 h previas al fin
 * más reciente (sueño partido). Si el registro trae all_sleep_time en
 * detalles, se prefiere ese total cuando es mayor que cero.
 *
 * @param json Cuerpo de la respuesta REST de healthRecords.
 * @return Minutos de sueño, o null sin registros válidos.
 */
fun minutosSuenoHuawei(json: String): Long? {
    val raiz = runCatching { jsonTolerante.parseToJsonElement(json) }.getOrNull()
        ?: return null
    val registros = mutableListOf<Pair<Long, Long>>()
    var totalDeclaradoMinutos: Long? = null
    fun recorrer(elemento: JsonElement) {
        when (elemento) {
            is JsonObject -> {
                val inicio = (elemento["startTime"] as? JsonPrimitive)?.longOrNull
                val fin = (elemento["endTime"] as? JsonPrimitive)?.longOrNull
                if (inicio != null && fin != null && fin > inicio) {
                    registros.add(inicio to fin)
                }
                val detalles = (elemento["details"] as? JsonPrimitive)?.content
                if (detalles != null) {
                    val objetoDetalles = runCatching {
                        jsonTolerante.parseToJsonElement(detalles) as? JsonObject
                    }.getOrNull()
                    val total = (objetoDetalles?.get("all_sleep_time") as? JsonPrimitive)
                        ?.longOrNull
                    if (total != null && total > 0) totalDeclaradoMinutos = total
                }
                elemento.values.forEach { recorrer(it) }
            }
            is JsonArray -> elemento.forEach { recorrer(it) }
            else -> Unit
        }
    }
    recorrer(raiz)
    if (registros.isEmpty()) return totalDeclaradoMinutos
    val finMasReciente = registros.maxOf { it.second }
    val doceHorasNs = 12L * 60 * 60 * 1_000_000_000L
    val minutos = registros
        .filter { it.second >= finMasReciente - doceHorasNs }
        .sumOf { (it.second - it.first) / 60_000_000_000L }
    return minutos.takeIf { it > 0 } ?: totalDeclaradoMinutos
}

/**
 * @brief Construye el resumen de salud desde los valores Huawei ya extraídos.
 *
 * Pasos/calorías/distancia se suman (son deltas del día); pulso, SpO2, estrés
 * y peso toman la última lectura válida. Sin valores, null: nunca cero
 * inventado.
 */
fun construirResumenHuawei(
    pasos: List<Double>,
    calorias: List<Double>,
    distanciaMetros: List<Double>,
    pulso: List<Double>,
    spo2: List<Double>,
    estres: List<Double>,
    peso: List<Double>,
    minutosSueno: Long?
): ResumenSalud = ResumenSalud(
    pasosHoy = pasos.filter { it >= 0 }.takeIf { it.isNotEmpty() }?.sum()?.toLong(),
    minutosSuenoAnoche = minutosSueno?.takeIf { it in 1..1440 },
    frecuenciaCardiacaMediaHoy = pulso.filter { it in 20.0..250.0 }
        .takeIf { it.isNotEmpty() }?.average()?.toLong(),
    frecuenciaCardiacaUltima = pulso.lastOrNull { it in 20.0..250.0 }?.toLong(),
    pesoUltimoKg = peso.lastOrNull { it in 20.0..400.0 },
    caloriasHoyKcal = calorias.filter { it >= 0 }.takeIf { it.isNotEmpty() }?.sum(),
    distanciaHoyMetros = distanciaMetros.filter { it >= 0 }
        .takeIf { it.isNotEmpty() }?.sum(),
    spo2Ultimo = spo2.lastOrNull { it in 50.0..100.0 },
    estresUltimo = estres.lastOrNull { it in 0.0..100.0 }
)

/**
 * @brief Fusiona el resumen de Health Connect con el de Huawei.
 *
 * Health Connect manda donde tiene dato (puede venir de varias apps);
 * Huawei rellena los huecos, que es justo el caso del reloj Huawei sin
 * puente. Así no se duplican pasos ni sueño.
 */
fun fusionarResumenesSalud(
    healthConnect: ResumenSalud,
    huawei: ResumenSalud
): ResumenSalud = ResumenSalud(
    pasosHoy = healthConnect.pasosHoy ?: huawei.pasosHoy,
    minutosSuenoAnoche = healthConnect.minutosSuenoAnoche ?: huawei.minutosSuenoAnoche,
    frecuenciaCardiacaMediaHoy = healthConnect.frecuenciaCardiacaMediaHoy
        ?: huawei.frecuenciaCardiacaMediaHoy,
    frecuenciaCardiacaUltima = healthConnect.frecuenciaCardiacaUltima
        ?: huawei.frecuenciaCardiacaUltima,
    pesoUltimoKg = healthConnect.pesoUltimoKg ?: huawei.pesoUltimoKg,
    entrenamientosSemana = healthConnect.entrenamientosSemana
        ?: huawei.entrenamientosSemana,
    minutosEntrenamientoSemana = healthConnect.minutosEntrenamientoSemana
        ?: huawei.minutosEntrenamientoSemana,
    caloriasHoyKcal = healthConnect.caloriasHoyKcal ?: huawei.caloriasHoyKcal,
    distanciaHoyMetros = healthConnect.distanciaHoyMetros ?: huawei.distanciaHoyMetros,
    spo2Ultimo = healthConnect.spo2Ultimo ?: huawei.spo2Ultimo,
    estresUltimo = healthConnect.estresUltimo ?: huawei.estresUltimo
)
