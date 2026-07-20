import { NextResponse } from "next/server";

export const dynamic = "force-dynamic";

export async function GET() {
  const required = ["NEXT_PUBLIC_SUPABASE_URL", "NEXT_PUBLIC_SUPABASE_ANON_KEY"];
  const missing = required.filter((key) => !process.env[key]);
  return NextResponse.json(
    {
      service: "theos-web-admin",
      status: missing.length === 0 ? "ready" : "misconfigured",
      missing,
      timestamp: new Date().toISOString(),
    },
    { status: missing.length === 0 ? 200 : 503 },
  );
}
