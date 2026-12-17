/**
 * @file CatalogoClubesGimnasio.kt
 * @brief Clubes de cadenas con ubicación verificada para el mapa de gimnasios.
 *
 * Solo entran clubes cuya dirección, horario y coordenadas constan en fuentes
 * públicas consultadas el 2026-12-16 y el 2026-12-17 (webs oficiales de cada
 * cadena y fichas públicas de los clubes con coordenada exacta). No se inventan clubes ni coordenadas: donde no se
 * pudo verificar la coordenada exacta, el club no aparece todavía en el mapa.
 * Cobertura: Elche, Alicante y San Vicente del Raspeig (provincia de
 * Alicante), Valencia y Castellón de la Plana: las tres provincias de la
 * Comunidad Valenciana, con 25 clubes verificados. La estructura ([ClubGimnasio]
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
        ),
        // Verificados el 2026-12-17 en fichas públicas con coordenada exacta.
        ClubGimnasio(
            "fitness-park-valencia-aqua", "Fitness Park", "Fitness Park Valencia - Aqua",
            "Valencia", AMBITO_COMUNIDAD, "Carrer de Menorca, 19, 46023 Valencia",
            "Todos los días 6:00-1:00", 39.456699, -0.345922,
            "fitness-park", "https://www.fitnesspark.es/club/valencia-aqua/"
        ),
        ClubGimnasio(
            "fitness-park-valencia-cami-montcada", "Fitness Park",
            "Fitness Park Valencia - Camí de Montcada",
            "Valencia", AMBITO_COMUNIDAD, "Camí de Montcada, 85, 46019 Valencia",
            "Todos los días 6:00-1:00", 39.493593, -0.380502,
            "fitness-park", "https://www.fitnesspark.es/club/valencia-cami-de-montcada"
        ),
        ClubGimnasio(
            "fitness-park-valencia-cid", "Fitness Park", "Fitness Park Valencia - El Cid",
            "Valencia", AMBITO_COMUNIDAD, "Av. del Cid, 75-77, 46014 Valencia",
            "Todos los días 6:00-1:00", 39.469267, -0.411893,
            "fitness-park", "https://www.fitnesspark.es/club/valencia-cid/"
        ),
        ClubGimnasio(
            "vivagym-valencia-tres-forques", "VivaGym", "VivaGym Valencia Tres Forques",
            "Valencia", AMBITO_COMUNIDAD, "C. de les Tres Forques, 36, Valencia",
            "L-V 6:00-23:00 · S-D 8:00-21:00", 39.464253, -0.391985,
            "vivagym", "https://www.vivagym.com/es-es/gimnasios/valencia/capital/tres-forques/"
        ),
        ClubGimnasio(
            "vivagym-valencia-clariano", "VivaGym", "VivaGym Valencia Clariano",
            "Valencia", AMBITO_COMUNIDAD, "C. del Clariano, 36, Valencia",
            "L-V 6:00-23:00 · S-D 8:00-21:00", 39.47783, -0.351111,
            "vivagym", "https://www.vivagym.com/es-es/gimnasios/valencia/capital/clariano/"
        ),
        ClubGimnasio(
            "synergym-castellon-avenida-valencia", "Synergym",
            "Synergym Castellón Av. Valencia",
            "Castellón de la Plana", AMBITO_COMUNIDAD,
            "Av. de València, 108, 12006 Castellón de la Plana",
            "L-V 6:00-23:00 · S 9:00-18:00 · D 9:00-14:00", 39.974923, -0.049928,
            "synergym", "https://synergym.es/castellon-avenida-valencia/"
        ),
        ClubGimnasio(
            "synergym-castellon-parque-ribalta", "Synergym",
            "Synergym Castellón Parque Ribalta",
            "Castellón de la Plana", AMBITO_COMUNIDAD,
            "Passeig de Ribalta, 18, 12004 Castellón de la Plana",
            "L-V 6:00-23:00 · S 9:00-18:00 · D 9:00-14:00", 39.988852, -0.044322,
            "synergym", "https://synergym.es/castellon-parc-ribalta/"
        ),
        ClubGimnasio(
            "synergym-castellon-universidad", "Synergym",
            "Synergym Castellón Universidad",
            "Castellón de la Plana", AMBITO_COMUNIDAD,
            "Carrer de Botànic Cavanilles, 16, 12006 Castellón de la Plana",
            "L-V 6:00-23:00 · S 9:00-18:00 · D 9:00-14:00", 39.992904, -0.060831,
            "synergym", "https://synergym.es/castellon-universidad/"
        ),
        ClubGimnasio(
            "vivagym-castellon-estaciones", "VivaGym", "VivaGym Castellón Estaciones",
            "Castellón de la Plana", AMBITO_COMUNIDAD,
            "Carrer de la Vall d'Uixó, 28, Castellón de la Plana",
            "L-V 6:00-23:00 · S-D 8:30-14:00 y 17:00-20:30", 39.992336, -0.04791,
            "vivagym",
            "https://www.vivagym.com/es-es/gimnasios/castellon/capital/castellon-estaciones/"
        ),
        ClubGimnasio(
            "basic-fit-castellon-tarrega-monteblanco", "Basic-Fit",
            "Basic-Fit Castellón Gran Vía Tàrrega Monteblanco",
            "Castellón de la Plana", AMBITO_COMUNIDAD,
            "Gran Vía de Tàrrega Monteblanco, 71-73, Castellón de la Plana",
            "Consulta el horario en la ficha del club", 39.977419, -0.054589,
            "basic-fit",
            "https://www.basic-fit.com/en-es/clubs/basic-fit-castellon-de-la-plana-gran-via-tarrega-monteblanco-d8aa83d31265450fb4e78c5b001ab740.html"
        ),
        ClubGimnasio(
            "basic-fit-castellon-avinguda-barcelona", "Basic-Fit",
            "Basic-Fit Castellón Avinguda de Barcelona",
            "Castellón de la Plana", AMBITO_COMUNIDAD,
            "Avinguda de Barcelona, 37, Castellón de la Plana",
            "L-V 7:00-22:30 · S-D 8:00-21:00", 39.992915, -0.04299,
            "basic-fit",
            "https://www.basic-fit.com/en-es/clubs/basic-fit-castello-de-la-plana-avinguda-de-barcelona-322c8219482a4c0c913c0ec9c9363f76.html"
        )
    )

    /** Cadenas presentes en el catálogo, en orden de aparición. */
    fun cadenas(): List<String> = clubes.map { it.cadena }.distinct()

    /** Ámbitos presentes, de más cercano a Manu a más amplio. */
    fun ambitos(): List<String> =
        clubes.map { it.ambito }.distinct().sortedBy { ordenAmbito(it) }

    /** Ciudades con clubes verificados, en orden alfabético. */
    fun ciudades(): List<String> = clubes.map { it.ciudad }.distinct().sorted()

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
        ambito: String? = null,
        latitudUsuario: Double? = null,
        longitudUsuario: Double? = null,
        distanciaMaximaKm: Double? = null
    ): List<ClubGimnasio> = clubes.filter { club ->
        (cadena == null || club.cadena == cadena) &&
            (ambito == null || club.ambito == ambito) &&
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
