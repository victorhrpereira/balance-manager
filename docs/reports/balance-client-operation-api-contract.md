# Relatório de execução — Contrato da API de controle de saldo

## Dados da execução

- Arquivo de origem: `docs/technical/balance-client-operation-api-contract.md`
- Mapeamento: [`docs/tests-scenarios/balance-client-operation-api-contract.md`](../../docs/tests-scenarios/balance-client-operation-api-contract.md)
- Base efetiva da API: `http://localhost:8080`
- URL da interface Swagger: `http://localhost:8080/swagger-ui/index.html#/`
- Navegador: Chrome controlado pelo Playwright MCP
- Início da execução: `2027-01-01 16:47:15 (UTC-03:00, horário de Brasília)`
- Fim da execução: `2027-01-01 17:02:10 (UTC-03:00, horário de Brasília)`
- Origem da expectativa: documento técnico e contrato publicado no OpenAPI/código da aplicação

## Resumo

- <strong><span style="color:#006400">PASSOU: 15</span></strong>
- <strong><span style="color:#8B0000">FALHOU: 1</span></strong>
- BLOQUEADO: 0
- NÃO EXECUTADO: 0

A execução visual foi realizada no Swagger UI. Não há aprovações sem evidência correspondente.

## Fontes consultadas

- `docs/technical/balance-client-operation-api-contract.md`
- `src/main/resources/application.yaml`
- Controladores e modelos publicados no OpenAPI da aplicação
- Swagger UI em `http://localhost:8080/swagger-ui/index.html#/`

## Limitações e limpeza

- Foram criados somente registros identificáveis de teste. Não houve exclusão ou alteração de dados reais. Não existe endpoint DELETE nesta versão.
- Os registros temporários não foram excluídos porque a API não permite exclusão.
- Foi encontrado um desvio de contrato no detalhe do erro de amount zero.

## Defeitos encontrados

- CT-013: o `detail` observado usa "Operation amount must not be zero", divergindo do detalhe documentado.

## Status do PDF

Gerado a partir do Markdown final usando o Chrome disponível pelo Playwright MCP. PDF válido gerado no caminho canônico.

## Resultados individuais

### CT-001 - Criar cliente válido e saldo inicial zero

```gherkin
# language: pt
@ct-001 @clientes @criacao
Cenário: Criar cliente válido e saldo inicial zero
  Dado que a API está disponível sem autenticação
  E o método POST /clients está publicado no Swagger
  E o Swagger está preparado para enviar JSON
  Quando eu envio POST /clients com o corpo:
    | campo    | valor                         |
    | fullName | Cliente QA 2027-01-01 163713 |
  Então a resposta deve ter status 201 Created
  E o corpo deve conter um clientId UUID gerado pelo servidor
  E fullName deve ser "Cliente QA 2027-01-01 163713"
  E status deve ser "ACTIVE"
  E createdAt e updatedAt devem usar ISO 8601 UTC terminado em Z
  E o cabeçalho Location deve apontar para /clients/{clientId}
  Quando eu consulto GET /clients/{clientId}/balance
  Então a resposta deve ter status 200 OK
  E totalBalance deve ser 0
  E currency deve ser "BRL"
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** 201 Created. O cliente foi criado com fullName "Cliente QA 2027-01-01 163713", status ACTIVE e clientId `604eac3d-0355-4970-a7e6-9458689a4866`. O cabeçalho Location apontou para /clients/604eac3d-0355-4970-a7e6-9458689a4866 e o saldo inicial consultado foi 0 BRL.

**Evidência:** ![Captura Swagger CT-001](evidence/balance-client-operation-api-contract/ct-001.png)

### CT-002 - Rejeitar criação com nome vazio ou somente espaços

```gherkin
# language: pt
@ct-002 @clientes @validacao
Esquema do Cenário: Rejeitar criação com nome inválido
  Dado que a API está disponível sem autenticação
  Quando eu envio POST /clients com fullName igual a "<nome>"
  Então a resposta deve ter status 400 Bad Request
  E content-type deve ser application/problem+json
  E o corpo de erro deve conter code

  Exemplos:
    | nome   |
    |        |
    |       |
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** Ambos os exemplos retornaram 400 Bad Request com application/problem+json e code VALIDATION_ERROR.

**Evidência:** ![Captura Swagger CT-002](evidence/balance-client-operation-api-contract/ct-002.png)

### CT-003 - Listar clientes ativos e inativos com saldos

```gherkin
# language: pt
@ct-003 @clientes @consulta
Cenário: Listar todos os clientes com seus saldos
  Dado que existem clientes ativos e inativos criados exclusivamente para teste
  Quando eu envio GET /clients
  Então a resposta deve ter status 200 OK
  E o corpo deve ser uma lista sem paginação
  E os itens devem conter clientId, fullName, status, createdAt, updatedAt e balance
  E balance deve conter totalBalance e currency "BRL"
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** GET /clients retornou 200 OK com lista de clientes e saldo de cada item em BRL.

**Evidência:** ![Captura Swagger CT-003](evidence/balance-client-operation-api-contract/ct-003.png)

### CT-004 - Consultar cliente existente

```gherkin
# language: pt
@ct-004 @clientes @consulta
Cenário: Consultar cliente existente
  Dado que existe um cliente criado pelo cenário CT-001
  Quando eu envio GET /clients/{clientId}
  Então a resposta deve ter status 200 OK
  E o corpo deve corresponder ao cliente consultado
  E clientId deve ser o mesmo usado na rota
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** GET /clients/{clientId} retornou 200 OK para o cliente 344a73ba-f29b-4f3e-b0e3-ea66db763e98.

**Evidência:** ![Captura Swagger CT-004](evidence/balance-client-operation-api-contract/ct-004.png)

### CT-005 - Consultar cliente inexistente

```gherkin
# language: pt
@ct-005 @clientes @validacao
Cenário: Consultar cliente inexistente
  Dado que a API está disponível
  E o UUID 00000000-0000-4000-8000-000000000000 não corresponde a nenhum cliente
  Quando eu envio GET /clients/00000000-0000-4000-8000-000000000000
  Então a resposta deve ter status 404 Not Found
  E content-type deve ser application/problem+json
  E o corpo deve conter status 404 e um code estável
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** GET /clients/00000000-0000-4000-8000-000000000000 retornou 404 Not Found com application/problem+json e code CLIENT_NOT_FOUND.

**Evidência:** ![Captura Swagger CT-005](evidence/balance-client-operation-api-contract/ct-005.png)

### CT-006 - Atualizar nome do cliente válido

```gherkin
# language: pt
@ct-006 @clientes @atualizacao
Cenário: Atualizar nome do cliente válido
  Dado que existe um cliente ativo criado exclusivamente para teste
  Quando eu envio PATCH /clients/{clientId} com o corpo:
    | campo    | valor                                   |
    | fullName | Cliente QA Atualizado 2027-01-01 163713 |
  Então a resposta deve ter status 200 OK
  E o corpo deve preservar clientId e status
  E fullName deve ser "Cliente QA Atualizado 2027-01-01 163713"
  E updatedAt deve ser posterior ou igual ao valor anterior
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** PATCH /clients/{clientId} retornou 200 OK e atualizou o nome, preservando clientId e status ACTIVE.

**Evidência:** ![Captura Swagger CT-006](evidence/balance-client-operation-api-contract/ct-006.png)

### CT-007 - Rejeitar atualização com nome vazio

```gherkin
# language: pt
@ct-007 @clientes @validacao
Cenário: Rejeitar atualização com nome vazio
  Dado que existe um cliente criado exclusivamente para teste
  Quando eu envio PATCH /clients/{clientId} com fullName igual a "   "
  Então a resposta deve ter status 400 Bad Request
  E content-type deve ser application/problem+json
  E o nome do cliente não deve ser alterado
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** PATCH com nome somente com espaços retornou 400 Bad Request com code VALIDATION_ERROR; o nome não foi alterado.

**Evidência:** ![Captura Swagger CT-007](evidence/balance-client-operation-api-contract/ct-007.png)

### CT-008 - Inativar cliente ativo

```gherkin
# language: pt
@ct-008 @clientes @status
Cenário: Inativar cliente ativo
  Dado que existe um cliente ativo criado exclusivamente para teste
  Quando eu envio PATCH /clients/{clientId}/status com o corpo {"status":"INACTIVE"}
  Então a resposta deve ter status 200 OK
  E status deve ser "INACTIVE"
  E updatedAt deve ser atualizado
  E uma consulta subsequente deve continuar encontrando o cliente
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** PATCH /status retornou 200 OK e status INACTIVE.

**Evidência:** ![Captura Swagger CT-008](evidence/balance-client-operation-api-contract/ct-008.png)

### CT-009 - Rejeitar operação em cliente inativo

```gherkin
# language: pt
@ct-009 @operacoes @regra-negocio
Cenário: Rejeitar operação em cliente inativo
  Dado que existe um cliente inativo criado exclusivamente para teste
  E o saldo e o histórico anteriores são conhecidos
  Quando eu envio POST /clients/{clientId}/operations com amount 10.00 e description "Operação rejeitada QA"
  Então a resposta deve ter status 409 Conflict
  E content-type deve ser application/problem+json
  E o saldo deve permanecer sem alteração
  E o histórico não deve receber uma nova operação
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** POST de operação para cliente inativo retornou 409 Conflict com code CLIENT_INACTIVE.

**Evidência:** ![Captura Swagger CT-009](evidence/balance-client-operation-api-contract/ct-009.png)

### CT-010 - Consultar saldo inicial e assinado

```gherkin
# language: pt
@ct-010 @saldo @consulta
Cenário: Consultar saldo inicial e assinado
  Dado que existe um cliente criado exclusivamente para teste
  E seu saldo inicial é zero
  Quando eu envio GET /clients/{clientId}/balance
  Então a resposta deve ter status 200 OK
  E clientId deve corresponder ao cliente consultado
  E totalBalance deve ser zero
  E currency deve ser "BRL"
  E createdAt e updatedAt devem usar ISO 8601 UTC terminado em Z
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** GET /balance retornou 200 OK com totalBalance 0 e currency BRL.

**Evidência:** ![Captura Swagger CT-010](evidence/balance-client-operation-api-contract/ct-010.png)

### CT-011 - Registrar crédito e atualizar saldo

```gherkin
# language: pt
@ct-011 @operacoes @credito
Cenário: Registrar crédito e atualizar saldo
  Dado que existe um cliente ativo criado exclusivamente para teste
  E o saldo inicial é conhecido
  Quando eu envio POST /clients/{clientId}/operations com amount 125.75 e description "Depósito QA"
  Então a resposta deve ter status 201 Created
  E type deve ser "CREDIT"
  E amount deve ser 125.75
  E operationId deve ser um UUID gerado pelo servidor
  E balanceAfter deve representar o saldo após o crédito
  E currency deve ser "BRL"
  Quando eu consulto GET /clients/{clientId}/balance
  Então o saldo deve corresponder ao balanceAfter da operação
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** POST /operations retornou 201 Created: CREDIT, amount 125.75, operationId gerado e balanceAfter 125.75.

**Evidência:** ![Captura Swagger CT-011](evidence/balance-client-operation-api-contract/ct-011.png)

### CT-012 - Registrar débito e permitir saldo negativo

```gherkin
# language: pt
@ct-012 @operacoes @debito
Cenário: Registrar débito e permitir saldo negativo
  Dado que existe um cliente ativo criado exclusivamente para teste
  E o saldo inicial é zero
  Quando eu envio POST /clients/{clientId}/operations com amount -40.00 e description "Compra QA"
  Então a resposta deve ter status 201 Created
  E type deve ser "DEBIT"
  E amount deve ser -40.00
  E balanceAfter deve ser -40.00
  Quando eu consulto GET /clients/{clientId}/balance
  Então totalBalance deve ser -40.00
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** POST /operations em cliente próprio com saldo zero retornou 201 Created: DEBIT, amount -40 e balanceAfter -40; a consulta de saldo mostrou -40.

**Evidência:** ![Captura Swagger CT-012](evidence/balance-client-operation-api-contract/ct-012.png)

### CT-013 - Rejeitar operação de valor zero

```gherkin
# language: pt
@ct-013 @operacoes @validacao
Cenário: Rejeitar operação de valor zero
  Dado que existe um cliente ativo criado exclusivamente para teste
  E o saldo e o histórico anteriores são conhecidos
  Quando eu envio POST /clients/{clientId}/operations com amount 0.00 e description "Teste zero QA"
  Então a resposta deve ter status 400 Bad Request
  E content-type deve ser application/problem+json
  E code deve ser "INVALID_AMOUNT"
  E detail deve ser "amount must not be zero"
  E o saldo não deve ser alterado
  E o histórico não deve receber uma nova operação
```

<strong><span style="color:#8B0000">Resultado: FALHOU</span></strong>

**Resultado observado:** Observado 400 Bad Request e code INVALID_AMOUNT, mas o detail foi "Operation amount must not be zero", divergindo de "amount must not be zero" exigido.

**Evidência:** ![Captura Swagger CT-013](evidence/balance-client-operation-api-contract/ct-013.png)

### CT-014 - Rejeitar valor fora da precisão definida

```gherkin
# language: pt
@ct-014 @operacoes @validacao @limite
Esquema do Cenário: Rejeitar valor fora da precisão definida
  Dado que existe um cliente ativo criado exclusivamente para teste
  Quando eu envio POST /clients/{clientId}/operations com amount "<amount>" e description "Teste precisão QA"
  Então a resposta deve ter status 400 Bad Request
  E content-type deve ser application/problem+json

  Exemplos:
    | amount                             |
    | 100000000000000000                  |
    | 1.001                              |
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** Os dois exemplos fora da precisão retornaram 400 Bad Request com application/problem+json e code VALIDATION_ERROR.

**Evidência:** ![Captura Swagger CT-014](evidence/balance-client-operation-api-contract/ct-014.png)

### CT-015 - Consultar histórico em ordem decrescente

```gherkin
# language: pt
@ct-015 @operacoes @historico
Cenário: Consultar histórico em ordem decrescente
  Dado que existe um cliente ativo criado exclusivamente para teste
  E foram registrados um crédito de 125.75 e um débito de -40.00
  Quando eu envio GET /clients/{clientId}/operations
  Então a resposta deve ter status 200 OK
  E o corpo deve ser uma lista sem paginação
  E os lançamentos devem aparecer do mais recente para o mais antigo
  E a operação mais recente deve ter amount -40.00 e type "DEBIT"
  E a operação anterior deve ter amount 125.75 e type "CREDIT"
  E cada item deve conter operationId, type, amount, description e createdAt
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** GET /operations retornou 200 OK. O histórico estava em ordem decrescente: débito -40 mais recente e crédito 125.75 anterior.

**Evidência:** ![Captura Swagger CT-015](evidence/balance-client-operation-api-contract/ct-015.png)

### CT-016 - Consultar operação ou cliente inexistente por UUID

```gherkin
# language: pt
@ct-016 @validacao @uuid
Esquema do Cenário: Rejeitar UUID de cliente inexistente
  Dado que a API está disponível
  Quando eu envio "<metodo>" "<rota>"
  Então a resposta deve ter status 404 Not Found
  E content-type deve ser application/problem+json

  Exemplos:
    | metodo | rota                                                        |
    | GET    | /clients/00000000-0000-4000-8000-000000000000/balance       |
    | GET    | /clients/00000000-0000-4000-8000-000000000000/operations    |
    | POST   | /clients/00000000-0000-4000-8000-000000000000/operations    |
```

<strong><span style="color:#006400">Resultado: PASSOU</span></strong>

**Resultado observado:** GET /balance, GET /operations e POST /operations com UUID inexistente retornaram 404 Not Found e code CLIENT_NOT_FOUND.

**Evidência:** ![Captura Swagger CT-016](evidence/balance-client-operation-api-contract/ct-016.png)

## Encerramento do navegador

O navegador iniciado/controlado pelo Playwright MCP foi fechado com sucesso pela ferramenta `browser_close` após a geração e a captura dos resultados.
