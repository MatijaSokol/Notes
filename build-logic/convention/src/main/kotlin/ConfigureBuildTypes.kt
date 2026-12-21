import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Project

/**
 * Configure the debug and release build types and their signing configs. The keystores are in the repository's
 * `signing` directory; the release keystore passwords come from the `NOTES_STORE_PASSWORD` and `NOTES_KEY_PASSWORD`
 * environment variables.
 */
internal fun Project.configureBuildTypes(applicationExtension: ApplicationExtension) {
    val signingDir = rootDir.resolve("signing")

    applicationExtension.apply {
        signingConfigs {
            getByName("debug") {
                storeFile = signingDir.resolve("debug.keystore")
                storePassword = "TuV9Bf8jcm"
                keyAlias = "notesdebug"
                keyPassword = "DEl7CotoUU"
            }
            create("release") {
                storeFile = signingDir.resolve("release.keystore")
                storePassword = providers.environmentVariable("NOTES_STORE_PASSWORD").orNull
                keyAlias = "notes"
                keyPassword = providers.environmentVariable("NOTES_KEY_PASSWORD").orNull
            }
        }

        buildTypes {
            debug {
                isDebuggable = true
                signingConfig = signingConfigs.getByName("debug")
            }
            release {
                isDebuggable = false
                isMinifyEnabled = true
                isShrinkResources = true
                proguardFiles(
                    getDefaultProguardFile("proguard-android-optimize.txt"),
                    "proguard-rules.pro",
                )
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }
}
