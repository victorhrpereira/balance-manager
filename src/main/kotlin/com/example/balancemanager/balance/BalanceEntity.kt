package com.example.balancemanager.balance

import com.example.balancemanager.client.ClientEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToOne
import jakarta.persistence.SequenceGenerator
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant

@Entity
@Table(name = "balance")
@SequenceGenerator(
    name = "balance_idt_generator",
    sequenceName = "balance_idt_balance_seq",
    allocationSize = 1
)
class BalanceEntity(
    @field:OneToOne(fetch = FetchType.LAZY, optional = false)
    @field:JoinColumn(name = "idt_client", nullable = false, unique = true)
    val client: ClientEntity,

    @field:Column(name = "total_balance", nullable = false, precision = 19, scale = 2)
    var totalBalance: BigDecimal = BigDecimal.ZERO.setScale(2),

    @field:Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now(),

    @field:Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = createdAt
) {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "balance_idt_generator")
    @field:Column(name = "idt_balance")
    var idtBalance: Long? = null
        protected set
}
