import org.gradle.api.Project
import org.gradle.kotlin.dsl.DependencyHandlerScope

internal fun DependencyHandlerScope.detektPlugins(dependencyNotation: Any) {
    add("detektPlugins", dependencyNotation)
}

/**
 * Add the Koin and Ktor BOMs to [configurationName], so the modules' Koin and Ktor dependencies need no version. A
 * platform only adds version constraints, so a module that uses neither library gets no dependency from them.
 */
internal fun Project.addBoms(configurationName: String) {
    dependencies.addProvider(configurationName, dependencies.platform(libs.koin.bom))
    dependencies.addProvider(configurationName, dependencies.platform(libs.ktor.bom))
}
