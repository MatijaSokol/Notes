import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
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
 * Configure the Android SDK levels of the `com.android.kotlin.multiplatform.library` target and the bytecode target
 * of every JVM-based Kotlin Multiplatform target (Android and JVM).
 */
internal fun Project.configureKotlinMultiplatform() {
    val bytecodeTarget = jvmTarget

    extensions.configure<KotlinMultiplatformExtension> {
        compilerOptions {
            allWarningsAsErrors.set(true)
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
    }
}
