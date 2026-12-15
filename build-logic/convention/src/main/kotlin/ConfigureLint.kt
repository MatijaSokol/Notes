import com.android.build.api.dsl.Lint
import org.gradle.api.Project

/**
 * Configure Android Lint: every warning fails the build, and findings that predate lint in CI are listed in the
 * module's `lint-baseline.xml`. Fix new findings instead of adding them to the baseline.
 */
internal fun Project.configureLint(lint: Lint) {
    lint.apply {
        baseline = file("lint-baseline.xml")
        abortOnError = true
        warningsAsErrors = true
        // Also check the Android code of the modules this one depends on (shared).
        checkDependencies = true
        // Dependabot handles version updates.
        disable += setOf("NewerVersionAvailable", "GradleDependency", "AndroidGradlePluginVersion")
    }
}
