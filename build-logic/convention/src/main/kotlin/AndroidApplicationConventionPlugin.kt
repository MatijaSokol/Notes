import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.BasePluginExtension
import org.gradle.kotlin.dsl.configure
import versioning.Versioning
import versioning.readAppVersion

class AndroidApplicationConventionPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        with(project) {
            applyPlugins()
            val appVersion = readAppVersion()
            extensions.configure<ApplicationExtension> {
                configureAndroidSdk(this)
                configureKotlinAndroid(this)
                configureAndroid(this, appVersion)
                configureProductFlavors(this)
                configureBuildTypes(this)
            }
            configureArchivesName(appVersion)
            addBoms("implementation")
        }
    }

    private fun Project.applyPlugins() {
        with(pluginManager) {
            apply(libs.plugins.android.application)
            apply(libs.plugins.notes.versioning)
            apply(libs.plugins.notes.quality)
        }
    }

    private fun Project.configureArchivesName(appVersion: Versioning.Version) {
        extensions.configure<BasePluginExtension> {
            archivesName.set("${rootProject.name}-${appVersion.versionName}")
        }
    }

    private fun Project.configureAndroid(
        applicationExtension: ApplicationExtension,
        appVersion: Versioning.Version,
    ) = applicationExtension.apply {
        buildFeatures {
            resValues = true
        }

        defaultConfig {
            targetSdk = libs.versions.targetSdk.get().toInt()
            versionCode = appVersion.versionCode
            versionName = appVersion.versionName
        }

        lint {
            configureLint(this)
            // Findings that predate lint in CI. Fix new findings instead of adding them to the baseline.
            baseline = file("lint-baseline.xml")
            // Also check the Android code of the modules this one depends on (shared).
            checkDependencies = true
        }
    }
}
