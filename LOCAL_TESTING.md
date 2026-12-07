# Testes locais — backend

Este guia define a validação local antes de abrir ou atualizar uma Pull Request. Execute em ambiente de desenvolvimento, nunca contra produção.

## Pré-requisitos
- JDK 17 e Maven instalados (ou Maven Wrapper, se disponível no clone).
- PostgreSQL local ou Docker apenas quando o teste de integração exigir banco real.
- Variáveis de ambiente de teste configuradas fora do Git. Nunca copie credenciais para comandos, logs ou arquivos versionados.

## Rotina obrigatória
Na raiz do backend, execute:

```powershell
mvn -B verify
```

O ciclo executa os testes Maven e gera o relatório JaCoCo. Para um teste específico durante a investigação:

```powershell
mvn -Dtest=NomeDaClasseTest test
```

Se os testes Testcontainers fizerem parte da suíte, confirme que o Docker está ativo antes de executar. Não desative testes ou ignore falhas para concluir a rotina.

## Teste integrado com PostgreSQL local
1. Confirme que o PostgreSQL de desenvolvimento está disponível e que a aplicação usa exclusivamente o banco local de teste/desenvolvimento.
2. Não execute migrações destrutivas, limpeza de tabelas ou testes de carga no banco com dados reais.
3. Inicie a API com as variáveis locais já configuradas no ambiente/IDE.
4. Valide health check e endpoints por Postman ou testes de integração.
5. Encerre a API e registre os resultados, endpoints e limitações.

## Evidência obrigatória na PR
Registre commit SHA, comandos executados, resultado (passou/falhou/não executado), quantidade de testes quando disponível e dependências ausentes. Diferencie testes unitários, integração com banco e smoke test manual. Nunca declare teste local executado sem ter executado e observado o resultado.
