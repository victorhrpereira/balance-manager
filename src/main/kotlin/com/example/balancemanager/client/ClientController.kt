package com.example.balancemanager.client

import com.example.balancemanager.api.ClientListItemResponse
import com.example.balancemanager.api.ClientResponse
import com.example.balancemanager.api.CreateClientRequest
import com.example.balancemanager.api.UpdateClientRequest
import com.example.balancemanager.api.UpdateClientStatusRequest
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.net.URI
import java.util.UUID

@RestController
@RequestMapping("/clients")
@Tag(name = "Clientes")
class ClientController(
    private val clientService: ClientService
) {
    @PostMapping
    @Operation(summary = "Cadastrar cliente e criar saldo inicial zero")
    fun create(@Valid @RequestBody request: CreateClientRequest): ResponseEntity<ClientResponse> {
        val client = clientService.create(request)
        return ResponseEntity.created(URI.create("/clients/${client.clientId}")).body(client)
    }

    @GetMapping
    @Operation(summary = "Listar todos os clientes, com seus saldos atuais")
    fun list(): List<ClientListItemResponse> = clientService.list()

    @GetMapping("/{clientId}")
    @Operation(summary = "Consultar cliente pelo UUID público")
    fun get(@PathVariable clientId: UUID): ClientResponse = clientService.get(clientId)

    @PatchMapping("/{clientId}")
    @Operation(summary = "Atualizar nome completo do cliente")
    fun update(
        @PathVariable clientId: UUID,
        @Valid @RequestBody request: UpdateClientRequest
    ): ClientResponse = clientService.update(clientId, request)

    @PatchMapping("/{clientId}/status")
    @Operation(summary = "Definir status ACTIVE ou INACTIVE")
    fun updateStatus(
        @PathVariable clientId: UUID,
        @Valid @RequestBody request: UpdateClientStatusRequest
    ): ClientResponse = clientService.updateStatus(clientId, request)
}
