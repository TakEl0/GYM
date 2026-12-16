/**
 * @file CatalogoClubesGimnasio.kt
 * @brief Clubes de cadenas con ubicación verificada para el mapa de gimnasios.
 *
 * Solo entran clubes cuya dirección, horario y coordenadas constan en fuentes
 * públicas consultadas el 2026-12-16 (webs oficiales de cada cadena y fichas
 * públicas de los clubes). No se inventan clubes ni coordenadas: donde no se
 * pudo verificar la coordenada exacta, el club no aparece todavía en el mapa.
 * Cobertura de esta primera versión: Elche, Alicante y San Vicente del
 * Raspeig (provincia de Alicante) y Valencia. La estructura ([ClubGimnasio]
 * con ámbito y preset) está preparada para ampliar a toda la Comunidad
 * Valenciana y a España añadiendo entradas verificadas.
 *
 * El mapa usa teselas de OpenStreetMap (sin coste ni clave de API) y debe
 * mostrar la atribución «© OpenStreetMap contributors».
 */
package com.gym.app.domain.model

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Club concreto de una cadena, listo para pintar como pin en el mapa.
 *
 * @property id Identificador estable del club.
 * @property cadena Nombre de la cadena (p. ej. «Fitness Park»).
 * @property nombre Nombre del club (p. ej. «Fitness Park Elche - Aljub»).
 * @property ciudad Ciudad del club.
 * @property ambito Ámbito geográfico: «Elche», «Provincia de Alicante» o
 * «Comunidad Valenciana». Permite ampliar la cobertura sin cambiar la lógica.
 * @property direccion Dirección postal publicada por la cadena.
 * @property horario Horario publicado, en lenguaje llano.
 * @property latitud Latitud verificada en fuente pública.
 * @property longitud Longitud verificada en fuente pública.
 * @property presetId Id del [PresetCadena] que se aplica al poner este club
 * como gimnasio del usuario.
 * @property fuenteUrl Ficha oficial del club en la web de la cadena.
 */
data class ClubGimnasio(
    val id: String,
    val cadena: String,
    val nombre: String,
    val ciudad: String,
    val ambito: String,
    val direccion: String,
    val horario: String,
    val latitud: Double,
    val longitud: Double,
    val presetId: String,
    val fuenteUrl: String
)

/** Catálogo verificado de clubes y lógica pura del mapa (filtros y distancia). */
object CatalogoClubesGimnasio {

    const val AMBITO_ELCHE = "Elche"
    const val AMBITO_PROVINCIA = "Provincia de Alicante"
    const val AMBITO_COMUNIDAD = "Comunidad Valenciana"

    /** Atribución obligatoria de las teselas de OpenStreetMap. */
    const val ATRIBUCION_OSM = "© OpenStreetMap contributors"

    val clubes: List<ClubGimnasio> = listOf(
        // --- Elche ---
        ClubGimnasio(
            "fitness-park-elche-aljub", "Fitness Park", "Fitness Park Elche - Aljub",
            "Elche", AMBITO_ELCHE, "Carrer Jacarilla, 7, 03205 Elche",
            "Todos los días 6:00-1:00", 38.262184, -0.720954,
            "fitness-park-aljub", "https://www.fitnesspark.es/club/elche-aljub"
        ),
        ClubGimnasio(
            "synergym-elche-altabix", "Synergym", "Synergym Elche Altabix",
            "Elche", AMBITO_ELCHE, "Calle Felipe Moya, 11, Elche",
            "L-V 6:00-23:00 · S 9:00-18:00 · D 9:00-14:00", 38.270074, -0.685014,
            "synergym", "https://www.synergym.es/elche-altabix/"
        ),
        ClubGimnasio(
            "synergym-elche-aljub", "Synergym", "Synergym Elche Aljub",
            "Elche", AMBITO_ELCHE, "Plaça Crevillent, 8, Elche",
            "L-V 6:00-23:00 · S 9:00-18:00 · D 9:00-14:00", 38.26276, -0.708165,
            "synergym", "https://www.synergym.es/elche-aljub/"
        ),
        ClubGimnasio(
            "synergym-elche-carrus", "Synergym", "Synergym Elche Carrús",
            "Elche", AMBITO_ELCHE, "Carrer José Gómez Mompean, 39, Elche",
            "L-V 6:00-23:00 · S 9:00-18:00 · D 9:00-14:00", 38.275548, -0.710295,
            "synergym", "https://synergym.es/elche-carrus/"
        ),
        ClubGimnasio(
            "basic-fit-elche-jose-garcia-ferrandez", "Basic-Fit",
            "Basic-Fit Elche Calle José García Ferrández",
            "Elche", AMBITO_ELCHE, "Calle José García Ferrández, 17, 03205 Elche",
            "L-V 6:00-24:00 · S-D 6:00-21:00", 38.269144, -0.711571,
            "basic-fit",
            "https://www.basic-fit.com/es-es/clubs/basic-fit-elche-calle-jose-garcia-ferrandez-226aeafbc9684b938241aa5bb14ae595.html"
        ),
        ClubGimnasio(
            "basic-fit-elche-costa-rica", "Basic-Fit", "Basic-Fit Elche Carrer Costa Rica",
            "Elche", AMBITO_ELCHE, "Avinguda de les Corts Valencianes, 6, 03205 Elche",
            "L-V 6:00-24:00 · S-D 6:00-21:00", 38.274217, -0.717166,
            "basic-fit",
            "https://www.basic-fit.com/es-es/clubs/basic-fit-elche-carrer-costa-rica-53fa4d9c157d44c48561e229bece58db.html"
        ),
        ClubGimnasio(
            "basic-fit-elche-avinguda-alacant", "Basic-Fit",
            "Basic-Fit Elche Avinguda d'Alacant 132",
            "Elche", AMBITO_ELCHE, "Avinguda d'Alacant, 132, 03202 Elche",
            "L-V 6:00-24:00 · S-D 6:00-21:00", 38.270663, -0.678265,
            "basic-fit",
            "https://www.basic-fit.com/es-es/clubs/basic-fit-elche-avinguda-dalacant-132-9ca06176ece24bb080606b5d0393a3e9.html"
        ),
        // --- Provincia de Alicante ---
        ClubGimnasio(
            "fitness-park-san-vicente", "Fitness Park", "Fitness Park Alicante - San Vicente",
            "San Vicente del Raspeig", AMBITO_PROVINCIA,
            "C. Vicente Savall Pascual, 21, 03690 San Vicente del Raspeig",
            "Todos los días 6:00-1:00", 38.390926, -0.519637,
            "fitness-park", "https://www.fitnesspark.es/club/alicante-san-vicente-del-raspeig"
        ),
        ClubGimnasio(
            "synergym-alicante-la-florida", "Synergym", "Synergym Alicante La Florida",
            "Alicante", AMBITO_PROVINCIA, "Carrer Domega, Alicante",
            "L-V 6:00-23:00 · S 9:00-18:00 · D 9:00-14:00", 38.348716, -0.517036,
            "synergym", "https://synergym.es/gimnasios/preapertura/alicante-la-florida/"
        ),
        ClubGimnasio(
            "synergym-alicante-benalua", "Synergym", "Synergym Alicante Benalúa",
            "Alicante", AMBITO_PROVINCIA, "Carrer Foglietti, 4, 03007 Alicante",
            "L-V 6:00-23:00 · S 9:00-18:00 · D 9:00-14:00", 38.340984, -0.494714,
            "synergym", "https://www.synergym.es/alicante"
        ),
        ClubGimnasio(
            "vivagym-alicante-plaza-america", "VivaGym", "VivaGym Alicante Plaza América",
            "Alicante", AMBITO_PROVINCIA, "C. Javier Carratalá, 13, Alicante",
            "L-V 6:00-23:00 · S-D 8:30-14:00", 38.358057, -0.485602,
            "vivagym", "https://www.vivagym.com/es-es/gimnasios/alicante/capital/plaza-america/"
        ),
        ClubGimnasio(
            "vivagym-alicante-conde-lumiares", "VivaGym", "VivaGym Alicante Conde Lumiares",
            "Alicante", AMBITO_PROVINCIA, "Av. Conde de Lumiares, 12-16, Alicante",
            "L-V 6:00-23:00 · S-D 8:00-21:00", 38.359483, -0.489975,
            "vivagym", "https://www.vivagym.com/es-es/gimnasios/alicante/capital/conde-lumiares/"
        ),
        ClubGimnasio(
            "dreamfit-alicante-vistahermosa", "DreamFit", "DreamFit Alicante Vistahermosa",
            "Alicante", AMBITO_PROVINCIA, "Av. de Antonio Ramos Carratalá, 56-60, Alicante",
            "L-V 6:00-23:00 · S 8:00-20:00 · D 8:00-15:00", 38.370147, -0.464711,
            "dreamfit", "https://www.dreamfit.es/centros/vistahermosa"
        ),
        // --- Comunidad Valenciana ---
        ClubGimnasio(
            "dreamfit-valencia", "DreamFit", "DreamFit Valencia",
            "Xirivella (Valencia)", AMBITO_COMUNIDAD, "C.C. Gran Turia de Valencia, Xirivella",
            "L-V 6:00-23:00 · S 8:00-20:00 · D 8:00-15:00", 39.465554, -0.413051,
            "dreamfit", "https://www.dreamfit.es/centros/valencia"
        )
    )

    /** Cadenas presentes en el catálogo, en orden de aparición. */
    fun cadenas(): List<String> = clubes.map { it.cadena }.distinct()

    /** Preset de equipamiento que aplica un club, si existe en el catálogo de presets. */
    fun presetDe(club: ClubGimnasio): PresetCadena? =
        PresetsCadenaGimnasio.cadenas.firstOrNull { it.id == club.presetId }

    /**
     * Filtra clubes por cadena y, si se conoce la ubicación del usuario, por
     * distancia máxima. Sin ubicación no se filtra por distancia: darla es
     * opcional y nunca obligatorio para usar el mapa.
     */
    fun filtrar(
        cadena: String? = null,
        latitudUsuario: Double? = null,
        longitudUsuario: Double? = null,
        distanciaMaximaKm: Double? = null
    ): List<ClubGimnasio> = clubes.filter { club ->
        (cadena == null || club.cadena == cadena) &&
            (distanciaMaximaKm == null || latitudUsuario == null || longitudUsuario == null ||
                distanciaKm(latitudUsuario, longitudUsuario, club.latitud, club.longitud) <= distanciaMaximaKm)
    }

    /** Ordena por cercanía si hay ubicación; si no, por ámbito y nombre. */
    fun ordenar(
        lista: List<ClubGimnasio>,
        latitudUsuario: Double? = null,
        longitudUsuario: Double? = null
    ): List<ClubGimnasio> =
        if (latitudUsuario != null && longitudUsuario != null) {
            lista.sortedBy { distanciaKm(latitudUsuario, longitudUsuario, it.latitud, it.longitud) }
        } else {
            lista.sortedWith(compareBy({ ordenAmbito(it.ambito) }, { it.nombre }))
        }

    private fun ordenAmbito(ambito: String): Int = when (ambito) {
        AMBITO_ELCHE -> 0
        AMBITO_PROVINCIA -> 1
        AMBITO_COMUNIDAD -> 2
        else -> 3
    }

    /** Distancia en línea recta (haversine) entre dos coordenadas, en km. */
    fun distanciaKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val radioTierraKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return radioTierraKm * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}
