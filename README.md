# Balance Manager

Backend local para cadastro de clientes, consulta de saldo e registro de
créditos e débitos. Os documentos de refinamento técnico ficam em
[`docs/technical/`](docs/technical/).

## Requisitos

- JDK 25
- Docker, para PostgreSQL local e testes de integração com Testcontainers

## Executar localmente

Inicie o PostgreSQL:

```bash
docker compose up -d postgres
```

Inicie a API:

```bash
./gradlew bootRun
```

No Windows, use `.\gradlew.bat bootRun`.

- API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

A aplicação escuta somente em `127.0.0.1`. As credenciais padrão do Compose são
apenas para desenvolvimento local.

## Testes

```bash
./gradlew test
```

Os testes unitários usam JUnit 6 e MockK. Os testes de integração usam
PostgreSQL em Testcontainers e são desabilitados pelo JUnit quando Docker não
está disponível.

Para executar os testes e gerar o relatório JaCoCo em HTML e XML:

```bash
./gradlew jacocoTestReport
```

O relatório HTML fica em `build/reports/jacoco/test/html/index.html`.
