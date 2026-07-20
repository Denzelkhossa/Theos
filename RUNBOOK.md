# Runbook Operacional

## Subida local

```bash
cp .env.example .env
docker compose up --build -d
docker compose ps
curl -f http://localhost:8080/health/ready
```

## Logs

```bash
docker compose logs -f backend
docker compose logs -f web-admin
docker compose logs -f postgres
```

## Backup

Use a conta proprietária somente para tarefas operacionais controladas:

```bash
docker compose exec -T postgres \
  pg_dump -U "${POSTGRES_USER:-theos_owner}" -d "${POSTGRES_DB:-theos}" \
  --format=custom > theos.backup
```

## Teste de restauração

Nunca restaure sobre produção sem procedimento aprovado.

```bash
createdb theos_restore_test
pg_restore --clean --if-exists --no-owner -d theos_restore_test theos.backup
```

Valide contagens, logins, RLS e operações críticas após a restauração.

## Migrações

Flyway roda na inicialização da API. Em produção, prefira job de migração separado, backup anterior e bloqueio de implantações concorrentes. Migrations aplicadas não devem ser editadas; crie uma nova versão.

## Incidente de isolamento de tenant

1. Bloqueie a rota ou suspenda o tenant afetado.
2. Preserve logs, audit trail e evidências.
3. Revogue sessões relacionadas.
4. Determine intervalo, titulares e registros atingidos.
5. Corrija consulta, permissão e política RLS.
6. Execute testes automatizados de não regressão.
7. Siga o processo jurídico de comunicação aplicável.

## Falha de gateway

- Não marque fatura como paga apenas pelo retorno do navegador.
- Reprocesse eventos pelo identificador idempotente.
- Preserve payload original e assinatura do webhook.
- Faça conciliação diária entre gateway e ledger interno.

## Falha de sincronização mobile

- Verifique conectividade e expiração da sessão.
- Consulte operações rejeitadas e o código de conflito.
- Nunca descarte silenciosamente a fila local.
- Após correção, execute push e depois pull do cursor remoto.
