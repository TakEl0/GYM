/**
 * @file DatosLocalesGYMTest.kt
 * @brief Pruebas de privacidad y datos locales: confirmación fuerte de
 * borrado, CSV legible con secciones y escape correcto, y textos de
 * privacidad completos y honestos.
 */
package com.gym.app.domain.usecase.datos

import com.gym.app.domain.model.CabeceraCopiaSeguridad
import com.gym.app.domain.model.CopiaComida
import com.gym.app.domain.model.CopiaEjercicio
import com.gym.app.domain.model.CopiaRegistroPeso
import com.gym.app.domain.model.CopiaSeguridad
import com.gym.app.domain.model.CopiaSerieRealizada
import com.gym.app.domain.model.CopiaSesionEntrenamiento
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas de [DatosLocalesGYM]. */
class DatosLocalesGYMTest {

    /** Copia pequeña con peso, sesión, serie y una comida con separador. */
    private fun copiaEjemplo(): CopiaSeguridad = CopiaSeguridad(
        cabecera = CabeceraCopiaSeguridad(
            fechaExportacionEpochMs = 1700000000000L,
            versionBaseDatos = 14
        ),
        perfiles = emptyList(),
        ejercicios = listOf(
            CopiaEjercicio(
                id = "ej-1", userId = "u-1", nombre = "Press banca",
                grupoMuscularPrincipal = "Pecho", equipamiento = "Barra"
            )
        ),
        rutinas = emptyList(),
        bloquesRutina = emptyList(),
        sesiones = listOf(
            CopiaSesionEntrenamiento(
                id = "ses-1", userId = "u-1", fecha = 1700000000000L,
                nombreRutina = "Empuje", ejerciciosCompletados = "Press banca",
                serieRealizadas = 1, duracionMinutos = 55, completo = true,
                sincronizado = false
            )
        ),
        series = listOf(
            CopiaSerieRealizada(
                id = "ser-1", sesionId = "ses-1", ejercicioId = "ej-1",
                numeroSerie = 1, pesoKg = 82.5, repeticiones = 8,
                fecha = 1700000000000L, sincronizado = false,
                tipo = "EFECTIVA", rpe = 8.0
            )
        ),
        entrenamientos = emptyList(),
        comidas = listOf(
            CopiaComida(
                id = "com-1", userId = "u-1", nombre = "Arroz; pollo \"de la casa\"",
                kcal = 650, proteinasG = 45.0, carbohidratosG = 70.25,
                grasasG = 12.0, tipoIngesta = "COMIDA",
                fecha = 1700000000000L, sincronizado = false
            )
        ),
        planesComida = emptyList(),
        tomas = emptyList(),
        ingredientesToma = emptyList(),
        ingestas = emptyList(),
        adherencia = emptyList(),
        agua = emptyList(),
        pesos = listOf(
            CopiaRegistroPeso(
                id = "peso-1", userId = "u-1", pesoKg = 84.6,
                grasaCorporal = null, fecha = 1700000000000L,
                sincronizado = false
            )
        ),
        medidas = emptyList(),
        gimnasios = emptyList(),
        maquinas = emptyList(),
        mapeosAprendidos = emptyList(),
        listasCompra = emptyList(),
        itemsListaCompra = emptyList(),
        analisisTecnica = emptyList(),
        fotosEvolucion = emptyList(),
        resultadosTestTiempo = emptyList()
    )

    @Test
    fun `confirmacion de borrado exige la palabra exacta`() {
        assertTrue(DatosLocalesGYM.esConfirmacionBorrado("BORRAR"))
        assertTrue(DatosLocalesGYM.esConfirmacionBorrado("  borrar  "))
        assertFalse(DatosLocalesGYM.esConfirmacionBorrado(""))
        assertFalse(DatosLocalesGYM.esConfirmacionBorrado("BORRA"))
        assertFalse(DatosLocalesGYM.esConfirmacionBorrado("BORRAR TODO"))
        assertFalse(DatosLocalesGYM.esConfirmacionBorrado("sí"))
    }

    @Test
    fun `csv trae secciones cabeceras y numeros con coma decimal`() {
        val csv = DatosLocalesGYM.generarCsv(copiaEjemplo(), ZoneId.of("UTC"))
        assertTrue(csv.contains("## PESO"))
        assertTrue(csv.contains("fecha;peso_kg;grasa_corporal_pct"))
        // 1700000000000 = 2023-11-14 22:13 UTC; peso con coma decimal.
        assertTrue(csv.contains("2023-11-14 22:13;84,6;"))
        assertTrue(csv.contains("## SESIONES"))
        assertTrue(csv.contains("Empuje;1;55;sí"))
        // La serie resuelve el nombre del ejercicio, no el id.
        assertTrue(csv.contains("Press banca;1;EFECTIVA;82,5;8;8"))
        // Sección sin registros: se dice en claro, no se inventa.
        assertTrue(csv.contains("## MEDIDAS"))
        assertTrue(csv.contains("# (sin registros)"))
    }

    @Test
    fun `csv escapa separadores y comillas dentro de celdas`() {
        val csv = DatosLocalesGYM.generarCsv(copiaEjemplo(), ZoneId.of("UTC"))
        assertTrue(csv.contains("\"Arroz; pollo \"\"de la casa\"\"\""))
        assertTrue(csv.contains("70,25"))
    }

    @Test
    fun `nombre de archivo csv lleva la fecha`() {
        assertEquals(
            "gym-datos-2023-11-14.csv",
            DatosLocalesGYM.nombreArchivoCsv(1700000000000L, ZoneId.of("UTC"))
        )
    }

    @Test
    fun `apartados de privacidad cubren lo esencial sin prometer de mas`() {
        val titulos = DatosLocalesGYM.apartadosPrivacidad.map { it.titulo }
        assertTrue(titulos.any { it.contains("Dónde viven") })
        assertTrue(titulos.any { it.contains("Qué sale") })
        assertTrue(titulos.any { it.contains("cuenta y la comunidad") })
        assertTrue(titulos.any { it.contains("derechos") })
        assertTrue(titulos.any { it.contains("no borra") })
        val todo = DatosLocalesGYM.apartadosPrivacidad.joinToString(" ") { it.texto }
        // Honestidad: hoy no sale ningún dato personal y Supabase/Huawei
        // están inactivos; si eso cambia, este test obliga a reescribir.
        assertTrue(todo.contains("ningún dato personal"))
        assertTrue(todo.contains("inactivos"))
        assertTrue(todo.contains("Health Connect"))
    }
}
