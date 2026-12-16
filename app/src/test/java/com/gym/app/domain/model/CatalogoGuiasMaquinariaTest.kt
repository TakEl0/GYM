/**
 * @file CatalogoGuiasMaquinariaTest.kt
 * @brief Pruebas de las guías propias de maquinaria consultables sin conexión.
 */
package com.gym.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * @class CatalogoGuiasMaquinariaTest
 * @brief Verifica que cada máquina del catálogo tiene guía completa, que el
 * contenido es específico por tipo de máquina y que la guía se resuelve
 * también desde el nombre de un ejercicio de la rutina.
 */
class CatalogoGuiasMaquinariaTest {

    @Test
    fun `todas las maquinas del catalogo tienen guia completa`() {
        CatalogoMaquinaria.maquinas.forEach { entrada ->
            val guia = CatalogoGuiasMaquinaria.paraEntrada(entrada)
            assertTrue(entrada.id, guia.titulo.isNotBlank())
            assertTrue(entrada.id, guia.musculos.isNotEmpty())
            assertTrue(entrada.id, guia.ajustes.isNotEmpty())
            assertTrue(entrada.id, guia.tecnica.size >= 2)
            assertTrue(entrada.id, guia.errores.isNotEmpty())
            assertTrue(entrada.id, guia.seguridad.isNotBlank())
        }
    }

    @Test
    fun `la guia es especifica por tipo de maquina`() {
        val prensa = CatalogoGuiasMaquinaria.paraMaquina(
            Maquina(id = "prensa-45", nombre = "Prensa de piernas 45º")
        )
        assertTrue(prensa.tecnica.any { it.contains("plataforma") || it.contains("pie") })

        val jalon = CatalogoGuiasMaquinaria.paraMaquina(
            Maquina(id = "jalon-al-pecho", nombre = "Jalón al pecho")
        )
        assertTrue(jalon.tecnica.any { it.contains("codos") })

        assertTrue(prensa.tecnica != jalon.tecnica)
    }

    @Test
    fun `maquina desconocida recibe guia general sin inventar`() {
        val guia = CatalogoGuiasMaquinaria.paraMaquina(
            Maquina(id = "inventada", nombre = "Máquina rara del centro")
        )
        assertEquals("Máquina rara del centro", guia.titulo)
        assertTrue(guia.ajustes.isNotEmpty())
        assertTrue(guia.tecnica.isNotEmpty())
    }

    @Test
    fun `la guia se resuelve desde el nombre del ejercicio de la rutina`() {
        val guia = CatalogoGuiasMaquinaria.paraNombreEjercicio("Prensa a 45º")
        assertTrue(guia.titulo.contains("Prensa"))
        assertTrue(guia.musculos.any { it.contains("Cuádriceps") })
    }

    @Test
    fun `ejercicio sin maquina en el catalogo no inventa maquina`() {
        val guia = CatalogoGuiasMaquinaria.paraNombreEjercicio("Ejercicio rarísimo")
        assertEquals("Ejercicio rarísimo", guia.titulo)
        assertTrue(guia.tecnica.isNotEmpty())
    }

    @Test
    fun `los musculos salen en lenguaje llano`() {
        val guia = CatalogoGuiasMaquinaria.paraMaquina(
            Maquina(
                id = "extension-cuadriceps",
                nombre = "Extensión de cuádriceps",
                grupoMuscular = listOf("CUADRICEPS")
            )
        )
        assertTrue(guia.musculos.single().contains("Cuádriceps"))
    }
}
