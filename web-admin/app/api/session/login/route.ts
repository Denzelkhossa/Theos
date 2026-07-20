import { cookies } from "next/headers";
import { NextResponse } from "next/server";

const API_URL = process.env.THEOS_API_URL ?? "http://localhost:8080/api/v1";
const ACCESS_COOKIE = "theos_access";
const REFRESH_COOKIE = "theos_refresh";

type UpstreamSession = {
  accessToken: string;
  refreshToken: string;
  expiresInSeconds: number;
  tenant: { id: string; slug: string; name: string; primaryColor?: string };
  user: { id: string; tenantId: string; name: string; email: string; role: string; status: string };
};
type Envelope<T> = { data?: T; error?: { code: string; message: string; details?: Record<string, string> }; meta?: unknown };

export async function POST(request: Request) {
  const origin = request.headers.get("origin");
  if (origin && origin !== new URL(request.url).origin) {
    return NextResponse.json({ error: { code: "CSRF_REJECTED", message: "Origem da requisição não permitida." } }, { status: 403 });
  }
  const payload = await request.json().catch(() => null);
  if (!payload) return NextResponse.json({ error: { code: "VALIDATION_ERROR", message: "Dados de acesso inválidos." } }, { status: 400 });

  const upstream = await fetch(`${API_URL}/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json", "X-Client-Platform": "web-bff" },
    body: JSON.stringify(payload),
    cache: "no-store",
  });
  const envelope = (await upstream.json().catch(() => ({ error: { code: `HTTP_${upstream.status}`, message: "Resposta inválida do servidor." } }))) as Envelope<UpstreamSession>;
  if (!upstream.ok || !envelope.data) return NextResponse.json(envelope, { status: upstream.status || 401 });

  const allowed = new Set(["TEACHER", "SECRETARY", "FINANCE", "SCHOOL_ADMIN", "SCHOOL_OWNER", "SUPER_ADMIN"]);
  if (!allowed.has(envelope.data.user.role)) {
    return NextResponse.json({ error: { code: "WEB_ROLE_NOT_ALLOWED", message: "Este perfil deve utilizar o aplicativo móvel." } }, { status: 403 });
  }

  const secure = process.env.NODE_ENV === "production";
  const store = await cookies();
  store.set(ACCESS_COOKIE, envelope.data.accessToken, {
    httpOnly: true, secure, sameSite: "lax", path: "/", maxAge: envelope.data.expiresInSeconds,
  });
  store.set(REFRESH_COOKIE, envelope.data.refreshToken, {
    httpOnly: true, secure, sameSite: "strict", path: "/api", maxAge: 60 * 60 * 24 * 30,
  });

  return NextResponse.json({
    data: { tenant: envelope.data.tenant, user: envelope.data.user },
    meta: envelope.meta,
  });
}
