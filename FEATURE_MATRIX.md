# Matriz de Implementação

| Área | Estado | Observação |
|---|---|---|
| API Kotlin/Ktor | Fundação implementada | Rotas centrais, envelopes e tratamento de domínio |
| PostgreSQL multi-tenant | Implementado | `tenant_id`, RLS, `FORCE RLS` e conta runtime restrita |
| JWT/refresh | Implementado | Rotação e hash; MFA e revogação global ainda faltam |
| Auditoria | Implementado no núcleo | Falta painel de consulta, retenção e exportação |
| Estrutura acadêmica | Implementado no núcleo | Campus, salas, anos, períodos, turnos, níveis e disciplinas |
| Alunos/responsáveis | Implementado no núcleo | Anexos e validação documental precisam de storage/workflow |
| Matrículas | Fluxo básico implementado | Contrato/assinatura e transferências completas são próximas fases |
| Frequência | Implementado | Abertura, marcação, validação de vínculo e fechamento |
| Diário de classe | Implementado | Registro por turma/disciplina/data com integridade |
| Notas | Implementado no núcleo | Falta motor configurável de fechamento/aprovação/recuperação |
| Financeiro | Faturas/parcelas/pagamento implementados | Gateway, webhooks, multa, renegociação e fiscal ainda externos |
| LMS | Cursos/publicação/progresso modelados | Editor completo, upload e transcodificação ainda precisam de workers |
| CRM | API implementada | Pipeline web dedicado pode ser ampliado |
| IA | Fila e governança implementadas | Não executa provedor sem adapter/chave |
| Marketplace | Ofertas implementadas | Compra, licença, comissão e repasse ainda não concluídos |
| White-label | Consulta/edição implementadas | Upload real de logo/splash depende de storage e build strategy |
| Web Admin | Fluxos centrais operacionais | Ainda não substitui um ERP escolar maduro em todos os relatórios |
| Android demo | Implementado | Dados locais e senha `123456` apenas para demonstração |
| Android cloud/offline | Fundação implementada | Migração endpoint a endpoint deve continuar |
| Responsável/Secretaria mobile | Perfis e dashboards incluídos | Relações e dados reais dependem dos endpoints específicos |
| Notificações | Modelo preparado | E-mail/SMS/WhatsApp/FCM reais exigem provedores |
| Vídeo | Modelo preparado | Upload assinado, antivírus, fila e transcoding não executados |
| Relatórios oficiais | Não implementado | Varia por país, órgão e modalidade de ensino |
| NFSe/NFe/CNAB | Não implementado | Exige integração fiscal/bancária e validação jurídica |
| Observabilidade/HA | Parcial | Health check existe; faltam métricas, tracing, alertas e autoscaling |
