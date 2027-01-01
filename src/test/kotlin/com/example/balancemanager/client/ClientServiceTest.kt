package com.example.balancemanager.client

import com.example.balancemanager.api.CreateClientRequest
import com.example.balancemanager.api.UpdateClientRequest
import com.example.balancemanager.api.UpdateClientStatusRequest
import com.example.balancemanager.balance.BalanceEntity
import com.example.balancemanager.balance.BalanceRepository
import com.example.balancemanager.common.ClientNotFoundException
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

class ClientServiceTest {
    private val clientRepository = mockk<ClientRepository>()
    private val balanceRepository = mockk<BalanceRepository>()
    private lateinit var service: ClientService

    @BeforeEach
    fun setUp() {
        service = ClientService(clientRepository, balanceRepository)
    }

    @Test
    fun `create trims client name and creates active client with zero balance`() {
        every { clientRepository.save(any()) } answers { firstArg() }
        every { balanceRepository.save(any()) } answers { firstArg() }
        val savedClient = slot<ClientEntity>()
        val savedBalance = slot<BalanceEntity>()

        val response = service.create(CreateClientRequest("  Ana Souza  "))

        verify(exactly = 1) { clientRepository.save(capture(savedClient)) }
        verify(exactly = 1) { balanceRepository.save(capture(savedBalance)) }
        assertEquals("Ana Souza", response.fullName)
        assertEquals(ClientStatus.ACTIVE, response.status)
        assertEquals(response.clientId, savedBalance.captured.client.clientId)
        assertEquals(BigDecimal.ZERO.setScale(2), savedBalance.captured.totalBalance)
        assertEquals(savedClient.captured.createdAt, savedBalance.captured.createdAt)
    }

    @Test
    fun `update trims client name and refreshes updated timestamp`() {
        val originalTimestamp = Instant.parse("2027-01-01T10:00:00Z")
        val client = ClientEntity(
            fullName = "Ana Souza",
            createdAt = originalTimestamp,
            updatedAt = originalTimestamp
        )
        every { clientRepository.findByClientId(client.clientId) } returns client

        val response = service.update(client.clientId, UpdateClientRequest("  Ana Silva  "))

        assertEquals("Ana Silva", response.fullName)
        assertTrue(response.updatedAt.isAfter(originalTimestamp))
    }

    @Test
    fun `update status changes timestamp only when status changes`() {
        val originalTimestamp = Instant.parse("2027-01-01T10:00:00Z")
        val client = ClientEntity(
            fullName = "Ana Souza",
            createdAt = originalTimestamp,
            updatedAt = originalTimestamp
        )
        every { clientRepository.findByClientId(client.clientId) } returns client

        val inactivated = service.updateStatus(
            client.clientId,
            UpdateClientStatusRequest(ClientStatus.INACTIVE)
        )
        val alreadyInactive = service.updateStatus(
            client.clientId,
            UpdateClientStatusRequest(ClientStatus.INACTIVE)
        )

        assertEquals(ClientStatus.INACTIVE, inactivated.status)
        assertTrue(inactivated.updatedAt.isAfter(originalTimestamp))
        assertEquals(inactivated.updatedAt, alreadyInactive.updatedAt)
        assertNotEquals(client.createdAt, inactivated.updatedAt)
    }

    @Test
    fun `get throws when client does not exist`() {
        val clientId = UUID.randomUUID()
        every { clientRepository.findByClientId(clientId) } returns null

        assertThrows(ClientNotFoundException::class.java) {
            service.get(clientId)
        }
    }
}
