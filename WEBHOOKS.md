# Webhooks de deploy e rollback

Os workflows usam `PRODUCTION_DEPLOY_HOOK_URL` para iniciar um deploy e `PRODUCTION_ROLLBACK_HOOK_URL` para solicitar rollback. Ambos são secrets do ambiente protegido `production`; nunca os coloque no código, no README ou em logs.

## Render

No serviço do Render, abra **Settings > Deploy Hook**, escolha a branch `main` e copie a URL uma única vez para o secret `PRODUCTION_DEPLOY_HOOK_URL`. O Deploy Hook dispara deploy, mas não faz rollback. Para `PRODUCTION_ROLLBACK_HOOK_URL`, use um endpoint privado (wrapper/API) que autentique na API do Render e restaure o último deploy saudável. Teste a idempotência do wrapper antes de habilitar o rollback automático.

## Railway

O deploy pode ser iniciado pelo mecanismo de deploy escolhido no projeto Railway. O rollback normalmente é feito selecionando um deployment anterior bem-sucedido na interface de Deployments. Não configure `PRODUCTION_ROLLBACK_HOOK_URL` apontando para uma URL arbitrária: só use um wrapper/API autenticado que execute exatamente essa restauração e valide o serviço/projeto alvo.

## Vercel

O backend normalmente não é hospedado na Vercel, mas, se for esse o destino, crie um Deploy Hook para a branch `main`, por exemplo com `vercel deploy-hooks create <nome> --git-branch main`, e salve a URL no secret `PRODUCTION_DEPLOY_HOOK_URL`. Rollback é separado e usa `vercel rollback <deployment-id-or-url>` com token e projeto autorizados. O Deploy Hook não é rollback.

## Smoke test e segurança

Configure `PRODUCTION_URL` como variável não secreta com a URL HTTPS completa de `/actuator/health`. O workflow só tenta rollback depois de um deploy realmente iniciado e de um smoke test malsucedido. Não configure hooks reais enquanto o provedor, projeto e URL pública não estiverem definidos.

## Sentry no backend

Para ativar captura de exceções e tracing, configure `SENTRY_DSN`, `SENTRY_ENVIRONMENT`, `SENTRY_RELEASE` e `SENTRY_TRACES_SAMPLE_RATE` no ambiente de produção. O starter Jakarta é compatível com Spring Boot 3. O DSN vazio mantém o SDK desativado; `sentry.send-default-pii=false` e `sentry.data-collection.user-info=false` evitam coleta de dados pessoais por padrão.
