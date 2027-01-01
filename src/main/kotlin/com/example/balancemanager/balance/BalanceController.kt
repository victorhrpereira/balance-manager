package com.example.balancemanager.balance

import com.example.balancemanager.api.BalanceResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/clients/{clientId}/balance")
@Tag(name = "Saldo")
class BalanceController(
    private val balanceService: BalanceService
) {
    @GetMapping
    @Operation(summary = "Consultar saldo atual do cliente")
    fun get(@PathVariable clientId: UUID): BalanceResponse = balanceService.get(clientId)
}
