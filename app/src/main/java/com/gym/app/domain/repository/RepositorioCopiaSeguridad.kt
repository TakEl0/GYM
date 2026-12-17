/**
 * @file RepositorioCopiaSeguridad.kt
 * @brief Puerto de la copia de seguridad local completa.
 *
 * Exportar lee todas las tablas locales y las entrega como una
 * [CopiaSeguridad] lista para guardar en un archivo JSON. Restaurar
 * reemplaza todos los datos locales por los de la copia, de forma
 * atómica: si algo falla, quedan los datos que había. Quien llama tiene
 * que haber validado la copia y pedido confirmación explícita al usuario
 * antes de restaurar; este puerto nunca decide por su cuenta.
 */
package com.gym.app.domain.repository

import com.gym.app.domain.model.CopiaSeguridad
import com.gym.app.domain.model.ResultadoBorradoDatosLocales

/** Puerto de copia de seguridad local (sin cuenta ni servidor). */
interface RepositorioCopiaSeguridad {

    /** Versión de la base de datos local, para validar copias al leerlas. */
    val versionBaseDatos: Int

    /**
     * Lee todos los datos locales y construye la copia completa.
     * @param ahoraEpochMs Momento de la exportación para la cabecera.
     * @return Copia con cabecera versionada y todas las tablas.
     */
    suspend fun exportar(ahoraEpochMs: Long): CopiaSeguridad

    /**
     * Reemplaza todos los datos locales por los de la copia, en una sola
     * transacción: si algo falla, no queda nada a medias.
     * @param copia Copia ya validada y confirmada por el usuario.
     */
    suspend fun restaurar(copia: CopiaSeguridad)

    /**
     * Borra TODOS los datos locales: las 24 tablas en una sola
     * transacción y los archivos de foto de evolución del
     * almacenamiento interno. Quien llama tiene que haber pedido la
     * confirmación fuerte al usuario; este puerto nunca decide por su
     * cuenta. No cierra sesión ni toca datos fuera de la app
     * (Health Connect, Huawei, copias guardadas por el usuario).
     * @return Cuántos registros y fotos se borraron de verdad.
     */
    suspend fun borrarTodosLosDatosLocales(): ResultadoBorradoDatosLocales
}
