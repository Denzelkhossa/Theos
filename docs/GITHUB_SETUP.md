# Publicar no GitHub

## 1. Criar o repositório

Crie um repositório vazio e privado no GitHub. Não marque a opção para gerar README, licença ou `.gitignore`, pois estes arquivos já estão no pacote.

```bash
git init
git branch -M main
git add .
git commit -m "feat: bootstrap Theos Platform SaaS"
git remote add origin git@github.com:SUA_ORGANIZACAO/theos-platform.git
git push -u origin main
```

## 2. Branches

- `main`: produção protegida.
- `develop`: integração.
- `feature/*`: funcionalidades.
- `hotfix/*`: correções urgentes.

Ative proteção de branch, revisão obrigatória e status checks do workflow de CI.

## 3. Secrets do GitHub Actions

Adicione somente em **Settings → Secrets and variables → Actions**:

- `SUPABASE_ACCESS_TOKEN`
- `SUPABASE_PROJECT_REF`
- `SUPABASE_DB_PASSWORD`
- `VERCEL_TOKEN`
- `VERCEL_ORG_ID`
- `VERCEL_PROJECT_ID`
- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Não faça commit desses valores. O script `scripts/verify-repository.sh` procura arquivos e padrões sensíveis.
