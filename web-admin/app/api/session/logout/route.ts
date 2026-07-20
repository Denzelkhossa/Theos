import { cookies } from "next/headers";
import { NextResponse } from "next/server";

export async function POST() {
  const store = await cookies();
  store.set("theos_access", "", { httpOnly: true, path: "/", maxAge: 0 });
  store.set("theos_refresh", "", { httpOnly: true, path: "/api", maxAge: 0 });
  return NextResponse.json({ data: { loggedOut: true } });
}
