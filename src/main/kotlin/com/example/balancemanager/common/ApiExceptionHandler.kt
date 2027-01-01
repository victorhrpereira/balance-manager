package com.example.balancemanager.common

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.ConstraintViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ProblemDetail
import org.springframework.http.ResponseEntity
import org.springframework.http.converter.HttpMessageNotReadableException
import org.springframework.web.bind.MethodArgumentNotValidException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException
import java.net.URI

@RestControllerAdvice
class ApiExceptionHandler {
    @ExceptionHandler(ClientNotFoundException::class)
    fun clientNotFound(
        exception: ClientNotFoundException,
        request: HttpServletRequest
    ): ResponseEntity<ProblemDetail> =
        problem(HttpStatus.NOT_FOUND, exception.message ?: "Client not found", "CLIENT_NOT_FOUND", request)

    @ExceptionHandler(InactiveClientException::class)
    fun inactiveClient(
        exception: InactiveClientException,
        request: HttpServletRequest
    ): ResponseEntity<ProblemDetail> =
        problem(HttpStatus.CONFLICT, exception.message ?: "Client is inactive", "CLIENT_INACTIVE", request)

    @ExceptionHandler(InvalidOperationAmountException::class)
    fun invalidAmount(
        exception: InvalidOperationAmountException,
        request: HttpServletRequest
    ): ResponseEntity<ProblemDetail> =
        problem(HttpStatus.BAD_REQUEST, exception.message ?: "Invalid amount", "INVALID_AMOUNT", request)

    @ExceptionHandler(MethodArgumentNotValidException::class)
    fun invalidBody(
        exception: MethodArgumentNotValidException,
        request: HttpServletRequest
    ): ResponseEntity<ProblemDetail> {
        val detail = exception.bindingResult.fieldErrors
            .firstOrNull()
            ?.let { "${it.field}: ${it.defaultMessage}" }
            ?: "Request body is invalid"
        return problem(HttpStatus.BAD_REQUEST, detail, "VALIDATION_ERROR", request)
    }

    @ExceptionHandler(
        HttpMessageNotReadableException::class,
        MethodArgumentTypeMismatchException::class,
        ConstraintViolationException::class
    )
    fun malformedRequest(
        exception: Exception,
        request: HttpServletRequest
    ): ResponseEntity<ProblemDetail> =
        problem(HttpStatus.BAD_REQUEST, "Request contains an invalid value", "INVALID_REQUEST", request)

    private fun problem(
        status: HttpStatus,
        detail: String,
        code: String,
        request: HttpServletRequest
    ): ResponseEntity<ProblemDetail> {
        val body = ProblemDetail.forStatusAndDetail(status, detail)
        body.instance = URI.create(request.requestURI)
        body.setProperty("code", code)
        return ResponseEntity.status(status)
            .contentType(MediaType.APPLICATION_PROBLEM_JSON)
            .body(body)
    }
}
