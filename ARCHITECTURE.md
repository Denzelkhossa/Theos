# Arquitetura da Theos Platform

## Visão geral

```text
Android nativo                    Painel Web Next.js
     |                                  |
     | HTTPS + JWT                 BFF + cookies HttpOnly
     |                                  |
     +--------------- API Kotlin/Ktor --+
                          |
               autorização + auditoria
                          |
       PostgreSQL/RLS   Redis   S3/MinIO   filas/workers
```

## Responsabilidades

- **Android:** experiência do aluno, responsável e professor; operações rápidas; cache offline.
- **Web:** fluxos densos da secretaria, direção, financeiro e coordenação.
- **API:** regras de negócio, autenticação, autorização, idempotência e auditoria.
- **PostgreSQL:** fonte de verdade; o Room nunca é autoridade no modo cloud.

## Multi-tenancy

As tabelas de domínio carregam `tenant_id`. Cada transação de banco configura `app.tenant_id` e `app.is_superadmin`; as políticas RLS reforçam o filtro. O usuário HTTP (`theos_app`) não é proprietário das tabelas e não possui `BYPASSRLS`. Migrações usam uma conta separada.

O isolamento deve existir em quatro camadas:

1. JWT validado contém usuário, função e tenant.
2. Repositório exige permissão e relacionamento acadêmico.
3. SQL filtra explicitamente pelo tenant.
4. PostgreSQL RLS rejeita acesso cruzado mesmo diante de erro de consulta.

## Autenticação e sessão

- Senhas com BCrypt.
- JWT de acesso de curta duração.
- Refresh token aleatório, armazenado somente por hash e rotacionado a cada uso.
- No painel web, tokens são guardados em cookies `HttpOnly`; o BFF encaminha chamadas à API e renova a sessão em caso de `401`.
- No Android, tokens ficam em DataStore privado e nunca em código-fonte ou logs.

## Offline-first no Android

```text
UI → Repository → Room/cache → sync_queue → WorkManager → API → PostgreSQL
                                      ↑                       |
                                      └──── pull por cursor ──┘
```

Cada operação possui `clientOperationId`, tamanho máximo e tipo permitido. O servidor revalida vínculo, tenant, estado da entidade e permissão. Conflitos são retornados de forma explícita.

## Módulos de domínio

- Identidade, tenants, planos e branding.
- Admissão, alunos, responsáveis e consentimentos.
- Estrutura acadêmica, matrículas, frequência, diário e notas.
- Financeiro, faturas e pagamentos.
- LMS, conteúdo, progresso e certificados.
- CRM, IA governada e marketplace.
- Notificações, integrações, auditoria e sincronização.

## Evolução recomendada

A próxima camada deve introduzir workers assíncronos para vídeo, notificações, IA e conciliação financeira; adapters por gateway; storage assinado; observabilidade distribuída; e testes de contrato/integração executados contra PostgreSQL real.
