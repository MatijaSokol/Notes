plugins {
    alias(libs.plugins.notes.kmp.library)
}

kotlin {
    android {
        namespace = "com.matijasokol.notes.test"
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.shared)
            api(libs.kotlinx.coroutines.test)
            implementation(libs.kotlin.test)
            implementation(libs.arrow.core)
        }

        androidMain.dependencies {
            implementation(libs.kotlin.test.junit)
        }

        // Server-only helpers: the server's own classes, MockK and the PostgreSQL driver run only on the JVM.
        jvmMain.dependencies {
            implementation(projects.server)
            implementation(libs.mockk)
            implementation(libs.postgresql)
        }
    }
}
