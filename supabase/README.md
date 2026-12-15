# Supabase en GYM

Esquema versionado de cuenta, sincronización y comunidad (Fase 3).
La app funciona siempre en local; Supabase solo añade cuenta,
sincronización entre dispositivos y comunidad.

## Antes de aplicar nada

Ya existe un proyecto Supabase real (`GymApp`, eu-west-1) creado a mano
(ver `docs/decisions/0002-autenticacion-supabase.md`). La primera migración
de esta carpeta es el esquema objetivo compatible con los DTO actuales,
**no** un baseline verificado del proyecto real.

Orden seguro:
1. Introspectar el esquema real (`supabase db pull` con acceso de Manu).
2. Versionar ese baseline.
3. Aplicar esta migración como delta y revisar RLS tabla a tabla.

No aplicar a ciegas: puede haber duplicados en reacciones, visibilidad de
`calendario_eventos` por decidir y privilegios `anon` heredados del ADR.

## Decisiones pendientes de Manu

- Alcance de sincronización: núcleo o también rutinas/planes/gimnasio/compra.
- Eventos de calendario comunitarios o privados.
- Visibilidad de la comunidad y retos en la primera versión o después.
- Perfil extendido (altura/edad/sexo) en la nube o solo en el móvil.
- Reclamar los datos locales (`local_user`) al crear cuenta o empezar de cero.
