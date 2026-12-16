/**
 * @file ImportarDietaGenericaCasoUso.kt
 * @brief Caso de uso de importación de una dieta genérica ya revisada.
 *
 * Recibe los borradores de [ParserDietaGenerica] tal y como el usuario los
 * ha revisado/editado y los convierte en [PlanComida] diarios que se
 * guardan en local reemplazando el plan de cada fecha afectada.
 */
package com.gym.app.domain.usecase.importacion

import com.gym.app.data.parser.BorradorDietaImportada
import com.gym.app.domain.model.IngredienteToma
import com.gym.app.domain.model.PlanComida
import com.gym.app.domain.model.Toma
import com.gym.app.domain.repository.RepositorioPlanComida
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

/**
 * @class ImportarDietaGenericaCasoUso
 * @brief Convierte borradores de dieta revisados en planes y los persiste.
 * @param repositorioPlanComida Repositorio local de planes de comida.
 */
class ImportarDietaGenericaCasoUso(
    private val repositorioPlanComida: RepositorioPlanComida
) {

    /**
     * @brief Guarda los borradores revisados reemplazando el plan de cada día.
     * @param borradores Días de dieta ya revisados por el usuario.
     * @param fechaBase Fecha de referencia (hoy) para fechar los días.
     * @return [Result] con los planes guardados, o fallo si no hay nada válido.
     */
    suspend fun ejecutar(
        borradores: List<BorradorDietaImportada>,
        fechaBase: LocalDate = LocalDate.now()
    ): Result<List<PlanComida>> = runCatching {
        val planes = convertir(borradores, fechaBase)
        require(planes.isNotEmpty()) {
            "No se han detectado tomas con alimentos en ese PDF."
        }
        planes.forEach { repositorioPlanComida.reemplazarPlanDelDia(it) }
        planes
    }

    companion object {
        /** Orden de las tomas dentro del día (1 = desayuno). */
        private val ORDEN_TOMAS: Map<String, Int> = mapOf(
            Toma.TIPO_DESAYUNO to 1,
            Toma.TIPO_MEDIA_MAÑANA to 2,
            Toma.TIPO_COMIDA to 3,
            Toma.TIPO_MERIENDA to 4,
            Toma.TIPO_CENA to 5,
            Toma.TIPO_POST_ENTRENO to 6
        )

        /**
         * @brief Convierte borradores en planes fechados, sin guardar nada.
         *
         * Fechas: día de semana -> ese día de la semana de [fechaBase];
         * «Día N» -> [fechaBase] + (N-1) días; sin día -> [fechaBase].
         * Los alimentos sin gramaje en el PDF se guardan con 0 g y la
         * cantidad original en el nombre («2 huevos», «Leche (250 ml)»):
         * no se inventa ningún peso.
         */
        fun convertir(
            borradores: List<BorradorDietaImportada>,
            fechaBase: LocalDate = LocalDate.now()
        ): List<PlanComida> = borradores
            .filter { borrador -> borrador.tomas.any { it.alimentos.isNotEmpty() } }
            .map { borrador ->
                PlanComida(
                    id = UUID.randomUUID().toString(),
                    nombre = "Dieta importada - ${borrador.nombre}",
                    fecha = fechaDe(borrador, fechaBase),
                    tomas = borrador.tomas
                        .filter { it.alimentos.isNotEmpty() }
                        .sortedBy { ORDEN_TOMAS[it.tipoIngesta] ?: 99 }
                        .map { toma ->
                            Toma(
                                id = UUID.randomUUID().toString(),
                                tipoIngesta = toma.tipoIngesta,
                                orden = ORDEN_TOMAS[toma.tipoIngesta] ?: 99,
                                horaSugerida = toma.horaSugerida,
                                ingredientes = toma.alimentos.map { alimento ->
                                    IngredienteToma(
                                        id = UUID.randomUUID().toString(),
                                        nombre = nombreVisible(
                                            alimento.nombre,
                                            alimento.cantidadTexto,
                                            alimento.cantidadGramos
                                        ),
                                        cantidadGramos = alimento.cantidadGramos ?: 0.0,
                                        pesaje = alimento.pesaje,
                                        origenPlan = true
                                    )
                                }
                            )
                        },
                    origenImportacion = true
                )
            }

        /** Fecha del borrador según su día de semana o número de día. */
        private fun fechaDe(borrador: BorradorDietaImportada, fechaBase: LocalDate): LocalDate {
            // «Día N» manda sobre el día de semana derivado del número.
            borrador.numeroDia?.let { numero ->
                return fechaBase.plusDays((numero - 1).toLong())
            }
            borrador.diaSemana?.let { diaSemana ->
                val lunes = fechaBase.with(DayOfWeek.MONDAY)
                return lunes.plusDays((diaSemana - 1).toLong())
            }
            return fechaBase
        }

        /** Nombre con la cantidad original si no hay gramaje que mostrar. */
        private fun nombreVisible(
            nombre: String,
            cantidadTexto: String?,
            cantidadGramos: Double?
        ): String {
            if (cantidadGramos != null || cantidadTexto == null) return nombre
            // «2 huevos» ya lleva la cantidad en el nombre.
            if (nombre.startsWith(cantidadTexto)) return nombre
            return "$nombre ($cantidadTexto)"
        }
    }
}
