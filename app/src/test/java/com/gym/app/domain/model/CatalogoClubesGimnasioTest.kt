/**
 * Tests del catálogo de clubes del mapa: cobertura verificada, filtros por
 * cadena y distancia, ordenación por cercanía y preset de equipamiento.
 */
package com.gym.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogoClubesGimnasioTest {

    @Test
    fun `todos los clubes tienen coordenadas y preset valido`() {
        assertTrue(CatalogoClubesGimnasio.clubes.isNotEmpty())
        CatalogoClubesGimnasio.clubes.forEach { club ->
            assertTrue(club.nombre, club.latitud in 35.0..44.5)
            assertTrue(club.nombre, club.longitud in -10.0..4.5)
            assertTrue(club.nombre, club.direccion.isNotBlank())
            assertTrue(club.nombre, club.horario.isNotBlank())
            assertNotNull(club.nombre, CatalogoClubesGimnasio.presetDe(club))
        }
        val ids = CatalogoClubesGimnasio.clubes.map { it.id }
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test
    fun `el club de Manu esta en Elche con su preset`() {
        val aljub = CatalogoClubesGimnasio.clubes.first { it.id == "fitness-park-elche-aljub" }
        assertEquals("Elche", aljub.ciudad)
        assertEquals(CatalogoClubesGimnasio.AMBITO_ELCHE, aljub.ambito)
        assertEquals("fitness-park-aljub", CatalogoClubesGimnasio.presetDe(aljub)?.id)
        assertTrue(PresetsCadenaGimnasio.idsPreseleccionados(CatalogoClubesGimnasio.presetDe(aljub)!!).isNotEmpty())
    }

    @Test
    fun `filtro por cadena`() {
        val synergym = CatalogoClubesGimnasio.filtrar(cadena = "Synergym")
        assertTrue(synergym.isNotEmpty())
        assertTrue(synergym.all { it.cadena == "Synergym" })
        assertEquals(
            CatalogoClubesGimnasio.clubes.size,
            CatalogoClubesGimnasio.filtrar().size
        )
    }

    @Test
    fun `distancia haversine entre Elche y Alicante es razonable`() {
        // Fitness Park Aljub (Elche) -> VivaGym Plaza América (Alicante): ~23 km.
        val km = CatalogoClubesGimnasio.distanciaKm(38.262184, -0.720954, 38.358057, -0.485602)
        assertTrue("km=$km", km in 20.0..26.0)
        assertEquals(0.0, CatalogoClubesGimnasio.distanciaKm(38.26, -0.72, 38.26, -0.72), 0.001)
    }

    @Test
    fun `filtro por distancia solo con ubicacion`() {
        // Sin ubicación, la distancia máxima no filtra nada (darla es opcional).
        assertEquals(
            CatalogoClubesGimnasio.clubes.size,
            CatalogoClubesGimnasio.filtrar(distanciaMaximaKm = 1.0).size
        )
        // Desde el Aljub, a 5 km solo salen clubes de Elche.
        val cerca = CatalogoClubesGimnasio.filtrar(
            latitudUsuario = 38.262184, longitudUsuario = -0.720954, distanciaMaximaKm = 5.0
        )
        assertTrue(cerca.isNotEmpty())
        assertTrue(cerca.all { it.ciudad == "Elche" })
    }

    @Test
    fun `ordenar por cercania y sin ubicacion por ambito`() {
        val porCercania = CatalogoClubesGimnasio.ordenar(
            CatalogoClubesGimnasio.clubes, 38.262184, -0.720954
        )
        assertEquals("fitness-park-elche-aljub", porCercania.first().id)

        val sinUbicacion = CatalogoClubesGimnasio.ordenar(CatalogoClubesGimnasio.clubes)
        assertEquals(CatalogoClubesGimnasio.AMBITO_ELCHE, sinUbicacion.first().ambito)
        assertEquals(CatalogoClubesGimnasio.AMBITO_COMUNIDAD, sinUbicacion.last().ambito)
    }

    @Test
    fun `cobertura de las tres provincias con 25 clubes verificados`() {
        assertEquals(25, CatalogoClubesGimnasio.clubes.size)
        val ciudades = CatalogoClubesGimnasio.ciudades()
        assertTrue(ciudades.containsAll(listOf("Elche", "Alicante", "Valencia", "Castellón de la Plana")))
        assertEquals(
            listOf(
                CatalogoClubesGimnasio.AMBITO_ELCHE,
                CatalogoClubesGimnasio.AMBITO_PROVINCIA,
                CatalogoClubesGimnasio.AMBITO_COMUNIDAD
            ),
            CatalogoClubesGimnasio.ambitos()
        )
        // Ningún club sin ficha oficial de su cadena.
        CatalogoClubesGimnasio.clubes.forEach { club ->
            assertTrue(club.nombre, club.fuenteUrl.startsWith("https://"))
        }
    }

    @Test
    fun `filtro por ambito y combinado con cadena`() {
        val comunidad = CatalogoClubesGimnasio.filtrar(
            ambito = CatalogoClubesGimnasio.AMBITO_COMUNIDAD
        )
        assertEquals(12, comunidad.size)
        assertTrue(comunidad.all { it.ambito == CatalogoClubesGimnasio.AMBITO_COMUNIDAD })
        val synergymCastellon = CatalogoClubesGimnasio.filtrar(
            cadena = "Synergym", ambito = CatalogoClubesGimnasio.AMBITO_COMUNIDAD
        )
        assertEquals(3, synergymCastellon.size)
        assertTrue(synergymCastellon.all { it.ciudad == "Castellón de la Plana" })
        assertEquals(
            7,
            CatalogoClubesGimnasio.filtrar(ambito = CatalogoClubesGimnasio.AMBITO_ELCHE).size
        )
    }
}
