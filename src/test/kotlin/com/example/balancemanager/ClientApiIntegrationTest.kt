package com.example.balancemanager

import com.jayway.jsonpath.JsonPath
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.http.HttpStatus
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.math.BigDecimal
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.concurrent.CompletableFuture

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers(disabledWithoutDocker = true)
class ClientApiIntegrationTest {
    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @LocalServerPort
    private var port: Int = 0

    private val httpClient = HttpClient.newHttpClient()

    @Test
    fun `client can be read and its name updated`() {
        val clientId = createClient("Ana Souza")

        val initial = request("GET", "/clients/$clientId")
        assertThat(initial.statusCode()).isEqualTo(HttpStatus.OK.value())
        assertThat(JsonPath.read<String>(initial.body(), "$.fullName")).isEqualTo("Ana Souza")

        val updated = request(
            "PATCH",
            "/clients/$clientId",
            """{"fullName":"Ana Souza Silva"}"""
        )
        assertThat(updated.statusCode()).isEqualTo(HttpStatus.OK.value())
        assertThat(JsonPath.read<String>(updated.body(), "$.fullName"))
            .isEqualTo("Ana Souza Silva")
    }

    @Test
    fun `documented endpoint responses match the API contract`() {
        val created = request("POST", "/clients", """{"fullName":"Isabela Martins"}""")
        assertJsonResponse(created, HttpStatus.CREATED)
        assertJsonKeys(
            created.body(),
            "clientId",
            "fullName",
            "status",
            "createdAt",
            "updatedAt"
        )
        val clientId = JsonPath.read<String>(created.body(), "$.clientId")
        assertThat(created.headers().firstValue("Location").orElse(""))
            .isEqualTo("/clients/$clientId")
        assertThat(JsonPath.read<String>(created.body(), "$.status")).isEqualTo("ACTIVE")
        assertThat(JsonPath.read<String>(created.body(), "$.createdAt")).endsWith("Z")

        val client = request("GET", "/clients/$clientId")
        assertJsonResponse(client, HttpStatus.OK)
        assertJsonKeys(
            client.body(),
            "clientId",
            "fullName",
            "status",
            "createdAt",
            "updatedAt"
        )
        assertThat(JsonPath.read<String>(client.body(), "$.clientId")).isEqualTo(clientId)

        val clients = request("GET", "/clients")
        assertJsonResponse(clients, HttpStatus.OK)
        val list = JsonPath.read<List<Map<String, Any>>>(clients.body(), "$")
        val listedClient = list.single { it["clientId"] == clientId }
        assertThat(listedClient.keys).containsExactlyInAnyOrder(
            "clientId",
            "fullName",
            "status",
            "createdAt",
            "updatedAt",
            "balance"
        )
        val listedBalance = listedClient["balance"] as Map<*, *>
        assertThat(listedBalance.keys).containsExactlyInAnyOrder("totalBalance", "currency")
        assertThat(listedBalance["currency"]).isEqualTo("BRL")
        assertThat((listedBalance["totalBalance"] as Number).toString()).isIn("0", "0.0", "0.00")

        val updated = request(
            "PATCH",
            "/clients/$clientId",
            """{"fullName":"Isabela Martins Silva"}"""
        )
        assertJsonResponse(updated, HttpStatus.OK)
        assertJsonKeys(
            updated.body(),
            "clientId",
            "fullName",
            "status",
            "createdAt",
            "updatedAt"
        )
        assertThat(JsonPath.read<String>(updated.body(), "$.fullName"))
            .isEqualTo("Isabela Martins Silva")

        val operation = request(
            "POST",
            "/clients/$clientId/operations",
            """{"amount":12.50,"description":"Crédito de contrato"}"""
        )
        assertJsonResponse(operation, HttpStatus.CREATED)
        assertJsonKeys(
            operation.body(),
            "operationId",
            "clientId",
            "type",
            "amount",
            "description",
            "createdAt",
            "balanceAfter",
            "currency"
        )
        assertThat(JsonPath.read<String>(operation.body(), "$.type")).isEqualTo("CREDIT")
        assertThat(JsonPath.read<String>(operation.body(), "$.currency")).isEqualTo("BRL")
        assertThat(JsonPath.read<String>(operation.body(), "$.operationId"))
            .matches("[0-9a-fA-F-]{36}")
        assertThat(BigDecimal(JsonPath.read<Number>(operation.body(), "$.balanceAfter").toString()))
            .isEqualByComparingTo("12.50")

        val balance = request("GET", "/clients/$clientId/balance")
        assertJsonResponse(balance, HttpStatus.OK)
        assertJsonKeys(
            balance.body(),
            "clientId",
            "totalBalance",
            "currency",
            "createdAt",
            "updatedAt"
        )
        assertThat(JsonPath.read<String>(balance.body(), "$.currency")).isEqualTo("BRL")

        val history = request("GET", "/clients/$clientId/operations")
        assertJsonResponse(history, HttpStatus.OK)
        val operations = JsonPath.read<List<Map<String, Any>>>(history.body(), "$")
        assertThat(operations).hasSize(1)
        assertThat(operations.single().keys).containsExactlyInAnyOrder(
            "operationId",
            "type",
            "amount",
            "description",
            "createdAt"
        )

        val status = request(
            "PATCH",
            "/clients/$clientId/status",
            """{"status":"INACTIVE"}"""
        )
        assertJsonResponse(status, HttpStatus.OK)
        assertJsonKeys(
            status.body(),
            "clientId",
            "fullName",
            "status",
            "createdAt",
            "updatedAt"
        )
        assertThat(JsonPath.read<String>(status.body(), "$.status")).isEqualTo("INACTIVE")
    }

    @Test
    fun `operation updates balance and appears newest first in history`() {
        val clientId = createClient("Ana Souza")

        val credit = request(
            "POST",
            "/clients/$clientId/operations",
            """{"amount":20.25,"description":"Depósito"}"""
        )
        val debit = request(
            "POST",
            "/clients/$clientId/operations",
            """{"amount":-30.00,"description":"Compra"}"""
        )

        assertThat(credit.statusCode()).isEqualTo(HttpStatus.CREATED.value())
        assertThat(JsonPath.read<String>(credit.body(), "$.type")).isEqualTo("CREDIT")
        assertThat(debit.statusCode()).isEqualTo(HttpStatus.CREATED.value())
        assertThat(JsonPath.read<String>(debit.body(), "$.type")).isEqualTo("DEBIT")

        val balance = request("GET", "/clients/$clientId/balance")
        assertThat(balance.statusCode()).isEqualTo(HttpStatus.OK.value())
        assertThat(BigDecimal(JsonPath.read<Number>(balance.body(), "$.totalBalance").toString()))
            .isEqualByComparingTo("-9.75")

        val history = request("GET", "/clients/$clientId/operations")
        assertThat(history.statusCode()).isEqualTo(HttpStatus.OK.value())
        assertThat(JsonPath.read<List<*>>(history.body(), "$")).hasSize(2)
        assertThat(JsonPath.read<String>(history.body(), "$[0].operationId"))
            .isEqualTo(JsonPath.read<String>(debit.body(), "$.operationId"))
    }

    @Test
    fun `inactive client rejects operations without changing balance`() {
        val clientId = createClient("Bruno Lima")
        val statusResponse = request(
            "PATCH",
            "/clients/$clientId/status",
            """{"status":"INACTIVE"}"""
        )
        assertThat(statusResponse.statusCode()).isEqualTo(HttpStatus.OK.value())
        assertThat(JsonPath.read<String>(statusResponse.body(), "$.status")).isEqualTo("INACTIVE")

        val rejected = request(
            "POST",
            "/clients/$clientId/operations",
            """{"amount":10.00,"description":"Depósito"}"""
        )
        assertProblem(rejected, HttpStatus.CONFLICT, "CLIENT_INACTIVE")

        val balance = request("GET", "/clients/$clientId/balance")
        assertThat(BigDecimal(JsonPath.read<Number>(balance.body(), "$.totalBalance").toString()))
            .isEqualByComparingTo(BigDecimal.ZERO)
    }

    @Test
    fun `zero amount is rejected without creating an operation`() {
        val clientId = createClient("Diego Alves")
        val rejected = request(
            "POST",
            "/clients/$clientId/operations",
            """{"amount":0,"description":"Inválida"}"""
        )

        assertProblem(rejected, HttpStatus.BAD_REQUEST, "INVALID_AMOUNT")
        val history = request("GET", "/clients/$clientId/operations")
        assertThat(JsonPath.read<List<*>>(history.body(), "$")).isEmpty()
    }

    @Test
    fun `unknown client returns problem details with not found status`() {
        val response = request("GET", "/clients/${java.util.UUID.randomUUID()}/balance")

        assertProblem(response, HttpStatus.NOT_FOUND, "CLIENT_NOT_FOUND")
    }

    @Test
    fun `invalid client uuid returns a bad request problem`() {
        val response = request("GET", "/clients/not-a-uuid")

        assertProblem(response, HttpStatus.BAD_REQUEST, "INVALID_REQUEST")
    }

    @Test
    fun `invalid client body returns validation problem`() {
        val response = request("POST", "/clients", """{"fullName":"  "}""")

        assertProblem(response, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR")
    }

    @Test
    fun `malformed json returns invalid request problem`() {
        val response = request("POST", "/clients", """{"fullName":""")

        assertProblem(response, HttpStatus.BAD_REQUEST, "INVALID_REQUEST")
    }

    @Test
    fun `unknown status returns invalid request problem`() {
        val clientId = createClient("Elisa Rocha")
        val response = request(
            "PATCH",
            "/clients/$clientId/status",
            """{"status":"ARCHIVED"}"""
        )

        assertProblem(response, HttpStatus.BAD_REQUEST, "INVALID_REQUEST")
    }

    @Test
    fun `invalid operation description returns validation problem`() {
        val clientId = createClient("Fabio Costa")
        val response = request(
            "POST",
            "/clients/$clientId/operations",
            "{\"amount\":5.00,\"description\":\"\"}"
        )

        assertProblem(response, HttpStatus.BAD_REQUEST, "VALIDATION_ERROR")
        assertThat(JsonPath.read<List<*>>(
            request("GET", "/clients/$clientId/operations").body(),
            "$"
        )).isEmpty()
    }

    @Test
    fun `client list includes each client with balance summary`() {
        val clientId = createClient("Carla Mendes")

        val response = request("GET", "/clients")

        assertThat(response.statusCode()).isEqualTo(HttpStatus.OK.value())
        val clients = JsonPath.read<List<Map<String, Any>>>(response.body(), "$")
        val listedClient = clients.first { it["clientId"] == clientId }
        val listedBalance = listedClient["balance"] as Map<*, *>
        assertThat((listedBalance["totalBalance"] as Number).toString()).isIn("0", "0.0", "0.00")
    }

    @Test
    fun `failed balance update rolls back the operation insert`() {
        val clientId = createClient("Gabi Nunes")
        jdbcTemplate.update(
            """
            UPDATE balance
            SET total_balance = ?
            WHERE idt_client = (
                SELECT idt_client FROM client WHERE client_id = CAST(? AS UUID)
            )
            """.trimIndent(),
            BigDecimal("99999999999999999.99"),
            clientId
        )

        val response = request(
            "POST",
            "/clients/$clientId/operations",
            """{"amount":0.01,"description":"Excede precisão do saldo"}"""
        )

        assertThat(response.statusCode()).isBetween(500, 599)
        val history = request("GET", "/clients/$clientId/operations")
        assertThat(JsonPath.read<List<*>>(history.body(), "$")).isEmpty()
        val balance = request("GET", "/clients/$clientId/balance")
        assertThat(BigDecimal(JsonPath.read<Number>(balance.body(), "$.totalBalance").toString()))
            .isEqualByComparingTo("99999999999999999.99")
    }

    @Test
    fun `concurrent operations preserve every balance update`() {
        val clientId = createClient("Hugo Melo")
        val operations = (1..8).map {
            CompletableFuture.supplyAsync {
                request(
                    "POST",
                    "/clients/$clientId/operations",
                    """{"amount":1.00,"description":"Lançamento concorrente"}"""
                )
            }
        }.map { it.join() }

        assertThat(operations.map { it.statusCode() })
            .containsOnly(HttpStatus.CREATED.value())
        val balance = request("GET", "/clients/$clientId/balance")
        assertThat(BigDecimal(JsonPath.read<Number>(balance.body(), "$.totalBalance").toString()))
            .isEqualByComparingTo("8.00")
        val history = request("GET", "/clients/$clientId/operations")
        assertThat(JsonPath.read<List<*>>(history.body(), "$")).hasSize(8)
    }

    private fun assertProblem(
        response: HttpResponse<String>,
        status: HttpStatus,
        code: String
    ) {
        assertThat(response.statusCode()).isEqualTo(status.value())
        assertThat(response.headers().firstValue("Content-Type").orElse(""))
            .startsWith("application/problem+json")
        assertThat(JsonPath.read<Int>(response.body(), "$.status")).isEqualTo(status.value())
        assertThat(JsonPath.read<String>(response.body(), "$.code")).isEqualTo(code)
    }

    private fun assertJsonResponse(response: HttpResponse<String>, status: HttpStatus) {
        assertThat(response.statusCode()).isEqualTo(status.value())
        assertThat(response.headers().firstValue("Content-Type").orElse(""))
            .startsWith("application/json")
    }

    private fun assertJsonKeys(body: String, vararg expectedKeys: String) {
        val response = JsonPath.read<Map<String, Any>>(body, "$")
        assertThat(response.keys).containsExactlyInAnyOrder(*expectedKeys)
    }

    private fun createClient(fullName: String): String {
        val response = request(
            "POST",
            "/clients",
            """{"fullName":"$fullName"}"""
        )
        assertThat(response.statusCode()).isEqualTo(HttpStatus.CREATED.value())
        return JsonPath.read(response.body(), "$.clientId")
    }

    private fun request(method: String, path: String, body: String? = null): HttpResponse<String> {
        val builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:$port$path"))
            .header("Accept", "application/json")
        if (body != null) {
            builder.header("Content-Type", "application/json")
        }
        val publisher = body?.let(HttpRequest.BodyPublishers::ofString)
            ?: HttpRequest.BodyPublishers.noBody()
        return httpClient.send(
            builder.method(method, publisher).build(),
            HttpResponse.BodyHandlers.ofString()
        )
    }

    companion object {
        @Container
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:17-alpine")

        @DynamicPropertySource
        @JvmStatic
        fun configureProperties(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url", postgres::getJdbcUrl)
            registry.add("spring.datasource.username", postgres::getUsername)
            registry.add("spring.datasource.password", postgres::getPassword)
        }
    }
}
