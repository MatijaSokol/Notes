// Checks the sources that no module owns: build-logic (an included build can't apply its own plugins) and the root
// Gradle scripts.
plugins {
    alias(libs.plugins.notes.quality)
}

notesQuality {
    kotlinSources.from(
        fileTree(rootDir) { include("*.kts") },
        fileTree(rootDir.resolve("build-logic")) {
            include("**/*.kt", "**/*.kts")
            exclude("**/build/**", "**/.gradle/**", "**/.kotlin/**")
        },
    )
}
