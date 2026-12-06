# Orientações para agentes de código

- Projeto Java com Spring Boot e Maven. Confirme as versões efetivas no `pom.xml` antes de usar APIs.
- Preserve contratos REST, validações, regras de estoque/vendas e compatibilidade com PostgreSQL.
- Use JUnit e Spring Boot Test conforme os padrões existentes; não assuma banco de produção nos testes.
- Execute `mvn -B verify` quando possível e relate falhas ambientais separadamente.
- Não exponha segredos; use variáveis de ambiente e os arquivos de exemplo sem valores reais.
- Não altere a branch `main`; trabalhe em branch e Pull Request.
