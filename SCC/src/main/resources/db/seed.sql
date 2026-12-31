-- Sample month for development: Amina Dlamini, December 2026.
-- Run after schema.sql. Rows that already exist are left alone, so this is safe to rerun.
-- The four deals total 62,000, which reaches all three commission tiers.

insert into salespeople (id, name, plan_code, monthly_quota) values
    ('sp-amina', 'Amina Dlamini', 'TIERED', 50000.00)
on conflict (id) do nothing;

insert into deals (id, salesperson_id, product, amount, close_date, new_logo) values
    ('deal-001', 'sp-amina', 'CRM Licence',      25000.00, '2026-12-03', true),
    ('deal-002', 'sp-amina', 'Support Contract', 18000.00, '2026-12-10', false),
    ('deal-003', 'sp-amina', 'Analytics Add-on', 12000.00, '2026-12-17', false),
    ('deal-004', 'sp-amina', 'Training Package',  7000.00, '2026-12-22', false)
on conflict (id) do nothing;
