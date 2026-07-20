# Segurança, Privacidade e LGPD

## Controles presentes

- Senhas com BCrypt.
- Access token curto e refresh token rotativo armazenado por hash.
- Permissões verificadas no backend.
- Filtros de tenant e Row-Level Security com `FORCE ROW LEVEL SECURITY`.
- Usuário runtime sem propriedade das tabelas.
- Auditoria para mutações sensíveis.
- Limites de lote/tamanho na sincronização offline.
- Tokens web em cookies `HttpOnly`; somente perfil não sensível fica no `localStorage`.
- Credenciais de gateways e IA fora dos clientes.

## Bloqueadores antes da produção

- HTTPS/HSTS, domínio e certificados gerenciados.
- Segredos em secret manager e rotação documentada.
- MFA para direção, financeiro e superadministrador.
- Rate limiting, proteção contra credential stuffing e bloqueio adaptativo.
- CSRF/origin validation no BFF e política CORS restrita.
- Verificação de assinatura e idempotência de webhooks.
- Criptografia de backups e testes periódicos de restauração.
- Antivírus e validação de MIME para uploads.
- Política de retenção, anonimização e exclusão.
- Processo de resposta a incidentes e comunicação ao titular.
- Pentest, SAST, dependency scanning e análise do APK.

## Menores de idade

O banco contém base para consentimentos e relação responsável–aluno, mas conformidade não é apenas código. A instituição precisa definir base legal, versão dos termos, coleta de consentimento quando aplicável, canal de atendimento, retenção e acesso mínimo por função.

## Regras de autorização

Ocultar um botão não concede segurança. Toda mutação deve ser validada novamente na API. Professores só podem operar turmas/disciplinas atribuídas; alunos devem estar matriculados e ativos; o tenant do recurso deve coincidir com o tenant autenticado.

## Recomendações de implantação

- Não exponha PostgreSQL, Redis, MinIO ou Mailpit à internet pública.
- Separe ambientes e contas cloud.
- Execute migrações em uma etapa controlada.
- Restrinja `SUPER_ADMIN` e mantenha trilha de auditoria imutável.
- Não use contas ou senhas demo fora de desenvolvimento local.
