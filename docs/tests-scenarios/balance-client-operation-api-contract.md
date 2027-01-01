# language: pt

# Cenários de teste — Contrato da API de controle de saldo

Este mapeamento deriva exclusivamente de `docs/technical/balance-client-operation-api-contract.md`, complementado pelo contrato publicado no código do projeto.

## CT-001 — Criar cliente válido e saldo inicial zero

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

## CT-002 — Rejeitar criação com nome vazio ou somente espaços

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

## CT-003 — Listar clientes ativos e inativos com saldos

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

## CT-004 — Consultar cliente existente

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

## CT-005 — Consultar cliente inexistente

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

## CT-006 — Atualizar nome do cliente válido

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

## CT-007 — Rejeitar atualização com nome vazio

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

## CT-008 — Inativar cliente ativo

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

## CT-009 — Rejeitar operação em cliente inativo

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

## CT-010 — Consultar saldo inicial e assinado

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

## CT-011 — Registrar crédito e atualizar saldo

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

## CT-012 — Registrar débito e permitir saldo negativo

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

## CT-013 — Rejeitar operação de valor zero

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

## CT-014 — Rejeitar valor fora da precisão definida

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

## CT-015 — Consultar histórico em ordem decrescente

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

## CT-016 — Consultar operação ou cliente inexistente por UUID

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
