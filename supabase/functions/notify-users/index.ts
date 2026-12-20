import { serve } from "https://deno.land/std@0.224.0/http/server.ts";

type EventType = "new_post" | "new_video" | "comment" | "like";

type PushRequest = {
  user_ids: string[];
  actor_id?: string | null;
  event_type: EventType;
  entity_type?: string | null;
  entity_id?: string | null;
  event_key?: string;
  title: string;
  body?: string;
  target_url?: string;
};

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type, x-xeventhub-push-secret",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

const encoder = new TextEncoder();

function json(data: unknown, status = 200) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

function base64Url(bytes: Uint8Array): string {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");
}

function pemToArrayBuffer(pem: string): ArrayBuffer {
  const base64 = pem
    .replace("-----BEGIN PRIVATE KEY-----", "")
    .replace("-----END PRIVATE KEY-----", "")
    .replace(/\s/g, "");
  const binary = atob(base64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return bytes.buffer;
}

async function getFcmAccessToken(serviceAccount: Record<string, string>): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  const header = base64Url(encoder.encode(JSON.stringify({ alg: "RS256", typ: "JWT" })));
  const claims = base64Url(encoder.encode(JSON.stringify({
    iss: serviceAccount.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 3600,
  })));
  const unsignedJwt = `${header}.${claims}`;
  const key = await crypto.subtle.importKey(
    "pkcs8",
    pemToArrayBuffer(serviceAccount.private_key),
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const signature = new Uint8Array(
    await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, encoder.encode(unsignedJwt)),
  );
  const assertion = `${unsignedJwt}.${base64Url(signature)}`;

  const response = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion,
    }),
  });
  const result = await response.json();
  if (!response.ok || !result.access_token) {
    throw new Error(`FCM OAuth failed: ${result.error_description ?? result.error ?? response.status}`);
  }
  return result.access_token as string;
}

async function rest(
  path: string,
  method: string,
  serviceKey: string,
  body?: unknown,
  prefer?: string,
) {
  const headers: Record<string, string> = {
    apikey: serviceKey,
    Authorization: `Bearer ${serviceKey}`,
    "Content-Type": "application/json",
  };
  if (prefer) headers.Prefer = prefer;
  const response = await fetch(`${Deno.env.get("SUPABASE_URL")}/rest/v1/${path}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  const text = await response.text();
  if (!response.ok) throw new Error(`Supabase REST ${response.status}: ${text.slice(0, 500)}`);
  return text ? JSON.parse(text) : null;
}

function preferenceColumn(type: EventType): string {
  switch (type) {
    case "new_post": return "new_posts";
    case "new_video": return "new_videos";
    case "comment": return "comments";
    case "like": return "likes";
  }
}

async function sendFcm(
  projectId: string,
  accessToken: string,
  deviceToken: string,
  notification: { id: string; title: string; body: string; target_url: string; event_type: string },
) {
  const response = await fetch(
    `https://fcm.googleapis.com/v1/projects/${projectId}/messages:send`,
    {
      method: "POST",
      headers: {
        Authorization: `Bearer ${accessToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        message: {
          token: deviceToken,
          notification: {
            title: notification.title,
            body: notification.body,
          },
          data: {
            notificationId: notification.id,
            eventType: notification.event_type,
            targetUrl: notification.target_url || "/",
          },
          android: {
            priority: "HIGH",
            notification: { channel_id: "xeventhub_updates" },
          },
        },
      }),
    },
  );
  const result = await response.json();
  return { ok: response.ok, result };
}

serve(async (request) => {
  if (request.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (request.method !== "POST") return json({ error: "Method not allowed" }, 405);

  const expectedSecret = Deno.env.get("XEVENTHUB_PUSH_SECRET");
  const receivedSecret = request.headers.get("x-xeventhub-push-secret");
  if (!expectedSecret || !receivedSecret || receivedSecret !== expectedSecret) {
    return json({ error: "Unauthorized" }, 401);
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  const serviceAccountRaw = Deno.env.get("FCM_SERVICE_ACCOUNT_JSON");
  if (!supabaseUrl || !serviceKey || !serviceAccountRaw) {
    return json({ error: "Missing Supabase or Firebase function secrets" }, 500);
  }

  try {
    const payload = await request.json() as PushRequest;
    const allowed: EventType[] = ["new_post", "new_video", "comment", "like"];
    if (!allowed.includes(payload.event_type)) return json({ error: "Invalid event_type" }, 400);
    if (!Array.isArray(payload.user_ids) || payload.user_ids.length === 0) {
      return json({ error: "user_ids must contain at least one recipient" }, 400);
    }
    if (!payload.title?.trim()) return json({ error: "title is required" }, 400);

    const userIds = [...new Set(payload.user_ids)]
      .filter((id) => id !== payload.actor_id)
      .slice(0, 500);
    if (userIds.length === 0) return json({ created: 0, sent: 0, reason: "No recipients after excluding actor" });

    const prefs = await rest(
      `notification_preferences?select=user_id,${preferenceColumn(payload.event_type)}&user_id=in.(${userIds.join(",")})`,
      "GET",
      serviceKey,
    ) as Array<Record<string, unknown>>;
    const disabled = new Set(
      prefs.filter((row) => row[preferenceColumn(payload.event_type)] === false)
        .map((row) => String(row.user_id)),
    );
    const recipients = userIds.filter((id) => !disabled.has(id));
    if (recipients.length === 0) return json({ created: 0, sent: 0, reason: "All recipients disabled this notification type" });

    const stableEventKey = payload.event_key?.trim()
      || `${payload.event_type}:${payload.entity_type ?? "content"}:${payload.entity_id ?? crypto.randomUUID()}:${payload.actor_id ?? "system"}`;
    const rows = recipients.map((userId) => ({
      user_id: userId,
      actor_id: payload.actor_id ?? null,
      event_type: payload.event_type,
      entity_type: payload.entity_type ?? null,
      entity_id: payload.entity_id ?? null,
      event_key: stableEventKey,
      title: payload.title.trim().slice(0, 120),
      body: (payload.body ?? "").trim().slice(0, 500),
      target_url: payload.target_url ?? "/",
    }));

    const inserted = await rest(
      "notifications?on_conflict=user_id,event_key",
      "POST",
      serviceKey,
      rows,
      "resolution=ignore-duplicates,return=representation",
    ) as Array<Record<string, unknown>>;
    if (!inserted?.length) return json({ created: 0, sent: 0, duplicate: true });

    const insertedUserIds = [...new Set(inserted.map((row) => String(row.user_id)))];
    const tokenQuery = new URLSearchParams({
      select: "user_id,fcm_token",
      user_id: `in.(${insertedUserIds.join(",")})`,
    });
    const devices = await rest(
      `notification_devices?${tokenQuery.toString()}`,
      "GET",
      serviceKey,
    ) as Array<{ user_id: string; fcm_token: string }>;

    if (!devices.length) {
      return json({ created: inserted.length, sent: 0, note: "No FCM device tokens registered yet" });
    }

    const serviceAccount = JSON.parse(serviceAccountRaw) as Record<string, string>;
    const accessToken = await getFcmAccessToken(serviceAccount);
    const byUser = new Map(inserted.map((row) => [String(row.user_id), row]));
    let sent = 0;
    let failed = 0;
    const errors: string[] = [];

    for (const device of devices) {
      const row = byUser.get(device.user_id);
      if (!row) continue;
      const result = await sendFcm(serviceAccount.project_id, accessToken, device.fcm_token, {
        id: String(row.id),
        title: String(row.title),
        body: String(row.body ?? ""),
        target_url: String(row.target_url ?? "/"),
        event_type: String(row.event_type),
      });
      if (result.ok) {
        sent++;
      } else {
        failed++;
        const message = JSON.stringify(result.result);
        errors.push(message.slice(0, 250));
        if (message.includes("UNREGISTERED") || message.includes("registration-token-not-registered")) {
          await rest(
            `notification_devices?fcm_token=eq.${encodeURIComponent(device.fcm_token)}`,
            "DELETE",
            serviceKey,
          ).catch(() => null);
        }
      }
    }

    return json({ created: inserted.length, sent, failed, errors: errors.slice(0, 5) });
  } catch (error) {
    console.error("xeventhub push error:", error);
    return json({ error: error instanceof Error ? error.message : "Unexpected error" }, 500);
  }
});
