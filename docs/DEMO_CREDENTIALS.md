# Credenciais de demonstração

Estas credenciais pertencem apenas ao modo local incluído no código original. Não as utilize em produção.

## Backend Ktor / painel web local

Tenant: `bereano`  
Senha: `12345678`

- `admin@bereano.demo`
- `dono@bereano.demo`
- `secretaria@bereano.demo`
- `financeiro@bereano.demo`
- `professor@bereano.demo`
- `aluno@bereano.demo`
- `responsavel@bereano.demo`
- `superadmin@theos.demo`

## Android variante demo

Senha das contas locais: `123456`.

## Supabase

O Supabase não recebe uma senha fixa no repositório. Em ambiente de desenvolvimento, defina `THEOS_DEMO_PASSWORD` localmente e execute:

```bash
THEOS_ENV=development \
SUPABASE_URL=https://PROJECT.supabase.co \
SUPABASE_SERVICE_ROLE_KEY=... \
THEOS_DEMO_PASSWORD='uma-senha-temporaria-forte' \
node scripts/create-demo-users.mjs
```

Depois associe os usuários a uma escola por meio de `school_memberships`. Apague as contas de demonstração antes da produção.
