import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet

plugins {
    alias(libs.plugins.notes.kmp.library)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.kotlin.compose.compiler)
    alias(libs.plugins.kotlinx.serialization)
    alias(libs.plugins.notes.sqldelight)
    alias(libs.plugins.mokkery)
}

kotlin {
    compilerOptions {
        optIn.add("kotlin.time.ExperimentalTime")
    }

    // notes.kmp.library declares the JVM, Android and iOS targets and adds clientMain (Android and iOS) and serverMain
    // (JVM) to the default hierarchy.
    android {
        namespace = "com.matijasokol.notes.shared"

        withHostTest {}

        // Compose resources are packaged as Android assets.
        androidResources {
            enable = true
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
            binaryOption("bundleId", "com.matijasokol.notes.shared")
        }
    }

    sourceSets {
        // Compose opt-ins only for the mobile source sets; the server source sets don't see Compose.
        matching { !it.name.startsWith("common") && !it.name.startsWith("server") && !it.name.startsWith("jvm") }
            .configureEach {
                languageSettings {
                    optIn("androidx.compose.material3.ExperimentalMaterial3Api")
                    optIn("androidx.compose.animation.ExperimentalSharedTransitionApi")
                    optIn("org.jetbrains.compose.resources.ExperimentalResourceApi")
                }
            }

        commonMain.dependencies {
            implementation(libs.bundles.ktor.client)
            // The public models return Arrow's Either.
            api(libs.bundles.arrow)

            implementation(libs.koin.core)

            implementation(libs.firebase)
        }

        commonTest.dependencies {
            implementation(projects.test)
        }

        named("clientMain").dependencies {
            implementation(libs.sqldelight.coroutines)

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.components.ui.tooling.preview)
            implementation(libs.compose.material.icons.extended)

            api(libs.compose.navigation)

            implementation(libs.kotlinx.serialization)
            implementation(libs.kotlinx.collections)
            implementation(libs.kotlinx.datetime)

            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.koin.compose.viewmodel.navigation)
        }

        androidMain.dependencies {
            implementation(libs.ktor.client.okhttp)
            implementation(libs.sqldelight.driver.android)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqldelight.driver.native)
        }
    }
}

// Compose resources live in clientMain, but the Compose plugin always generates the Res class and the expect resource
// collectors into commonMain, and actual collectors into every target including the server (jvm) one. The server must
// not compile against Compose, so move the commonMain code to clientMain and leave the jvm collectors out.
compose.resources {
    generateResClass = always
}

private val composeResourcesKotlinDir = layout.buildDirectory.dir("generated/compose/resourceGenerator/kotlin")

private fun excludeGeneratedComposeCode(sourceSet: KotlinSourceSet, vararg dirNames: String) {
    val dirs = dirNames.map { composeResourcesKotlinDir.get().dir(it).asFile }
    sourceSet.kotlin.exclude { element -> dirs.any { element.file.startsWith(it) } }
}

kotlin.sourceSets {
    excludeGeneratedComposeCode(getByName("commonMain"), "commonResClass", "commonMainResourceCollectors")
    excludeGeneratedComposeCode(getByName("jvmMain"), "jvmMainResourceCollectors")

    named("clientMain") {
        kotlin.srcDir(
            files(composeResourcesKotlinDir.map { it.dir("commonResClass") })
                .builtBy("generateComposeResClass"),
        )
        kotlin.srcDir(
            files(composeResourcesKotlinDir.map { it.dir("commonMainResourceCollectors") })
                .builtBy("generateExpectResourceCollectorsForCommonMain"),
        )
    }
}

tasks.named { it == "generateActualResourceCollectorsForJvmMain" }.configureEach {
    enabled = false
}

// The iOS test executable can't link: GitLive Firebase needs the native FirebaseCore framework, which only the Xcode
// app provides. The iOS test sources are still compiled; only linking and running them are skipped.
tasks.named { it == "linkDebugTestIosSimulatorArm64" || it == "iosSimulatorArm64Test" }.configureEach {
    enabled = false
}

// The server (JVM) target has no Compose runtime, so only the mobile compilations use the Compose compiler.
composeCompiler {
    targetKotlinPlatforms.set(
        setOf(KotlinPlatformType.common, KotlinPlatformType.androidJvm, KotlinPlatformType.native),
    )
}

sqldelight {
    databases.create("ClientDatabase") {
        packageName.set("com.matijasokol.notes.client")
    }
}
