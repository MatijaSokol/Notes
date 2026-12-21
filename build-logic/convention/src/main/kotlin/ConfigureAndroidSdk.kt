import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.CompileSdkSpec
import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Project

/**
 * Configure the compile and minimum SDK of the Android application module from the version catalog.
 */
internal fun Project.configureAndroidSdk(applicationExtension: ApplicationExtension) {
    applicationExtension.compileSdk(compileSdkSpec())
    applicationExtension.defaultConfig.minSdk = libs.versions.minSdk.get().toInt()
}

/**
 * Configure the compile and minimum SDK of a Kotlin Multiplatform library's Android target from the version catalog.
 */
internal fun Project.configureAndroidSdk(androidTarget: KotlinMultiplatformAndroidLibraryTarget) {
    androidTarget.compileSdk(compileSdkSpec())
    androidTarget.minSdk = libs.versions.minSdk.get().toInt()
}

private fun Project.compileSdkSpec(): CompileSdkSpec.() -> Unit {
    val apiLevel = libs.versions.compileSdk.get().toInt()
    val minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
    return {
        version = release(apiLevel) { this.minorApiLevel = minorApiLevel }
    }
}
