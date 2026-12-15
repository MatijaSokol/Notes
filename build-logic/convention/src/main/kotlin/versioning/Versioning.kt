package versioning

import org.gradle.api.GradleException
import org.gradle.api.Project
import java.io.File
import java.io.StringReader
import java.util.Properties

class Versioning(rootDir: File) {

    data class Version(
        val versionName: String,
        val versionCode: Int,
        val major: Int,
        val minor: Int,
        val patch: Int,
        val build: Int,
    )

    val versionFile = File(rootDir, VERSION_FILE_PATH)

    fun readVersion(): Version = readProperties().toVersion()

    fun setVersion(major: Int, minor: Int, patch: Int, build: Int) {
        val versionName = "$major.$minor.$patch.$build"
        val versionCode = ((major * 100 + minor) * 100 + patch) * 100 + build

        println("Version name: $versionName\nVersion code: $versionCode")

        if (versionCode >= 10000000) {
            // Warning: The greatest possible value for versionCode is MAXINT (2 147 483 647).
            // However, if you upload an app with this value, your app can"t ever be updated.
            // This check is only here to warn the developer that version code number is already high
            // At this point consider different strategy for version codes
            throw GradleException("Careful! Version code is already high. Consider changing versioning strategy!")
        }

        val properties = readProperties()
        properties[MAJOR] = major.toString()
        properties[MINOR] = minor.toString()
        properties[PATCH] = patch.toString()
        properties[BUILD] = build.toString()
        properties[VERSION_NAME] = versionName
        properties[VERSION_CODE] = versionCode.toString()

        // Generate (write) new properties file
        versionFile.outputStream().use { stream ->
            properties.store(stream, null)
        }
    }

    private fun readProperties(): Properties {
        if (!versionFile.exists()) throw missingVersionFileException()
        return parseProperties(versionFile.readText())
    }
}

fun Project.readAppVersion(): Versioning.Version {
    val versionFile = rootProject.layout.projectDirectory.file(VERSION_FILE_PATH)
    val text = providers.fileContents(versionFile).asText.orNull ?: throw missingVersionFileException()
    return parseProperties(text).toVersion()
}

private fun missingVersionFileException() = GradleException("$VERSION_FILE_PATH does not exist!")

private fun parseProperties(text: String): Properties = Properties().apply { load(StringReader(text)) }

private fun Properties.toVersion() = Versioning.Version(
    versionName = require(VERSION_NAME),
    versionCode = requireInt(VERSION_CODE),
    major = requireInt(MAJOR),
    minor = requireInt(MINOR),
    patch = requireInt(PATCH),
    build = requireInt(BUILD),
)

private fun Properties.require(key: String): String =
    getProperty(key)?.takeIf(String::isNotBlank) ?: throw GradleException("$VERSION_FILE_PATH has no $key value!")

private fun Properties.requireInt(key: String): Int {
    val value = require(key)
    return value.toIntOrNull() ?: throw GradleException("$VERSION_FILE_PATH has an invalid $key value: $value")
}

private const val VERSION_FILE_PATH = "release/version.properties"
private const val MAJOR = "MAJOR"
private const val MINOR = "MINOR"
private const val PATCH = "PATCH"
private const val BUILD = "BUILD"
private const val VERSION_NAME = "VERSION_NAME"
private const val VERSION_CODE = "VERSION_CODE"
