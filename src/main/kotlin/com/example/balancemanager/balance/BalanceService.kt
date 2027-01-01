package com.example.balancemanager.balance

import com.example.balancemanager.api.BalanceResponse
import com.example.balancemanager.common.ClientNotFoundException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class BalanceService(
    private val balanceRepository: BalanceRepository
) {
    @Transactional(readOnly = true)
    fun get(clientId: UUID): BalanceResponse {
        val balance = balanceRepository.findByClientClientId(clientId)
            ?: throw ClientNotFoundException(clientId)
        return BalanceResponse(
            clientId = balance.client.clientId,
            totalBalance = balance.totalBalance,
            createdAt = balance.createdAt,
            updatedAt = balance.updatedAt
        )
    }
}
