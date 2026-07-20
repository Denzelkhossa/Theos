# Segurança e segredos

Este repositório contém apenas nomes de variáveis e valores demonstrativos. Ele não contém credenciais reais.

Regras obrigatórias:

1. Repositório privado durante o desenvolvimento.
2. MFA nas contas GitHub, Vercel e Supabase.
3. Rotação imediata de qualquer chave enviada por engano a um commit.
4. Secret scanning e branch protection ativados.
5. Service role somente no servidor.
6. Backups, Point-in-Time Recovery e teste de restauração.
7. Logs de auditoria sem senhas, tokens ou documentos completos.
8. Dados de menores com retenção mínima e consentimento conforme a legislação aplicável.

Antes de produção, faça pentest independente e teste automatizado de RLS com duas ou mais escolas.
