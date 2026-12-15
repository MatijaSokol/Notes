import org.gradle.accessors.dm.LibrariesForLibs
import org.gradle.api.JavaVersion
import org.gradle.api.Project
import org.gradle.api.plugins.PluginManager
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.the
import org.gradle.plugin.use.PluginDependency
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

internal val Project.libs get() = the<LibrariesForLibs>()

internal val Project.javaVersion: JavaVersion get() = JavaVersion.toVersion(libs.versions.java.get())

internal val Project.jvmTarget: JvmTarget get() = JvmTarget.fromTarget(libs.versions.java.get())

internal fun PluginManager.apply(plugin: Provider<PluginDependency>) {
    apply(plugin.get().pluginId)
}
