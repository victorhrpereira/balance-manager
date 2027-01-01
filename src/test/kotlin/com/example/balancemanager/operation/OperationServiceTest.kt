package com.example.balancemanager.operation

import com.example.balancemanager.balance.BalanceEntity
import com.example.balancemanager.balance.BalanceRepository
import com.example.balancemanager.client.ClientEntity
import com.example.balancemanager.client.ClientStatus
import com.example.balancemanager.common.ClientNotFoundException
import com.example.balancemanager.common.InactiveClientException
import com.example.balancemanager.common.InvalidOperationAmountException
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal

class OperationServiceTest {
    private val balanceRepository = mockk<BalanceRepository>()
    private val operationRepository = mockk<OperationRepository>()
    private lateinit var client: ClientEntity
    private lateinit var balance: BalanceEntity
    private lateinit var service: OperationService

    @BeforeEach
    fun setUp() {
        client = ClientEntity(fullName = "Ana Souza")
        balance = BalanceEntity(
            client = client,
            totalBalance = BigDecimal("10.00")
        )
        service = OperationService(balanceRepository, operationRepository)
        every { balanceRepository.findByClientIdForUpdate(client.clientId) } returns balance
        every { operationRepository.save(any()) } answers { firstArg() }
        every { balanceRepository.save(any()) } answers { firstArg() }
    }

    @Test
    fun `credit records positive amount and increases balance`() {
        val response = service.create(client.clientId, BigDecimal("5.25"), "Depósito")

        assertEquals(OperationType.CREDIT, response.type)
        assertEquals(BigDecimal("5.25"), response.amount)
        assertEquals(BigDecimal("15.25"), response.balanceAfter)
        verify(exactly = 1) { operationRepository.save(any()) }
        verify(exactly = 1) { balanceRepository.save(balance) }
    }

    @Test
    fun `debit records negative amount and allows negative balance`() {
        val response = service.create(client.clientId, BigDecimal("-12.50"), "Compra")

        assertEquals(OperationType.DEBIT, response.type)
        assertEquals(BigDecimal("-12.50"), response.amount)
        assertEquals(BigDecimal("-2.50"), response.balanceAfter)
    }

    @Test
    fun `zero amount is rejected before persistence`() {
        assertThrows(InvalidOperationAmountException::class.java) {
            service.create(client.clientId, BigDecimal.ZERO, "Inválida")
        }

        verify(exactly = 0) { operationRepository.save(any()) }
        verify(exactly = 0) { balanceRepository.save(any()) }
    }

    @Test
    fun `inactive client cannot receive an operation`() {
        client.status = ClientStatus.INACTIVE

        assertThrows(InactiveClientException::class.java) {
            service.create(client.clientId, BigDecimal("5.00"), "Depósito")
        }

        verify(exactly = 0) { operationRepository.save(any()) }
        verify(exactly = 0) { balanceRepository.save(any()) }
    }

    @Test
    fun `create throws when client balance does not exist`() {
        every { balanceRepository.findByClientIdForUpdate(client.clientId) } returns null

        assertThrows(ClientNotFoundException::class.java) {
            service.create(client.clientId, BigDecimal("5.00"), "Depósito")
        }

        verify(exactly = 0) { operationRepository.save(any()) }
        verify(exactly = 0) { balanceRepository.save(any()) }
    }

    @Test
    fun `list throws when client balance does not exist`() {
        every { balanceRepository.findByClientClientId(client.clientId) } returns null

        assertThrows(ClientNotFoundException::class.java) {
            service.list(client.clientId)
        }

        verify(exactly = 0) { operationRepository.findAllForClientNewestFirst(any()) }
    }
}
