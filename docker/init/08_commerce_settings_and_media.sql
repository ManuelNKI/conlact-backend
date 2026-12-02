-- Ajustes de comercio (datos bancarios) e imágenes de contenido del CMS.
create table if not exists public.commerce_settings (
    id text primary key,
    content_json jsonb not null,
    updated_at timestamptz not null default now()
);

create table if not exists public.content_images (
    id text primary key,
    mime text not null,
    bytes bytea not null,
    created_at timestamptz not null default now()
);
