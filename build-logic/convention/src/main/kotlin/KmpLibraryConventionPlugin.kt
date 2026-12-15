import org.gradle.api.Plugin
import org.gradle.api.Project

class KmpLibraryConventionPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        with(project) {
            with(pluginManager) {
                apply(libs.plugins.kotlin.multiplatform)
                apply(libs.plugins.android.kotlin.multiplatform.library)
                apply(libs.plugins.android.lint)
                apply(libs.plugins.notes.quality)
            }
            configureKotlinMultiplatform()
        }
    }
}
