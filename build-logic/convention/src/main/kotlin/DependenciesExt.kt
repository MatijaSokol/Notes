import org.gradle.kotlin.dsl.DependencyHandlerScope

internal fun DependencyHandlerScope.detektPlugins(dependencyNotation: Any) {
    add("detektPlugins", dependencyNotation)
}
