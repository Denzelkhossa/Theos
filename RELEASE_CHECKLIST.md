# Checklist de Release Comercial

## Engenharia

- [ ] CI verde para backend, web e Android.
- [ ] Testes de integração com PostgreSQL real.
- [ ] Testes de RLS entre pelo menos dois tenants.
- [ ] Migrations imutáveis e testadas em cópia de produção.
- [ ] APK/AAB assinado por chave protegida.
- [ ] Observabilidade, alertas e rastreamento de erros.

## Segurança

- [ ] Segredos demo removidos.
- [ ] HTTPS/HSTS e headers de segurança.
- [ ] MFA para funções privilegiadas.
- [ ] Rate limiting e proteção de login.
- [ ] Pentest web/API/mobile.
- [ ] Backup criptografado e restauração comprovada.

## Produto

- [ ] Gateway real e webhooks validados.
- [ ] Contratos, consentimentos e política de privacidade.
- [ ] Motor de avaliação aprovado pela escola-piloto.
- [ ] Relatórios oficiais adequados ao país.
- [ ] Fluxos de matrícula, frequência, notas e cobrança homologados.
- [ ] Suporte, SLA, onboarding e plano de migração de dados.
