package versioning

import org.gradle.api.Plugin
import org.gradle.api.Project

class VersioningPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        with(project) {
            val versioning = Versioning(rootDir)

            registerVersionTask("incrementMajor", versioning) { setVersion(it.major + 1, 0, 0, 1) }
            registerVersionTask("incrementMinor", versioning) { setVersion(it.major, it.minor + 1, 0, 1) }
            registerVersionTask("incrementPatch", versioning) { setVersion(it.major, it.minor, it.patch + 1, 1) }
            registerVersionTask("incrementBuild", versioning) { setVersion(it.major, it.minor, it.patch, it.build + 1) }

            registerVersionTask("printVersion", versioning) {
                println(it.versionName)
                println(it.versionCode)
            }
            registerVersionTask("printVersionName", versioning) { println(it.versionName) }
        }
    }

    private fun Project.registerVersionTask(
        name: String,
        versioning: Versioning,
        action: Versioning.(Versioning.Version) -> Unit,
    ) {
        tasks.register(name) {
            doLast { versioning.action(versioning.readVersion()) }
        }
    }
}
