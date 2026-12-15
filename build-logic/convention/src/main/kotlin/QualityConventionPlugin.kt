import io.gitlab.arturbosch.detekt.Detekt
import io.gitlab.arturbosch.detekt.extensions.DetektExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.attributes.Bundling
import org.gradle.api.attributes.Category
import org.gradle.api.attributes.Usage
import org.gradle.api.attributes.java.TargetJvmEnvironment
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.FileCollection
import org.gradle.api.tasks.IgnoreEmptyDirectories
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.JavaExec
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.newInstance
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.gradle.language.base.plugins.LifecycleBasePlugin
import org.gradle.process.CommandLineArgumentProvider
import quality.XmlFormatCheckTask
import quality.XmlFormatChecker
import java.io.File

class QualityConventionPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        with(project) {
            val quality = createQualityExtension()
            registerKtlintTasks(quality)
            configureDetekt(quality)
            configureXmlFormatCheck()
        }
    }

    private fun Project.createQualityExtension(): QualityExtension =
        extensions.create<QualityExtension>("notesQuality").apply {
            kotlinSources.from(
                fileTree("src") { include("**/*.kt", "**/*.kts") },
                fileTree(projectDir) { include("*.kts") },
            )
        }

    private fun Project.registerKtlintTasks(quality: QualityExtension) {
        val ktlintClasspath = createKtlintConfiguration()
        val editorConfig = rootDir.resolve(".editorconfig")
        val htmlReport = layout.buildDirectory.file("reports/ktlint/ktlint.html")

        tasks.register<JavaExec>("ktlintCheck") {
            group = "verification"
            description = "Runs ktlint on the module's Kotlin sources and Gradle scripts."
            configureKtlint(ktlintClasspath, quality.kotlinSources, editorConfig)
            args("--reporter=plain", "--reporter=html,output=${htmlReport.get().asFile}")
            outputs.file(htmlReport)
            outputs.cacheIf { true }
        }

        tasks.register<JavaExec>("ktlintFormat") {
            group = "formatting"
            description = "Formats the module's Kotlin sources and Gradle scripts with ktlint."
            configureKtlint(ktlintClasspath, quality.kotlinSources, editorConfig)
            args("--format")
        }
    }

    private fun Project.createKtlintConfiguration(): FileCollection {
        // Without these attributes, Gradle can't pick a variant of the CLI's guava and caffeine dependencies.
        val ktlintCli = configurations.create("ktlintCli") {
            isCanBeConsumed = false
            isCanBeResolved = true
            attributes {
                attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
                attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
                attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
                attribute(
                    TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE,
                    objects.named(TargetJvmEnvironment.STANDARD_JVM),
                )
            }
        }
        dependencies.add(ktlintCli.name, libs.ktlint.cli)
        return ktlintCli
    }

    private fun JavaExec.configureKtlint(classpath: FileCollection, sources: FileCollection, editorConfig: File) {
        this.classpath = classpath
        mainClass.set("io.github.ktlint.core.Main")
        workingDir = editorConfig.parentFile
        // The Kotlin compiler embedded in ktlint reflects into java.lang.
        jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED")
        inputs.file(editorConfig).withPathSensitivity(PathSensitivity.RELATIVE)
        argumentProviders.add(
            project.objects.newInstance<KtlintSources>().apply {
                files.from(sources)
                rootDir = workingDir
            },
        )
        // Without file arguments, ktlint would lint everything under the working directory (the repository root).
        onlyIf("the module has Kotlin sources") { !sources.isEmpty }
    }

    private fun Project.configureDetekt(quality: QualityExtension) {
        pluginManager.apply(libs.plugins.detekt)

        extensions.configure<DetektExtension> {
            buildUponDefaultConfig = true
            config.setFrom(files("$rootDir/quality/detekt.yml"))
            // The default covers only src/main and src/test, which misses flavors and Kotlin Multiplatform source sets.
            source.setFrom(quality.kotlinSources)
        }

        tasks.withType(Detekt::class.java).configureEach {
            reports {
                html.required.set(true)
                txt.required.set(true)
                xml.required.set(true)
            }
        }

        dependencies {
            detektPlugins(libs.detekt.compose.rules)
        }
    }

    private fun Project.configureXmlFormatCheck() {
        val xmlFormatCheck = tasks.register<XmlFormatCheckTask>("xmlFormatCheck") {
            group = "verification"
            description = "Check XML indentation (multiple of 4, tab = 4), trailing whitespace and final newline."
            sources.from(fileTree("src") { include("**/*.xml") })
            checker.convention(XmlFormatChecker())
            rootDirectory.set(rootDir)
            reportFile.set(layout.buildDirectory.file("reports/xml-format.txt"))
        }
        plugins.withType<LifecycleBasePlugin> {
            tasks.named(LifecycleBasePlugin.CHECK_TASK_NAME) { dependsOn(xmlFormatCheck) }
        }
    }
}

abstract class QualityExtension {

    /**
     * Kotlin sources and scripts checked by ktlint and detekt: by default every `*.kt` and `*.kts` file under `src`,
     * plus the module's own Gradle scripts.
     */
    abstract val kotlinSources: ConfigurableFileCollection
}

/** Passes ktlint its files relative to the repository root, so its output paths are short and clickable. */
abstract class KtlintSources : CommandLineArgumentProvider {

    @get:InputFiles
    @get:IgnoreEmptyDirectories
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val files: ConfigurableFileCollection

    @get:Internal
    lateinit var rootDir: File

    override fun asArguments(): Iterable<String> = files.files.map { it.relativeTo(rootDir).invariantSeparatorsPath }
}
