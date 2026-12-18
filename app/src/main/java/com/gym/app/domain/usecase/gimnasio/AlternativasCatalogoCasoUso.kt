/**
 * @file AlternativasCatalogoCasoUso.kt
 * @brief Alternativas reales de una máquina del catálogo según el parque
 * que el usuario ha marcado como suyo («la tenemos»).
 */
package com.gym.app.domain.usecase.gimnasio

import com.gym.app.domain.model.CatalogoMaquinaria
import com.gym.app.domain.model.Ejercicio
import com.gym.app.domain.model.Maquina
import com.gym.app.domain.model.OpcionSustitucion

/**
 * @class AlternativasCatalogoCasoUso
 * @brief Calcula qué puede hacer el usuario en vez de usar una máquina del
 * catálogo, reutilizando el motor de sustitución del entrenamiento en vivo
 * ([SugerirSustitucionesCasoUso]):
 *
 * 1. **Misma máquina de otra marca** libre en su parque (solo máquinas
 *    reales marcadas como «la tenemos»; nunca marcas inventadas).
 * 2. **Ejercicios similares** del mismo músculo ejecutables ya con su
 *    parque: su máquina está marcada, o son de peso corporal, o el
 *    material suelto que necesitan (barra, mancuernas…) también está
 *    marcado. Un ejercicio de mancuernas no se ofrece si no ha marcado
 *    mancuernas.
 *
 * La clase es pura y directamente testeable; no toca persistencia.
 */
class AlternativasCatalogoCasoUso(
    private val sugerirSustituciones: SugerirSustitucionesCasoUso =
        SugerirSustitucionesCasoUso()
) {

    /**
     * @brief Alternativas para una entrada del catálogo.
     * @param entrada Máquina del catálogo consultada (esté o no en el parque).
     * @param parque Máquinas y material marcados como «la tenemos».
     * @param catalogoEjercicios Catálogo completo de ejercicios.
     * @return Opciones ordenadas: misma máquina de otra marca y después
     * ejercicios similares ejecutables con el parque.
     */
    fun ejecutar(
        entrada: CatalogoMaquinaria.EntradaCatalogo,
        parque: List<Maquina>,
        catalogoEjercicios: List<Ejercicio>
    ): List<OpcionSustitucion> {
        val maquina = CatalogoMaquinaria.aMaquina(entrada)
        // Ejercicio representativo de la máquina: su slug principal permite
        // que el motor reconozca la misma máquina de otra marca por los
        // ejercicios posibles compartidos, sin inventar equivalencias.
        val ejercicioRepresentativo = Ejercicio(
            id = entrada.ejerciciosPosibles.firstOrNull() ?: entrada.id,
            nombre = entrada.nombre,
            grupoMuscularPrincipal = entrada.grupoMuscular.firstOrNull().orEmpty(),
            grupoMuscularSecundario = entrada.grupoMuscular.getOrNull(1),
            maquinaId = entrada.id,
            equipamiento = entrada.tipoEquipamiento
        )
        val idsParque = parque.map { it.id }.toSet()
        return sugerirSustituciones.ejecutar(
            ejercicioActual = ejercicioRepresentativo,
            maquinaActual = maquina,
            maquinasGimnasio = parque,
            catalogoEjercicios = catalogoEjercicios
        ).filter { opcion ->
            when (opcion) {
                is OpcionSustitucion.MismaMaquinaOtraMarca -> true
                is OpcionSustitucion.EjercicioSimilar ->
                    opcion.maquina != null || ejecutableConMaterial(opcion.ejercicio, idsParque)
            }
        }
    }

    /**
     * @brief Indica si un ejercicio sin máquina asignada se puede hacer con
     * el material suelto marcado en el parque. El peso corporal no necesita
     * nada; barra y mancuernas exigen su material marcado.
     */
    private fun ejecutableConMaterial(ejercicio: Ejercicio, idsParque: Set<String>): Boolean =
        when (ejercicio.equipamiento) {
            Ejercicio.EQUIPAMIENTO_CALISTENIA -> true
            Ejercicio.EQUIPAMIENTO_BARRA -> idsParque.any { it in MATERIAL_BARRA }
            Ejercicio.EQUIPAMIENTO_MANCUERNAS -> idsParque.any { it in MATERIAL_MANCUERNAS }
            else -> false
        }

    companion object {
        /** Material suelto que permite ejercicios con barra. */
        private val MATERIAL_BARRA: Set<String> = setOf(
            "material-barra-olimpica", "material-barra-z", "material-rack", "material-discos"
        )

        /** Material suelto que permite ejercicios con mancuernas o similar. */
        private val MATERIAL_MANCUERNAS: Set<String> = setOf(
            "material-mancuernas", "material-kettlebells"
        )
    }
}
