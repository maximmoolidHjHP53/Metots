create table if not exists public.metots_messages (
  id uuid primary key default gen_random_uuid(),
  sender_id uuid not null references auth.users(id) on delete cascade,
  body text not null,
  created_at timestamptz not null default now()
);
alter table public.metots_messages enable row level security;
create policy "auth_rw" on public.metots_messages for all to authenticated using (true) with check (auth.uid() = sender_id);
