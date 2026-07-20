# Arquitetura híbrida Supabase

```text
Android / Next.js
       |
       +--> Supabase Auth
       +--> PostgREST + RLS
       +--> Realtime
       +--> Storage
       +--> Edge Functions
       |
       +--> Kotlin/Ktor (regras complexas, integrações e jobs)
```

O backend Ktor foi preservado. A migração deve ser progressiva:

1. Supabase Auth e perfis.
2. `schools` e memberships.
3. Acadêmico e financeiro com RLS.
4. Storage e Realtime.
5. Remover endpoints Ktor somente quando houver equivalência funcional e testes.

## Isolamento

Toda tabela de domínio possui `school_id`. As políticas usam a associação entre `auth.uid()` e `school_memberships`. Alunos e responsáveis têm políticas mais restritas para impedir acesso a outros estudantes da mesma escola.

## Service role

A `service_role` ignora RLS. Ela só pode existir em Edge Functions, backend Ktor e rotas server-only. Todas as operações realizadas por ela devem validar assinatura, usuário e escopo antes de gravar dados.
