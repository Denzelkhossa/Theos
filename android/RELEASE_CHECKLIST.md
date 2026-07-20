# Checklist de lançamento Android

## Build e distribuição

- [ ] Compilar `demoDebug`, `cloudDebug` e `cloudRelease` na CI.
- [ ] Executar testes unitários, instrumentados e lint de ambos os flavors.
- [ ] Configurar assinatura release fora do repositório.
- [ ] Confirmar URL HTTPS e tenant corretos no artefato final.
- [ ] Gerar e testar AAB `cloudRelease`.

## Segurança

- [ ] Confirmar que nenhum segredo/gateway está no APK.
- [ ] Testar expiração e rotação de tokens.
- [ ] Testar logout e revogação de sessão.
- [ ] Testar permissões de cada função contra a API.
- [ ] Testar isolamento entre escolas.
- [ ] Fazer análise de dependências e pentest do fluxo móvel/API.

## Qualidade

- [ ] Testar Android 8 até a versão alvo atual.
- [ ] Testar telefone pequeno, tablet e orientação horizontal.
- [ ] Testar TalkBack, contraste, foco, fonte ampliada e redução de animações.
- [ ] Testar rede lenta, perda de conexão, sincronização e conflitos.
- [ ] Testar uso de memória e listas paginadas.

## Produto e conformidade

- [ ] Substituir contas e conteúdos demo.
- [ ] Publicar política de privacidade, termos e consentimentos.
- [ ] Validar tratamento de dados de menores e responsáveis.
- [ ] Configurar retenção, exportação e exclusão de dados.
- [ ] Homologar pagamentos, notificações e mídia com provedores reais.
- [ ] Ativar crash reporting, métricas e processo de suporte.
