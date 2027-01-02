create table if not exists salespeople (
    id text primary key,
    name text not null,
    plan_code text not null,
    monthly_quota numeric(12, 2) not null
);

create table if not exists deals (
    id text primary key,
    salesperson_id text not null references salespeople (id),
    product text not null,
    amount numeric(12, 2) not null,
    close_date date not null,
    new_logo boolean not null default false
);

create table if not exists commission_statements (
    id bigserial primary key,
    salesperson_id text not null references salespeople (id),
    plan_code text not null,
    month date not null,
    deal_count integer not null,
    revenue numeric(12, 2) not null,
    base_commission numeric(12, 2) not null,
    bonuses numeric(12, 2) not null,
    total_payout numeric(12, 2) not null,
    created_at timestamptz not null default now()
);

-- A month can only be closed once per salesperson, so payroll is never told to pay twice.
-- The database enforces this, so it holds even when two people close at the same moment.
create unique index if not exists commission_statements_one_per_month
    on commission_statements (salesperson_id, month);

-- Supabase can expose tables in the public schema through its web API. With row level
-- security on and no policies defined, that API can read and change nothing. The app is
-- unaffected because it connects as the owner of these tables.
alter table salespeople enable row level security;
alter table deals enable row level security;
alter table commission_statements enable row level security;
