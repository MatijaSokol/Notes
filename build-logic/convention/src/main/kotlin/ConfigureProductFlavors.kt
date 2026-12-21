import com.android.build.api.dsl.ApplicationExtension

/**
 * Configure the `dev` and `prod` flavors of the `mode` dimension.
 */
internal fun configureProductFlavors(applicationExtension: ApplicationExtension) {
    applicationExtension.apply {
        flavorDimensions += "mode"

        productFlavors {
            create("dev") {
                dimension = "mode"
                resValue("string", "app_name", "Notes Dev")
                applicationIdSuffix = ".dev"
                versionNameSuffix = "-dev"
            }

            create("prod") {
                dimension = "mode"
                resValue("string", "app_name", "Notes")
            }
        }
    }
}
