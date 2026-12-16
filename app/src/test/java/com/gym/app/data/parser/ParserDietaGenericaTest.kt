/**
 * @file ParserDietaGenericaTest.kt
 * @brief Pruebas del parser genérico de dietas en PDF (texto plano).
 */
package com.gym.app.data.parser

import com.gym.app.domain.model.IngredienteToma
import com.gym.app.domain.model.Toma
import com.gym.app.domain.usecase.importacion.ImportarDietaGenericaCasoUso
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * @class ParserDietaGenericaTest
 * @brief Verifica tomas, cantidades, días y que no se inventa gramaje.
 */
class ParserDietaGenericaTest {

    @Test
    fun `detecta tomas y alimentos con gramaje en un dia sin cabecera`() {
        val texto = """
            Pauta nutricional
            Desayuno (7:00)
            40 g de proteína whey
            1 plátano
            Almuerzo
            80 g pan integral
            100 g fiambre de pavo
            Comida
            200 g pechuga de pollo
            25 g arroz en seco
            Merienda: 250 g queso fresco batido; 2 tortitas de arroz
            Cena
            Merluza 250 g
            10 ml de aceite de oliva
        """.trimIndent()

        val borradores = ParserDietaGenerica.parsear(texto)

        assertEquals(1, borradores.size)
        val tomas = borradores[0].tomas
        assertEquals(5, tomas.size)
        assertEquals(Toma.TIPO_DESAYUNO, tomas[0].tipoIngesta)
        assertEquals("07:00", tomas[0].horaSugerida)
        assertEquals(40.0, tomas[0].alimentos[0].cantidadGramos!!, 0.001)
        // Por unidades: sin gramaje inventado.
        assertNull(tomas[0].alimentos[1].cantidadGramos)
        assertEquals(Toma.TIPO_MEDIA_MAÑANA, tomas[1].tipoIngesta)
        val arroz = tomas[2].alimentos[1]
        assertEquals(25.0, arroz.cantidadGramos!!, 0.001)
        assertEquals(IngredienteToma.PESAJE_CRUDO, arroz.pesaje)
        // Alimentos en la misma línea de la cabecera, separados por ;
        assertEquals(2, tomas[3].alimentos.size)
        // Cantidad al final y ml sin convertir a gramos.
        assertEquals("Merluza", tomas[4].alimentos[0].nombre)
        assertEquals(250.0, tomas[4].alimentos[0].cantidadGramos!!, 0.001)
        assertNull(tomas[4].alimentos[1].cantidadGramos)
        assertEquals("10 ml", tomas[4].alimentos[1].cantidadTexto)
    }

    @Test
    fun `detecta dias de la semana y media manana`() {
        val texto = """
            Lunes
            Desayuno
            2 huevos
            Media mañana
            30 g nueces
            Martes
            Cena
            200 g salmón
        """.trimIndent()

        val borradores = ParserDietaGenerica.parsear(texto)

        assertEquals(2, borradores.size)
        assertEquals(1, borradores[0].diaSemana)
        assertEquals(2, borradores[1].diaSemana)
        assertEquals(Toma.TIPO_MEDIA_MAÑANA, borradores[0].tomas[1].tipoIngesta)
    }

    @Test
    fun `rango y kg no se inventan y las notas se ignoran`() {
        val texto = """
            Día 1
            Comida
            150-200 g ternera
            1 kg patatas
            Nota: beber 2 litros de agua
            Total: 2200 kcal
        """.trimIndent()

        val borradores = ParserDietaGenerica.parsear(texto)

        assertEquals(1, borradores.size)
        assertEquals(1, borradores[0].numeroDia)
        val alimentos = borradores[0].tomas[0].alimentos
        assertEquals(2, alimentos.size)
        assertNull(alimentos[0].cantidadGramos)
        assertEquals("150-200 g", alimentos[0].cantidadTexto)
        assertEquals(1000.0, alimentos[1].cantidadGramos!!, 0.001)
    }

    @Test
    fun `texto sin tomas no produce borradores`() {
        assertTrue(ParserDietaGenerica.parsear("Consejos generales\nDuerme bien").isEmpty())
    }

    @Test
    fun `convertir fecha los dias y conserva cantidades sin gramaje`() {
        val texto = """
            Miércoles
            Desayuno
            2 huevos
            250 ml de leche
            80 g pan
        """.trimIndent()
        val borradores = ParserDietaGenerica.parsear(texto)
        // Miércoles 2026-12-16 como fecha base.
        val planes = ImportarDietaGenericaCasoUso.convertir(
            borradores,
            LocalDate.of(2026, 12, 16)
        )

        assertEquals(1, planes.size)
        assertEquals(LocalDate.of(2026, 12, 16), planes[0].fecha)
        val ingredientes = planes[0].tomas[0].ingredientes
        assertEquals("2 huevos", ingredientes[0].nombre)
        assertEquals(0.0, ingredientes[0].cantidadGramos, 0.001)
        assertEquals("Leche (250 ml)", ingredientes[1].nombre)
        assertEquals(80.0, ingredientes[2].cantidadGramos, 0.001)
    }
}
