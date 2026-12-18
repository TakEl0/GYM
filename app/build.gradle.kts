/**
 * Configuración del módulo de la aplicación Android GYM.
 * Define dependencias de Jetpack Compose, Clean Architecture, Room y Supabase.
 *
 * Los secretos de Supabase (URL del proyecto y clave anónima) NO se codifican en duro:
 * se inyectan mediante `local.properties` (excluido del control de versiones) y se
 * exponen a la aplicación a través de campos de BuildConfig.
 */
import java.util.Base64
import java.util.Properties

// Lectura segura de secretos de configuración local (local.properties).
val propiedadesLocales = Properties().apply {
    val archivo = rootProject.file("local.properties")
    if (archivo.exists()) {
        archivo.inputStream().use { load(it) }
    }
}

// URL del proyecto Supabase (p. ej. https://xxxx.supabase.co).
val supabaseUrl: String = propiedadesLocales.getProperty("SUPABASE_URL") ?: ""
// Clave pública anónima (anon key) del proyecto Supabase.
val supabaseAnonKey: String = propiedadesLocales.getProperty("SUPABASE_ANON_KEY") ?: ""

// Credenciales de Huawei Health Service Kit (App ID y App secret de la
// consola de desarrollador de Huawei). Nunca en el repo: solo local.properties.
// Sin ellas, la pantalla de salud explica que falta la aprobación de Huawei.
val huaweiAppId: String = propiedadesLocales.getProperty("HUAWEI_APP_ID") ?: ""
val huaweiAppSecret: String = propiedadesLocales.getProperty("HUAWEI_APP_SECRET") ?: ""
val huaweiRedirectUri: String =
    propiedadesLocales.getProperty("HUAWEI_REDIRECT_URI") ?: "gym://huawei-oauth"

// -------------------------------------------------------------------------
// Firma estable de las compilaciones debug (CI y local)
// -------------------------------------------------------------------------
// Problema: cada runner de GitHub Actions genera una clave debug nueva, así
// que cada APK salía firmado distinto y Android no dejaba actualizar sobre
// la app instalada: había que desinstalar y perder los datos en cada prueba.
//
// Solución sin publicar ninguna clave privada en este repo público: la clave
// de firma debug vive como secreto de GitHub Actions
// (GYM_DEBUG_KEYSTORE_BASE64, el keystore codificado en Base64) y el workflow
// la inyecta como variable de entorno. Aquí se decodifica a un archivo
// temporal dentro de build/ (nunca versionado) y se usa para firmar debug.
// En local puede usarse la misma clave poniendo en local.properties la ruta
// GYM_DEBUG_KEYSTORE_PATH. Sin secreto ni ruta, se cae a la firma debug por
// defecto de Android, para que el proyecto compile igual en cualquier sitio.
//
// Es solo la firma de depuración: la clave de publicación (release/Play)
// será otra, guardada aparte, y nunca debe reutilizarse esta.
val claveFirmaDebugBase64: String =
    System.getenv("GYM_DEBUG_KEYSTORE_BASE64")?.trim().orEmpty()
val rutaClaveFirmaDebugLocal: String =
    propiedadesLocales.getProperty("GYM_DEBUG_KEYSTORE_PATH") ?: ""
val archivoClaveFirmaDebug: java.io.File? = when {
    claveFirmaDebugBase64.isNotEmpty() -> {
        val destino = file("build/firma/gym-debug.keystore")
        destino.parentFile.mkdirs()
        destino.writeBytes(Base64.getDecoder().decode(claveFirmaDebugBase64))
        destino
    }
    rutaClaveFirmaDebugLocal.isNotEmpty() -> rootProject.file(rutaClaveFirmaDebugLocal)
    else -> null
}?.takeIf { it.exists() }

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    // Serialización JSON de Kotlin para los modelos de Supabase.
    id("org.jetbrains.kotlin.plugin.serialization")
    // KSP para el compilador de Room.
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.gym.app"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.gym.app"
        // Health Connect exige Android 8 (API 26) o superior.
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Campos de BuildConfig con los secretos de Supabase.
        // Si local.properties no está configurado, quedan vacíos y la app
        // muestra el estado "configuración pendiente" en lugar de fallar.
        buildConfigField("String", "SUPABASE_URL", "\"$supabaseUrl\"")
        buildConfigField("String", "SUPABASE_ANON_KEY", "\"$supabaseAnonKey\"")
        buildConfigField("String", "HUAWEI_APP_ID", "\"$huaweiAppId\"")
        buildConfigField("String", "HUAWEI_APP_SECRET", "\"$huaweiAppSecret\"")
        buildConfigField("String", "HUAWEI_REDIRECT_URI", "\"$huaweiRedirectUri\"")

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        // Firma debug estable cuando la clave llega por secreto de CI o por
        // local.properties. Contraseñas y alias estándar de depuración,
        // sustituibles por variables de entorno si algún día cambian.
        if (archivoClaveFirmaDebug != null) {
            getByName("debug") {
                storeFile = archivoClaveFirmaDebug
                storePassword = System.getenv("GYM_DEBUG_KEYSTORE_PASSWORD") ?: "android"
                keyAlias = System.getenv("GYM_DEBUG_KEY_ALIAS") ?: "androiddebugkey"
                keyPassword = System.getenv("GYM_DEBUG_KEY_PASSWORD") ?: "android"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
        isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.13"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    // ---------------------------------------------------------------------
    // Nombre descriptivo del APK y copia a la carpeta versionada "apks/"
    // ---------------------------------------------------------------------
    // ANOTACIÓN (requisito del usuario): el nombre del APK generado debe ser
    // descriptivo para facilitar su identificación al instalarlo a mano o al
    // distribuirlo entre dispositivos. Se genera con el patrón:
    //   GYM-MMG-<versionName>-<buildType>.apk   (p. ej. GYM-MMG-1.0-debug.apk)
    // Aplicable a todos los build types (debug y release).
    //
    // Además, cada APK generado se copia automáticamente a la carpeta "apks/"
    // en la raíz del proyecto (versionada en el control de versiones) para que
    // el usuario siempre tenga a mano la última compilación. La copia se
    // registra como una tarea dependiente del assemble de cada variante.
    // ---------------------------------------------------------------------
    applicationVariants.all {
        val variante = this
        variante.outputs
            .map { it as com.android.build.gradle.internal.api.BaseVariantOutputImpl }
            .forEach { salida ->
                salida.outputFileName = "GYM-MMG-${variante.versionName}-${variante.name}.apk"
            }

        // Copia del APK generado a la carpeta "apks/" de la raíz del proyecto.
        val nombreApk = "GYM-MMG-${variante.versionName}-${variante.name}.apk"
        val carpetaApks = rootProject.file("apks")
        val tareaCopia = tasks.register<Copy>("copiarApk${variante.name.replaceFirstChar { it.uppercase() }}") {
            dependsOn(variante.assembleProvider)
            from(variante.outputs.map { it.outputFile })
            into(carpetaApks)
            rename { _ -> nombreApk }
            doFirst {
                carpetaApks.mkdirs()
            }
        }
        variante.assembleProvider.configure { finalizedBy(tareaCopia) }
    }
}

dependencies {
    // --- Núcleo Android y Compose ---
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")

    // --- Persistencia local: Room ---
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // --- Almacenamiento seguro de sesión: EncryptedSharedPreferences ---
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // --- Técnica por vídeo: MediaPipe Pose en el móvil (sin servidor) ---
    implementation("com.google.mediapipe:tasks-vision:0.10.14")

    // --- Técnica en directo: CameraX (vista previa + análisis de fotogramas).
    // 1.3.4 es compatible con compileSdk 34 / AGP 8.3 del proyecto. ---
    implementation("androidx.camera:camera-core:1.3.4")
    implementation("androidx.camera:camera-camera2:1.3.4")
    implementation("androidx.camera:camera-lifecycle:1.3.4")
    implementation("androidx.camera:camera-view:1.3.4")

    // --- Salud: Health Connect (sueño, pasos, pulsaciones, peso, entrenos) ---
    // 1.1.0-alpha08 es la última compatible con compileSdk 34 / AGP 8.3.
    implementation("androidx.health.connect:connect-client:1.1.0-alpha08")

    // --- Mapa de gimnasios: OpenStreetMap con osmdroid (sin coste ni clave) ---
    implementation("org.osmdroid:osmdroid-android:6.1.20")

    // --- Procesamiento de PDF (Naturvitia / InBody / Rutinas) ---
    implementation("com.tom-roush:pdfbox-android:2.0.27.0")

    // --- Backend Supabase (autenticación persistente + datos de comunidad) ---
    // Versión 2.2.2 compilada con Kotlin 1.9.22, compatible con el proyecto (Kotlin 1.9.23).
    implementation(platform("io.github.jan-tennert.supabase:bom:2.2.2"))
    implementation("io.github.jan-tennert.supabase:gotrue-kt")
    implementation("io.github.jan-tennert.supabase:postgrest-kt")
    implementation("io.github.jan-tennert.supabase:realtime-kt")
    // Motor HTTP de Ktor para Android (usado por Supabase).
    implementation("io.ktor:ktor-client-okhttp:2.3.12")

    // --- Testing ---
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.7.3")
    testImplementation("io.mockk:mockk:1.13.9")
    testImplementation("androidx.arch.core:core-testing:2.2.0")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.02.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

// Visibilidad en CI: cada test que falla se emite como anotación de
// GitHub Actions (::error::) con su clase, nombre y motivo, para poder
// diagnosticar sin descargar los logs completos de la ejecución.
tasks.withType<Test>().configureEach {
    testLogging {
        events("failed")
        exceptionFormat =
            org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showExceptions = true
        showCauses = true
        showStackTraces = true
    }
    addTestListener(object : org.gradle.api.tasks.testing.TestListener {
        override fun beforeSuite(
            descriptor: org.gradle.api.tasks.testing.TestDescriptor
        ) = Unit

        override fun afterSuite(
            descriptor: org.gradle.api.tasks.testing.TestDescriptor,
            resultado: org.gradle.api.tasks.testing.TestResult
        ) = Unit

        override fun beforeTest(
            descriptor: org.gradle.api.tasks.testing.TestDescriptor
        ) = Unit

        override fun afterTest(
            descriptor: org.gradle.api.tasks.testing.TestDescriptor,
            resultado: org.gradle.api.tasks.testing.TestResult
        ) {
            if (resultado.resultType ==
                org.gradle.api.tasks.testing.TestResult.ResultType.FAILURE
            ) {
                val mensaje = resultado.exception?.message
                    ?.replace("\r", " ")
                    ?.replace("\n", "%0A")
                println(
                    "::error::GYM CI test ${descriptor.className}" +
                        ".${descriptor.name}: $mensaje"
                )
            }
        }
    })
}

// Los tests instrumentados (app/src/androidTest) se ejecutan en emulador
// (ver docs/plan-desarrollo.md, paso de workflow pendiente de añadir a mano).
// Mientras tanto, que la CI actual al menos los compile en cada assemble:
// así un test roto se detecta en verde/rojo sin esperar al emulador.
tasks.matching { it.name == "assembleDebug" }.configureEach {
    dependsOn("compileDebugAndroidTestKotlin")
}

// ---------------------------------------------------------------------
// Icono del lanzador (escudo MMG chocolate y dorado, elegido 2026-12-17)
// ---------------------------------------------------------------------
// La imagen fuente se versiona en base64 (app/src/main/icono/) porque la
// vía de subida a GitHub de Muse solo admite archivos de texto UTF-8 y
// no binarios. Esta tarea la decodifica a un recurso drawable generado
// antes de fusionar recursos, así el APK lleva el PNG real. Cuando se
// pueda subir el binario, basta mover el PNG a res/drawable-xxxhdpi/
// y retirar esta tarea y el .b64.
val iconoLanzadorGenerado = layout.buildDirectory.dir("generated/iconoLanzador/res")
val generarIconoLanzador = tasks.register("generarIconoLanzador") {
    val fuente = layout.projectDirectory.file(
        "src/main/icono/ic_launcher_foreground.png.b64"
    )
    inputs.file(fuente)
    outputs.dir(iconoLanzadorGenerado)
    doLast {
        val destino = iconoLanzadorGenerado.get().asFile
            .resolve("drawable-xxxhdpi/ic_launcher_foreground.png")
        destino.parentFile.mkdirs()
        destino.writeBytes(
            Base64.getMimeDecoder()
                .decode(fuente.asFile.readText())
        )
    }
}
android {
    sourceSets {
        getByName("main") {
            res.srcDir(iconoLanzadorGenerado)
        }
    }
}
// Dependencia explícita general: varias tareas de AGP leen el directorio
// de recursos generado y Gradle exige declararla en cada una.
tasks.matching {
    it.name != "generarIconoLanzador"
}.configureEach {
    dependsOn(generarIconoLanzador)
}
