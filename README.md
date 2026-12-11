# Backend da Loja de Roupas

API REST para gerenciamento de produtos, categorias, marcas, clientes, fornecedores, vendas e movimentações de estoque. O dashboard consumidor está no repositório [dashboard-loja-roupas](https://github.com/JaibsonMatias/dashboard-loja-roupas).

> Projeto em evolução. A aplicação usa PostgreSQL e requer as variáveis de ambiente descritas abaixo.

[![Qualidade](https://github.com/JaibsonMatias/Projeto_Loja_De_Roupas_backend/actions/workflows/quality.yml/badge.svg)](https://github.com/JaibsonMatias/Projeto_Loja_De_Roupas_backend/actions/workflows/quality.yml)
[![CodeQL](https://github.com/JaibsonMatias/Projeto_Loja_De_Roupas_backend/actions/workflows/codeql.yml/badge.svg)](https://github.com/JaibsonMatias/Projeto_Loja_De_Roupas_backend/actions/workflows/codeql.yml) [![Performance](https://github.com/JaibsonMatias/Projeto_Loja_De_Roupas_backend/actions/workflows/performance-monitor.yml/badge.svg)](https://github.com/JaibsonMatias/Projeto_Loja_De_Roupas_backend/actions/workflows/performance-monitor.yml)

## Tecnologias

- Java 17;
- Spring Boot;
- Spring Web, Spring Data JPA e Bean Validation;
- PostgreSQL;
- Apache POI para exportações Excel;
- Maven.

## Arquitetura

A API centraliza autenticação, validação e regras de negócio. O Spring Data JPA acessa o PostgreSQL; o Flyway versiona a estrutura do banco. O dashboard Next.js consome os endpoints REST com JWT.

```mermaid
flowchart LR
    FE[Dashboard Next.js] -->|REST + Bearer JWT| API[Spring Boot API]
    API --> AUTH[Spring Security / JWT]
    API --> SVC[Serviços e validações]
    SVC --> JPA[Spring Data JPA]
    JPA --> DB[(PostgreSQL)]
    MIG[Flyway migrations] --> DB
```

## Funcionalidades da API

- CRUD de categorias, marcas, clientes, fornecedores e produtos;
- registro, consulta e cancelamento de vendas;
- controle e consulta de movimentações de estoque;
- relatórios gerenciais, de faturamento e de estoque;
- upload de imagens de produtos;
- exportação de relatórios em Excel.

## Pré-requisitos

- JDK 17 ou superior;
- Maven 3.9 ou superior;
- PostgreSQL 14 ou superior;
- banco `sistema_loja_roupas` criado localmente.

## Configuração local

```bash
cp .env.example .env
# edite banco, usuário administrativo e segredo JWT
mvn spring-boot:run
```

Por padrão, a API inicia em <http://localhost:8080>.

No ambiente local, o `.env.example` mantém `JPA_DDL_AUTO=update` para facilitar o desenvolvimento. No Docker, `JPA_DDL_AUTO=validate` faz o Hibernate conferir o schema criado pelo Flyway, sem alterações automáticas nas tabelas.

As variáveis `CORS_ALLOWED_ORIGINS`, `UPLOAD_DIR`, `MAX_FILE_SIZE` e `MAX_REQUEST_SIZE` permitem ajustar a implantação sem alterar o código. Separe múltiplas origens CORS por vírgula.

## Banco de dados e migrações

O schema é versionado com Flyway em `src/main/resources/db/migration`. A migração `V2` cria a tabela e os índices da trilha de auditoria. Em um banco novo, o Flyway executa a migração inicial antes de o Hibernate validar as entidades. Para bancos existentes com tabelas e sem histórico Flyway, `baseline-on-migrate` registra a versão 1 sem reaplicar a migração inicial sobre os dados; o Hibernate valida o schema atual.

Antes de habilitar migrações em um banco existente, faça backup e confirme que as tabelas e colunas correspondem ao modelo atual. Se houver diferenças, ajuste o schema com uma migração específica antes de ativar a validação. Não altere `JPA_DDL_AUTO` para `update` em produção.

Os testes de integração usam Testcontainers e iniciam PostgreSQL 16 automaticamente. É necessário ter Docker disponível para executar `mvn verify`.

## Executando com Docker Compose

Pré-requisitos: Docker Engine/Desktop com Compose v2.

```bash
cp docker.env.example docker.env
# edite docker.env e substitua as senhas e o segredo JWT
docker compose --env-file docker.env up --build -d
docker compose --env-file docker.env ps
```

A API ficará disponível em <http://localhost:8080>. A documentação OpenAPI fica em <http://localhost:8080/swagger-ui.html>. O PostgreSQL e os uploads usam volumes persistentes. Para acompanhar os logs: `docker compose --env-file docker.env logs -f api`. Para parar sem apagar os dados: `docker compose --env-file docker.env down`. Não use `down -v` a menos que queira apagar o banco e os uploads.

O arquivo `docker.env` não deve ser versionado. O exemplo usa credenciais fracas e autenticação `{noop}` somente para desenvolvimento local; substitua por senha forte e hash BCrypt antes de qualquer ambiente compartilhado ou público.

## Principais endpoints

- `POST /auth/login` — autentica o administrador e retorna um JWT;
- `/categorias`
- `/marcas`
- `/clientes`
- `/fornecedores`
- `/produtos`
- `/movimentacoes-estoque`
- `/vendas`
- `/vendas/relatorio/*`
- `GET /auditoria?pagina=0&tamanho=20` — consulta administrativa da trilha de auditoria (páginas de até 100 registros).

A trilha de auditoria registra método, rota, status HTTP, usuário autenticado e data/hora de operações de escrita. Não armazena corpos de requisição, tokens, parâmetros de consulta ou endereços IP. A consulta é restrita ao papel `ADMIN`.

A documentação interativa da API está disponível em `http://localhost:8080/swagger-ui.html`, e o contrato OpenAPI em `http://localhost:8080/v3/api-docs`. Os endpoints protegidos podem ser testados pelo botão **Authorize** usando o JWT obtido em `POST /auth/login`.

## Imagens

As imagens enviadas pela aplicação ficam em `uploads/` por padrão. O backend aceita JPG e PNG, limita o arquivo a 5 MB e rejeita imagens com dimensões excessivas. Em produção, considere armazenamento externo ou volume persistente, em vez de depender do sistema de arquivos efêmero do servidor.

## Testes e validação

```bash
mvn test
mvn verify
```

O workflow de qualidade executa a validação automaticamente em pushes e pull requests para `main`.

## Autenticação e segurança

Todos os endpoints da API, exceto `POST /auth/login` e os arquivos públicos de `uploads/`, exigem o cabeçalho `Authorization: Bearer <token>`. O token é JWT stateless e expira conforme `APP_JWT_EXPIRATION_MS`.

O usuário administrador é configurado por `APP_ADMIN_USERNAME` e `APP_ADMIN_PASSWORD_HASH`. Para desenvolvimento, o `.env.example` usa `{noop}` somente como exemplo; em produção, use uma senha com `{bcrypt}` e um segredo JWT aleatório com pelo menos 32 bytes.

Nunca publique `.env`, senhas, tokens ou credenciais do banco. Restrinja `CORS_ALLOWED_ORIGINS` ao domínio HTTPS real do frontend, desative `spring.jpa.show-sql` em produção e mantenha a validação de tipo, conteúdo, dimensões e tamanho dos uploads.

O CORS permanece restrito a `http://localhost:3000` por padrão. Antes do deploy, defina `CORS_ALLOWED_ORIGINS` com o domínio HTTPS real do dashboard.

## Deploy e monitoramento

O workflow `Deploy production` executa `mvn verify`, armazena o JAR como artefato e chama o secret `PRODUCTION_DEPLOY_HOOK_URL` do ambiente protegido `production` quando executado manualmente ou por uma tag `vX.Y.Z`. O hook pode ser fornecido por Render, Railway ou outro provedor compatível.

O endpoint público `GET /actuator/health` retorna apenas o estado da aplicação, sem expor detalhes internos. Configure a variável de repositório `PRODUCTION_URL` com a URL completa desse endpoint para que o workflow `Production monitoring` execute verificações a cada 15 minutos e abra uma issue quando a API ficar indisponível.

Consulte [OBSERVABILITY.md](OBSERVABILITY.md) para métricas, limiares e alertas recomendados.

Se o smoke test do `/actuator/health` falhar após o deploy, o workflow chama `PRODUCTION_ROLLBACK_HOOK_URL` para restaurar a última versão saudável no provedor. O workflow `Rollback production` permite solicitar recuperação manual com um motivo registrado. O hook deve ser idempotente e estar protegido no ambiente `production`.

Para configurar Render, Railway ou Vercel sem publicar credenciais, consulte [WEBHOOKS.md](WEBHOOKS.md). A captura opcional de exceções e tracing usa Sentry quando `SENTRY_DSN` estiver configurado; consulte [OBSERVABILITY.md](OBSERVABILITY.md).

## Projetos relacionados

- [Dashboard da Loja de Roupas](https://github.com/JaibsonMatias/dashboard-loja-roupas)

## Contribuição

Consulte [CONTRIBUTING.md](CONTRIBUTING.md) antes de abrir uma issue ou pull request.

Para reportar uma vulnerabilidade, consulte [SECURITY.md](SECURITY.md) e utilize o canal privado de Security Advisories do GitHub.

## Licença

Distribuído sob a licença [MIT](LICENSE).
