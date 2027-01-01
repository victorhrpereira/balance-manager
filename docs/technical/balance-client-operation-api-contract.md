# Contrato da API — controle de saldo

Este documento define o contrato HTTP inicial do backend. A aplicação é destinada
ao desenvolvimento local; não deve ser exposta em interfaces de rede externas.

## Endereço e documentação interativa

- Base URL: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Formato das requisições e respostas: JSON (`application/json`)
- Não há autenticação nesta versão.

Os exemplos usam `curl` e podem ser executados contra a aplicação local.

## Convenções

- Os nomes das propriedades JSON usam `camelCase`.
- `clientId` é um UUID público, único, gerado pelo servidor na criação do
  cliente e imutável. É o identificador usado nas rotas.
- Cada tabela possui um `idt_*` interno, gerado pelo banco com sequence/identity.
  Esses IDs são imutáveis e não fazem parte do contrato HTTP.
- Cada operação recebe um `operationId` UUID gerado pelo servidor. Ele não é
  fornecido pelo cliente e não substitui o `idt_operation` interno.
- Valores monetários são números decimais em BRL, com até 17 dígitos inteiros e
  duas casas decimais (`NUMERIC(19,2)`).
  O saldo e o valor da operação são assinados: positivo indica crédito e
  negativo indica débito. Valor zero não é válido para uma operação.
- Datas e horários são retornados em ISO 8601 UTC, terminados em `Z`.
- Clientes são criados com status `ACTIVE`. Os status válidos são `ACTIVE` e
  `INACTIVE`.
- Clientes inativos continuam disponíveis para consulta, mas não podem receber
  novos lançamentos.
- Cada lançamento aceito atualiza o saldo e grava o histórico na mesma
  transação. Uma falha não deve persistir apenas um dos dois efeitos.
- Não há idempotência: cada requisição `POST` de operação aceita cria um novo
  lançamento, mesmo que seu conteúdo seja igual ao de uma requisição anterior.
- As listagens não têm paginação nesta versão. O histórico é retornado do mais
  recente para o mais antigo.

## Recursos JSON

### Cliente

```json
{
  "clientId": "a7c3d6b1-52d4-4a36-9a87-1f12e4b39010",
  "fullName": "Ana Souza",
  "status": "ACTIVE",
  "createdAt": "2027-01-01T15:00:00Z",
  "updatedAt": "2027-01-01T15:00:00Z"
}
```

`clientId`, timestamps e status são gerenciados pelo servidor. O cliente não
pode criar ou alterar identificadores.

### Saldo

```json
{
  "clientId": "a7c3d6b1-52d4-4a36-9a87-1f12e4b39010",
  "totalBalance": 125.75,
  "currency": "BRL",
  "createdAt": "2027-01-01T15:00:00Z",
  "updatedAt": "2027-01-01T15:10:00Z"
}
```

Cada cliente tem exatamente um saldo, criado com valor zero junto com o cliente.

### Operação

```json
{
  "operationId": "f38c9a13-d7f4-4d55-95ef-2a11c1d9a8b7",
  "type": "CREDIT",
  "amount": 125.75,
  "description": "Depósito inicial",
  "createdAt": "2027-01-01T15:10:00Z"
}
```

O tipo é derivado do sinal de `amount`: maior que zero resulta em `CREDIT`;
menor que zero resulta em `DEBIT`. Não se envia `type` na requisição.

## Endpoints

| Método | Rota | Resultado |
| --- | --- | --- |
| `POST` | `/clients` | Cria um cliente e seu saldo inicial zero |
| `GET` | `/clients` | Lista todos os clientes, com seus saldos |
| `GET` | `/clients/{clientId}` | Consulta um cliente |
| `PATCH` | `/clients/{clientId}` | Atualiza o nome do cliente |
| `PATCH` | `/clients/{clientId}/status` | Define o status do cliente |
| `GET` | `/clients/{clientId}/balance` | Consulta o saldo |
| `POST` | `/clients/{clientId}/operations` | Registra crédito ou débito |
| `GET` | `/clients/{clientId}/operations` | Consulta o histórico |

Não existe endpoint `DELETE`. A desativação é feita pelo endpoint de status.

## Contratos detalhados

### Criar cliente

`POST /clients`

O servidor gera o `clientId`, os IDs internos e os timestamps. O saldo associado
é criado com valor zero.

**Requisição**

```json
{
  "fullName": "Ana Souza"
}
```

`fullName` é obrigatório e não pode ser vazio ou conter somente espaços.

**Resposta — `201 Created`**

O cabeçalho `Location` aponta para `/clients/{clientId}`.

```http
Location: /clients/a7c3d6b1-52d4-4a36-9a87-1f12e4b39010
```

```json
{
  "clientId": "a7c3d6b1-52d4-4a36-9a87-1f12e4b39010",
  "fullName": "Ana Souza",
  "status": "ACTIVE",
  "createdAt": "2027-01-01T15:00:00Z",
  "updatedAt": "2027-01-01T15:00:00Z"
}
```

**Exemplo**

```bash
curl -i -X POST http://localhost:8080/clients \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Ana Souza"}'
```

### Listar clientes

`GET /clients`

Retorna todos os clientes, ativos e inativos, com o saldo atual de cada um.
Não recebe parâmetros de paginação.

**Resposta — `200 OK`**

```json
[
  {
    "clientId": "a7c3d6b1-52d4-4a36-9a87-1f12e4b39010",
    "fullName": "Ana Souza",
    "status": "ACTIVE",
    "createdAt": "2027-01-01T15:00:00Z",
    "updatedAt": "2027-01-01T15:10:00Z",
    "balance": {
      "totalBalance": 125.75,
      "currency": "BRL"
    }
  },
  {
    "clientId": "b2e4f7c8-63e5-4b47-8b98-2a23f5c40121",
    "fullName": "Bruno Lima",
    "status": "INACTIVE",
    "createdAt": "2027-01-01T14:00:00Z",
    "updatedAt": "2027-01-01T14:30:00Z",
    "balance": {
      "totalBalance": 0.00,
      "currency": "BRL"
    }
  }
]
```

**Exemplo**

```bash
curl http://localhost:8080/clients
```

### Consultar cliente

`GET /clients/{clientId}`

**Resposta — `200 OK`**

```json
{
  "clientId": "a7c3d6b1-52d4-4a36-9a87-1f12e4b39010",
  "fullName": "Ana Souza",
  "status": "ACTIVE",
  "createdAt": "2027-01-01T15:00:00Z",
  "updatedAt": "2027-01-01T15:00:00Z"
}
```

**Exemplo**

```bash
curl http://localhost:8080/clients/a7c3d6b1-52d4-4a36-9a87-1f12e4b39010
```

### Atualizar nome do cliente

`PATCH /clients/{clientId}`

O endpoint atualiza o nome. IDs não podem ser alterados; o status é alterado
separadamente pelo endpoint de status.

**Requisição**

```json
{
  "fullName": "Ana Souza Silva"
}
```

**Resposta — `200 OK`**

```json
{
  "clientId": "a7c3d6b1-52d4-4a36-9a87-1f12e4b39010",
  "fullName": "Ana Souza Silva",
  "status": "ACTIVE",
  "createdAt": "2027-01-01T15:00:00Z",
  "updatedAt": "2027-01-01T15:20:00Z"
}
```

**Exemplo**

```bash
curl -i -X PATCH \
  http://localhost:8080/clients/a7c3d6b1-52d4-4a36-9a87-1f12e4b39010 \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Ana Souza Silva"}'
```

### Alterar status do cliente

`PATCH /clients/{clientId}/status`

O corpo informa o status desejado explicitamente. A operação pode ativar ou
inativar o cliente.

**Requisição**

```json
{
  "status": "INACTIVE"
}
```

**Resposta — `200 OK`**

```json
{
  "clientId": "a7c3d6b1-52d4-4a36-9a87-1f12e4b39010",
  "fullName": "Ana Souza Silva",
  "status": "INACTIVE",
  "createdAt": "2027-01-01T15:00:00Z",
  "updatedAt": "2027-01-01T15:30:00Z"
}
```

**Exemplo**

```bash
curl -i -X PATCH \
  http://localhost:8080/clients/a7c3d6b1-52d4-4a36-9a87-1f12e4b39010/status \
  -H "Content-Type: application/json" \
  -d '{"status":"INACTIVE"}'
```

Para reativar, envie `{"status":"ACTIVE"}`. Clientes inativos podem ser
consultados, mas não podem receber operações financeiras.

### Consultar saldo

`GET /clients/{clientId}/balance`

**Resposta — `200 OK`**

```json
{
  "clientId": "a7c3d6b1-52d4-4a36-9a87-1f12e4b39010",
  "totalBalance": 125.75,
  "currency": "BRL",
  "createdAt": "2027-01-01T15:00:00Z",
  "updatedAt": "2027-01-01T15:10:00Z"
}
```

O saldo pode ser positivo, zero ou negativo.

**Exemplo**

```bash
curl http://localhost:8080/clients/a7c3d6b1-52d4-4a36-9a87-1f12e4b39010/balance
```

### Registrar operação

`POST /clients/{clientId}/operations`

O valor deve ser diferente de zero, ter no máximo 17 dígitos inteiros e duas
casas decimais. Um valor positivo gera `CREDIT`; um valor negativo gera `DEBIT`.
O servidor gera o `operationId`. O saldo pode ficar negativo.

**Requisição de crédito**

```json
{
  "amount": 125.75,
  "description": "Depósito inicial"
}
```

**Resposta — `201 Created`**

`balanceAfter` é o saldo após a operação.

```json
{
  "operationId": "f38c9a13-d7f4-4d55-95ef-2a11c1d9a8b7",
  "clientId": "a7c3d6b1-52d4-4a36-9a87-1f12e4b39010",
  "type": "CREDIT",
  "amount": 125.75,
  "description": "Depósito inicial",
  "createdAt": "2027-01-01T15:10:00Z",
  "balanceAfter": 125.75,
  "currency": "BRL"
}
```

**Exemplo de crédito**

```bash
curl -i -X POST \
  http://localhost:8080/clients/a7c3d6b1-52d4-4a36-9a87-1f12e4b39010/operations \
  -H "Content-Type: application/json" \
  -d '{"amount":125.75,"description":"Depósito inicial"}'
```

**Exemplo de débito**

O tipo é inferido pelo sinal; não deve ser enviado no corpo.

```bash
curl -i -X POST \
  http://localhost:8080/clients/a7c3d6b1-52d4-4a36-9a87-1f12e4b39010/operations \
  -H "Content-Type: application/json" \
  -d '{"amount":-40.00,"description":"Compra de material"}'
```

Uma operação para cliente `INACTIVE` retorna `409 Conflict` e não altera saldo
nem histórico.

### Consultar histórico

`GET /clients/{clientId}/operations`

Retorna todos os lançamentos do cliente, do mais recente para o mais antigo,
sem paginação. O valor permanece assinado na resposta.

**Resposta — `200 OK`**

```json
[
  {
    "operationId": "bb2f1d44-e8a5-4e66-a6f0-3b22d2e0b9c8",
    "type": "DEBIT",
    "amount": -40.00,
    "description": "Compra de material",
    "createdAt": "2027-01-01T15:15:00Z"
  },
  {
    "operationId": "f38c9a13-d7f4-4d55-95ef-2a11c1d9a8b7",
    "type": "CREDIT",
    "amount": 125.75,
    "description": "Depósito inicial",
    "createdAt": "2027-01-01T15:10:00Z"
  }
]
```

**Exemplo**

```bash
curl http://localhost:8080/clients/a7c3d6b1-52d4-4a36-9a87-1f12e4b39010/operations
```

## Erros

Erros usam `application/problem+json`, no formato Problem Details, com um
código estável em `code`.

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "amount must not be zero",
  "instance": "/clients/a7c3d6b1-52d4-4a36-9a87-1f12e4b39010/operations",
  "code": "INVALID_AMOUNT"
}
```

| Status | Quando ocorre |
| --- | --- |
| `400 Bad Request` | JSON inválido, UUID malformado, nome/descrição inválidos, status desconhecido, valor zero ou valor fora da precisão de 17 dígitos inteiros e duas casas decimais |
| `404 Not Found` | `clientId` não corresponde a um cliente |
| `409 Conflict` | Tentativa de registrar operação para cliente `INACTIVE` |

**Exemplo — valor zero**

```http
HTTP/1.1 400 Bad Request
Content-Type: application/problem+json
```

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "amount must not be zero",
  "instance": "/clients/a7c3d6b1-52d4-4a36-9a87-1f12e4b39010/operations",
  "code": "INVALID_AMOUNT"
}
```
