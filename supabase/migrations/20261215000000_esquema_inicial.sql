-- GYM · Esquema inicial: cuenta, sincronización y comunidad
-- Compatible con los DTO actuales (id text, fecha bigint epoch millis).
-- RLS por usuario en todo; comunidad legible solo para autenticados.
-- NO aplicar sin introspectar antes el proyecto real (ver supabase/README.md).

create extension if not exists pgcrypto;

create table if not exists public.perfiles (
    id uuid primary key references auth.users(id) on delete cascade,
    email text not null,
    nombre text not null,
    alias text,
    peso_objetivo_kg numeric check (peso_objetivo_kg > 0),
    altura_cm numeric check (altura_cm > 0),
    edad integer check (edad between 0 and 120),
    sexo text,
    factor_actividad text,
    objetivo text,
    fecha_nacimiento bigint,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.registros_peso (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    peso_kg numeric not null check (peso_kg > 0),
    grasa_corporal numeric,
    fecha bigint not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.registros_medidas (
    id text not null,
    user_id uuid not null references auth.users(id) on delete cascade,
    fecha_dia date not null,
    cintura_cm numeric, pecho_cm numeric, brazo_cm numeric,
    muslo_cm numeric, cadera_cm numeric,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    primary key (user_id, fecha_dia)
);

create table if not exists public.entrenamientos (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    nombre text not null,
    grupo_muscular text[] not null default '{}',
    series_totales integer not null default 0,
    ejercicios_realizados integer not null default 0,
    total_ejercicios integer not null default 0,
    duracion_minutos integer not null default 0,
    completo boolean not null default false,
    fecha bigint not null default 0,
    ejercicios_completados text[] not null default '{}',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.comidas (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    nombre text not null,
    kcal integer not null check (kcal >= 0),
    proteinas_g numeric not null default 0,
    carbohidratos_g numeric not null default 0,
    grasas_g numeric not null default 0,
    tipo_ingesta text not null,
    momento_dia text,
    origen text,
    fecha bigint not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- El DTO actual no envía user_id: el default lo rellena desde el JWT.
create table if not exists public.series_realizadas (
    id text primary key,
    user_id uuid default auth.uid() references auth.users(id) on delete cascade,
    sesion_id text not null,
    ejercicio_id text not null,
    numero_serie integer not null,
    peso_kg numeric not null default 0,
    repeticiones integer not null default 0,
    fecha bigint not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.registros_agua (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    mililitros integer not null check (mililitros between 1 and 5000),
    fecha bigint not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.registros_adherencia (
    id text not null,
    user_id uuid not null references auth.users(id) on delete cascade,
    fecha_dia date not null,
    tipo_ingesta text not null,
    estado text not null check (estado in ('CUMPLE','LIBRE','NO_CUMPLE')),
    nota text,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    primary key (user_id, fecha_dia, tipo_ingesta)
);

create table if not exists public.publicaciones (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    autor_nombre text not null,
    contenido text not null check (char_length(contenido) between 1 and 2000),
    url_imagen text,
    tipo text not null default 'ENTRENAMIENTO',
    fecha bigint not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.reacciones (
    id text primary key,
    publicacion_id text not null references public.publicaciones(id) on delete cascade,
    user_id uuid not null references auth.users(id) on delete cascade,
    tipo_reaccion text not null,
    created_at timestamptz not null default now(),
    unique (publicacion_id, user_id, tipo_reaccion)
);

-- DECISIÓN PENDIENTE: legible por autenticados (lo que el código espera);
-- el ADR 0002 lo dejaba privado. Confirmar con Manu antes de aplicar.
create table if not exists public.calendario_eventos (
    id text primary key,
    user_id uuid not null references auth.users(id) on delete cascade,
    titulo text not null,
    descripcion text,
    fecha_inicio bigint not null,
    fecha_fin bigint not null check (fecha_fin >= fecha_inicio),
    tipo text not null default 'ENTRENAMIENTO_GRUPAL',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists public.denuncias (
    id uuid primary key default gen_random_uuid(),
    denunciante_id uuid not null default auth.uid()
        references auth.users(id) on delete cascade,
    publicacion_id text not null references public.publicaciones(id) on delete cascade,
    motivo text not null,
    estado text not null default 'PENDIENTE'
        check (estado in ('PENDIENTE','REVISADA','DESCARTADA')),
    created_at timestamptz not null default now(),
    unique (denunciante_id, publicacion_id)
);

create index if not exists idx_registros_peso_user_fecha
    on public.registros_peso (user_id, fecha desc);
create index if not exists idx_entrenamientos_user_fecha
    on public.entrenamientos (user_id, fecha desc);
create index if not exists idx_comidas_user_fecha
    on public.comidas (user_id, fecha desc);
create index if not exists idx_series_user_sesion
    on public.series_realizadas (user_id, sesion_id);
create index if not exists idx_agua_user_fecha
    on public.registros_agua (user_id, fecha desc);
create index if not exists idx_publicaciones_fecha
    on public.publicaciones (fecha desc);
create index if not exists idx_reacciones_publicacion
    on public.reacciones (publicacion_id);

-- RLS: cada usuario solo lo suyo; comunidad legible para autenticados.
do $$
declare t text;
begin
    foreach t in array array['perfiles','registros_peso','registros_medidas',
        'entrenamientos','comidas','series_realizadas','registros_agua',
        'registros_adherencia','publicaciones','reacciones',
        'calendario_eventos','denuncias']
    loop
        execute format('alter table public.%I enable row level security', t);
    end loop;
end;
$$;

drop policy if exists perfiles_propio on public.perfiles;
create policy perfiles_propio on public.perfiles
    for all to authenticated
    using ((select auth.uid()) = id)
    with check ((select auth.uid()) = id);

do $$
declare t text;
begin
    foreach t in array array['registros_peso','registros_medidas','entrenamientos',
        'comidas','series_realizadas','registros_agua','registros_adherencia']
    loop
        execute format('drop policy if exists %I_propio on public.%I', t, t);
        execute format('create policy %I_propio on public.%I
            for all to authenticated
            using ((select auth.uid()) = user_id)
            with check ((select auth.uid()) = user_id)', t, t);
    end loop;
end;
$$;

drop policy if exists publicaciones_lectura on public.publicaciones;
create policy publicaciones_lectura on public.publicaciones
    for select to authenticated using (true);
drop policy if exists publicaciones_escritura on public.publicaciones;
create policy publicaciones_escritura on public.publicaciones
    for all to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

drop policy if exists reacciones_lectura on public.reacciones;
create policy reacciones_lectura on public.reacciones
    for select to authenticated using (true);
drop policy if exists reacciones_escritura on public.reacciones;
create policy reacciones_escritura on public.reacciones
    for all to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

drop policy if exists calendario_lectura on public.calendario_eventos;
create policy calendario_lectura on public.calendario_eventos
    for select to authenticated using (true);
drop policy if exists calendario_escritura on public.calendario_eventos;
create policy calendario_escritura on public.calendario_eventos
    for all to authenticated
    using ((select auth.uid()) = user_id)
    with check ((select auth.uid()) = user_id);

drop policy if exists denuncias_crear on public.denuncias;
create policy denuncias_crear on public.denuncias
    for insert to authenticated with check ((select auth.uid()) = denunciante_id);
drop policy if exists denuncias_ver_propias on public.denuncias;
create policy denuncias_ver_propias on public.denuncias
    for select to authenticated using ((select auth.uid()) = denunciante_id);

revoke all on all tables in schema public from anon;
grant select, insert, update, delete on
    public.perfiles, public.registros_peso, public.registros_medidas,
    public.entrenamientos, public.comidas, public.series_realizadas,
    public.registros_agua, public.registros_adherencia,
    public.publicaciones, public.reacciones, public.calendario_eventos
    to authenticated;
grant select, insert on public.denuncias to authenticated;
