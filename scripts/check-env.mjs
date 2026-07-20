#!/usr/bin/env node

const requiredPublic = ["NEXT_PUBLIC_SUPABASE_URL", "NEXT_PUBLIC_SUPABASE_ANON_KEY"];
const productionOnly = ["SUPABASE_SERVICE_ROLE_KEY"];
const placeholders = /YOUR_|REPLACE|example\.invalid|change[-_ ]?me/i;

const missing = requiredPublic.filter((key) => !process.env[key]);
const unsafe = Object.entries(process.env)
  .filter(([key, value]) => (requiredPublic.includes(key) || productionOnly.includes(key)) && value && placeholders.test(value))
  .map(([key]) => key);

if (missing.length) {
  console.error(`Missing environment variables: ${missing.join(", ")}`);
  process.exit(1);
}
if (process.env.NODE_ENV === "production" && unsafe.length) {
  console.error(`Production variables still contain placeholders: ${unsafe.join(", ")}`);
  process.exit(1);
}
console.log("Environment validation passed.");
