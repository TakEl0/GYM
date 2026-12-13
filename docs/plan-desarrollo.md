# Plan de desarrollo de GYM

Objetivo: una app de entrenamiento y nutrición para cualquier persona, haga
el entrenamiento o la dieta que haga, con comunidad, solo Android de momento
y una posible parte premium para otros usuarios. Sin costes de
infraestructura para el propietario en esta fase.

Principios: datos siempre en local (offline-first), Supabase solo para
cuenta/sincronización/comunidad; cada fase termina con APK probado por Manu
vía CI; nada se da por hecho sin su sí en lo que afecte a producto.

## Fase 0 — Base fiable (en curso)

Qué falta / se desarrolla:
- [x] CI en GitHub Actions: tests + APK en cada cambio.
- [x] Datos siempre en Room; fuera el modo simulado en memoria.
- [ ] Eliminar repositorios Fake sin uso en producción.
- [ ] Resolver duplicidades: perfil (`EntidadPerfilUsuario` /
  `EntidadUsuarioPerfil`) y mappers (`Mappers` / `MappersNuevos`).
- [ ] Migraciones de Supabase versionadas en `supabase/`.
- [ ] Actualizar stack (Compose, Room, Supabase, SDK) y quitar el APK
  versionado de `apks/`.

Cómo: cambios pequeños en rama, CI en verde antes de fusionar, sin cambiar
lo que el usuario ve. Criterio de salida: Manu instala el APK, registra
peso/comida/entreno, cierra y reabre, y todo sigue ahí.

## Fase 1 — Núcleo que funciona de verdad

- Entrenamiento en vivo pulido: series, descansos, 1RM, historial.
- Rutinas: crear/editar propias e importar PDF de cualquier entrenador o
  nutricionista (no solo Naturvitia), con revisión antes de guardar.
- Nutrición: pauta por comidas, registro con cumple / libre / no cumple,
  comida libre semanal, adherencia semanal, agua diaria.
- Peso y medidas con gráfica y tendencia.
- Lista de la compra desde la pauta.

Cómo: primero modelo de datos y casos de uso con tests, después pantalla.
Cada módulo se prueba en el gimnasio real antes de pasar al siguiente.

## Fase 2 — Diseño y experiencia

- Sistema visual con la paleta de Manu (azules mar, blancos, marrones
  chocolate, verde militar), modo oscuro, iconos y estados vacíos cuidados.
- Onboarding corto: objetivo, nivel, equipamiento, pauta o sin pauta.
- Pantallas monolíticas troceadas en componentes reutilizables.

Cómo: tokens de diseño en Compose (color, tipografía, espaciado), una
pantalla cada vez, comparando antes/después con capturas.

## Fase 3 — Cuenta, sincronización y comunidad

- Cuenta Supabase (correo y Google), sincronización entre dispositivos,
  copia de seguridad y exportación de datos.
- Comunidad: perfiles, publicaciones, reacciones, retos; moderación y
  denuncia desde el primer día.
- Privacidad: política clara, borrado de cuenta y de datos, RGPD.

Cómo: esquema y RLS versionados en el repo antes de tocar la app; la
comunidad no se abre hasta que moderación y privacidad estén listas.

## Fase 4 — Apertura y premium

- Ficha de Play Store, capturas, pruebas cerradas con gente real.
- Premium (a valorar): funciones avanzadas de análisis, importación
  ilimitada, retos; Manu siempre con todo desbloqueado.
- Métricas de uso anónimas y canal de comentarios dentro de la app.

Cómo: primero beta cerrada gratuita; premium solo si hay uso real que lo
justifique y sin pagar infraestructura por adelantado.

## Orden y ritmo

Fase 0 → 1 → 2 → 3 → 4. Dentro de cada fase, lo que Manu pruebe y falle
manda sobre el papel: se corrige antes de seguir. Las decisiones de
producto que no estén claras se hablan antes de programarlas.
