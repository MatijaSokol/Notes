package com.matijasokol.notes.server.plugins

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.server.config.MapApplicationConfig
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import org.junit.jupiter.api.Test

class HTTPTest {

    private val allowedHost = "https://notes.example.com"

    @Test
    fun `should ALLOW REQUEST when origin is configured CORS host`() = testApplication {
        configure(allowedHosts = allowedHost)

        val response = client.get("/") { header(HttpHeaders.Origin, allowedHost) }

        response.headers[HttpHeaders.AccessControlAllowOrigin] shouldBe allowedHost
    }

    @Test
    fun `should NOT ALLOW REQUEST when origin is another host`() = testApplication {
        configure(allowedHosts = allowedHost)

        val response = client.get("/") { header(HttpHeaders.Origin, "https://other.example.com") }

        response.headers[HttpHeaders.AccessControlAllowOrigin].shouldBeNull()
    }

    private fun ApplicationTestBuilder.configure(allowedHosts: String) {
        environment {
            config = MapApplicationConfig().apply { put("cors.allowedHosts", listOf(allowedHosts)) }
        }
        application {
            configureHTTP()
            routing { get("/") { call.respondText("ok") } }
        }
    }
}
