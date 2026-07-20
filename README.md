# Theos Platform

Monorepo GitHub-ready para a evolução da Theos Platform em SaaS educacional multi-tenant white label.

O pacote preserva os módulos existentes — Android Kotlin, backend Kotlin/Ktor, painel Next.js, banco PostgreSQL, financeiro, LMS, relatórios, permissões e sincronização offline — e adiciona uma trilha de migração segura para Supabase e Vercel.

## Estrutura

```text
.
├── android/            Aplicativo Android nativo com demo, cloud e white label
├── backend/            API Kotlin/Ktor preservada para regras de negócio complexas
├── web-admin/          Painel Next.js pronto para importar na Vercel
├── supabase/           Migrations, RLS, Storage, Realtime e Edge Functions
├── contracts/          Contrato OpenAPI
├── infrastructure/     Infraestrutura local legada e compatibilidade
├── scripts/            Setup, verificação, deploy e build white label
├── docs/               Arquitetura, segurança e manuais
└── .github/workflows/  CI, segurança, Supabase e Android
```

## O que foi acrescentado nesta edição

- Esquema Supabase com `schools`, memberships, planos, assinaturas, aplicações, operações escolares, financeiro e LMS.
- `school_id` em todas as entidades de domínio.
- Policies RLS para Platform Admin, School Owner, School Admin, Teacher, Student, Parent, Finance e Secretary.
- Policies específicas para impedir que um aluno veja dados de outros alunos da mesma escola.
- Buckets Supabase Storage e políticas por pasta da escola.
- Realtime em notificações, calendário, presença, notas, faturas e progresso.
- Edge Function transacional para criação de escola.
- Edge Function de webhook Stripe e adaptadores bloqueados para outros gateways até a validação oficial.
- Cliente Supabase SSR para Next.js.
- Configuração Vercel.
- Build Android white label por propriedades Gradle.
- Tema Android com cores da marca e Dark Mode global preservado.
- Templates completos de variáveis de ambiente.
- Secret scanning e documentação de credenciais.

## Começar pelo GitHub

Leia [`docs/GITHUB_SETUP.md`](docs/GITHUB_SETUP.md).

```bash
git init
git branch -M main
git add .
git commit -m "feat: bootstrap Theos Platform SaaS"
git remote add origin git@github.com:SUA_ORGANIZACAO/theos-platform.git
git push -u origin main
```

Antes do primeiro commit:

```bash
./scripts/verify-repository.sh
```

## Supabase

Leia [`docs/SUPABASE_SETUP.md`](docs/SUPABASE_SETUP.md).

```bash
supabase link --project-ref SEU_PROJECT_REF
supabase db push
supabase functions deploy create-school
supabase functions deploy payment-webhook --no-verify-jwt
```

## Vercel

Importe o repositório e escolha `web-admin` como Root Directory. Depois copie as variáveis de `.env.vercel.example` para a área segura da Vercel.

Leia [`docs/VERCEL_DEPLOY.md`](docs/VERCEL_DEPLOY.md).

## Android white label

```bash
./scripts/build-white-label.sh /caminho/school.json Debug
```

Leia [`docs/WHITE_LABEL_ANDROID.md`](docs/WHITE_LABEL_ANDROID.md).

## Desenvolvimento local existente

A stack Docker/Ktor original foi preservada:

```bash
cp .env.example .env
# Ajuste os valores locais. .env é ignorado pelo Git.
docker compose up --build
```

## Credenciais e segredos

Este repositório **não contém chaves ou senhas reais**. Isso é intencional e obrigatório para que ele possa ser colocado no GitHub com segurança.

Ele inclui:

- todos os nomes de variáveis;
- templates para Vercel, Supabase, gateways, e-mail, push e Android;
- scripts para gerar segredos de desenvolvimento;
- checklist de credenciais a obter.

Nunca coloque no GitHub:

- `SUPABASE_SERVICE_ROLE_KEY`;
- senha do banco;
- chaves secretas de pagamentos;
- tokens Vercel/GitHub/Supabase;
- senha ou arquivo de keystore Android;
- chaves privadas Firebase;
- chaves de IA.

Leia [`docs/ENVIRONMENT_VARIABLES.md`](docs/ENVIRONMENT_VARIABLES.md) e [`docs/SECURITY_SECRETS.md`](docs/SECURITY_SECRETS.md).

As credenciais locais de demonstração estão documentadas em [`docs/DEMO_CREDENTIALS.md`](docs/DEMO_CREDENTIALS.md).

## Estado real da migração

A infraestrutura Supabase está pronta para ser aplicada, mas o sistema permanece **híbrido**: as funcionalidades existentes continuam usando o backend Ktor em vários fluxos. Isso evita uma reescrita destrutiva. A migração dos clientes para Supabase deve ocorrer por etapas e com testes de equivalência.

Não considere a plataforma pronta para produção apenas por executar as migrations. Antes de vender, conclua:

- integração real dos gateways locais;
- testes automatizados de RLS;
- observabilidade e backups;
- revisão LGPD/legislação local;
- assinatura Android e publicação;
- carga, pentest e plano de resposta a incidentes.

Consulte [`docs/MIGRATION_PLAN.md`](docs/MIGRATION_PLAN.md) e [`docs/DEPLOYMENT_CHECKLIST.md`](docs/DEPLOYMENT_CHECKLIST.md).
