import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    alias(libs.plugins.notes.kmp.library)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-opt-in=kotlin.uuid.ExperimentalUuidApi")
    }

    // The same targets and clientMain as shared, so that helpers can use shared's client code.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("client") {
                withCompilations { it.platformType == KotlinPlatformType.androidJvm }
                group("ios") { withIos() }
            }
        }
    }

    jvm()

    android {
        namespace = "com.matijasokol.notes.test"
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            api(projects.shared)
            api(libs.kotlinx.coroutines.test)
            implementation(libs.arrow.core)
        }

        // Server-only helpers: MockK and the PostgreSQL driver run only on the JVM.
        jvmMain.dependencies {
            implementation(libs.mockk)
            implementation(libs.postgresql)
        }
    }
}
