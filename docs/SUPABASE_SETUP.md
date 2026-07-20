# Configuração do Supabase

## Criar projeto

Crie três projetos separados: development, staging e production. Guarde a senha do banco num gestor de segredos.

## Aplicar migrations

```bash
supabase login
supabase link --project-ref SEU_PROJECT_REF
supabase db push
```

Ou use:

```bash
source .env.supabase.local
./scripts/setup-supabase.sh
```

## Auth

Ative confirmação de e-mail e configure:

- Site URL do painel.
- URLs de callback da Vercel.
- Deep link Android `theos://auth/callback`.
- SMTP próprio em produção.
- MFA para administradores.

## Edge Functions

```bash
supabase secrets set \
  STRIPE_SECRET_KEY=... \
  STRIPE_WEBHOOK_SECRET=... \
  MERCADOPAGO_WEBHOOK_SECRET=... \
  FLUTTERWAVE_WEBHOOK_SECRET=... \
  PAYSTACK_WEBHOOK_SECRET=...

supabase functions deploy create-school
supabase functions deploy payment-webhook --no-verify-jwt
```

`payment-webhook` não usa JWT porque gateways externos não possuem sessão Supabase. A validação deve ser feita pela assinatura oficial do provedor. O adaptador Stripe está mapeado; os demais estão bloqueados por segredo genérico até receberem o mapeamento oficial.

## Storage

As migrations criam:

- `public-assets`
- `school-documents`
- `course-videos`
- `application-documents`

O primeiro segmento do caminho deve ser o UUID da escola. Exemplo:

```text
school-documents/<school_id>/students/<student_id>/identity.pdf
```

## Primeiro Platform Admin

1. Crie o utilizador em Authentication.
2. Copie o UUID.
3. Execute no SQL Editor usando uma sessão administrativa:

```sql
insert into public.platform_admins(user_id) values ('UUID_DO_UTILIZADOR');
```
