import app.cash.sqldelight.gradle.SqlDelightExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class SQLDelightConventionPlugin : Plugin<Project> {

    override fun apply(project: Project) {
        with(project) {
            pluginManager.apply(libs.plugins.sqldelight)

            val kotlinMultiplatform = libs.plugins.kotlin.multiplatform.get().pluginId
            extensions.configure<SqlDelightExtension> {
                databases.configureEach {
                    // The .sq files are in commonMain in Kotlin Multiplatform modules and in main in Kotlin/JVM ones.
                    val sourceSet = if (pluginManager.hasPlugin(kotlinMultiplatform)) "commonMain" else "main"
                    // Snapshots of every schema version (<version>.db) that the migrations are verified against. They
                    // must be in the source set that holds the .sq files. Run generate<SourceSet><Database>Schema
                    // before adding a migration.
                    schemaOutputDirectory.set(layout.projectDirectory.dir("src/$sourceSet/sqldelight/databases"))
                    // Fail the build when the migrations don't produce the schema of the .sq files. SQLDelight checks
                    // only SQLite databases; the check of any other dialect, such as the server's PostgreSQL one,
                    // passes without checking anything, so such a database needs no snapshots.
                    verifyMigrations.set(true)
                }
            }
        }
    }
}
