plugins {
    alias(libs.plugins.notes.jvm.library)
    alias(libs.plugins.ktor)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.notes.sqldelight)
}

group = "com.matijasokol.notes.server"
version = "0.0.1"

application {
    mainClass.set("io.ktor.server.netty.EngineMain")

    val isDevelopment = providers.gradleProperty("development").isPresent
    applicationDefaultJvmArgs = listOf("-Dio.ktor.development=$isDevelopment")
}

kotlin {
    compilerOptions {
        optIn.addAll(
            "kotlin.io.encoding.ExperimentalEncodingApi",
            "kotlinx.serialization.ExperimentalSerializationApi",
        )
    }
}

dependencies {
    implementation(projects.shared)
    implementation(libs.bundles.ktor.server)
    implementation(libs.postgresql)
    implementation(libs.h2)
    implementation(libs.logback.classic)
    implementation(libs.firebase.admin)
    implementation(libs.koin.core)
    implementation(libs.koin.ktor)
    implementation(libs.koin.logger)
    implementation(libs.bundles.arrow)
    implementation(libs.sqldelight.driver.jdbc)
    implementation(libs.sqldelight.dialect.postgresql)
    implementation(libs.hikari)

    testImplementation(projects.test)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.mockk)
}

sqldelight {
    databases.create("ServerDatabase") {
        packageName.set("com.matijasokol.notes.server")
        dialect(libs.sqldelight.dialect.postgresql)
    }
}
