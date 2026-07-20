# Theos Platform — aplicativo Android nativo

Cliente móvel white-label da Theos Platform, desenvolvido em **Kotlin, Java 17 e Jetpack Compose**. O projeto não usa WebView, HTML, CSS, JavaScript, Flutter ou React Native.

O aplicativo possui duas variantes de dados:

- `demo`: experiência local completa para apresentações, com Room e contas sem servidor;
- `cloud`: autenticação e operações conectadas à API Kotlin/Ktor do monorepo, mantendo Room como cache e fila offline.

## Perfis

- Estudante
- Responsável
- Professor
- Secretaria
- Financeiro
- Administrador escolar
- Proprietário da escola
- Superadministrador

A função não é inferida pelo e-mail. Ela vem da conta persistida e, na variante `cloud`, é validada pelo servidor.

## Principais módulos

### Aprendizagem

- Dashboard, catálogo, busca e detalhes do curso.
- Módulos, aulas, vídeo/áudio, textos, PDFs, quizzes e tarefas.
- Progresso, flashcards, anotações, biblioteca e certificados.
- Player Media3/ExoPlayer para conteúdos autorizados.

### Escola

- Candidatos, alunos, responsáveis e matrículas.
- Anos/períodos letivos, turmas, disciplinas e vínculos docentes.
- Presença com estados presente, ausente, atrasado e justificado.
- Diário de classe, avaliações, notas e feedback.
- Comunicações e notificações.

### Financeiro

- Planos, faturas, parcelas, cupons, pagamentos e relatórios.
- Fluxos de demonstração local e contratos para gateways na API.
- O aplicativo nunca armazena chaves privadas de pagamento.

### Gestão e white-label

- Pessoas, cursos, operações escolares, integrações e marca institucional.
- Cores, nome e identidade visual por escola.
- Navegação e permissões adaptadas ao perfil autenticado.

## Arquitetura móvel

```text
Jetpack Compose
      ↓
ViewModel / StateFlow
      ↓
TheosRepository
  ├── Demo: Room + DataStore
  └── Cloud: Ktor Client + Room cache + Sync Queue
                              ↓
                         API Theos
```

A variante `cloud` usa:

- access token e refresh token geridos pela sessão;
- renovação de token;
- tenant configurável;
- cache local Room;
- fila de mutações offline;
- WorkManager para sincronização em segundo plano;
- rejeição de funções/estados desconhecidos em vez de conversões permissivas.

A autorização final continua sendo responsabilidade da API.

## Contas da variante `demo`

Senha para todas: `123456`

| Perfil | E-mail |
|---|---|
| Estudante | `aluno@bereano.demo` |
| Responsável | `responsavel@bereano.demo` |
| Professor | `professor@bereano.demo` |
| Secretaria | `secretaria@bereano.demo` |
| Financeiro | `financeiro@bereano.demo` |
| Administrador | `admin@bereano.demo` |
| Proprietário | `dono@bereano.demo` |
| Superadministrador | `superadmin@theos.demo` |

As contas semeadas no backend usam a senha `12345678` e o tenant `bereano`.

## Requisitos

- Android Studio com suporte ao Android Gradle Plugin configurado no projeto.
- JDK 17.
- Android SDK 36.
- Dispositivo Android 8.0/API 26 ou superior.
- Internet na primeira resolução das dependências.

## Compilar

### APK de demonstração local

```bash
chmod +x gradlew
./gradlew clean testDemoDebugUnitTest lintDemoDebug assembleDemoDebug
```

Saída esperada:

```text
app/build/outputs/apk/demo/debug/app-demo-debug.apk
```

### APK conectado à API local no emulador

```bash
./gradlew clean testCloudDebugUnitTest lintCloudDebug assembleCloudDebug \
  -PTHEOS_API_BASE_URL=http://10.0.2.2:8080/api/v1/ \
  -PTHEOS_TENANT_SLUG=bereano
```

Saída esperada:

```text
app/build/outputs/apk/cloud/debug/app-cloud-debug.apk
```

Em dispositivo físico, substitua `10.0.2.2` pelo IP acessível da máquina que executa a API.

### Release

```bash
./gradlew assembleCloudRelease \
  -PTHEOS_API_BASE_URL=https://api.seudominio.com/api/v1/ \
  -PTHEOS_TENANT_SLUG=bereano

./gradlew bundleCloudRelease \
  -PTHEOS_API_BASE_URL=https://api.seudominio.com/api/v1/ \
  -PTHEOS_TENANT_SLUG=bereano
```

Configure a assinatura fora do repositório. Não publique uma build apontando para `api.example.invalid`.

## Limites desta entrega

O aplicativo e a fundação cloud estão implementados, mas uma operação comercial ainda exige configuração externa e validação de produção, incluindo:

- credenciais e webhooks de PIX/boleto/cartão;
- e-mail, SMS, WhatsApp e push reais;
- storage, antivírus, CDN e transcodificação de vídeo;
- política de privacidade, consentimentos e regras legais locais;
- observabilidade, backup, alta disponibilidade e resposta a incidentes;
- testes instrumentados em dispositivos reais e auditoria de segurança.

Consulte `ARCHITECTURE.md`, `IMPLEMENTATION_MATRIX.md`, `BUILD_NOTES.md` e `RELEASE_CHECKLIST.md`.
