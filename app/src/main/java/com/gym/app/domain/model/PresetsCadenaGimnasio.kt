/**
 * @file PresetsCadenaGimnasio.kt
 * @brief Presets por cadena y catálogo de material suelto.
 *
 * Cada cadena declara las marcas que publica en su web; el preset preselecciona
 * las máquinas de esas marcas del [CatalogoMaquinaria] y el usuario ajusta con
 * la imagen de cada máquina («la tenemos / no la tenemos»). Donde la cadena no
 * publica el parque exacto por club, el preset es por marcas declaradas, sin
 * inventar parques. Las imágenes de la app son ilustraciones por tipo de
 * máquina, no fotos oficiales del fabricante.
 */
package com.gym.app.domain.model

/** Cadena de gimnasios con preset de marcas declaradas. */
data class PresetCadena(
    val id: String,
    val nombre: String,
    val ambito: String,
    val marcas: List<String>,
    val nota: String
)

/** Material suelto seleccionable con cantidad o rango de pesos. */
data class MaterialSuelto(
    val id: String,
    val nombre: String,
    val detalle: String,
    val tipoEquipamiento: String
)

object PresetsCadenaGimnasio {

    val cadenas: List<PresetCadena> = listOf(
        PresetCadena(
            "fitness-park-aljub", "Fitness Park Elche - Aljub", "Elche",
            listOf("Technogym", "Hammer Strength", "Eleiko", "gym80 International", "Watson", "Nike Strength"),
            "Marcas declaradas por Fitness Park; club Aljub con Technogym, Hammer y Eleiko y mancuernas de 4 a 70 kg en la zona."
        ),
        PresetCadena(
            "fitness-park", "Fitness Park", "País",
            listOf("Technogym", "Hammer Strength", "Eleiko", "gym80 International", "Watson"),
            "Marcas declaradas por la cadena en musculación."
        ),
        PresetCadena(
            "basic-fit", "Basic-Fit", "Elche y país",
            listOf("Technogym", "Hammer Strength", "Eleiko"),
            "Parque exacto por club no publicado: preset por marcas habituales declaradas y ajuste manual con imagen."
        ),
        PresetCadena(
            "synergym", "Synergym", "Elche y país",
            listOf("Technogym", "Hammer Strength", "Eleiko"),
            "Parque exacto por club no publicado: preset por marcas habituales y ajuste manual con imagen."
        ),
        PresetCadena(
            "vivagym", "VivaGym", "Provincia y país",
            listOf("Technogym", "Hammer Strength", "Eleiko"),
            "Parque exacto por club no publicado: preset por marcas habituales y ajuste manual con imagen."
        ),
        PresetCadena(
            "dreamfit", "DreamFit", "País",
            listOf("Technogym", "Hammer Strength", "Eleiko", "gym80 International"),
            "Parque exacto por club no publicado: preset por marcas habituales y ajuste manual con imagen."
        ),
        PresetCadena(
            "otro", "Otro gimnasio / en casa", "Manual",
            emptyList(),
            "Sin preselección: marca solo lo que tengas."
        )
    )

    val material: List<MaterialSuelto> = listOf(
        MaterialSuelto("material-mancuernas", "Mancuernas", "Pares por peso, p. ej. 4-70 kg", Maquina.TIPO_MANCUERNAS),
        MaterialSuelto("material-discos", "Discos olímpicos", "5, 10, 15, 20 y 25 kg", Maquina.TIPO_BARRA),
        MaterialSuelto("material-barra-olimpica", "Barra olímpica 20 kg", "Barra recta de 2,20 m", Maquina.TIPO_BARRA),
        MaterialSuelto("material-barra-z", "Barra Z / EZ", "Para bíceps y tríceps", Maquina.TIPO_BARRA),
        MaterialSuelto("material-gomas", "Gomas / bandas elásticas", "Distintas resistencias", Maquina.TIPO_POLEA),
        MaterialSuelto("material-kettlebells", "Kettlebells", "Pesas rusas por kg", Maquina.TIPO_MANCUERNAS),
        MaterialSuelto("material-cuerdas", "Cuerda de polea y agarres", "Cuerda, barra corta, triángulo", Maquina.TIPO_POLEA),
        MaterialSuelto("material-cajon", "Cajón pliométrico", "Saltos y step-up", Maquina.TIPO_MANCUERNAS),
        MaterialSuelto("material-banco", "Banco regulable", "Plano e inclinado", Maquina.TIPO_MANCUERNAS),
        MaterialSuelto("material-rack", "Rack / jaula de sentadilla", "Con seguros", Maquina.TIPO_BARRA),
        MaterialSuelto("material-trx", "Suspensión tipo TRX", "Correas de suspensión", Maquina.TIPO_POLEA),
        MaterialSuelto("material-balon", "Balón medicinal", "Por kg", Maquina.TIPO_MANCUERNAS)
    )

    /** Ids de catálogo preseleccionados por un preset de cadena. */
    fun idsPreseleccionados(preset: PresetCadena): Set<String> =
        CatalogoMaquinaria.maquinas
            .filter { it.marca in preset.marcas }
            .map { it.id }
            .toSet()

    /** Convierte material suelto en entrada del parque del gimnasio. */
    fun materialAMaquina(material: MaterialSuelto, cantidad: Int): Maquina = Maquina(
        id = material.id,
        nombre = if (cantidad > 1) "${material.nombre} x$cantidad" else material.nombre,
        tipoEquipamiento = material.tipoEquipamiento,
        sinonimos = listOf(material.detalle)
    )
}
