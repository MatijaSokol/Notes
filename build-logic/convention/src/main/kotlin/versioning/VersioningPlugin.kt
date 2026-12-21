package versioning

import org.gradle.api.Plugin
import org.gradle.api.Project

class VersioningPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        with(project) {
            val versioning = Versioning(rootDir)

            registerVersionTask(
                name = "incrementMajor",
                description = "Increments the app's major version; minor and patch go to 0 and build to 1.",
                versioning = versioning,
            ) { setVersion(it.major + 1, 0, 0, 1) }
            registerVersionTask(
                name = "incrementMinor",
                description = "Increments the app's minor version; patch goes to 0 and build to 1.",
                versioning = versioning,
            ) { setVersion(it.major, it.minor + 1, 0, 1) }
            registerVersionTask(
                name = "incrementPatch",
                description = "Increments the app's patch version; build goes to 1.",
                versioning = versioning,
            ) { setVersion(it.major, it.minor, it.patch + 1, 1) }
            registerVersionTask(
                name = "incrementBuild",
                description = "Increments the app's build number.",
                versioning = versioning,
            ) { setVersion(it.major, it.minor, it.patch, it.build + 1) }

            registerVersionTask(
                name = "printVersion",
                description = "Prints the app's version name and version code.",
                versioning = versioning,
            ) {
                println(it.versionName)
                println(it.versionCode)
            }
            registerVersionTask(
                name = "printVersionName",
                description = "Prints the app's version name.",
                versioning = versioning,
            ) { println(it.versionName) }
        }
    }

    private fun Project.registerVersionTask(
        name: String,
        description: String,
        versioning: Versioning,
        action: Versioning.(Versioning.Version) -> Unit,
    ) {
        tasks.register(name) {
            group = "versioning"
            this.description = description
            doLast { versioning.action(versioning.readVersion()) }
        }
    }
}
