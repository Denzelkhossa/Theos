# Geração de aplicativos Android White Label

## Configuração por escola

Copie `android/white-label/templates/school.example.json` para um arquivo local e preencha:

- `appName`
- `applicationId`
- `tenantSlug`
- cores
- URL da API
- URL e anon key do Supabase

A anon key é pública por definição. Nunca coloque `service_role` no JSON.

## Compilar

```bash
./scripts/build-white-label.sh /caminho/escola.json Debug
```

Para release:

```bash
./scripts/build-white-label.sh /caminho/escola.json Release
```

O pipeline aceita nome, package name, tenant e cores por propriedades Gradle. O tema Compose utiliza as cores configuradas e respeita Light/Dark Mode.

## Ícone e splash

Antes da release, gere os recursos adaptativos em:

```text
android/app/src/main/res/mipmap-*/
android/app/src/main/res/drawable*/
```

Para automatizar centenas de marcas, o workflow `white-label-android.yml` deve receber um arquivo de configuração armazenado como artefato privado, gerar os recursos e assinar o AAB. Não armazene o keystore no repositório; use `ANDROID_KEYSTORE_BASE64` nos GitHub Secrets.

## Publicação

Cada `applicationId` representa um aplicativo diferente na Play Console. O nome do pacote não pode ser alterado depois da primeira publicação.
