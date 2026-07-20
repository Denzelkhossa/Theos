# Variáveis e credenciais necessárias

## Públicas no cliente

Estas podem ser usadas no navegador/Android:

- `NEXT_PUBLIC_SUPABASE_URL`
- `NEXT_PUBLIC_SUPABASE_ANON_KEY`
- `THEOS_SUPABASE_URL`
- `THEOS_SUPABASE_ANON_KEY`
- Chaves publicáveis dos gateways.

A chave `anon` não substitui segurança: as Policies RLS são obrigatórias.

## Exclusivas do servidor

Nunca expor no GitHub, browser ou APK:

- `SUPABASE_SERVICE_ROLE_KEY`
- `SUPABASE_DB_PASSWORD`
- `DATABASE_URL`
- `STRIPE_SECRET_KEY`
- `STRIPE_WEBHOOK_SECRET`
- Tokens Mercado Pago/Flutterwave/Paystack/Asaas.
- SMTP password.
- Firebase private key.
- Chaves de IA.
- Tokens Vercel/GitHub/Supabase CLI.
- Senhas do keystore Android.

## Onde guardar

- Vercel: Environment Variables.
- Supabase: Project Secrets / Edge Function secrets.
- GitHub: Actions Secrets.
- Desenvolvimento: `.env.local`, ignorado pelo Git.

Execute `python scripts/generate-dev-secrets.py` para gerar segredos locais aleatórios.
