import com.android.build.api.dsl.Lint

/**
 * Configure the Android Lint options of every module with Android code: every warning fails the build, and the checks
 * for newer dependency versions are off because Dependabot handles version updates.
 */
internal fun configureLint(lint: Lint) {
    lint.apply {
        abortOnError = true
        warningsAsErrors = true
        disable += setOf("NewerVersionAvailable", "GradleDependency", "AndroidGradlePluginVersion")
    }
}
