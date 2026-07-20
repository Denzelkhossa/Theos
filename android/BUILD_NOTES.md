# Notas de compilação e validação

## Configuração

- JDK/target Java: 17
- `minSdk`: 26
- `compileSdk`/`targetSdk`: 36
- Android Gradle Plugin: conforme `build.gradle.kts`
- Gradle: conforme `gradle/wrapper/gradle-wrapper.properties`
- Kotlin/Compose: conforme arquivos Gradle do projeto

## Variantes disponíveis

| Variante | Fonte de dados | Application ID em debug |
|---|---|---|
| `demoDebug` | Room/DataStore | `com.theoslms.app.demo.debug` |
| `cloudDebug` | API + cache Room | `com.theoslms.app.debug` |
| `cloudRelease` | API de produção | `com.theoslms.app` |

## Comandos recomendados

```bash
./gradlew clean
./gradlew testDemoDebugUnitTest testCloudDebugUnitTest
./gradlew lintDemoDebug lintCloudDebug
./gradlew assembleDemoDebug assembleCloudDebug \
  -PTHEOS_API_BASE_URL=http://10.0.2.2:8080/api/v1/ \
  -PTHEOS_TENANT_SLUG=bereano
```

APKs esperados:

```text
app/build/outputs/apk/demo/debug/app-demo-debug.apk
app/build/outputs/apk/cloud/debug/app-cloud-debug.apk
```

## Verificações executadas na geração do pacote

- análise estrutural de XML, JSON e YAML;
- verificação sintática das fontes Kotlin/Java;
- compilação das classes Java puras contra stubs de modelos;
- validação das migrações/SQL e do contrato OpenAPI;
- verificação dos scripts shell;
- manifesto SHA-256 do código-fonte;
- teste de integridade do ZIP final.

## Limitação do ambiente de geração

O ambiente usado para montar o pacote não possui Android SDK completo nem todas as dependências Maven em cache. Por isso, nenhum APK foi gerado e a verificação final de tipos das APIs Android/Compose deve ser executada no Android Studio ou na CI com SDK instalado.

## Antes de uma release

- definir URL HTTPS real da API;
- remover/segregar dados demonstrativos;
- configurar assinatura em secret manager/CI;
- executar testes unitários, instrumentados, acessibilidade e desempenho;
- testar renovação de sessão, sincronização e conflitos offline;
- verificar regras de tenant e permissões no servidor;
- gerar `bundleCloudRelease` para distribuição.
