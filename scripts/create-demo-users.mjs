#!/usr/bin/env node

const url = process.env.SUPABASE_URL;
const serviceRole = process.env.SUPABASE_SERVICE_ROLE_KEY;
const password = process.env.THEOS_DEMO_PASSWORD;
if (!url || !serviceRole || !password) {
  throw new Error("Set SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY and THEOS_DEMO_PASSWORD.");
}
if (process.env.THEOS_ENV === "production") throw new Error("Demo user creation is disabled in production.");

const users = [
  ["owner@demo.theos.local", "Dono Demo"],
  ["admin@demo.theos.local", "Admin Demo"],
  ["teacher@demo.theos.local", "Professor Demo"],
  ["student@demo.theos.local", "Aluno Demo"],
  ["parent@demo.theos.local", "Responsável Demo"],
];

for (const [email, fullName] of users) {
  const response = await fetch(`${url}/auth/v1/admin/users`, {
    method: "POST",
    headers: {
      apikey: serviceRole,
      Authorization: `Bearer ${serviceRole}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({
      email,
      password,
      email_confirm: true,
      user_metadata: { full_name: fullName },
    }),
  });

  const body = await response.json().catch(() => ({}));
  if (!response.ok && !String(body?.msg ?? body?.message ?? "").toLowerCase().includes("already")) {
    throw new Error(`Failed to create ${email}: ${JSON.stringify(body)}`);
  }
  console.log(response.ok ? `Created ${email}` : `Skipped ${email}`);
}
