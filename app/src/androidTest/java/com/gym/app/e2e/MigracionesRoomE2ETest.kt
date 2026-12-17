/**
 * @file MigracionesRoomE2ETest.kt
 * @brief Prueba instrumentada de la cadena completa de migraciones de Room
 * (versión 5 a la actual) sobre una base SQLite real con datos antiguos:
 * lo que Manu ya tiene guardado tiene que sobrevivir a actualizar la app.
 *
 * No hay esquemas exportados de versiones antiguas, así que se siembra una
 * base con las tablas que las migraciones tocan (perfiles duplicada,
 * perfil_usuario, bloque_rutina y serie_realizada) y se aplican todas las
 * migraciones en orden, comprobando datos conservados y tablas nuevas.
 */
package com.gym.app.e2e

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.gym.app.data.local.BaseDeDatosGYM
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * @class MigracionesRoomE2ETest
 * @brief Actualizar la app encima de la versión anterior no pierde datos.
 */
class MigracionesRoomE2ETest {

    /** Abre una base SQLite temporal en la versión indicada. */
    private fun abrirBase(nombre: String, version: Int): SupportSQLiteDatabase {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        contexto.deleteDatabase(nombre)
        val configuracion = androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration
            .builder(contexto)
            .name(nombre)
            .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(version) {
                override fun onCreate(db: SupportSQLiteDatabase) = Unit
                override fun onUpgrade(
                    db: SupportSQLiteDatabase,
                    versionAnterior: Int,
                    versionNueva: Int
                ) = Unit
            })
            .build()
        return FrameworkSQLiteOpenHelperFactory().create(configuracion).writableDatabase
    }

    private fun existeTabla(db: SupportSQLiteDatabase, tabla: String): Boolean {
        db.query(
            "SELECT name FROM sqlite_master WHERE type='table' AND name=?",
            arrayOf(tabla)
        ).use { cursor -> return cursor.moveToFirst() }
    }

    private fun contar(db: SupportSQLiteDatabase, sql: String): Int {
        db.query(sql).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    @Test
    fun `cadena de migraciones 5 a actual conserva los datos antiguos`() {
        val db = abrirBase("gym-migraciones-e2e.db", 5)
        try {
            // Estado antiguo (versión 5): tablas que las migraciones tocan,
            // con datos de un usuario que ya usaba la app.
            db.execSQL(
                "CREATE TABLE `perfiles` (`id` TEXT NOT NULL, `email` TEXT NOT NULL, " +
                    "`nombre` TEXT NOT NULL, `pesoObjetivoKg` REAL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `perfil_usuario` (`id` TEXT NOT NULL, `email` TEXT NOT NULL, " +
                    "`nombre` TEXT NOT NULL, `alias` TEXT, `pesoObjetivoKg` REAL, " +
                    "`alturaCm` REAL, `edad` INTEGER, `sexo` TEXT, `factorActividad` TEXT, " +
                    "`objetivo` TEXT, `fechaNacimiento` TEXT, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `bloque_rutina` (`id` TEXT NOT NULL, `rutinaId` TEXT NOT NULL, " +
                    "`ejercicioId` TEXT NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "CREATE TABLE `serie_realizada` (`id` TEXT NOT NULL, `sesionId` TEXT NOT NULL, " +
                    "`pesoKg` REAL NOT NULL, `repeticiones` INTEGER NOT NULL, PRIMARY KEY(`id`))"
            )
            db.execSQL(
                "INSERT INTO `perfiles` VALUES ('u1', 'manu@ejemplo.com', 'Manu', 80.0)"
            )
            db.execSQL(
                "INSERT INTO `bloque_rutina` VALUES ('b1', 'r1', 'e1')"
            )
            db.execSQL(
                "INSERT INTO `bloque_rutina` VALUES ('b2', 'r1', 'e2')"
            )
            db.execSQL(
                "INSERT INTO `serie_realizada` VALUES ('s1', 'ses1', 60.0, 10)"
            )

            // Todas las migraciones, en orden, como al actualizar la app.
            listOf(
                BaseDeDatosGYM.MIGRACION_5_6,
                BaseDeDatosGYM.MIGRACION_6_7,
                BaseDeDatosGYM.MIGRACION_7_8,
                BaseDeDatosGYM.MIGRACION_8_9,
                BaseDeDatosGYM.MIGRACION_9_10,
                BaseDeDatosGYM.MIGRACION_10_11,
                BaseDeDatosGYM.MIGRACION_11_12,
                BaseDeDatosGYM.MIGRACION_12_13,
                BaseDeDatosGYM.MIGRACION_13_14
            ).forEach { migracion -> migracion.migrate(db) }

            // Tablas nuevas de cada migración.
            listOf(
                "registros_agua",
                "registros_adherencia",
                "registros_medidas",
                "analisis_tecnica",
                "fotos_evolucion",
                "resultados_test_tiempo"
            ).forEach { tabla ->
                assertTrue("Falta la tabla $tabla tras migrar", existeTabla(db, tabla))
            }

            // La tabla duplicada se fusionó y desapareció sin perder el perfil.
            assertTrue(!existeTabla(db, "perfiles"))
            assertEquals(
                1,
                contar(db, "SELECT COUNT(*) FROM `perfil_usuario` WHERE `id`='u1'")
            )
            // Los bloques conservan su orden de inserción (0, 1).
            assertEquals(
                1,
                contar(db, "SELECT `orden` FROM `bloque_rutina` WHERE `id`='b2'")
            )
            // Las series antiguas quedan como efectivas y sin RPE.
            assertEquals(
                1,
                contar(
                    db,
                    "SELECT COUNT(*) FROM `serie_realizada` " +
                        "WHERE `id`='s1' AND `tipo`='EFECTIVA' AND `rpe` IS NULL"
                )
            )
        } finally {
            db.close()
            InstrumentationRegistry.getInstrumentation().targetContext
                .deleteDatabase("gym-migraciones-e2e.db")
        }
    }
}
