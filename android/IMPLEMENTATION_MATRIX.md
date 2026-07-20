# Matriz de implementação Android — 2.0 SaaS Foundation

## Implementado no aplicativo

| Módulo | Demo | Cloud |
|---|---:|---:|
| Login por função | Room | API/JWT + refresh |
| Estudante e responsável | Sim | Sessão/rotas conectadas |
| Professor e secretaria | Sim | Sessão/rotas conectadas |
| Gestão/financeiro | Sim | API para fluxos centrais |
| Cursos e aprendizagem | Sim | API + cache |
| Turmas, matrícula e presença | Sim | API + cache/fila |
| Diário e notas | Sim | API |
| Financeiro e faturas | Simulação | API; gateway externo pendente |
| White-label | Local | Branding do tenant |
| Offline | Banco local | Room cache + `sync_queue` + WorkManager |
| Notificações | Caixa local | Contratos; provedor push pendente |

## Implementado no backend do monorepo

- autenticação com access/refresh token;
- permissões server-side;
- contexto multi-tenant e PostgreSQL com RLS;
- estudantes, responsáveis, estrutura acadêmica, turmas e matrículas;
- presença, fechamento da chamada, diário e notas;
- faturas, parcelas e confirmação idempotente de pagamentos;
- LMS, CRM, branding, IA governada, marketplace e sincronização;
- auditoria de operações sensíveis.

## Requer provedor ou configuração externa

| Área | Dependência |
|---|---|
| PIX, boleto e cartão | Gateway, credenciais, webhooks e conciliação |
| E-mail/SMS/WhatsApp/push | Provedor, templates, consentimento e opt-out |
| Vídeo | Storage, upload assinado, antivírus, transcodificação e CDN |
| IA | Provedor, política de dados, custos e moderação |
| Fiscal/CNAB | Prestador e regras do país/município/banco |
| Assinatura eletrônica | Prestador e validade jurídica local |

## Critérios antes de produção

1. Compilar todos os flavors em CI com Android SDK.
2. Executar testes instrumentados e em dispositivos reais.
3. Validar isolamento entre tenants e permissões com testes de integração.
4. Configurar HTTPS, rotação de segredos e assinatura da aplicação.
5. Testar sincronização offline, idempotência e conflitos.
6. Integrar e homologar provedores externos.
7. Concluir privacidade, consentimento, retenção e auditoria.
