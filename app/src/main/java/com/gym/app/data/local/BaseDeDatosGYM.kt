/**
 * @file BaseDeDatosGYM.kt
 * @brief Base de datos principal de Room para la aplicación GYM.
 */
package com.gym.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.gym.app.data.local.dao.DaoAnalisisTecnica
import com.gym.app.data.local.dao.DaoComida
import com.gym.app.data.local.dao.DaoCopiaSeguridad
import com.gym.app.data.local.dao.DaoRegistroAdherencia
import com.gym.app.data.local.dao.DaoRegistroAgua
import com.gym.app.data.local.dao.DaoRegistroMedidas
import com.gym.app.data.local.dao.DaoEjercicio
import com.gym.app.data.local.dao.DaoEntrenamiento
import com.gym.app.data.local.dao.DaoFotoEvolucion
import com.gym.app.data.local.dao.DaoGimnasio
import com.gym.app.data.local.dao.DaoIngesta
import com.gym.app.data.local.dao.DaoListaCompra
import com.gym.app.data.local.dao.DaoMapeoAprendido
import com.gym.app.data.local.dao.DaoPerfilUsuario
import com.gym.app.data.local.dao.DaoPlanComida
import com.gym.app.data.local.dao.DaoRegistroPeso
import com.gym.app.data.local.dao.DaoResultadoTestTiempo
import com.gym.app.data.local.dao.DaoRutina
import com.gym.app.data.local.dao.DaoSerieRealizada
import com.gym.app.data.local.dao.DaoSesionEntrenamiento
import com.gym.app.data.local.entidad.Converters
import com.gym.app.data.local.entidad.EntidadAnalisisTecnica
import com.gym.app.data.local.entidad.EntidadBloqueRutina
import com.gym.app.data.local.entidad.EntidadComida
import com.gym.app.data.local.entidad.EntidadEjercicio
import com.gym.app.data.local.entidad.EntidadEntrenamiento
import com.gym.app.data.local.entidad.EntidadFotoEvolucion
import com.gym.app.data.local.entidad.EntidadGimnasio
import com.gym.app.data.local.entidad.EntidadIngestaRegistrada
import com.gym.app.data.local.entidad.EntidadIngredienteToma
import com.gym.app.data.local.entidad.EntidadItemListaCompra
import com.gym.app.data.local.entidad.EntidadListaCompra
import com.gym.app.data.local.entidad.EntidadMaquina
import com.gym.app.data.local.entidad.EntidadMapeoAprendido
import com.gym.app.data.local.entidad.EntidadPerfilUsuario
import com.gym.app.data.local.entidad.EntidadPlanComida
import com.gym.app.data.local.entidad.EntidadRegistroAdherencia
import com.gym.app.data.local.entidad.EntidadRegistroAgua
import com.gym.app.data.local.entidad.EntidadRegistroMedidas
import com.gym.app.data.local.entidad.EntidadRegistroPeso
import com.gym.app.data.local.entidad.EntidadResultadoTestTiempo
import com.gym.app.data.local.entidad.EntidadRutina
import com.gym.app.data.local.entidad.EntidadSerieRealizada
import com.gym.app.data.local.entidad.EntidadSesionEntrenamiento
import com.gym.app.data.local.entidad.EntidadToma

/**
 * @class BaseDeDatosGYM
 * @brief Clase abstracta que define la configuración y DAOs de la base de datos Room.
 */
@Database(
    entities = [
        EntidadRegistroPeso::class,
        EntidadEntrenamiento::class,
        EntidadComida::class,
        EntidadPerfilUsuario::class,
        EntidadPlanComida::class,
        EntidadToma::class,
        EntidadIngredienteToma::class,
        EntidadIngestaRegistrada::class,
        EntidadListaCompra::class,
        EntidadItemListaCompra::class,
        EntidadGimnasio::class,
        EntidadMaquina::class,
        EntidadEjercicio::class,
        EntidadRutina::class,
        EntidadBloqueRutina::class,
        EntidadSesionEntrenamiento::class,
        EntidadSerieRealizada::class,
        EntidadMapeoAprendido::class,
        EntidadRegistroAgua::class,
        EntidadRegistroAdherencia::class,
        EntidadRegistroMedidas::class,
        EntidadAnalisisTecnica::class,
        EntidadFotoEvolucion::class,
        EntidadResultadoTestTiempo::class
    ],
    version = 14,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class BaseDeDatosGYM : RoomDatabase() {

    abstract fun daoRegistroPeso(): DaoRegistroPeso
    abstract fun daoEntrenamiento(): DaoEntrenamiento
    abstract fun daoComida(): DaoComida
    abstract fun daoPerfilUsuario(): DaoPerfilUsuario
    abstract fun daoPlanComida(): DaoPlanComida
    abstract fun daoIngesta(): DaoIngesta
    abstract fun daoListaCompra(): DaoListaCompra
    abstract fun daoGimnasio(): DaoGimnasio
    abstract fun daoEjercicio(): DaoEjercicio
    abstract fun daoRutina(): DaoRutina
    abstract fun daoSesionEntrenamiento(): DaoSesionEntrenamiento
    abstract fun daoSerieRealizada(): DaoSerieRealizada
    abstract fun daoMapeoAprendido(): DaoMapeoAprendido
    abstract fun daoRegistroAgua(): DaoRegistroAgua
    abstract fun daoRegistroAdherencia(): DaoRegistroAdherencia
    abstract fun daoRegistroMedidas(): DaoRegistroMedidas
    abstract fun daoAnalisisTecnica(): DaoAnalisisTecnica
    abstract fun daoFotoEvolucion(): DaoFotoEvolucion
    abstract fun daoResultadoTestTiempo(): DaoResultadoTestTiempo

    /** DAO de copia de seguridad: todas las tablas, sin migración nueva. */
    abstract fun daoCopiaSeguridad(): DaoCopiaSeguridad

    companion object {

        /**
         * Versión actual del esquema Room. Debe coincidir con el
         * `version` de la anotación @Database; la copia de seguridad la
         * lleva en su cabecera y rechaza copias de versiones futuras.
         */
        const val VERSION_ACTUAL: Int = 14

        /** Migración 5→6: tabla de registros de agua. Sin pérdida de datos. */
        val MIGRACION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `registros_agua` (" +
                        "`id` TEXT NOT NULL, `userId` TEXT NOT NULL, " +
                        "`mililitros` INTEGER NOT NULL, `fecha` INTEGER NOT NULL, " +
                        "`sincronizado` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_registros_agua_userId_fecha` " +
                        "ON `registros_agua` (`userId`, `fecha`)"
                )
            }
        }

        /** Migración 6→7: tabla de adherencia nutricional. Sin pérdida de datos. */
        val MIGRACION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `registros_adherencia` (" +
                        "`id` TEXT NOT NULL, `userId` TEXT NOT NULL, " +
                        "`fechaDia` TEXT NOT NULL, `tipoIngesta` TEXT NOT NULL, " +
                        "`estado` TEXT NOT NULL, `nota` TEXT, " +
                        "`sincronizado` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_registros_adherencia_userId_fechaDia_tipoIngesta` " +
                        "ON `registros_adherencia` (`userId`, `fechaDia`, `tipoIngesta`)"
                )
            }
        }

        /** Migración 7→8: tabla de medidas corporales. Sin pérdida de datos. */
        val MIGRACION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `registros_medidas` (" +
                        "`id` TEXT NOT NULL, `userId` TEXT NOT NULL, " +
                        "`fechaDia` TEXT NOT NULL, `cinturaCm` REAL, " +
                        "`pechoCm` REAL, `brazoCm` REAL, `musloCm` REAL, " +
                        "`caderaCm` REAL, `sincronizado` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_registros_medidas_userId_fechaDia` " +
                        "ON `registros_medidas` (`userId`, `fechaDia`)"
                )
            }
        }

        /** Migración 8→9: fusiona `perfiles` en `perfil_usuario` y retira la tabla duplicada. */
        val MIGRACION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "INSERT OR IGNORE INTO `perfil_usuario` " +
                        "(`id`, `email`, `nombre`, `alias`, `pesoObjetivoKg`, `alturaCm`, `edad`, " +
                        "`sexo`, `factorActividad`, `objetivo`, `fechaNacimiento`) " +
                        "SELECT `id`, `email`, `nombre`, NULL, `pesoObjetivoKg`, NULL, NULL, " +
                        "NULL, NULL, NULL, NULL FROM `perfiles`"
                )
                db.execSQL(
                    "UPDATE `perfil_usuario` SET `pesoObjetivoKg` = COALESCE(`pesoObjetivoKg`, " +
                        "(SELECT `pesoObjetivoKg` FROM `perfiles` WHERE `perfiles`.`id` = `perfil_usuario`.`id`))"
                )
                db.execSQL("DROP TABLE IF EXISTS `perfiles`")
            }
        }

        /**
         * Migración 9→10: columna `orden` en los bloques de rutina para
         * conservar el orden elegido en el editor. Sin pérdida de datos:
         * los bloques existentes se numeran por su orden de inserción.
         */
        val MIGRACION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `bloque_rutina` ADD COLUMN `orden` INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "UPDATE `bloque_rutina` SET `orden` = (" +
                        "SELECT COUNT(*) FROM `bloque_rutina` AS anterior " +
                        "WHERE anterior.`rutinaId` = `bloque_rutina`.`rutinaId` " +
                        "AND anterior.rowid < `bloque_rutina`.rowid)"
                )
            }
        }

        /**
         * Migración 10→11: tipo de serie (efectiva/calentamiento) y RPE en
         * las series realizadas. Sin pérdida: las series existentes quedan
         * como efectivas y sin RPE anotado.
         */
        val MIGRACION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `serie_realizada` ADD COLUMN `tipo` " +
                        "TEXT NOT NULL DEFAULT 'EFECTIVA'"
                )
                db.execSQL(
                    "ALTER TABLE `serie_realizada` ADD COLUMN `rpe` REAL"
                )
            }
        }

        /**
         * Migración 11→12: tabla de análisis de técnica por vídeo.
         * Sin pérdida: solo se crea la tabla nueva.
         */
        val MIGRACION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `analisis_tecnica` (" +
                        "`id` TEXT NOT NULL, `userId` TEXT NOT NULL, " +
                        "`ejercicioNombre` TEXT NOT NULL, `patron` TEXT NOT NULL, " +
                        "`fechaHoraEpochMs` INTEGER NOT NULL, " +
                        "`totalRepeticiones` INTEGER NOT NULL, " +
                        "`totalAvisos` INTEGER NOT NULL, " +
                        "`fotogramasAnalizados` INTEGER NOT NULL, " +
                        "`versionReglas` INTEGER NOT NULL, " +
                        "`notaGeneral` TEXT NOT NULL, " +
                        "`detalleCodificado` TEXT NOT NULL, " +
                        "`sincronizado` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS " +
                        "`index_analisis_tecnica_userId_fechaHoraEpochMs` " +
                        "ON `analisis_tecnica` (`userId`, `fechaHoraEpochMs`)"
                )
            }
        }

        /**
         * Migración 12→13: tabla de fotos de evolución (solo el nombre
         * del archivo interno; la foto nunca se sube). Sin pérdida.
         */
        val MIGRACION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `fotos_evolucion` (" +
                        "`id` TEXT NOT NULL, `userId` TEXT NOT NULL, " +
                        "`fechaDia` TEXT NOT NULL, `vista` TEXT NOT NULL, " +
                        "`nombreArchivo` TEXT NOT NULL, " +
                        "`sincronizado` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS " +
                        "`index_fotos_evolucion_userId_fechaDia` " +
                        "ON `fotos_evolucion` (`userId`, `fechaDia`)"
                )
            }
        }

        /**
         * Migración 13→14: tabla de resultados de tests de tiempo
         * (plancha, paseo del granjero, personalizados…). Sin pérdida:
         * solo se crea la tabla nueva.
         */
        val MIGRACION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `resultados_test_tiempo` (" +
                        "`id` TEXT NOT NULL, `userId` TEXT NOT NULL, " +
                        "`tipo` TEXT NOT NULL, `nombrePersonalizado` TEXT, " +
                        "`segundos` REAL NOT NULL, `fechaDia` TEXT NOT NULL, " +
                        "`creadoEpochMs` INTEGER NOT NULL, `pesoKg` REAL, " +
                        "`notas` TEXT, `sincronizado` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS " +
                        "`index_resultados_test_tiempo_userId_fechaDia` " +
                        "ON `resultados_test_tiempo` (`userId`, `fechaDia`)"
                )
            }
        }

        @Volatile
        private var INSTANCE: BaseDeDatosGYM? = null

        /**
         * @brief Obtiene la instancia singleton de la base de datos Room.
         * @param context Contexto de la aplicación.
         * @return Instancia de [BaseDeDatosGYM].
         */
        fun obtenerInstancia(context: Context): BaseDeDatosGYM {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BaseDeDatosGYM::class.java,
                    "gym_database"
                )
                    .addMigrations(
                        MIGRACION_5_6, MIGRACION_6_7, MIGRACION_7_8,
                        MIGRACION_8_9, MIGRACION_9_10, MIGRACION_10_11,
                        MIGRACION_11_12, MIGRACION_12_13, MIGRACION_13_14
                    )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}