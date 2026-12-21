import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import com.android.build.api.dsl.Lint
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.plugins.jvm.JvmTestSuite
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.withType
import org.gradle.testing.base.TestingExtension
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.HasConfigurableKotlinCompilerOptions
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile
import org.jetbrains.kotlin.gradle.tasks.KotlinNativeLink

/**
 * Configure the Java bytecode target, core library desugaring and Kotlin compiler options of an Android application
 * module. Kotlin is compiled by AGP's built-in Kotlin support, so no Kotlin Android plugin is applied.
 */
internal fun Project.configureKotlinAndroid(applicationExtension: ApplicationExtension) {
    val sourceTarget = javaVersion

    applicationExtension.compileOptions {
        sourceCompatibility = sourceTarget
        targetCompatibility = sourceTarget
        isCoreLibraryDesugaringEnabled = true
    }

    dependencies.add("coreLibraryDesugaring", libs.core.library.desugaring)

    configureKotlinCompilerOptions()
}

/**
 * Configure a Kotlin Multiplatform library: the JVM (server), Android and arm64 iOS targets and their source-set
 * hierarchy, the Android SDK levels and lint options, the compiler options and opt-ins, the Koin and Ktor BOMs, and the
 * test libraries every target's tests use.
 */
internal fun Project.configureKotlinMultiplatform() {
    extensions.configure<KotlinMultiplatformExtension> {
        jvm()
        iosArm64()
        iosSimulatorArm64()

        compilerOptions {
            optIn.add("kotlinx.coroutines.ExperimentalCoroutinesApi")
            freeCompilerArgs.add("-Xexpect-actual-classes")
        }

        // Extends the default hierarchy (iosMain, appleMain, nativeMain, ...) with clientMain for the mobile targets
        // and serverMain for the server (JVM) target.
        @OptIn(ExperimentalKotlinGradlePluginApi::class)
        applyDefaultHierarchyTemplate {
            common {
                group("client") {
                    // withAndroidTarget() matches only the legacy Android target, not the AGP 9 KMP one
                    withCompilations { it.platformType == KotlinPlatformType.androidJvm }
                    group("ios") { withIos() }
                }
                group("server") { withJvm() }
            }
        }

        (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
            configureAndroidSdk(this)
            lint { configureLint(this) }
        }

        sourceSets.named("commonMain").configure {
            addBoms(implementationConfigurationName)
        }

        sourceSets.named("commonTest").configure {
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.kotlinx.coroutines.test)
                implementation(libs.turbine)
                implementation(libs.kotest.assertions.core)
            }
        }
    }

    // com.android.lint checks the JVM target with the module's own lint options, not with the Android target's.
    extensions.configure<Lint> { configureLint(this) }

    configureKotlinCompilerOptions()
}

/**
 * Configure a Kotlin/JVM module: the Java/Kotlin bytecode target, the Kotlin compiler options, the Koin and Ktor BOMs,
 * and JUnit Jupiter tests with the test libraries every module's tests use.
 */
internal fun Project.configureKotlinJvm() {
    val sourceTarget = javaVersion

    extensions.configure<JavaPluginExtension> {
        sourceCompatibility = sourceTarget
        targetCompatibility = sourceTarget
    }

    configureJvmTests()
    addBoms("implementation")
    configureKotlinCompilerOptions()
}

// JVM test suites (TestingExtension, JvmTestSuite) are still @Incubating in Gradle.
@Suppress("UnstableApiUsage")
private fun Project.configureJvmTests() {
    extensions.configure<TestingExtension> {
        suites.named<JvmTestSuite>("test") {
            useJUnitJupiter(libs.versions.junit)
            dependencies {
                implementation.add(libs.kotest.assertions.core)
                implementation.add(libs.kotlinx.coroutines.test)
            }
        }
    }
}

/**
 * Configure the compiler options every Kotlin module shares: warnings fail the build, JVM bytecode targets the `java`
 * catalog version, and the project-wide opt-ins. The options are set on the module's `kotlin` extension, so they reach
 * every compilation; the Kotlin/Native framework links get `allWarningsAsErrors` on their link tasks.
 */
internal fun Project.configureKotlinCompilerOptions() {
    val bytecodeTarget = jvmTarget

    (extensions.getByName("kotlin") as HasConfigurableKotlinCompilerOptions<*>).compilerOptions.apply {
        allWarningsAsErrors.set(true)
        optIn.add("kotlin.uuid.ExperimentalUuidApi")
    }

    // The JVM target is an option of the JVM compilations only (Android, Kotlin/JVM and the Kotlin Multiplatform JVM
    // and Android targets), not of the shared extension of a Kotlin Multiplatform module.
    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(bytecodeTarget)
        }
    }

    // Kotlin/Native framework links take their options from the link task, not from the kotlin extension.
    tasks.withType<KotlinNativeLink>().configureEach {
        toolOptions.allWarningsAsErrors.set(true)
    }
}
