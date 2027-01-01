package com.example.balancemanager.balance

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.util.UUID

interface BalanceRepository : JpaRepository<BalanceEntity, Long> {
    @Query(
        "select balance from BalanceEntity balance join fetch balance.client " +
            "where balance.client.clientId = :clientId"
    )
    fun findByClientClientId(clientId: UUID): BalanceEntity?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
        "select balance from BalanceEntity balance join fetch balance.client " +
            "where balance.client.clientId = :clientId"
    )
    fun findByClientIdForUpdate(@Param("clientId") clientId: UUID): BalanceEntity?

    @Query(
        "select balance from BalanceEntity balance join fetch balance.client " +
            "order by balance.client.createdAt asc, balance.idtBalance asc"
    )
    fun findAllForClientList(): List<BalanceEntity>
}
