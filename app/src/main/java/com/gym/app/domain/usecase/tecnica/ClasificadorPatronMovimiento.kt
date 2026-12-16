/**
 * @file ClasificadorPatronMovimiento.kt
 * @brief Clasifica cualquier ejercicio del catálogo en su patrón de movimiento.
 *
 * Se clasifica por el nombre (y el grupo muscular como apoyo), porque los
 * ejercicios los crea o importa el usuario y no hay una lista cerrada. Lo que
 * no encaja con seguridad cae en [PatronMovimiento.GENERAL]: reglas de postura
 * y control, sin inventar técnica específica.
 */
package com.gym.app.domain.usecase.tecnica

import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.PatronMovimiento
import java.text.Normalizer

/**
 * @object ClasificadorPatronMovimiento
 * @brief Mapeo ejercicio → patrón por palabras clave del nombre.
 */
object ClasificadorPatronMovimiento {

    /** Patrón de un ejercicio del catálogo. */
    fun clasificar(ejercicio: Ejercicio): PatronMovimiento =
        clasificarPorNombre(ejercicio.nombre, ejercicio.grupoMuscularPrincipal)

    /**
     * @brief Patrón por nombre libre y grupo muscular opcional.
     * El orden importa: primero lo más específico (zancada antes que
     * sentadilla, peso muerto antes que remo, etc.).
     */
    fun clasificarPorNombre(nombre: String, grupoMuscular: String? = null): PatronMovimiento {
        val texto = normalizar(nombre)
        val grupo = normalizar(grupoMuscular.orEmpty())

        fun contiene(vararg claves: String): Boolean = claves.any { texto.contains(it) }

        return when {
            contiene(
                "zancada", "lunge", "split", "bulgara", "step up", "subida al cajon",
                "sentadilla a una pierna", "pistol"
            ) -> PatronMovimiento.ZANCADA_UNILATERAL

            contiene(
                "peso muerto", "deadlift", "hip thrust", "puente de gluteo",
                "buenos dias", "good morning", "swing", "bisagra", "rack pull",
                "extension de cadera", "patada de gluteo"
            ) -> PatronMovimiento.BISAGRA

            contiene(
                "sentadilla", "squat", "prensa de piernas", "prensa 45", "leg press",
                "hack", "goblet"
            ) -> PatronMovimiento.SENTADILLA

            contiene(
                "jalon", "dominada", "pull up", "pullup", "chin up", "pullover",
                "vertical traction", "polea alta"
            ) -> PatronMovimiento.TIRON_VERTICAL

            contiene(
                "remo", "row", "face pull", "tiron horizontal", "polea baja",
                "remo al menton"
            ) -> PatronMovimiento.TIRON_HORIZONTAL

            contiene(
                "press militar", "press de hombro", "press hombro", "shoulder press",
                "overhead", "press arnold", "empuje vertical", "landmine press"
            ) -> PatronMovimiento.EMPUJE_VERTICAL

            contiene(
                "press banca", "press de pecho", "press pecho", "bench", "flexion",
                "push up", "pushup", "fondos", "dips", "press inclinado",
                "press declinado", "apertura", "peck deck", "pech deck", "cruce de poleas"
            ) -> PatronMovimiento.EMPUJE_HORIZONTAL

            contiene(
                "curl", "extension de triceps", "extension triceps", "pushdown",
                "elevacion lateral", "elevaciones laterales", "elevacion frontal",
                "pajaro", "martillo", "predicador", "concentrado"
            ) -> PatronMovimiento.AISLAMIENTO_BRAZO

            contiene(
                "extension de cuadriceps", "extension cuadriceps", "leg extension",
                "curl de isquios", "curl femoral", "leg curl", "aductor", "abductor",
                "gemelo", "calf", "elevacion de talones"
            ) -> PatronMovimiento.AISLAMIENTO_PIERNA

            contiene(
                "plancha", "plank", "crunch", "abdominal", "abs", "core",
                "elevacion de piernas", "russian twist", "rueda abdominal",
                "dead bug", "pallof", "hiperextension"
            ) -> PatronMovimiento.CORE

            // Apoyo por grupo muscular cuando el nombre no aclara el patrón.
            grupo.contains("biceps") || grupo.contains("triceps") ->
                PatronMovimiento.AISLAMIENTO_BRAZO
            grupo.contains("gemelo") -> PatronMovimiento.AISLAMIENTO_PIERNA
            grupo.contains("abdomen") || grupo.contains("core") -> PatronMovimiento.CORE

            else -> PatronMovimiento.GENERAL
        }
    }

    /** Minúsculas sin acentos, para comparar nombres como los escribe el usuario. */
    private fun normalizar(texto: String): String =
        Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
}
