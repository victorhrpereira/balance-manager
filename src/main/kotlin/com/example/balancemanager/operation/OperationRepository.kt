package com.example.balancemanager.operation

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface OperationRepository : JpaRepository<OperationEntity, Long> {
    @Query(
        """
        select operation from OperationEntity operation
        join operation.balance balance
        join balance.client client
        where client.clientId = :clientId
        order by operation.createdAt desc, operation.idtOperation desc
        """
    )
    fun findAllForClientNewestFirst(@Param("clientId") clientId: UUID): List<OperationEntity>
}
