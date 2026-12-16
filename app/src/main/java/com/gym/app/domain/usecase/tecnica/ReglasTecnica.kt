/**
 * @file ReglasTecnica.kt
 * @brief Conjunto de reglas de técnica versionado, como datos, por patrón.
 *
 * El motor analiza cualquier ejercicio: cada uno se clasifica en un
 * [PatronMovimiento] y se juzga con las reglas de ese patrón. Los umbrales
 * son orientaciones generales de técnica para avisar y que el usuario revise
 * su vídeo, no criterios médicos ni diagnósticos. Al cambiar un umbral se
 * sube [VERSION_REGLAS] y cada análisis guardado recuerda qué versión lo juzgó.
 */
package com.gym.app.domain.usecase.tecnica

import com.gym.app.domain.model.ArticulacionPrincipal
import com.gym.app.domain.model.PatronMovimiento
import com.gym.app.domain.model.ReglaTecnica

/**
 * @data class ConfiguracionPatron
 * @brief Cómo se cuenta y se juzga un patrón de movimiento.
 * @param patron Patrón descrito.
 * @param articulacionPrincipal Ángulo que marca el ciclo de la repetición.
 * @param umbralAltoGrados Ángulo de «posición de partida» (articulación
 * abierta); la repetición empieza al bajar de aquí.
 * @param umbralBajoGrados Ángulo que hay que alcanzar para que cuente como
 * repetición completa.
 * @param reglas Reglas específicas del patrón.
 */
data class ConfiguracionPatron(
    val patron: PatronMovimiento,
    val articulacionPrincipal: ArticulacionPrincipal,
    val umbralAltoGrados: Double,
    val umbralBajoGrados: Double,
    val reglas: List<ReglaTecnica>
)

/**
 * @object ReglasTecnica
 * @brief Configuración vigente de todos los patrones.
 */
object ReglasTecnica {

    /** Versión del conjunto de reglas; súbela al tocar cualquier umbral. */
    const val VERSION_REGLAS: Int = 1

    private fun regla(
        id: String,
        patron: PatronMovimiento,
        titulo: String,
        explicacion: String,
        minimo: Double? = null,
        maximo: Double? = null,
        unidad: String = "°"
    ) = ReglaTecnica(id, patron, titulo, explicacion, minimo, maximo, unidad)

    /** Configuración de cada patrón, con sus reglas específicas o generales. */
    val CONFIGURACIONES: Map<PatronMovimiento, ConfiguracionPatron> = listOf(
        ConfiguracionPatron(
            PatronMovimiento.SENTADILLA, ArticulacionPrincipal.RODILLA, 150.0, 115.0,
            listOf(
                regla(
                    "profundidad_rodilla", PatronMovimiento.SENTADILLA,
                    "Profundidad de la sentadilla",
                    "Se mira el ángulo de rodilla en el punto más bajo. Si no " +
                        "bajas lo suficiente, prueba con menos peso y baja " +
                        "controlado hasta cerca del paralelo.",
                    maximo = 110.0
                ),
                regla(
                    "tronco_maximo", PatronMovimiento.SENTADILLA,
                    "Inclinación del tronco",
                    "Un poco de inclinación es normal, pero si el tronco se va " +
                        "muy hacia delante la carga pasa a la espalda. Prueba a " +
                        "abrir la postura o bajar con el pecho alto.",
                    maximo = 55.0
                ),
                regla(
                    "rodillas_dentro", PatronMovimiento.SENTADILLA,
                    "Rodillas hacia dentro",
                    "En vista frontal se compara la separación de rodillas con " +
                        "la de tobillos. Si se juntan, piensa en empujar el suelo " +
                        "hacia fuera con los pies.",
                    minimo = 0.75, unidad = ""
                )
            )
        ),
        ConfiguracionPatron(
            PatronMovimiento.BISAGRA, ArticulacionPrincipal.CADERA, 155.0, 125.0,
            listOf(
                regla(
                    "bisagra_cadera", PatronMovimiento.BISAGRA,
                    "Bisagra de cadera",
                    "Es empujar la cadera hacia atrás, no agacharse como en una " +
                        "sentadilla. Si la cadera no se cierra, tiras casi solo " +
                        "de espalda.",
                    maximo = 120.0
                ),
                regla(
                    "rodilla_minima", PatronMovimiento.BISAGRA,
                    "Rodillas en la salida",
                    "Si las rodillas se flexionan demasiado, se convierte en " +
                        "sentadilla con la carga delante. Cadera atrás y tibias " +
                        "casi verticales.",
                    minimo = 110.0
                ),
                regla(
                    "tronco_maximo", PatronMovimiento.BISAGRA,
                    "Tronco en la salida",
                    "El tronco se inclina, es lo normal aquí, pero pasado cierto " +
                        "punto la espalda se lleva todo el trabajo. Revisa la " +
                        "salida con menos peso.",
                    maximo = 75.0
                )
            )
        ),
        ConfiguracionPatron(
            PatronMovimiento.EMPUJE_HORIZONTAL, ArticulacionPrincipal.CODO, 145.0, 105.0,
            listOf(
                regla(
                    "codo_minimo", PatronMovimiento.EMPUJE_HORIZONTAL,
                    "Recorrido del empuje",
                    "El codo debería bajar hasta cerca de 90°. Si te quedas " +
                        "corto, el pecho trabaja menos; baja controlado sin " +
                        "rebotar.",
                    maximo = 100.0
                ),
                regla(
                    "tronco_maximo", PatronMovimiento.EMPUJE_HORIZONTAL,
                    "Estabilidad del tronco",
                    "El tronco debería quedarse quieto y apoyado. Si se mueve " +
                        "mucho, baja el peso y aprieta el abdomen.",
                    maximo = 35.0
                )
            )
        ),
        ConfiguracionPatron(
            PatronMovimiento.EMPUJE_VERTICAL, ArticulacionPrincipal.CODO, 150.0, 110.0,
            listOf(
                regla(
                    "codo_maximo", PatronMovimiento.EMPUJE_VERTICAL,
                    "Extensión arriba",
                    "Arriba el brazo debería casi estirarse del todo. Si te " +
                        "quedas corto, prueba con menos peso.",
                    minimo = 155.0
                ),
                regla(
                    "tronco_maximo", PatronMovimiento.EMPUJE_VERTICAL,
                    "Arqueo al empujar",
                    "Si el tronco se inclina mucho hacia atrás, la espalda " +
                        "ayuda de más. Aprieta glúteos y abdomen al empujar.",
                    maximo = 25.0
                )
            )
        ),
        ConfiguracionPatron(
            PatronMovimiento.TIRON_HORIZONTAL, ArticulacionPrincipal.CODO, 140.0, 100.0,
            listOf(
                regla(
                    "codo_minimo", PatronMovimiento.TIRON_HORIZONTAL,
                    "Recorrido del tirón",
                    "El codo debería llegar atrás, cerca del cuerpo. Si te " +
                        "quedas corto, junta las escápulas al final del tirón.",
                    maximo = 95.0
                ),
                regla(
                    "tronco_maximo", PatronMovimiento.TIRON_HORIZONTAL,
                    "Balanceo del tronco",
                    "Si el tronco se balancea, el impulso hace el trabajo. " +
                        "Tronco quieto y tira con la espalda, no con la cadera.",
                    maximo = 60.0
                )
            )
        ),
        ConfiguracionPatron(
            PatronMovimiento.TIRON_VERTICAL, ArticulacionPrincipal.CODO, 145.0, 105.0,
            listOf(
                regla(
                    "codo_minimo", PatronMovimiento.TIRON_VERTICAL,
                    "Recorrido del jalón",
                    "Abajo, los codos deberían bajar hasta cerca de las " +
                        "costillas. Si no llegan, baja el peso y completa el " +
                        "recorrido.",
                    maximo = 100.0
                ),
                regla(
                    "tronco_maximo", PatronMovimiento.TIRON_VERTICAL,
                    "Inclinación al tirar",
                    "Un poco de inclinación vale, pero si te tumbas hacia atrás " +
                        "el jalón se convierte en remo. Pecho arriba y tira hacia " +
                        "él.",
                    maximo = 30.0
                )
            )
        ),
        ConfiguracionPatron(
            PatronMovimiento.ZANCADA_UNILATERAL, ArticulacionPrincipal.RODILLA, 150.0, 120.0,
            listOf(
                regla(
                    "profundidad_rodilla", PatronMovimiento.ZANCADA_UNILATERAL,
                    "Profundidad de la zancada",
                    "La rodilla de delante debería flexionarse bien. Si bajas " +
                        "poco, alarga el paso y baja controlado.",
                    maximo = 115.0
                ),
                regla(
                    "tronco_maximo", PatronMovimiento.ZANCADA_UNILATERAL,
                    "Tronco en la zancada",
                    "Tronco alto y estable. Si te inclinas mucho, acorta el " +
                        "paso o baja el peso hasta controlar el equilibrio.",
                    maximo = 35.0
                ),
                regla(
                    "rodillas_dentro", PatronMovimiento.ZANCADA_UNILATERAL,
                    "Rodilla hacia dentro",
                    "La rodilla debería seguir la dirección del pie. Si se mete " +
                        "hacia dentro, empuja el suelo hacia fuera.",
                    minimo = 0.7, unidad = ""
                )
            )
        ),
        ConfiguracionPatron(
            PatronMovimiento.AISLAMIENTO_BRAZO, ArticulacionPrincipal.CODO, 145.0, 105.0,
            listOf(
                regla(
                    "amplitud_principal", PatronMovimiento.AISLAMIENTO_BRAZO,
                    "Recorrido completo",
                    "En aislamiento manda el recorrido: estira y flexiona del " +
                        "todo, sin quedarte en la mitad cómoda.",
                    minimo = 70.0
                ),
                regla(
                    "tronco_maximo", PatronMovimiento.AISLAMIENTO_BRAZO,
                    "Balanceo del cuerpo",
                    "Si el tronco se balancea, el impulso roba trabajo al " +
                        "brazo. Cuerpo quieto y codo fijo.",
                    maximo = 20.0
                )
            )
        ),
        ConfiguracionPatron(
            PatronMovimiento.AISLAMIENTO_PIERNA, ArticulacionPrincipal.RODILLA, 150.0, 115.0,
            listOf(
                regla(
                    "amplitud_principal", PatronMovimiento.AISLAMIENTO_PIERNA,
                    "Recorrido completo",
                    "Estira y flexiona del todo en cada repetición, con una " +
                        "pausa breve en el punto de máxima contracción.",
                    minimo = 60.0
                ),
                regla(
                    "tronco_maximo", PatronMovimiento.AISLAMIENTO_PIERNA,
                    "Estabilidad del tronco",
                    "El tronco debería quedarse apoyado y quieto; si se mueve, " +
                        "baja el peso.",
                    maximo = 30.0
                )
            )
        ),
        ConfiguracionPatron(
            PatronMovimiento.CORE, ArticulacionPrincipal.CADERA, 150.0, 120.0,
            listOf(
                regla(
                    "amplitud_principal", PatronMovimiento.CORE,
                    "Recorrido del core",
                    "Movimiento corto y controlado, sin tirar del cuello ni " +
                        "usar impulso. Si el recorrido es mínimo, revisa la " +
                        "posición de partida.",
                    minimo = 25.0
                ),
                regla(
                    "tempo_repeticion", PatronMovimiento.CORE,
                    "Control del tempo",
                    "En core, rápido suele ser impulso. Baja despacio y sube " +
                        "apretando el abdomen.",
                    minimo = 1500.0, unidad = " ms"
                )
            )
        ),
        ConfiguracionPatron(
            PatronMovimiento.GENERAL, ArticulacionPrincipal.CADERA, 150.0, 125.0,
            listOf(
                regla(
                    "tronco_maximo", PatronMovimiento.GENERAL,
                    "Espalda y tronco",
                    "Sin reglas específicas para este ejercicio, se vigila lo " +
                        "básico: tronco controlado, sin inclinaciones extremas.",
                    maximo = 65.0
                ),
                regla(
                    "tempo_repeticion", PatronMovimiento.GENERAL,
                    "Control del tempo",
                    "Repeticiones demasiado rápidas suelen ser impulso. Baja " +
                        "controlado y sube con intención.",
                    minimo = 1200.0, unidad = " ms"
                ),
                regla(
                    "amplitud_principal", PatronMovimiento.GENERAL,
                    "Rango de movimiento",
                    "Recorrido completo y constante en cada repetición; si se " +
                        "acorta, suele ser señal de fatiga o exceso de peso.",
                    minimo = 35.0
                )
            )
        )
    ).associateBy { it.patron }

    /** Configuración de un patrón (todos tienen, incluido GENERAL). */
    fun configuracion(patron: PatronMovimiento): ConfiguracionPatron =
        CONFIGURACIONES.getValue(patron)

    /** Reglas vigentes para un patrón. */
    fun paraPatron(patron: PatronMovimiento): List<ReglaTecnica> =
        configuracion(patron).reglas
}
