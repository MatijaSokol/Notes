plugins {
    alias(libs.plugins.notes.jvm.library)
}

dependencies {
    testImplementation(libs.konsist)
}

tasks.withType<Test>().configureEach {
    // These tests read every module's sources, which Gradle doesn't track as this module's inputs.
    outputs.upToDateWhen { false }
}
