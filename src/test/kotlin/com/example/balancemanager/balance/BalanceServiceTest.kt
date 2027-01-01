package com.example.balancemanager.balance

import com.example.balancemanager.client.ClientEntity
import com.example.balancemanager.common.ClientNotFoundException
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

class BalanceServiceTest {
    private val balanceRepository = mockk<BalanceRepository>()
    private val service = BalanceService(balanceRepository)

    @Test
    fun `get returns client balance and timestamps`() {
        val createdAt = Instant.parse("2027-01-01T10:00:00Z")
        val updatedAt = Instant.parse("2027-01-01T11:00:00Z")
        val client = ClientEntity(fullName = "Ana Souza")
        val balance = BalanceEntity(
            client = client,
            totalBalance = BigDecimal("-12.50"),
            createdAt = createdAt,
            updatedAt = updatedAt
        )
        every { balanceRepository.findByClientClientId(client.clientId) } returns balance

        val response = service.get(client.clientId)

        assertEquals(client.clientId, response.clientId)
        assertEquals(BigDecimal("-12.50"), response.totalBalance)
        assertEquals("BRL", response.currency)
        assertEquals(createdAt, response.createdAt)
        assertEquals(updatedAt, response.updatedAt)
    }

    @Test
    fun `get throws when client balance does not exist`() {
        val clientId = UUID.randomUUID()
        every { balanceRepository.findByClientClientId(clientId) } returns null

        assertThrows(ClientNotFoundException::class.java) {
            service.get(clientId)
        }
    }
}
