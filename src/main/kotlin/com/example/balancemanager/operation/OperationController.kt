package com.example.balancemanager.operation

import com.example.balancemanager.api.CreateOperationRequest
import com.example.balancemanager.api.CreateOperationResponse
import com.example.balancemanager.api.OperationResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
@RequestMapping("/clients/{clientId}/operations")
@Tag(name = "Operações")
class OperationController(
    private val operationService: OperationService
) {
    @PostMapping
    @Operation(summary = "Registrar crédito ou débito conforme o sinal do valor")
    fun create(
        @PathVariable clientId: UUID,
        @Valid @RequestBody request: CreateOperationRequest
    ): ResponseEntity<CreateOperationResponse> {
        val operation = operationService.create(clientId, request.amount, request.description)
        return ResponseEntity.status(HttpStatus.CREATED).body(operation)
    }

    @GetMapping
    @Operation(summary = "Consultar histórico do mais recente para o mais antigo")
    fun list(@PathVariable clientId: UUID): List<OperationResponse> =
        operationService.list(clientId)
}
