package com.example.balancemanager.client

import com.example.balancemanager.api.BalanceSummaryResponse
import com.example.balancemanager.api.ClientListItemResponse
import com.example.balancemanager.api.ClientResponse
import com.example.balancemanager.api.CreateClientRequest
import com.example.balancemanager.api.UpdateClientRequest
import com.example.balancemanager.api.UpdateClientStatusRequest
import com.example.balancemanager.balance.BalanceEntity
import com.example.balancemanager.balance.BalanceRepository
import com.example.balancemanager.common.ClientNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.util.UUID

@Service
class ClientService(
    private val clientRepository: ClientRepository,
    private val balanceRepository: BalanceRepository
) {
    @Transactional
    fun create(request: CreateClientRequest): ClientResponse {
        val now = Instant.now()
        val client = clientRepository.save(
            ClientEntity(
                fullName = request.fullName.trim(),
                createdAt = now,
                updatedAt = now
            )
        )
        balanceRepository.save(
            BalanceEntity(
                client = client,
                createdAt = now,
                updatedAt = now
            )
        )
        return client.toResponse()
    }

    @Transactional(readOnly = true)
    fun list(): List<ClientListItemResponse> =
        balanceRepository.findAllForClientList().map { balance ->
            balance.client.toListItemResponse(balance)
        }

    @Transactional(readOnly = true)
    fun get(clientId: UUID): ClientResponse =
        findClient(clientId).toResponse()

    @Transactional
    fun update(clientId: UUID, request: UpdateClientRequest): ClientResponse {
        val client = findClient(clientId)
        client.fullName = request.fullName.trim()
        client.updatedAt = Instant.now()
        return client.toResponse()
    }

    @Transactional
    fun updateStatus(clientId: UUID, request: UpdateClientStatusRequest): ClientResponse {
        val client = findClient(clientId)
        if (client.status != request.status) {
            client.status = request.status
            client.updatedAt = Instant.now()
        }
        return client.toResponse()
    }

    private fun findClient(clientId: UUID): ClientEntity =
        clientRepository.findByClientId(clientId) ?: throw ClientNotFoundException(clientId)

    private fun ClientEntity.toResponse() = ClientResponse(
        clientId = clientId,
        fullName = fullName,
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun ClientEntity.toListItemResponse(balance: BalanceEntity) =
        ClientListItemResponse(
            clientId = clientId,
            fullName = fullName,
            status = status,
            createdAt = createdAt,
            updatedAt = updatedAt,
            balance = BalanceSummaryResponse(totalBalance = balance.totalBalance)
        )
}
