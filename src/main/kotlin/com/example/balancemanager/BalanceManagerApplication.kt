package com.example.balancemanager

import io.swagger.v3.oas.annotations.OpenAPIDefinition
import io.swagger.v3.oas.annotations.info.Info
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
@OpenAPIDefinition(
    info = Info(
        title = "Balance Manager API",
        version = "1.0",
        description = "API local para cadastro de clientes, consulta de saldo e operações financeiras."
    )
)
class BalanceManagerApplication

fun main(args: Array<String>) {
    runApplication<BalanceManagerApplication>(*args)
}
