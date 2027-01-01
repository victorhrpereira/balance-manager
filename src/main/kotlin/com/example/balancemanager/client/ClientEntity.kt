package com.example.balancemanager.client

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.SequenceGenerator
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "client")
@SequenceGenerator(
    name = "client_idt_generator",
    sequenceName = "client_idt_client_seq",
    allocationSize = 1
)
class ClientEntity(
    @field:Column(name = "client_id", nullable = false, unique = true, updatable = false)
    val clientId: UUID = UUID.randomUUID(),

    @field:Column(name = "full_name", nullable = false, columnDefinition = "text")
    var fullName: String,

    @field:Enumerated(EnumType.STRING)
    @field:Column(name = "status", nullable = false, length = 8)
    var status: ClientStatus = ClientStatus.ACTIVE,

    @field:Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),

    @field:Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = createdAt
) {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "client_idt_generator")
    @field:Column(name = "idt_client")
    var idtClient: Long? = null
        protected set
}
