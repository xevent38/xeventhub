-- xeventhub push notification foundation
-- Apply in Supabase SQL Editor. This migration is additive and preserves existing rows.

create table if not exists public.notification_devices (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  fcm_token text not null,
  platform text not null default 'android',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (user_id, fcm_token)
);

alter table public.notification_devices
  add column if not exists platform text not null default 'android',
  add column if not exists created_at timestamptz not null default now(),
  add column if not exists updated_at timestamptz not null default now();

create table if not exists public.notifications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  actor_id uuid references auth.users(id) on delete set null,
  event_type text not null check (event_type in ('new_post', 'new_video', 'comment', 'like')),
  entity_type text,
  entity_id text,
  event_key text,
  title text not null,
  body text,
  target_url text,
  created_at timestamptz not null default now(),
  read_at timestamptz,
  unique (user_id, event_key)
);

alter table public.notifications
  add column if not exists actor_id uuid references auth.users(id) on delete set null,
  add column if not exists event_type text,
  add column if not exists entity_type text,
  add column if not exists entity_id text,
  add column if not exists event_key text,
  add column if not exists title text,
  add column if not exists body text,
  add column if not exists target_url text,
  add column if not exists created_at timestamptz not null default now(),
  add column if not exists read_at timestamptz;

create unique index if not exists notifications_user_event_key_unique
  on public.notifications (user_id, event_key)
  where event_key is not null;

create index if not exists notifications_user_created_idx
  on public.notifications (user_id, created_at desc);

create table if not exists public.notification_preferences (
  user_id uuid primary key references auth.users(id) on delete cascade,
  new_posts boolean not null default true,
  new_videos boolean not null default true,
  comments boolean not null default true,
  likes boolean not null default true,
  updated_at timestamptz not null default now()
);

alter table public.notification_devices enable row level security;
alter table public.notifications enable row level security;
alter table public.notification_preferences enable row level security;

drop policy if exists "Users manage own devices" on public.notification_devices;
create policy "Users manage own devices"
  on public.notification_devices for all to authenticated
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

drop policy if exists "Users read own notifications" on public.notifications;
create policy "Users read own notifications"
  on public.notifications for select to authenticated
  using (auth.uid() = user_id);

drop policy if exists "Users update own notifications" on public.notifications;
create policy "Users update own notifications"
  on public.notifications for update to authenticated
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

drop policy if exists "Users delete own notifications" on public.notifications;
create policy "Users delete own notifications"
  on public.notifications for delete to authenticated
  using (auth.uid() = user_id);

drop policy if exists "Users manage own notification preferences" on public.notification_preferences;
create policy "Users manage own notification preferences"
  on public.notification_preferences for all to authenticated
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id);

grant select, insert, update, delete on public.notification_devices to authenticated;
grant select, update, delete on public.notifications to authenticated;
grant select, insert, update, delete on public.notification_preferences to authenticated;
revoke insert on public.notifications from anon, authenticated;
grant insert, select on public.notifications to service_role;
grant select on public.notification_devices, public.notification_preferences to service_role;

comment on table public.notification_devices is 'FCM device tokens for xeventhub Android push notifications.';
comment on table public.notifications is 'Per-user xeventhub notification inbox; event_key prevents duplicate events.';
comment on table public.notification_preferences is 'Per-user controls for posts, videos, comments, and likes notifications.';
