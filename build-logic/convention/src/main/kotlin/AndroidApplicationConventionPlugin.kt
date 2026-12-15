import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.BasePluginExtension
import org.gradle.kotlin.dsl.configure
import versioning.readAppVersion

class AndroidApplicationConventionPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        with(project) {
            applyPlugins()
            extensions.configure<ApplicationExtension> {
                configureKotlinAndroid(this)
                configureAndroid(this)
                configureLint(lint)
            }
            configureArchivesName()
        }
    }

    private fun Project.applyPlugins() {
        with(pluginManager) {
            apply(libs.plugins.android.application)
            apply(libs.plugins.notes.productflavors)
            apply(libs.plugins.notes.buildtypes)
            apply(libs.plugins.notes.versioning)
            apply(libs.plugins.notes.quality)
        }
    }

    private fun Project.configureArchivesName() {
        val versionName = readAppVersion().versionName
        extensions.configure<BasePluginExtension> {
            archivesName.set("${rootProject.name}-$versionName")
        }
    }

    private fun Project.configureAndroid(applicationExtension: ApplicationExtension) = applicationExtension.apply {
        buildFeatures {
            resValues = true
        }

        defaultConfig {
            targetSdk = libs.versions.targetSdk.get().toInt()

            val version = readAppVersion()
            versionCode = version.versionCode
            versionName = version.versionName
        }
    }
}
