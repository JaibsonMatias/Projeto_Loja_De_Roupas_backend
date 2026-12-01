# Observabilidade em produção

## Health check

O endpoint público `GET /actuator/health` retorna apenas o estado da aplicação. Configure `PRODUCTION_URL` com a URL completa desse endpoint para que o workflow `Production monitoring` execute verificações a cada 15 minutos. O endpoint `GET /actuator/metrics` permanece protegido pela autenticação da aplicação.

## Sentry opcional

O backend usa `io.sentry:sentry-spring-boot-starter-jakarta`, compatível com Spring Boot 3, para capturar exceções e traces. Configure `SENTRY_DSN`, `SENTRY_ENVIRONMENT`, `SENTRY_RELEASE` e `SENTRY_TRACES_SAMPLE_RATE` no ambiente de produção. DSN vazio mantém o SDK desativado; não coloque DSN, token ou credenciais no Git.

A configuração mantém `sentry.send-default-pii=false` e `sentry.data-collection.user-info=false`. Não envie tokens, senhas, CPF, dados de clientes, payloads completos ou headers de autorização. Use release para comparar regressões com deployments e ajuste o sample rate ao volume e ao orçamento.

## Métricas prioritárias

Colete no provedor, Sentry, Prometheus, OpenTelemetry ou Micrometer disponibilidade e latência do health check; taxas HTTP `2xx`, `4xx` e `5xx`; tempo dos endpoints de vendas, relatórios e uploads; CPU, memória, threads e pool JDBC; erros/latência do PostgreSQL; espaço de uploads; reinicializações e falhas de deploy; além de logins rejeitados e respostas `401`/`403`.

## Alertas iniciais

Considere alerta após duas falhas consecutivas no health check, erro `5xx` acima de 2% por 5 minutos, p95 acima de 1 segundo por 10 minutos, pool JDBC acima de 80% por 5 minutos, disco de uploads acima de 80%, aumento anormal de `401`/`403`, erro novo no Sentry ou falha de deploy. Deduplicate incidentes, registre release/commit e mantenha instrução de recuperação.

O smoke test do deploy valida `/actuator/health`; rollback automático somente é tentado após um deploy iniciado e falha posterior do smoke test. Consulte [WEBHOOKS.md](WEBHOOKS.md) para configurar o provedor sem expor credenciais.
