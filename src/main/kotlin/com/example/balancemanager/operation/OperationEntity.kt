package com.example.balancemanager.operation

import com.example.balancemanager.balance.BalanceEntity
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.SequenceGenerator
import jakarta.persistence.Table
import java.math.BigDecimal
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "operation")
@SequenceGenerator(
    name = "operation_idt_generator",
    sequenceName = "operation_idt_operation_seq",
    allocationSize = 1
)
class OperationEntity(
    @field:ManyToOne(fetch = FetchType.LAZY, optional = false)
    @field:JoinColumn(name = "idt_balance", nullable = false)
    val balance: BalanceEntity,

    @field:Column(name = "operation_id", nullable = false, unique = true, updatable = false)
    val operationId: UUID = UUID.randomUUID(),

    @field:Enumerated(EnumType.STRING)
    @field:Column(name = "operation_type", nullable = false, length = 6, updatable = false)
    val type: OperationType,

    @field:Column(name = "amount", nullable = false, precision = 19, scale = 2, updatable = false)
    val amount: BigDecimal,

    @field:Column(name = "description", nullable = false, length = 500, updatable = false)
    val description: String,

    @field:Column(name = "created_at", nullable = false, updatable = false)
    val createdAt: Instant = Instant.now()
) {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "operation_idt_generator")
    @field:Column(name = "idt_operation")
    var idtOperation: Long? = null
        protected set
}
