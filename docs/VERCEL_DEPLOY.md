# Deploy do painel Web na Vercel

## Importação

1. Importe o repositório GitHub na Vercel.
2. Em **Root Directory**, selecione `web-admin`.
3. Framework: Next.js.
4. Install Command: `npm install`.
5. Build Command: `npm run build`.
6. Output: padrão do Next.js.

## Variáveis

Copie as chaves de `.env.vercel.example` para **Project Settings → Environment Variables**. Configure valores separados para Development, Preview e Production.

Variáveis mínimas:

- `NEXT_PUBLIC_APP_URL`
- `NEXT_PUBLIC_SUPABASE_URL`
- `NEXT_PUBLIC_SUPABASE_ANON_KEY`
- `SUPABASE_SERVICE_ROLE_KEY` — apenas rotas de servidor; nunca prefixar com `NEXT_PUBLIC_`.
- `THEOS_API_URL` — quando o backend Kotlin estiver ativo.

Depois do deploy, confirme:

```text
https://SEU_DOMINIO/api/health
```

A resposta deve ser `ready`.

## Domínio

Configure o domínio principal e subdomínios. Para white label por domínio, mantenha um registro de domínio verificado por escola e resolva o tenant no middleware/servidor, nunca por valor enviado livremente pelo cliente.
