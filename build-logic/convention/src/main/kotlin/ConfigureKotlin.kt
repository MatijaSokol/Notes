import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

/**
 * Configure the Android SDK levels and the Java/Kotlin bytecode target of an Android application module.
 * Kotlin is compiled by AGP's built-in Kotlin support, so no Kotlin Android plugin is applied.
 */
internal fun Project.configureKotlinAndroid(applicationExtension: ApplicationExtension) {
    val sourceTarget = javaVersion
    val bytecodeTarget = jvmTarget

    applicationExtension.apply {
        compileSdk {
            version = release(libs.versions.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
            }
        }

        defaultConfig {
            minSdk = libs.versions.minSdk.get().toInt()
        }

        compileOptions {
            sourceCompatibility = sourceTarget
            targetCompatibility = sourceTarget
            isCoreLibraryDesugaringEnabled = true
        }
    }

    dependencies.add("coreLibraryDesugaring", libs.core.library.desugaring)

    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(bytecodeTarget)
            allWarningsAsErrors.set(true)
        }
    }
}

/**
 * Configure the source-set hierarchy, the Android SDK levels of the `com.android.kotlin.multiplatform.library`
 * target, the bytecode target of every JVM-based Kotlin Multiplatform target (Android and JVM), and the test
 * libraries every target's tests use.
 */
internal fun Project.configureKotlinMultiplatform() {
    val bytecodeTarget = jvmTarget

    extensions.configure<KotlinMultiplatformExtension> {
        compilerOptions {
            allWarningsAsErrors.set(true)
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
            compileSdk {
                version = release(libs.versions.compileSdk.get().toInt()) {
                    minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
                }
            }
            minSdk = libs.versions.minSdk.get().toInt()

            compilerOptions {
                jvmTarget.set(bytecodeTarget)
            }
        }

        targets.withType<KotlinJvmTarget>().configureEach {
            compilerOptions {
                jvmTarget.set(bytecodeTarget)
            }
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
}

/**
 * Configure the Java/Kotlin bytecode target of a Kotlin/JVM module and run its tests on the JUnit Platform.
 */
internal fun Project.configureKotlinJvm() {
    val sourceTarget = javaVersion
    val bytecodeTarget = jvmTarget

    extensions.configure<JavaPluginExtension> {
        sourceCompatibility = sourceTarget
        targetCompatibility = sourceTarget
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }

    tasks.withType<KotlinJvmCompile>().configureEach {
        compilerOptions {
            jvmTarget.set(bytecodeTarget)
            allWarningsAsErrors.set(true)
        }
    }
}
