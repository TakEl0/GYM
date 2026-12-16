/**
 * @file GuiaMaquina.kt
 * @brief Guías propias de uso de cada máquina, consultables sin conexión.
 *
 * Las guías oficiales de los fabricantes no se pueden redistribuir dentro de
 * la app sin derechos ni coste, así que GYM genera su propia guía en local
 * para cada máquina del parque: ajustes, técnica, músculos que trabaja y
 * errores típicos, en lenguaje llano y con contenido propio por tipo de
 * máquina. Al vivir en el código de la app, la guía está siempre disponible
 * sin conexión y no necesita descarga ni migración de base de datos.
 */
package com.gym.app.domain.model

import java.text.Normalizer

/**
 * @brief Guía de uso de una máquina o estación del gimnasio.
 * @property titulo Nombre de la máquina o ejercicio al que se refiere.
 * @property musculos Músculos que trabaja, en lenguaje llano.
 * @property ajustes Cómo ajustar la máquina antes de empezar.
 * @property tecnica Pasos de ejecución, uno por elemento.
 * @property errores Errores típicos a evitar.
 * @property seguridad Consejo breve de seguridad para terminar la serie.
 */
data class GuiaMaquina(
    val titulo: String,
    val musculos: List<String>,
    val ajustes: List<String>,
    val tecnica: List<String>,
    val errores: List<String>,
    val seguridad: String
)

/**
 * @brief Genera la guía propia de cualquier máquina del parque.
 *
 * Clasifica la máquina por su tipo (prensa, jalón, remo, polea, barra,
 * mancuernas, cardio…) a partir de su identificador y su nombre, y compone
 * la guía con el contenido de ese tipo. Una máquina desconocida recibe la
 * guía general de su tipo de equipamiento, sin inventar técnica específica.
 */
object CatalogoGuiasMaquinaria {

    /** Versión del contenido de las guías, para poder actualizarlas en el futuro. */
    const val VERSION_GUIAS: Int = 1

    /**
     * @brief Guía para una máquina del gimnasio del usuario.
     * @param maquina Máquina del parque (del catálogo o creada a mano).
     * @return Guía completa, nunca vacía.
     */
    fun paraMaquina(maquina: Maquina): GuiaMaquina {
        val plantilla = plantillaDe(maquina.id, maquina.nombre, maquina.tipoEquipamiento)
        return GuiaMaquina(
            titulo = maquina.nombre,
            musculos = maquina.grupoMuscular.map { musculoLegible(it) }
                .ifEmpty { plantilla.musculos },
            ajustes = plantilla.ajustes,
            tecnica = plantilla.tecnica,
            errores = plantilla.errores,
            seguridad = plantilla.seguridad
        )
    }

    /**
     * @brief Guía para una entrada del catálogo de maquinaria.
     * @param entrada Entrada del catálogo.
     * @return Guía completa de esa máquina.
     */
    fun paraEntrada(entrada: CatalogoMaquinaria.EntradaCatalogo): GuiaMaquina =
        paraMaquina(CatalogoMaquinaria.aMaquina(entrada))

    /**
     * @brief Guía a partir del nombre de un ejercicio de la rutina.
     *
     * Busca la máquina del catálogo que resuelve ese ejercicio (por nombre,
     * sinónimo o slug) y devuelve su guía. Si ninguna encaja, devuelve la
     * guía general de peso libre con el nombre del ejercicio, sin inventar
     * una máquina que no consta.
     *
     * @param nombreEjercicio Nombre del ejercicio tal como sale en la rutina.
     * @return Guía completa para consultar desde la rutina.
     */
    fun paraNombreEjercicio(nombreEjercicio: String): GuiaMaquina {
        val buscado = normalizar(nombreEjercicio)
        val entrada = CatalogoMaquinaria.maquinas.firstOrNull { candidata ->
            normalizar(candidata.nombre) == buscado ||
                candidata.sinonimos.any { normalizar(it) == buscado } ||
                candidata.ejerciciosPosibles.any { normalizar(it.replace('-', ' ')) == buscado }
        } ?: CatalogoMaquinaria.maquinas.firstOrNull { candidata ->
            candidata.sinonimos.any { sinonimo ->
                val normalizado = normalizar(sinonimo)
                normalizado.isNotBlank() && buscado.contains(normalizado)
            }
        }
        if (entrada != null) return paraEntrada(entrada)
        val plantilla = plantillaDe("", nombreEjercicio, Maquina.TIPO_MANCUERNAS)
        return GuiaMaquina(
            titulo = nombreEjercicio,
            musculos = plantilla.musculos,
            ajustes = plantilla.ajustes,
            tecnica = plantilla.tecnica,
            errores = plantilla.errores,
            seguridad = plantilla.seguridad
        )
    }

    /** Plantilla de contenido por tipo de máquina. */
    private data class Plantilla(
        val musculos: List<String>,
        val ajustes: List<String>,
        val tecnica: List<String>,
        val errores: List<String>,
        val seguridad: String
    )

    /** Elige la plantilla según el identificador y el nombre de la máquina. */
    private fun plantillaDe(id: String, nombre: String, tipoEquipamiento: String): Plantilla {
        val clave = normalizar("$id $nombre")
        return when {
            contiene(clave, "prensa", "leg press") -> PRENSA
            contiene(clave, "extension cuadriceps", "extension de cuadriceps", "leg extension") -> EXTENSION_CUADRICEPS
            contiene(clave, "curl femoral", "curl de isquios", "leg curl", "femoral") -> CURL_FEMORAL
            contiene(clave, "hack", "sentadilla guiada") -> SENTADILLA_GUIADA
            contiene(clave, "adductor", "aductor") -> ADUCTOR
            contiene(clave, "abductor") -> ABDUCTOR
            contiene(clave, "multi hip", "total hip", "patada") -> PATADA_GLUTEO
            contiene(clave, "peck", "aperturas", "contractor") -> APERTURAS
            contiene(clave, "jalon", "pulldown", "vertical traction", "dominada") -> JALON
            contiene(clave, "face pull") -> FACE_PULL
            contiene(clave, "remo", "row") -> REMO
            contiene(clave, "press hombro", "press de hombro", "shoulder press", "press militar") -> PRESS_HOMBRO
            contiene(clave, "curl biceps", "curl de biceps", "banco scott", "curl arana", "preacher") -> CURL_BICEPS
            contiene(clave, "triceps") -> TRICEPS
            contiene(clave, "gemelo", "calf") -> GEMELO
            contiene(clave, "crunch", "abdominal", "rueda") -> ABDOMEN
            contiene(clave, "hiperextension", "lumbar") -> HIPEREXTENSIONES
            contiene(clave, "cinta", "bicicleta", "eliptica", "escalera", "cardio") -> CARDIO
            contiene(clave, "smith", "multipower") -> MULTIPOWER
            contiene(clave, "crossover", "cruces", "polea") -> POLEA
            contiene(clave, "press pecho", "press de pecho", "press banca", "press inclinado", "press plano", "press horizontal", "chest press", "bench") -> PRESS_PECHO
            contiene(clave, "rack", "sentadilla", "peso muerto", "barra") -> BARRA
            contiene(clave, "mancuerna", "banco ajustable", "elevaciones") -> MANCUERNAS
            else -> when (tipoEquipamiento) {
                Maquina.TIPO_POLEA -> POLEA
                Maquina.TIPO_BARRA -> BARRA
                Maquina.TIPO_MANCUERNAS -> MANCUERNAS
                else -> GUIADA_GENERAL
            }
        }
    }

    private fun contiene(clave: String, vararg terminos: String): Boolean =
        terminos.any { clave.contains(it) }

    /** Minúsculas sin acentos, para comparar nombres sin depender de la grafía. */
    private fun normalizar(texto: String): String =
        Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    /** Traduce el grupo muscular del catálogo a lenguaje llano. */
    private fun musculoLegible(grupo: String): String = when (grupo.uppercase()) {
        "CUADRICEPS" -> "Cuádriceps (parte delantera del muslo)"
        "FEMORAL" -> "Isquiosurales (parte trasera del muslo)"
        "GLUTEO" -> "Glúteo"
        "ADUCTOR" -> "Aductores (parte interna del muslo)"
        "ABDUCTOR" -> "Abductores (parte externa de la cadera)"
        "GEMELO" -> "Gemelos"
        "PECHO" -> "Pecho"
        "DORSAL" -> "Dorsal (espalda ancha)"
        "ESPALDA" -> "Espalda"
        "TRAPECIO" -> "Trapecio y parte alta de la espalda"
        "LUMBAR" -> "Zona lumbar"
        "HOMBRO" -> "Hombros"
        "BICEPS" -> "Bíceps"
        "TRICEPS" -> "Tríceps"
        "ABDOMEN" -> "Abdomen"
        "PIERNA" -> "Piernas"
        "CARDIO" -> "Corazón y pulmones"
        else -> grupo.lowercase().replaceFirstChar { it.uppercase() }
    }

    private val PRENSA = Plantilla(
        musculos = listOf("Cuádriceps", "Glúteo"),
        ajustes = listOf(
            "Respaldo a tu gusto: más tumbado, más glúteo; más recto, más cuádriceps.",
            "Pies en la plataforma a la anchura de los hombros, puntas ligeramente hacia fuera.",
            "Comprueba los topes de seguridad antes de cargar: que puedas soltar el carro sin quedarte atrapado."
        ),
        tecnica = listOf(
            "Suelta los seguros con las piernas casi estiradas, sin bloquear las rodillas.",
            "Baja controlado hasta que el muslo se acerque al pecho sin que la cadera se despegue del respaldo.",
            "Empuja con todo el pie, talón incluido, hasta casi estirar.",
            "Respira: coge aire al bajar y suéltalo al empujar."
        ),
        errores = listOf(
            "Bloquear las rodillas arriba del todo.",
            "Despegar la cadera y redondear la zona lumbar al bajar demasiado.",
            "Pies demasiado bajos en la plataforma: castiga la rodilla."
        ),
        seguridad = "Al terminar, estira, engancha los seguros y solo entonces baja los pies."
    )

    private val EXTENSION_CUADRICEPS = Plantilla(
        musculos = listOf("Cuádriceps"),
        ajustes = listOf(
            "Respaldo para que la rodilla quede alineada con el eje de giro de la máquina.",
            "Rodillo justo encima del tobillo, no sobre el empeine.",
            "Ajusta el recorrido para empezar con la rodilla flexionada sin dolor."
        ),
        tecnica = listOf(
            "Agarra las asas y pega la espalda al respaldo.",
            "Estira la pierna hasta casi bloquear, apretando el cuádriceps un segundo arriba.",
            "Baja despacio, sin dejar caer el peso de golpe."
        ),
        errores = listOf(
            "Dar patada con impulso en vez de empujar controlado.",
            "Despegar la cadera del asiento con cargas altas.",
            "Recorrido corto por poner demasiado peso."
        ),
        seguridad = "Si notas pinchazo en la rodilla, reduce recorrido y carga; no fuerces."
    )

    private val CURL_FEMORAL = Plantilla(
        musculos = listOf("Isquiosurales (parte trasera del muslo)"),
        ajustes = listOf(
            "Rodillo justo por encima del talón, en la parte baja de la pantorrilla.",
            "Rodilla alineada con el eje de giro de la máquina.",
            "Sujeción de muslos firme para que la cadera no se levante."
        ),
        tecnica = listOf(
            "Flexiona llevando el talón hacia el glúteo, apretando un segundo al final.",
            "Vuelve despacio hasta casi estirar, sin soltar la tensión.",
            "Cadera quieta: el movimiento es solo de la rodilla."
        ),
        errores = listOf(
            "Arquear la zona lumbar para ayudarte.",
            "Dejar caer el peso en la vuelta.",
            "Rodillo mal colocado, sobre el gemelo o el tobillo."
        ),
        seguridad = "Empieza con poco peso: los isquios se cargan fácil y avisan tarde."
    )

    private val SENTADILLA_GUIADA = Plantilla(
        musculos = listOf("Cuádriceps", "Glúteo"),
        ajustes = listOf(
            "Hombros bien apoyados en las almohadillas y espalda pegada al respaldo.",
            "Pies en la plataforma: más adelantados, más glúteo; más atrás, más cuádriceps.",
            "Localiza los seguros y el tope inferior antes de cargar."
        ),
        tecnica = listOf(
            "Suelta los seguros y baja controlado hasta que el muslo quede al menos paralelo al suelo.",
            "Rodillas en la dirección de las puntas de los pies, sin que se metan hacia dentro.",
            "Empuja con todo el pie hasta casi estirar, sin bloquear."
        ),
        errores = listOf(
            "Bajar poco por cargar de más.",
            "Talones que se despegan de la plataforma.",
            "Redondear la espalda abajo del todo."
        ),
        seguridad = "Deja el tope inferior puesto: si fallas, la máquina te sostiene."
    )

    private val ADUCTOR = Plantilla(
        musculos = listOf("Aductores (parte interna del muslo)"),
        ajustes = listOf(
            "Apertura inicial cómoda, sin que tire en la ingle antes de empezar.",
            "Espalda pegada al respaldo y pies bien apoyados."
        ),
        tecnica = listOf(
            "Junta las piernas apretando la parte interna del muslo.",
            "Aguanta un segundo con las piernas juntas.",
            "Abre despacio hasta la apertura inicial, sin rebote."
        ),
        errores = listOf(
            "Abrir más de lo que tu cadera permite por poner el tope muy abierto.",
            "Ayudarte balanceando el tronco."
        ),
        seguridad = "Carga moderada: es un músculo pequeño y la ingle lo nota."
    )

    private val ABDUCTOR = Plantilla(
        musculos = listOf("Glúteo", "Abductores (parte externa de la cadera)"),
        ajustes = listOf(
            "Espalda pegada al respaldo; si te inclinas un poco hacia delante, trabaja más el glúteo.",
            "Almohadillas en la parte externa de las rodillas o los muslos, según la máquina."
        ),
        tecnica = listOf(
            "Abre las piernas empujando con la parte externa de la cadera.",
            "Aguanta un segundo en la apertura máxima cómoda.",
            "Cierra despacio, sin dejar caer el peso."
        ),
        errores = listOf(
            "Balancear el tronco para abrir más.",
            "Recorrido muy corto con demasiada carga."
        ),
        seguridad = "Sin tirones: el glúteo medio responde mejor a control que a peso."
    )

    private val PATADA_GLUTEO = Plantilla(
        musculos = listOf("Glúteo"),
        ajustes = listOf(
            "Altura de la plataforma o el rodillo para que la cadera quede alineada con el eje.",
            "Agárrate bien: el tronco quieto y la cadera estable."
        ),
        tecnica = listOf(
            "Empuja la pierna hacia atrás apretando el glúteo, sin arquear la zona lumbar.",
            "Aguanta un segundo atrás del todo.",
            "Vuelve despacio sin que el peso descanse entre repeticiones."
        ),
        errores = listOf(
            "Arquear la espalda para subir más la pierna.",
            "Girar la cadera hacia fuera.",
            "Impulso con balanceo del tronco."
        ),
        seguridad = "Si notas la zona lumbar más que el glúteo, baja la carga y acorta el recorrido."
    )

    private val PRESS_PECHO = Plantilla(
        musculos = listOf("Pecho", "Tríceps", "Hombro delantero"),
        ajustes = listOf(
            "Asiento para que las asas queden a la altura de la mitad del pecho.",
            "Espalda y cabeza apoyadas; pies firmes en el suelo.",
            "Agarre a la anchura de los hombros o un poco más, muñecas rectas."
        ),
        tecnica = listOf(
            "Empuja hasta casi estirar los brazos, sin bloquear los codos de golpe.",
            "Vuelve despacio hasta sentir estiramiento cómodo en el pecho.",
            "Hombros abajo y atrás, lejos de las orejas, durante toda la serie."
        ),
        errores = listOf(
            "Asiento demasiado bajo: las asas empujan hacia el cuello y castigan el hombro.",
            "Despegar la espalda del respaldo para empujar más.",
            "Rebotar el peso al final del recorrido."
        ),
        seguridad = "En máquinas con discos, carga los dos lados por igual y usa los seguros si los tiene."
    )

    private val APERTURAS = Plantilla(
        musculos = listOf("Pecho"),
        ajustes = listOf(
            "Asiento para que las manos queden a la altura del pecho.",
            "Apertura inicial con estiramiento cómodo, sin forzar el hombro."
        ),
        tecnica = listOf(
            "Junta las manos delante del pecho como abrazando un barril, codos ligeramente flexionados.",
            "Aprieta el pecho un segundo con las manos juntas.",
            "Abre despacio hasta el estiramiento inicial."
        ),
        errores = listOf(
            "Convertirlo en un press empujando con los brazos.",
            "Abrir demasiado y cargar el hombro.",
            "Impulso con el tronco."
        ),
        seguridad = "Es un ejercicio de aislamiento: poco peso y mucho control."
    )

    private val JALON = Plantilla(
        musculos = listOf("Dorsal (espalda ancha)", "Bíceps"),
        ajustes = listOf(
            "Rodilleras firmes sobre los muslos para que no te levante el peso.",
            "Agarre un poco más ancho que los hombros, pulgares por encima si te es cómodo.",
            "En dominadas asistidas, más contrapeso significa más ayuda: empieza con ayuda de sobra."
        ),
        tecnica = listOf(
            "Pecho arriba y ligera inclinación hacia atrás, sin balanceo.",
            "Tira llevando los codos hacia las costillas hasta que la barra toque la parte alta del pecho.",
            "Sube despacio hasta estirar los brazos y sentir el dorsal estirado."
        ),
        errores = listOf(
            "Tirar la barra detrás de la nuca.",
            "Balancearte para bajar el peso con impulso.",
            "Encoger los hombros hacia las orejas en vez de bajar los codos."
        ),
        seguridad = "Controla la subida: soltar la barra de golpe castiga hombros y la máquina."
    )

    private val REMO = Plantilla(
        musculos = listOf("Espalda", "Trapecio", "Bíceps"),
        ajustes = listOf(
            "Pecho apoyado si la máquina lo tiene; si no, tronco inclinado con la espalda recta.",
            "Asiento o plataforma para que el agarre te quede a la altura del ombligo al tirar."
        ),
        tecnica = listOf(
            "Tira llevando los codos hacia atrás, pegados al cuerpo, hasta tocar el abdomen o el pecho bajo.",
            "Aprieta la espalda un segundo juntando las escápulas.",
            "Vuelve despacio hasta estirar los brazos sin redondear la espalda."
        ),
        errores = listOf(
            "Tirar solo con los brazos, sin mover la espalda.",
            "Balancear el tronco para mover más peso.",
            "Encoger los hombros hacia las orejas."
        ),
        seguridad = "Espalda neutra siempre: si se redondea, sobra carga."
    )

    private val FACE_PULL = Plantilla(
        musculos = listOf("Hombro posterior", "Trapecio"),
        ajustes = listOf(
            "Polea a la altura de la cara o un poco por encima.",
            "Cuerda con las manos separadas, pulgares hacia ti."
        ),
        tecnica = listOf(
            "Tira de la cuerda hacia la frente separando las manos, codos altos.",
            "Termina como en doble bíceps, apretando la parte alta de la espalda.",
            "Vuelve despacio sin que los hombros se vayan hacia delante."
        ),
        errores = listOf(
            "Convertirlo en un remo bajando los codos.",
            "Demasiado peso y balanceo del tronco."
        ),
        seguridad = "Poco peso y técnica limpia: es salud de hombro, no un ejercicio de ego."
    )

    private val PRESS_HOMBRO = Plantilla(
        musculos = listOf("Hombros", "Tríceps"),
        ajustes = listOf(
            "Asiento para que las asas queden a la altura de las orejas o un poco por debajo.",
            "Espalda apoyada y pies firmes; abdomen apretado."
        ),
        tecnica = listOf(
            "Empuja hacia arriba hasta casi estirar los brazos, sin encoger los hombros.",
            "Baja despacio hasta la altura de las orejas.",
            "Muñecas rectas, antebrazos verticales."
        ),
        errores = listOf(
            "Arquear la zona lumbar para empujar más.",
            "Bajar demasiado y cargar el hombro.",
            "Rebotar abajo del todo."
        ),
        seguridad = "Si el hombro pincha arriba, acorta el recorrido y baja la carga."
    )

    private val CURL_BICEPS = Plantilla(
        musculos = listOf("Bíceps"),
        ajustes = listOf(
            "Asiento para que el codo quede alineado con el eje de giro.",
            "Brazos apoyados en la almohadilla, axilas pegadas al borde."
        ),
        tecnica = listOf(
            "Flexiona llevando las manos hacia los hombros, apretando un segundo arriba.",
            "Baja despacio hasta casi estirar, sin soltar la tensión.",
            "Codos quietos: solo se mueve el antebrazo."
        ),
        errores = listOf(
            "Balancear el tronco para subir el peso.",
            "Despegar los codos de la almohadilla.",
            "Recorrido corto por exceso de carga."
        ),
        seguridad = "En banco Scott, no estires del todo con mucho peso: el tendón lo nota."
    )

    private val TRICEPS = Plantilla(
        musculos = listOf("Tríceps"),
        ajustes = listOf(
            "En polea, polea alta y agarre cómodo (cuerda o barra corta).",
            "Codos pegados al cuerpo, ligeramente por delante del tronco."
        ),
        tecnica = listOf(
            "Estira los brazos hacia abajo apretando el tríceps un segundo.",
            "Sube despacio hasta que el antebrazo quede paralelo al suelo o un poco más.",
            "Tronco quieto, ligera inclinación hacia delante si usas polea."
        ),
        errores = listOf(
            "Separar los codos del cuerpo y convertirlo en un empuje de pecho.",
            "Balancearte sobre el peso con todo el cuerpo.",
            "Recorrido corto arriba."
        ),
        seguridad = "Muñecas rectas y agarre firme: la cuerda no debe resbalar."
    )

    private val GEMELO = Plantilla(
        musculos = listOf("Gemelos"),
        ajustes = listOf(
            "Punta del pie en el borde de la plataforma, talón libre para bajar.",
            "Rodilleras o almohadillas firmes sin que corten la circulación."
        ),
        tecnica = listOf(
            "Baja el talón despacio hasta sentir estiramiento en el gemelo.",
            "Sube de puntillas lo más alto que puedas y aguanta un segundo.",
            "Sin rebote: pausa abajo y arriba."
        ),
        errores = listOf(
            "Rebotar con impulso en vez de empujar.",
            "Recorrido de pocos centímetros con mucha carga.",
            "Doblar las rodillas para ayudarte (salvo en gemelo sentado, que es su gracia)."
        ),
        seguridad = "Empieza ligero: el tendón de Aquiles agradece progresión suave."
    )

    private val ABDOMEN = Plantilla(
        musculos = listOf("Abdomen"),
        ajustes = listOf(
            "En máquina, asiento para que el eje quede a la altura de la cintura.",
            "En rueda, de rodillas sobre una esterilla y con espacio delante."
        ),
        tecnica = listOf(
            "Enrolla el tronco llevando las costillas hacia la cadera, soltando el aire.",
            "Aprieta un segundo en la contracción máxima.",
            "Vuelve despacio sin arquear la zona lumbar."
        ),
        errores = listOf(
            "Tirar con los brazos o con la cadera en vez de con el abdomen.",
            "Hacerlo a toda velocidad sin control.",
            "Aguantar la respiración toda la serie."
        ),
        seguridad = "Si la zona lumbar se queja más que el abdomen, acorta el recorrido."
    )

    private val HIPEREXTENSIONES = Plantilla(
        musculos = listOf("Zona lumbar", "Glúteo", "Isquiosurales"),
        ajustes = listOf(
            "Almohadilla a la altura de la cadera, para poder flexionarla libre.",
            "Talones bien sujetos bajo los rodillos."
        ),
        tecnica = listOf(
            "Baja flexionando la cadera con la espalda recta, hasta sentir estiramiento atrás.",
            "Sube apretando glúteo e isquios hasta quedar en línea recta, sin arquear de más.",
            "Brazos cruzados en el pecho; disco solo cuando domines el peso corporal."
        ),
        errores = listOf(
            "Subir arqueando la zona lumbar por encima de la línea del cuerpo.",
            "Redondear la espalda al bajar.",
            "Impulso con balanceo."
        ),
        seguridad = "Movimiento lento y controlado: es espalda, no un columpio."
    )

    private val CARDIO = Plantilla(
        musculos = listOf("Corazón y pulmones", "Piernas"),
        ajustes = listOf(
            "En bici, sillín para que la rodilla quede casi estirada abajo del pedal.",
            "En cinta, empieza caminando y sube velocidad e inclinación poco a poco.",
            "Localiza el botón de parada y la pinza de seguridad en la cinta."
        ),
        tecnica = listOf(
            "Calienta 3-5 minutos suave antes de apretar.",
            "Ritmo en el que puedas hablar con frases cortas para trabajo de base.",
            "Termina bajando el ritmo unos minutos, no de golpe."
        ),
        errores = listOf(
            "Agarrarte a las barras de la cinta y caminar inclinado hacia atrás.",
            "Empezar fuerte en frío.",
            "Mirar el móvil andando rápido: tropiezo asegurado."
        ),
        seguridad = "Pinza de seguridad puesta en la cinta, siempre."
    )

    private val MULTIPOWER = Plantilla(
        musculos = listOf("Según el ejercicio: pecho, hombro o pierna"),
        ajustes = listOf(
            "Ajusta los topes de seguridad a la altura donde la barra no te atrape.",
            "En sentadilla, pies ligeramente adelantados respecto a la barra.",
            "Comprueba cómo se engancha y desengancha la barra girando las muñecas antes de cargar."
        ),
        tecnica = listOf(
            "Desengancha, haz la serie con el recorrido guiado y vuelve a enganchar al terminar.",
            "Mismo control que con barra libre: la guía no hace el trabajo por ti.",
            "Respira y aprieta el abdomen en cada repetición."
        ),
        errores = listOf(
            "No poner los topes de seguridad.",
            "Apoyarte en la guía y perder la postura.",
            "Cargar como si fuera máquina selectorizada: la barra también pesa."
        ),
        seguridad = "Engancha la barra antes de soltarla, y comprueba que ha enganchado de verdad."
    )

    private val POLEA = Plantilla(
        musculos = listOf("Según el ejercicio"),
        ajustes = listOf(
            "Altura de la polea según el ejercicio: alta para jalones y tríceps, baja para remo y curl, media para cruces.",
            "Agarre adecuado y mosquetón bien cerrado.",
            "Colócate a un paso de la máquina para que el cable trabaje en línea."
        ),
        tecnica = listOf(
            "Tensión constante: el cable nunca debe quedarse flojo entre repeticiones.",
            "Tronco estable y abdomen apretado; se mueve solo la articulación del ejercicio.",
            "Vuelta lenta, controlando el peso en todo el recorrido."
        ),
        errores = listOf(
            "Balancearte para mover más peso.",
            "Dejar que las placas golpeen entre repeticiones.",
            "Polea a una altura que cambia el ejercicio que querías hacer."
        ),
        seguridad = "Suelta el agarre despacio al terminar: el cable tira de vuelta."
    )

    private val BARRA = Plantilla(
        musculos = listOf("Según el ejercicio: pierna, espalda, pecho u hombro"),
        ajustes = listOf(
            "Seguros del rack a la altura que te proteja si fallas: en sentadilla, justo por debajo de tu punto más bajo.",
            "Discos iguales a cada lado y cierres puestos, siempre.",
            "Barra centrada y agarre simétrico antes de sacarla."
        ),
        tecnica = listOf(
            "Aprieta el abdomen y coge aire antes de cada repetición pesada.",
            "Recorrido completo y controlado, sin rebotes.",
            "En peso muerto, barra pegada a las piernas y espalda recta en todo el tirón."
        ),
        errores = listOf(
            "No usar cierres y que un disco se desplace.",
            "Sacar la barra del rack sin tener la postura lista.",
            "Redondear la espalda con cargas altas."
        ),
        seguridad = "Sin compañero, deja los seguros del rack puestos y no busques el fallo con barra."
    )

    private val MANCUERNAS = Plantilla(
        musculos = listOf("Según el ejercicio"),
        ajustes = listOf(
            "Elige un peso que controles: con mancuernas, cada brazo trabaja solo.",
            "Banco a la inclinación del ejercicio y bien bloqueado antes de tumbarte.",
            "Espacio libre alrededor para soltar las mancuernas sin peligro."
        ),
        tecnica = listOf(
            "Recorrido completo y simétrico, sin que un lado se adelante al otro.",
            "Baja despacio, sube con intención, sin balanceo.",
            "Muñecas rectas y agarre firme en el centro de la mancuerna."
        ),
        errores = listOf(
            "Chocar las mancuernas arriba perdiendo tensión.",
            "Usar impulso del tronco en curls y elevaciones.",
            "Soltar las mancuernas desde arriba al terminar."
        ),
        seguridad = "Al terminar, baja las mancuernas con control hasta el suelo o los muslos."
    )

    private val GUIADA_GENERAL = Plantilla(
        musculos = listOf("Según la máquina"),
        ajustes = listOf(
            "Ajusta asiento y respaldos para que la articulación que trabaja quede alineada con el eje de giro.",
            "Localiza seguros y topes antes de cargar peso.",
            "Empieza con una carga ligera para aprender el recorrido."
        ),
        tecnica = listOf(
            "Recorrido completo y controlado, sin rebotes ni impulso.",
            "Aprieta un segundo en el punto de máxima contracción.",
            "Vuelve despacio manteniendo la tensión."
        ),
        errores = listOf(
            "Cargar de más y acortar el recorrido.",
            "Balancear el tronco para ayudarte.",
            "Dejar caer el peso entre repeticiones."
        ),
        seguridad = "Si algo duele en la articulación (no el músculo), para y revisa el ajuste."
    )
}
