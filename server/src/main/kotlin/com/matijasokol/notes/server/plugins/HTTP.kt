package com.matijasokol.notes.server.plugins

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.config.ApplicationConfig
import io.ktor.server.plugins.cors.routing.CORS
import io.ktor.server.plugins.defaultheaders.DefaultHeaders

fun Application.configureHTTP() {
    val allowedHosts = environment.config.corsAllowedHosts()

    install(DefaultHeaders) {
        header("X-Engine", "Ktor") // will send this header with each response
    }

    install(CORS) {
        allowMethod(HttpMethod.Options)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Patch)
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
        allowedHosts.forEach { entry ->
            val scheme = entry.substringBefore("://", missingDelimiterValue = "")
            val schemes = if (scheme.isEmpty()) listOf("http", "https") else listOf(scheme)
            val host = entry.substringAfter("://")
            allowHost(host, schemes)
        }
    }
}

private fun ApplicationConfig.corsAllowedHosts(): List<String> =
    propertyOrNull(PATH_CORS_ALLOWED_HOSTS)
        ?.getList()
        .orEmpty()
        .flatMap { entry -> entry.split(',') }
        .map { entry -> entry.trim().lowercase() }
        .filter(String::isNotEmpty)
        .onEach { entry ->
            require(CORS_HOST_REGEX.matches(entry)) {
                "Invalid CORS host '$entry', expected '*' or [http(s)://]host[:port]"
            }
        }

private const val PATH_CORS_ALLOWED_HOSTS = "cors.allowedHosts"

// "*" or [scheme://]host[:port], where scheme is http or https and host is a name, an IPv4/IPv6 address or "*.domain"
private val CORS_HOST_REGEX =
    Regex("""\*|(https?://)?((\*\.)?[a-z0-9._-]+|\[[0-9a-f:.]+])(:\d+)?/?""")
