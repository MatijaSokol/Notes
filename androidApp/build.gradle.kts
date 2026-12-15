plugins {
    alias(libs.plugins.notes.android.application)
    alias(libs.plugins.kotlin.compose.compiler)
    alias(libs.plugins.google.services)
}

private val appId = "com.matijasokol.notes"

android {
    namespace = appId

    defaultConfig {
        applicationId = appId
        testApplicationId = "$appId.test"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(projects.shared)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splash)
    implementation(libs.compose.lifecycle.runtime)

    implementation(project.dependencies.platform(libs.koin.bom))
    implementation(libs.koin.android)
}
