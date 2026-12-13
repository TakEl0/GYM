# Consolidación de GYM

## Diagnóstico (2026-12-13)

La app se construyó en tres días (agosto de 2026) y quedó parada. El núcleo
es aprovechable: Room, casos de uso, tests, importador de PDF, mapeo de
ejercicios a maquinaria y entrenamiento en vivo.

Causa principal de que «no vaya nada»: sin credenciales de Supabase en la
compilación, el contenedor de dependencias usaba repositorios Fake en
memoria para todo, así que ningún dato persistía al cerrar la app.

## Hecho

- CI en GitHub Actions: tests unitarios + APK de depuración en cada cambio.
- Los repositorios reales (Room local; Supabase solo sincroniza si está
  configurado) se usan siempre. La sesión sin backend sigue siendo local.
- README en la raíz.

## Pendiente, en orden

1. Eliminar los repositorios Fake que ya no usa producción (quedan como
   referencia hasta confirmar que ningún test los necesita).
2. Resolver duplicidades de modelo: `EntidadPerfilUsuario` /
   `EntidadUsuarioPerfil`, `Mappers` / `MappersNuevos`.
3. Migraciones de Supabase versionadas en el repo (`supabase/`).
4. Agua (registro diario), comida libre semanal y adherencia a la pauta.
5. Copia de seguridad y exportación de datos.
6. Trocear pantallas monolíticas y actualizar el stack.
7. Diseño con la paleta de Manu y preparación para abrirla: onboarding,
   privacidad y parte premium.
