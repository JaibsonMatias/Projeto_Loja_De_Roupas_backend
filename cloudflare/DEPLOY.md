# Deploy do GitHub Repository Monitor no Cloudflare

O Worker é publicado separadamente do backend Spring Boot. O deploy usa Wrangler e o workflow
`.github/workflows/deploy-cloudflare-worker.yml`.

## Configuração única no GitHub

No repositório **Settings → Secrets and variables → Actions → Repository secrets**, cadastre:

- `CLOUDFLARE_API_TOKEN`: token de API da Cloudflare com permissão **Account → Workers Scripts → Edit**, restrito à conta que hospeda o Worker.
- `CLOUDFLARE_ACCOUNT_ID`: ID da conta Cloudflare (não é um segredo de autenticação, mas fica como secret para manter a configuração centralizada).

Não coloque esses valores no código, em commits ou em mensagens.

## Segredos do próprio Worker

O deploy via Wrangler não define nem imprime os segredos de runtime. Os valores já configurados no Worker
(`GITHUB_WEBHOOK_SECRET`, `GITHUB_APP_ID` e `GITHUB_APP_PRIVATE_KEY`) devem permanecer configurados
no ambiente Cloudflare. Se o Worker ainda não tiver esses três secrets, configure-os em
**Cloudflare Dashboard → Workers & Pages → github-repository-monitor → Settings → Variables and Secrets**.
Use o tipo **Secret** para todos os três; a chave privada deve ser armazenada como texto PEM completo.

## Publicação e verificação

- Push em `main` que altere `cloudflare/**`, `wrangler.toml` ou o workflow dispara deploy.
- Também é possível iniciar manualmente em **GitHub → Actions → Deploy Cloudflare Worker → Run workflow**.
- O workflow verifica a resposta HTTP do endpoint `https://github-repository-monitor.matiasjaibson.workers.dev/`.
- Depois do deploy, valide o webhook com o evento **Ping** do GitHub e, em seguida, com um evento real de push em um repositório de teste.

O workflow não cria recursos pagos e não altera configurações de faturamento.
