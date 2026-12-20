import org.gradle.api.Plugin
import org.gradle.api.Project

class JvmLibraryConventionPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        with(project) {
            with(pluginManager) {
                apply(libs.plugins.kotlin.jvm)
                apply(libs.plugins.notes.quality)
            }
            configureKotlinJvm()
        }
    }
}
