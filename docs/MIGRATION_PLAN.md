# Plano de migração sem alterações destrutivas

## Fase 0 — Auditoria

- Congelar schema local.
- Mapear endpoints e funcionalidades existentes.
- Criar backups e dataset de teste.

## Fase 1 — SaaS Core

- Aplicar `schools`, memberships, planos, assinaturas e branding.
- Criar Platform Admin.
- Testar isolamento entre duas escolas.

## Fase 2 — Auth

- Migrar login para Supabase Auth.
- Associar usuários existentes a `profiles` e `school_memberships`.
- Implementar recuperação, MFA e revogação de sessões.

## Fase 3 — Operações escolares

- Migrar alunos, professores, turmas, matrículas, presença e notas.
- Executar validação de contagem e checksums.

## Fase 4 — Financeiro e LMS

- Migrar faturas, pagamentos, cursos, módulos, aulas e progresso.
- Ativar webhooks idempotentes.

## Fase 5 — Clientes

- Web Next.js usa Supabase SSR.
- Android usa Auth/PostgREST e mantém Room como cache.
- Ktor permanece para regras que ainda não foram substituídas.

## Fase 6 — Produção

- Staging completo.
- Teste RLS, carga, restauração e rollback.
- Migração por escola em lotes.
- Monitoramento e suporte intensivo.
