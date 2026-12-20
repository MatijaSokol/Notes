import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    `kotlin-dsl`
}

group = "com.matijasokol.notes.buildlogic"

java {
    sourceCompatibility = JavaVersion.toVersion(libs.versions.java.get())
    targetCompatibility = JavaVersion.toVersion(libs.versions.java.get())
}

testing {
    suites {
        named<JvmTestSuite>("test") {
            useJUnitJupiter(libs.versions.junit)
        }
    }
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(JvmTarget.fromTarget(libs.versions.java.get()))
    }
}

dependencies {
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.detekt.gradlePlugin)

    // used for type safe access to version catalog
    compileOnly(files(libs.javaClass.superclass.protectionDomain.codeSource.location))

    testImplementation(libs.kotest.assertions.core)
}

gradlePlugin {
    plugins {
        register("androidApplicationPlugin") {
            id = "notes.android.application"
            implementationClass = "AndroidApplicationConventionPlugin"
        }
        register("kmpLibraryPlugin") {
            id = "notes.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("jvmLibraryPlugin") {
            id = "notes.jvm.library"
            implementationClass = "JvmLibraryConventionPlugin"
        }
        register("versioningPlugin") {
            id = "notes.versioning"
            implementationClass = "versioning.VersioningPlugin"
        }
        register("productFlavorsPlugin") {
            id = "notes.productflavors"
            implementationClass = "ProductFlavorsConventionPlugin"
        }
        register("buildTypesPlugin") {
            id = "notes.buildtypes"
            implementationClass = "BuildTypesConventionPlugin"
        }
        register("qualityPlugin") {
            id = "notes.quality"
            implementationClass = "QualityConventionPlugin"
        }
    }
}
