-- Metots Full Telegram Schema (Ready to push to Supabase later)
create table if not exists public.metots_profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  username text unique not null,
  full_name text not null default '',
  bio text not null default '',
  phone text not null default '',
  avatar_url text,
  is_verified boolean not null default false,
  is_online boolean not null default false,
  last_seen timestamptz not null default now()
);

create table if not exists public.metots_chats (
  id uuid primary key default gen_random_uuid(),
  user_a uuid not null references public.metots_profiles(id) on delete cascade,
  user_b uuid not null references public.metots_profiles(id) on delete cascade,
  folder text not null default 'personal',
  pinned boolean not null default false,
  muted boolean not null default false,
  unread_count int not null default 0,
  last_message text,
  last_at timestamptz not null default now(),
  unique (user_a, user_b)
);

create table if not exists public.metots_messages (
  id uuid primary key default gen_random_uuid(),
  client_id uuid not null,
  chat_id uuid not null references public.metots_chats(id) on delete cascade,
  sender_id uuid not null references public.metots_profiles(id) on delete cascade,
  kind text not null default 'text',
  body text,
  media_urls jsonb not null default '[]'::jsonb,
  voice_duration_sec int not null default 0,
  reply_to_text text,
  reaction text,
  is_read boolean not null default false,
  created_at timestamptz not null default now(),
  unique (sender_id, client_id)
);

create table if not exists public.metots_calls (
  id uuid primary key default gen_random_uuid(),
  caller_id uuid not null references public.metots_profiles(id) on delete cascade,
  callee_id uuid not null references public.metots_profiles(id) on delete cascade,
  call_type text not null default 'voice',
  status text not null default 'completed',
  duration_sec int not null default 0,
  created_at timestamptz not null default now()
);
