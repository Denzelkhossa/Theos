export type ApiError = { code: string; message: string; details?: Record<string, string> };
export type ApiEnvelope<T> = { data?: T; error?: ApiError; meta?: { nextCursor?: string; total?: number } };

export type SessionProfile = {
  tenant: { id: string; slug: string; name: string; primaryColor?: string };
  user: { id: string; tenantId: string; name: string; email: string; role: string; status: string };
};

type LoginEnvelope = ApiEnvelope<SessionProfile>;
const PROFILE_KEY = "theos.profile";

export function getSession(): SessionProfile | null {
  if (typeof window === "undefined") return null;
  const raw = window.localStorage.getItem(PROFILE_KEY);
  if (!raw) return null;
  try { return JSON.parse(raw) as SessionProfile; } catch { return null; }
}

function saveProfile(profile: SessionProfile) {
  window.localStorage.setItem(PROFILE_KEY, JSON.stringify(profile));
}

export function updateSessionProfile(profile: SessionProfile) {
  if (typeof window !== "undefined") saveProfile(profile);
}

export async function clearSession() {
  if (typeof window !== "undefined") window.localStorage.removeItem(PROFILE_KEY);
  await fetch("/api/session/logout", { method: "POST", credentials: "same-origin" }).catch(() => undefined);
}

async function readEnvelope<T>(response: Response): Promise<ApiEnvelope<T>> {
  const body = (await response.json().catch(() => ({ error: { code: `HTTP_${response.status}`, message: "Resposta inválida do servidor." } }))) as ApiEnvelope<T>;
  if (!response.ok || body.error) throw new Error(body.error?.message ?? `Falha HTTP ${response.status}`);
  return body;
}

export async function login(tenantSlug: string, email: string, password: string): Promise<SessionProfile> {
  const response = await fetch("/api/session/login", {
    method: "POST",
    credentials: "same-origin",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ tenantSlug, email, password }),
  });
  const envelope = (await readEnvelope<SessionProfile>(response)) as LoginEnvelope;
  if (!envelope.data) throw new Error("Sessão não recebida.");
  saveProfile(envelope.data);
  return envelope.data;
}

export async function api<T>(path: string, init: RequestInit = {}): Promise<ApiEnvelope<T>> {
  const headers = new Headers(init.headers);
  if (!headers.has("Content-Type") && init.body != null) headers.set("Content-Type", "application/json");
  const response = await fetch(`/api/backend${path}`, {
    ...init,
    credentials: "same-origin",
    headers,
    cache: "no-store",
  });
  if (response.status === 401 && typeof window !== "undefined") {
    window.localStorage.removeItem(PROFILE_KEY);
  }
  return readEnvelope<T>(response);
}
