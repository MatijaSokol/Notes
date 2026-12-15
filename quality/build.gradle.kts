// Checks the sources that no module owns: the root Gradle scripts.
plugins {
    alias(libs.plugins.notes.quality)
}

notesQuality {
    kotlinSources.from(fileTree(rootDir) { include("*.kts") })
}
