plugins {
    alias(libs.plugins.notes.jvm.library)
}

dependencies {
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.bundles.jvm.test)
    testImplementation(libs.konsist)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    // These tests read every module's sources, which Gradle doesn't track as this module's inputs.
    outputs.upToDateWhen { false }
}
