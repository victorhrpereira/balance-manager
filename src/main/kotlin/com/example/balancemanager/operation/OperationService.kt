package com.example.balancemanager.operation

import com.example.balancemanager.api.CreateOperationResponse
import com.example.balancemanager.api.OperationResponse
import com.example.balancemanager.balance.BalanceRepository
import com.example.balancemanager.client.ClientStatus
import com.example.balancemanager.common.ClientNotFoundException
import com.example.balancemanager.common.InactiveClientException
import com.example.balancemanager.common.InvalidOperationAmountException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Service
class OperationService(
    private val balanceRepository: BalanceRepository,
    private val operationRepository: OperationRepository
) {
    @Transactional
    fun create(clientId: UUID, amount: BigDecimal, description: String): CreateOperationResponse {
        if (amount.signum() == 0) {
            throw InvalidOperationAmountException()
        }

        val balance = balanceRepository.findByClientIdForUpdate(clientId)
            ?: throw ClientNotFoundException(clientId)
        if (balance.client.status != ClientStatus.ACTIVE) {
            throw InactiveClientException(clientId)
        }

        val operationType = if (amount.signum() > 0) OperationType.CREDIT else OperationType.DEBIT
        val operation = operationRepository.save(
            OperationEntity(
                balance = balance,
                type = operationType,
                amount = amount,
                description = description.trim()
            )
        )
        balance.totalBalance = balance.totalBalance.add(amount)
        balance.updatedAt = Instant.now()
        balanceRepository.save(balance)

        return CreateOperationResponse(
            operationId = operation.operationId,
            clientId = clientId,
            type = operation.type,
            amount = operation.amount,
            description = operation.description,
            createdAt = operation.createdAt,
            balanceAfter = balance.totalBalance
        )
    }

    @Transactional(readOnly = true)
    fun list(clientId: UUID): List<OperationResponse> {
        balanceRepository.findByClientClientId(clientId) ?: throw ClientNotFoundException(clientId)
        return operationRepository.findAllForClientNewestFirst(clientId).map { operation ->
            OperationResponse(
                operationId = operation.operationId,
                type = operation.type,
                amount = operation.amount,
                description = operation.description,
                createdAt = operation.createdAt
            )
        }
    }
}
