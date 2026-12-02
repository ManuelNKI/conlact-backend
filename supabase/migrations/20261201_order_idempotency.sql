-- Idempotencia en la creación de pedidos (cabecera Idempotency-Key).
alter table public.orders
    add column if not exists idempotency_key text,
    add column if not exists request_fingerprint text;

create unique index if not exists uq_orders_idempotency_key
    on public.orders(idempotency_key) where idempotency_key is not null;
