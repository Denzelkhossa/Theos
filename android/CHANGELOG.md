# Changelog Android

## 2.0.0-saas-foundation

- Corrigido o Dark Mode para usar a configuração global do tema.
- Adicionados flavors `demo` e `cloud`.
- Adicionado cliente Ktor para a API multi-tenant.
- Adicionadas sessão remota, renovação de token e tenant no DataStore.
- Room passou a funcionar também como cache na variante cloud.
- Adicionadas `sync_queue`, migração Room 2→3 e sincronização com WorkManager.
- Adicionados os perfis `GUARDIAN` e `SECRETARY`.
- Adicionadas navegação e dashboards próprios para responsável e secretaria.
- Rejeitados papéis e estados remotos desconhecidos em vez de assumir estudante/ativo.
- Atualizadas as operações de presença, diário, notas, matrícula e financeiro para os contratos da API.
- Corrigidos campos opcionais de planos e responsáveis.
- Atualizados os textos e documentos para refletir a arquitetura cloud existente.

## 1.1.0-school-operations

- Adicionado formulário público de admissão.
- Adicionados responsáveis e ligação ao estudante.
- Aprovação de candidatura cria conta convidada e fatura.
- Adicionados planos de mensalidade, faturas, estados e pagamento local.
- Cupons percentuais e de valor fixo com validade e limite.
- Adicionadas turmas, membros, sessões e registros de presença.
- Ausência/atraso gera comunicação ao responsável.
- Adicionadas notas, períodos, feedback e indicadores acadêmicos.
- Adicionado gestor de vídeo com picker Android, processamento e analytics.
- Adicionada exportação CSV por `FileProvider`.
- Room atualizado para versão 2 com migração explícita.
- Reforçada autorização por função e isolamento por escola.
- Removido bloqueio obrigatório de orientação vertical.
