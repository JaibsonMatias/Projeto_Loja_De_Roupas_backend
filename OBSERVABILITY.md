# Observabilidade em produção

## Health check

O endpoint público `GET /actuator/health` retorna apenas o estado da aplicação. Configure a variável de repositório `PRODUCTION_URL` com a URL completa desse endpoint para que o workflow `Production monitoring` execute verificações a cada 15 minutos.

O endpoint `GET /actuator/metrics` permanece protegido pela autenticação da aplicação. Não publique métricas internas sem autenticação ou uma rede privada adequada.

## Métricas prioritárias

Colete no provedor, Prometheus, OpenTelemetry ou Micrometer:

- disponibilidade e latência do endpoint de saúde;
- taxa de respostas HTTP `2xx`, `4xx` e `5xx`;
- tempo de resposta dos endpoints de vendas, relatórios e uploads;
- uso de CPU, memória, threads e conexões do pool JDBC;
- erros de conexão e tempo de resposta do PostgreSQL;
- espaço utilizado no diretório ou volume de uploads;
- reinicializações da aplicação e falhas de deploy;
- quantidade de logins rejeitados e respostas `401`/`403`.

## Alertas iniciais

- duas falhas consecutivas no health check: abrir incidente;
- erro `5xx` acima de 2% por 5 minutos: investigar aplicação ou banco;
- p95 de latência acima de 1 segundo por 10 minutos: investigar endpoints lentos;
- pool JDBC acima de 80% por 5 minutos: revisar consultas e capacidade;
- disco de uploads acima de 80%: ampliar volume ou aplicar retenção;
- aumento de `401`/`403`: revisar JWT, CORS e tentativas de acesso indevido;
- falha de deploy: bloquear nova promoção até análise.

Não inclua tokens, senhas, CPF, dados de clientes ou payloads completos nos logs. Para stack traces e traces distribuídos, integrar Sentry, OpenTelemetry ou a solução nativa do provedor com mascaramento de dados sensíveis.
