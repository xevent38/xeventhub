# xeventhub push notifications (Supabase + Firebase)

This repository contains the notification database migration and the Supabase Edge Function that sends Android push notifications through Firebase Cloud Messaging (FCM).

## Event types

- `new_post`: a new post
- `new_video`: a new video
- `comment`: a comment on content
- `like`: a heart/like on content

## 1. Apply the database migration

Open the SQL Editor for the Supabase project `wudsmdoyvwzekwtniuuv` and run the contents of:

`supabase/migrations/20261220180000_xeventhub_notifications.sql`

The migration is additive. It creates/updates:
- `notification_devices`: Android FCM tokens by Supabase Auth user.
- `notifications`: the in-app notification inbox with per-user duplicate protection.
- `notification_preferences`: per-user switches for each event type.

Do not put a Supabase service-role key in the Android app or website JavaScript.

## 2. Create Firebase Cloud Messaging credentials

In the Firebase console:
1. Create or select a Firebase project.
2. Add an Android app for each package that will receive push. The current app variants use `com.xeventhub.app.arm32` and `com.xeventhub.app.arm64`.
3. Enable Firebase Cloud Messaging.
4. Create a service-account key for server-side FCM HTTP v1.
5. Keep the downloaded JSON private. Never commit it to GitHub or send it in chat.

The current APK does not yet contain Firebase configuration or FCM token registration. Add the Firebase Android configuration before expecting phones to appear in `notification_devices`.

## 3. Deploy the Supabase Edge Function

Deploy `supabase/functions/notify-users/index.ts` as the function named `notify-users`.

Set these Edge Function secrets in the Supabase dashboard:
- `XEVENTHUB_PUSH_SECRET`: a new random secret used only by the trusted content backend.
- `FCM_SERVICE_ACCOUNT_JSON`: the complete Firebase service-account JSON, stored as a secret.

Supabase Edge Functions provide `SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY` automatically. Confirm they are present in the function environment. The function is configured with `verify_jwt = false`; it validates the private `x-xeventhub-push-secret` header instead.

## 4. Call the function from the trusted content backend

Only server-side code should call the function. Do not expose `XEVENTHUB_PUSH_SECRET` in a browser or APK.

Endpoint:
`https://wudsmdoyvwzekwtniuuv.supabase.co/functions/v1/notify-users`

Example request body:

```json
{
  "user_ids": ["SUPABASE_AUTH_USER_UUID"],
  "actor_id": "SUPABASE_AUTH_ACTOR_UUID",
  "event_type": "new_post",
  "entity_type": "post",
  "entity_id": "POST_ID",
  "event_key": "new_post:POST_ID:RECIPIENT_UUID",
  "title": "Nova publicação",
  "body": "Uma nova publicação foi compartilhada.",
  "target_url": "/post/POST_ID"
}
```

Send the secret in the `x-xeventhub-push-secret` header. The `user_ids` must be UUIDs from this Supabase project's `auth.users`, not IDs from a different auth provider/project. Send one request per event with the actual recipient list. The function excludes the actor, applies each recipient's notification preferences, saves rows once, and sends FCM to registered devices.

For new posts/videos, the content backend must resolve the followers/subscribers who should be notified. For comments and likes, it should resolve the content owner. No follower table or content tables exist in this Supabase project's `public` schema yet, so those recipient queries cannot be generated from this project alone.

## 5. What is still required before live delivery

The SQL schema and server-side push sender are prepared, but they are not yet a live end-to-end system. These dependencies remain:

1. Move or connect the xeventhub posts, videos, comments, likes, and user identities to this Supabase project. The current public website uses a separate backend; IDs from that backend cannot be used as foreign keys in this project's `auth.users`.
2. Add Firebase configuration and FCM token registration to the Android APK, then register each signed-in user's token in `notification_devices`.
3. Make the trusted content backend call `notify-users` when content events occur.
4. Test on two accounts/devices: create a post/video, comment, and like; confirm only the intended recipient receives each notification once.

The Android APK currently has a local notification channel and a secure WebView bridge, but those features alone do not receive push notifications when the app is closed.
