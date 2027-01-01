package com.example.balancemanager.api

import com.example.balancemanager.client.ClientStatus
import com.example.balancemanager.operation.OperationType
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Digits
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

data class CreateClientRequest(
    @field:NotBlank
    @field:Schema(description = "Nome completo do cliente", example = "Ana Souza")
    val fullName: String
)

data class UpdateClientRequest(
    @field:NotBlank
    @field:Schema(description = "Novo nome completo do cliente", example = "Ana Souza Silva")
    val fullName: String
)

data class UpdateClientStatusRequest(
    @field:Schema(description = "Status desejado; aceita ACTIVE ou INACTIVE", example = "INACTIVE")
    val status: ClientStatus
)

data class CreateOperationRequest(
    @field:Digits(integer = 17, fraction = 2)
    @field:Schema(
        description = "Valor assinado em BRL: positivo para crédito, negativo para débito e diferente de zero.",
        example = "125.75"
    )
    val amount: BigDecimal,

    @field:NotBlank
    @field:Size(max = 500)
    @field:Schema(description = "Descrição obrigatória da operação, com até 500 caracteres.")
    val description: String
)

data class ClientResponse(
    val clientId: UUID,
    val fullName: String,
    val status: ClientStatus,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class BalanceSummaryResponse(
    val totalBalance: BigDecimal,
    val currency: String = "BRL"
)

data class ClientListItemResponse(
    val clientId: UUID,
    val fullName: String,
    val status: ClientStatus,
    val createdAt: Instant,
    val updatedAt: Instant,
    val balance: BalanceSummaryResponse
)

data class BalanceResponse(
    val clientId: UUID,
    val totalBalance: BigDecimal,
    val currency: String = "BRL",
    val createdAt: Instant,
    val updatedAt: Instant
)

data class OperationResponse(
    val operationId: UUID,
    val type: OperationType,
    val amount: BigDecimal,
    val description: String,
    val createdAt: Instant
)

data class CreateOperationResponse(
    val operationId: UUID,
    val clientId: UUID,
    val type: OperationType,
    val amount: BigDecimal,
    val description: String,
    val createdAt: Instant,
    val balanceAfter: BigDecimal,
    val currency: String = "BRL"
)
