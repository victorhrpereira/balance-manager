package com.example.balancemanager.client

import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface ClientRepository : JpaRepository<ClientEntity, Long> {
    fun findByClientId(clientId: UUID): ClientEntity?
}
