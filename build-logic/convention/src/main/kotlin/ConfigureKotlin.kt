import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.targets.jvm.KotlinJvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

private val javaVersion = JavaVersion.VERSION_21
private val jvmTargetValue = JvmTarget.JVM_21

/**
 * Configure the Android SDK levels and the Java/Kotlin bytecode target of an Android application module.
 * Kotlin is compiled by AGP's built-in Kotlin support, so no Kotlin Android plugin is applied.
 */
internal fun Project.configureKotlinAndroid(applicationExtension: ApplicationExtension) {
  applicationExtension.apply {
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
      minSdk = libs.versions.minSdk.get().toInt()
    }

    compileOptions {
      sourceCompatibility = javaVersion
      targetCompatibility = javaVersion
      isCoreLibraryDesugaringEnabled = true
    }
  }

  dependencies.add("coreLibraryDesugaring", libs.core.library.desugaring)

  tasks.withType<KotlinJvmCompile>().configureEach {
    compilerOptions {
      jvmTarget.set(jvmTargetValue)
    }
  }
}

/**
 * Configure the Android SDK levels of the `com.android.kotlin.multiplatform.library` target and the bytecode target
 * of every JVM-based Kotlin Multiplatform target (Android and JVM).
 */
internal fun Project.configureKotlinMultiplatform() {
  extensions.configure<KotlinMultiplatformExtension> {
    (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
      compileSdk = libs.versions.compileSdk.get().toInt()
      minSdk = libs.versions.minSdk.get().toInt()

      compilerOptions {
        jvmTarget.set(jvmTargetValue)
      }
    }

    targets.withType<KotlinJvmTarget>().configureEach {
      compilerOptions {
        jvmTarget.set(jvmTargetValue)
      }
    }
  }
}
