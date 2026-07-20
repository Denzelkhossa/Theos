# Notas de Build e Validação

## Comandos previstos

Backend:

```bash
cd backend
gradle clean test build
```

Web:

```bash
cd web-admin
npm install
npm run typecheck
npm run lint
npm run build
```

Android:

```bash
cd android
./gradlew clean testDemoDebugUnitTest lintDemoDebug assembleDemoDebug
./gradlew testCloudDebugUnitTest lintCloudDebug assembleCloudDebug \
  -PTHEOS_API_BASE_URL=http://10.0.2.2:8080/api/v1/
```

## Validações feitas neste ambiente

- Compilação estrutural das fontes do backend contra stubs locais das dependências externas.
- Transpilação sintática dos arquivos TypeScript/TSX.
- Verificação sintática Kotlin sem erros de parser.
- Compilação do bootstrap Java do Gradle.
- Parsing de XML, JSON e YAML.
- Verificação estrutural das migrações SQL.
- Teste de integridade do ZIP e geração de SHA-256.

## Limitação do ambiente

Não foi possível executar o build real de dependências Android/Gradle e Next.js porque o ambiente não contém Android SDK nem o conjunto completo de dependências baixadas. Portanto, o pacote não inclui APK e não deve ser tratado como release assinada. A CI foi configurada para executar os builds completos em um runner com internet e Android SDK.
