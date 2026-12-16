/**
 * @file MapeoHuaweiTest.kt
 * @brief Tests de la lógica pura del conector Huawei Health Service Kit.
 */
package com.gym.app.domain.usecase.salud

import com.gym.app.domain.model.ResumenSalud
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests de URL OAuth, callback, tokens, mapeo REST y fusión de resúmenes. */
class MapeoHuaweiTest {

    @Test
    fun `la url de autorizacion lleva scopes de solo lectura y estado`() {
        val url = urlAutorizacionHuawei("12345", "gym://huawei-oauth", "estado-1")
        assertTrue(url.startsWith(URL_AUTORIZACION_HUAWEI))
        assertTrue(url.contains("client_id=12345"))
        assertTrue(url.contains("state=estado-1"))
        assertTrue(url.contains("access_type=offline"))
        assertTrue(SCOPES_HUAWEI.all { it == "openid" || it.endsWith(".read") })
    }

    @Test
    fun `el callback exige el estado anti CSRF`() {
        assertEquals(
            "codigo123",
            extraerCodigoCallbackHuawei("gym://huawei-oauth?code=codigo123&state=abc", "abc")
        )
        assertNull(
            extraerCodigoCallbackHuawei("gym://huawei-oauth?code=codigo123&state=otro", "abc")
        )
        assertNull(extraerCodigoCallbackHuawei("gym://huawei-oauth?state=abc", "abc"))
    }

    @Test
    fun `los tokens se parsean con caducidad y refresco anterior`() {
        val tokens = parsearTokensHuawei(
            """{"access_token":"a1","expires_in":3600}""",
            ahoraMillis = 1_000L,
            refreshAnterior = "r0"
        )
        assertEquals("a1", tokens?.accessToken)
        assertEquals("r0", tokens?.refreshToken)
        assertEquals(1_000L + 3_600_000L, tokens?.caducaEnMillis)
        assertNull(parsearTokensHuawei("""{"error":1203}""", 0L))
    }

    @Test
    fun `los valores de muestra se extraen por tipo de dato`() {
        val json = """
            {"group":[{"sampleSet":[
              {"dataTypeName":"com.huawei.continuous.steps.delta","samplePoints":[
                {"value":[{"fieldName":"steps","intValue":1200}]},
                {"value":[{"fieldName":"steps","intValue":800}]}
              ]},
              {"dataTypeName":"com.huawei.instantaneous.spo2","samplePoints":[
                {"value":[{"fieldName":"spo2","floatValue":97.0}]}
              ]}
            ]}]}
        """.trimIndent()
        assertEquals(
            listOf(1200.0, 800.0),
            valoresMuestraHuawei(json, TiposDatoHuawei.PASOS)
        )
        assertEquals(listOf(97.0), valoresMuestraHuawei(json, TiposDatoHuawei.SPO2))
        assertTrue(valoresMuestraHuawei("no es json", TiposDatoHuawei.PASOS).isEmpty())
    }

    @Test
    fun `el sueno suma registros de la misma noche en nanosegundos`() {
        val horaNs = 3_600_000_000_000L
        val inicio = 1_000L * horaNs
        val json = """
            {"healthRecords":[
              {"startTime":$inicio,"endTime":${inicio + 7 * horaNs}},
              {"startTime":${inicio + 8 * horaNs},"endTime":${inicio + 8 * horaNs + horaNs / 2}}
            ]}
        """.trimIndent()
        assertEquals(450L, minutosSuenoHuawei(json))
        assertNull(minutosSuenoHuawei("""{"healthRecords":[]}"""))
    }

    @Test
    fun `el resumen Huawei suma deltas y toma ultimas lecturas validas`() {
        val resumen = construirResumenHuawei(
            pasos = listOf(1200.0, 800.0),
            calorias = listOf(300.5),
            distanciaMetros = listOf(1500.0),
            pulso = listOf(60.0, 999.0, 72.0),
            spo2 = listOf(97.0),
            estres = listOf(35.0),
            peso = listOf(80.4),
            minutosSueno = 450L
        )
        assertEquals(2000L, resumen.pasosHoy)
        assertEquals(450L, resumen.minutosSuenoAnoche)
        assertEquals(66L, resumen.frecuenciaCardiacaMediaHoy)
        assertEquals(72L, resumen.frecuenciaCardiacaUltima)
        assertEquals(97.0, resumen.spo2Ultimo!!, 0.001)
        assertTrue(
            construirResumenHuawei(
                emptyList(), emptyList(), emptyList(), emptyList(),
                emptyList(), emptyList(), emptyList(), null
            ).vacio
        )
    }

    @Test
    fun `la fusion rellena huecos con Huawei sin duplicar`() {
        val fusion = fusionarResumenesSalud(
            ResumenSalud(pasosHoy = 5000L),
            ResumenSalud(pasosHoy = 9000L, minutosSuenoAnoche = 420L, spo2Ultimo = 98.0)
        )
        assertEquals(5000L, fusion.pasosHoy)
        assertEquals(420L, fusion.minutosSuenoAnoche)
        assertEquals(98.0, fusion.spo2Ultimo!!, 0.001)
    }
}
