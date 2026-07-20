# Arquitetura Android

## Variantes

```text
demo  → Room/DataStore como fonte local para demonstrações
cloud → API Ktor como autoridade + Room como cache/fila offline
```

`BuildConfig.DEMO_MODE` é definido pelo flavor; não deve ser alterado manualmente em código.

## Fluxo de dados

```text
Compose UI
   ↓
ViewModel + StateFlow
   ↓
TheosRepository
   ├── regras de apresentação e roteamento demo/cloud
   ├── TheosDao / Room
   ├── SessionPreferences / DataStore
   └── CloudRepository / Ktor Client
                         ↓
                  API multi-tenant
```

## Sessão cloud

A sessão contém usuário, tenant, access token e refresh token. O cliente tenta renovar o access token quando necessário. Logout limpa a sessão local. Segredos de infraestrutura e chaves de gateway nunca pertencem ao APK.

## Offline-first

Room funciona como cache na variante `cloud`. Mutações suportadas podem entrar em `sync_queue` com chave idempotente. O `OfflineSyncWorker` envia a fila e faz pull de alterações remotas. Conflitos e autorização são resolvidos pelo servidor; o celular não é a autoridade para notas, pagamentos ou permissões.

## Multi-tenancy

O aplicativo envia o tenant configurado e mantém `schoolId` nos modelos locais. A separação real é imposta pelo backend com contexto de tenant, permissões e políticas de banco. IDs recebidos do cliente nunca substituem o tenant autenticado.

## Autorização

`AccessRuleEngine.java` controla visibilidade e ações locais. Na variante `cloud`, cada operação sensível também é validada pela API. Ocultar um botão não constitui segurança.

## UI

- Jetpack Compose e Material 3.
- Tema claro/escuro baseado na configuração global.
- Componentes glass reutilizáveis.
- Navegação adaptada ao perfil e ao tamanho de tela.
- Suporte a telefone, tablet e orientação horizontal.

## Pacotes principais

```text
core/       modelos, configuração, design e segurança
data/       Room, DataStore, cliente remoto, repositórios e seed
features/   autenticação, aluno, administração e telas comuns
navigation/ rotas e shell por função
workers/    sincronização em segundo plano
```
