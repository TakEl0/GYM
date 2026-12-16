package com.gym.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetsCadenaGimnasioTest {

    @Test
    fun `fitness park aljub preselecciona solo marcas declaradas`() {
        val preset = PresetsCadenaGimnasio.cadenas.first { it.id == "fitness-park-aljub" }
        val ids = PresetsCadenaGimnasio.idsPreseleccionados(preset)
        assertTrue(ids.isNotEmpty())
        val marcas = CatalogoMaquinaria.maquinas.filter { it.id in ids }.mapNotNull { it.marca }.toSet()
        assertTrue(preset.marcas.containsAll(marcas))
        assertTrue("Technogym" in marcas)
    }

    @Test
    fun `cadenas de elche provincia y pais estan presentes`() {
        val nombres = PresetsCadenaGimnasio.cadenas.map { it.nombre }
        assertTrue(nombres.any { it.contains("Fitness Park") })
        assertTrue(nombres.any { it.contains("Basic-Fit") })
        assertTrue(nombres.any { it.contains("Synergym") })
        assertTrue(nombres.any { it.contains("VivaGym") })
        assertTrue(nombres.any { it.contains("DreamFit") })
    }

    @Test
    fun `material suelto cubre lo pedido y guarda cantidad`() {
        val nombres = PresetsCadenaGimnasio.material.map { it.nombre.lowercase() }
        listOf("mancuernas", "discos", "gomas", "kettlebells", "cuerda", "cajón")
            .forEach { pedido -> assertTrue(nombres.any { it.contains(pedido) }) }
        val mancuernas = PresetsCadenaGimnasio.material.first { it.id == "material-mancuernas" }
        assertEquals("Mancuernas x12", PresetsCadenaGimnasio.materialAMaquina(mancuernas, 12).nombre)
        assertEquals("Mancuernas", PresetsCadenaGimnasio.materialAMaquina(mancuernas, 1).nombre)
    }

    @Test
    fun `preset manual no preselecciona nada`() {
        val preset = PresetsCadenaGimnasio.cadenas.first { it.id == "otro" }
        assertTrue(PresetsCadenaGimnasio.idsPreseleccionados(preset).isEmpty())
    }
}
