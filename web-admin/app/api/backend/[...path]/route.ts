import { cookies } from "next/headers";
import { NextResponse } from "next/server";

const API_URL = process.env.THEOS_API_URL ?? "http://localhost:8080/api/v1";
const ACCESS_COOKIE = "theos_access";
const REFRESH_COOKIE = "theos_refresh";

type RefreshSession = { accessToken: string; refreshToken: string; expiresInSeconds: number };
type Envelope<T> = { data?: T; error?: { code: string; message: string } };

function sameOrigin(request: Request): boolean {
  const origin = request.headers.get("origin");
  if (!origin) return true;
  return origin === new URL(request.url).origin;
}

async function refreshTokens(): Promise<string | null> {
  const store = await cookies();
  const refreshToken = store.get(REFRESH_COOKIE)?.value;
  if (!refreshToken) return null;
  const response = await fetch(`${API_URL}/auth/refresh`, {
    method: "POST",
    headers: { "Content-Type": "application/json", "X-Client-Platform": "web-bff" },
    body: JSON.stringify({ refreshToken }),
    cache: "no-store",
  });
  const envelope = (await response.json().catch(() => ({}))) as Envelope<RefreshSession>;
  if (!response.ok || !envelope.data) {
    store.set(ACCESS_COOKIE, "", { httpOnly: true, path: "/", maxAge: 0 });
    store.set(REFRESH_COOKIE, "", { httpOnly: true, path: "/api", maxAge: 0 });
    return null;
  }
  const secure = process.env.NODE_ENV === "production";
  store.set(ACCESS_COOKIE, envelope.data.accessToken, {
    httpOnly: true, secure, sameSite: "lax", path: "/", maxAge: envelope.data.expiresInSeconds,
  });
  store.set(REFRESH_COOKIE, envelope.data.refreshToken, {
    httpOnly: true, secure, sameSite: "strict", path: "/api", maxAge: 60 * 60 * 24 * 30,
  });
  return envelope.data.accessToken;
}

function forwardedHeaders(request: Request, token: string) {
  const headers = new Headers();
  const contentType = request.headers.get("content-type");
  if (contentType) headers.set("Content-Type", contentType);
  headers.set("Authorization", `Bearer ${token}`);
  headers.set("X-Client-Platform", "web-bff");
  return headers;
}

async function forward(request: Request, path: string, token: string, body: ArrayBuffer | undefined) {
  const query = new URL(request.url).search;
  return fetch(`${API_URL}/${path}${query}`, {
    method: request.method,
    headers: forwardedHeaders(request, token),
    body: request.method === "GET" || request.method === "HEAD" ? undefined : body,
    cache: "no-store",
  });
}

async function handler(request: Request, context: { params: Promise<{ path: string[] }> }) {
  if (!["GET", "HEAD"].includes(request.method) && !sameOrigin(request)) {
    return NextResponse.json({ error: { code: "CSRF_REJECTED", message: "Origem da requisição não permitida." } }, { status: 403 });
  }
  const { path } = await context.params;
  const store = await cookies();
  const accessToken = store.get(ACCESS_COOKIE)?.value;
  if (!accessToken) return NextResponse.json({ error: { code: "UNAUTHENTICATED", message: "Sessão expirada. Entre novamente." } }, { status: 401 });
  const body = request.method === "GET" || request.method === "HEAD" ? undefined : await request.arrayBuffer();
  let upstream = await forward(request, path.join("/"), accessToken, body);
  if (upstream.status === 401) {
    const renewed = await refreshTokens();
    if (!renewed) return NextResponse.json({ error: { code: "UNAUTHENTICATED", message: "Sessão expirada. Entre novamente." } }, { status: 401 });
    upstream = await forward(request, path.join("/"), renewed, body);
  }
  const responseBody = await upstream.arrayBuffer();
  return new NextResponse(responseBody, {
    status: upstream.status,
    headers: { "Content-Type": upstream.headers.get("content-type") ?? "application/json" },
  });
}

export const GET = handler;
export const POST = handler;
export const PUT = handler;
export const PATCH = handler;
export const DELETE = handler;
