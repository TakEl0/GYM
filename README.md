# GYM — MMG Performance

Aplicación Android para gestionar entrenamientos y nutrición: rutinas,
entrenamiento en vivo con cronómetro de descanso y estimación de 1RM,
registro de comidas y peso, lista de la compra, calendario y comunidad.

Pensada para cualquier persona, haga el entrenamiento o la dieta que haga.
Los datos viven en el móvil (Room, offline-first); Supabase, cuando está
configurado, añade cuenta y sincronización.

## Stack

- Kotlin + Jetpack Compose, Clean Architecture (`data` / `domain` / `presentation`)
- Room (persistencia local), Supabase (Auth + Postgrest, opcional)
- PDFBox para importar planes en PDF

## Cómo probar

Cada cambio en `master` o en ramas `muse/**` se compila automáticamente en
GitHub Actions (gratis en este repositorio público): pasa los tests unitarios
y genera el APK de depuración como artefacto `GYM-debug-apk`, descargable
desde la página de la ejecución en la pestaña **Actions**.

En local, con Android Studio o con `./gradlew assembleDebug` (requiere
`local.properties` con `sdk.dir`; opcionalmente `SUPABASE_URL` y
`SUPABASE_ANON_KEY` para activar cuenta y sincronización).

## Estado

En consolidación. Ver `docs/consolidacion.md`.
