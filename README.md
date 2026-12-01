# Backend da Loja de Roupas

API REST para gerenciamento de produtos, categorias, marcas, clientes, fornecedores, vendas e movimentações de estoque. O dashboard consumidor está no repositório [dashboard-loja-roupas](https://github.com/JaibsonMatias/dashboard-loja-roupas).

> Projeto em evolução. A aplicação usa PostgreSQL e requer as variáveis de ambiente descritas abaixo.

[![Qualidade](https://github.com/JaibsonMatias/Projeto_Loja_De_Roupas_backend/actions/workflows/quality.yml/badge.svg)](https://github.com/JaibsonMatias/Projeto_Loja_De_Roupas_backend/actions/workflows/quality.yml)

## Tecnologias

- Java 17;
- Spring Boot;
- Spring Web, Spring Data JPA e Bean Validation;
- PostgreSQL;
- Apache POI para exportações Excel;
- Maven.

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
# edite DB_USERNAME e DB_PASSWORD
mvn spring-boot:run
```

Por padrão, a API inicia em <http://localhost:8080>.

O perfil de desenvolvimento utiliza `spring.jpa.hibernate.ddl-auto=update`. Para produção, prefira migrações versionadas e uma política explícita de schema.

## Principais endpoints

- `/categorias`
- `/marcas`
- `/clientes`
- `/fornecedores`
- `/produtos`
- `/movimentacoes-estoque`
- `/vendas`
- `/vendas/relatorio/*`

Os endpoints de listagem, filtros, relatórios e exportação estão documentados diretamente nos controllers em `src/main/java`.

## Imagens

As imagens enviadas pela aplicação ficam em `uploads/`. Em produção, considere armazenamento externo ou volume persistente, em vez de depender do sistema de arquivos efêmero do servidor.

## Testes e validação

```bash
mvn test
mvn verify
```

O workflow de qualidade executa a validação automaticamente em pushes e pull requests para `main`.

## Segurança

- Nunca publique `.env`, senhas, tokens ou credenciais do banco;
- use `.env.example` apenas com valores fictícios;
- restrinja as origens CORS ao domínio real do frontend em produção;
- desative `spring.jpa.show-sql` em produção;
- valide tipo e tamanho de arquivos enviados para `uploads/`;
- adicione autenticação e autorização antes de expor a API publicamente.

## Projetos relacionados

- [Dashboard da Loja de Roupas](https://github.com/JaibsonMatias/dashboard-loja-roupas)

## Contribuição

Consulte [CONTRIBUTING.md](CONTRIBUTING.md) antes de abrir uma issue ou pull request.
