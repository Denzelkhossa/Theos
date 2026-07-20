# Android White Label

O aplicativo usa um único código-fonte e recebe as propriedades da escola no build.
A chave anônima do Supabase pode existir no cliente; `service_role`, senhas e chaves
privadas nunca podem ser incorporadas no APK.

Exemplo de build:

```bash
./gradlew assembleCloudRelease \
  -PTHEOS_APPLICATION_ID=com.example.escola \
  -PTHEOS_APP_NAME="Escola Exemplo" \
  -PTHEOS_TENANT_SLUG=escola-exemplo \
  -PTHEOS_PRIMARY_COLOR=#14213D \
  -PTHEOS_SECONDARY_COLOR=#D4A017 \
  -PTHEOS_API_BASE_URL=https://api.example.com/api/v1/ \
  -PTHEOS_SUPABASE_URL=https://PROJECT.supabase.co \
  -PTHEOS_SUPABASE_ANON_KEY=ANON_KEY
```

Use `scripts/build-white-label.sh` para carregar um JSON e gerar o comando. Ícone e
splash precisam ser gerados como recursos Android antes da release; veja
`docs/WHITE_LABEL_ANDROID.md`.
