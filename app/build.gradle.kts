plugins {
    alias(libs.plugins.wanderingtable.android.application)
    alias(libs.plugins.wanderingtable.compose)
    alias(libs.plugins.wanderingtable.hilt)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.google.services)
}

android {
    namespace = "ru.gohasoft.wanderingtable"

    defaultConfig {
        applicationId = "ru.gohasoft.wanderingtable"
        versionCode = 1
        versionName = "0.0.1"
    }

    buildFeatures {
        buildConfig = true
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }
}

dependencies {
    implementation(project(":data:game"))
    implementation(project(":data:user"))
    implementation(project(":data:news"))
    implementation(project(":data:remote-ui"))
    implementation(project(":domain:auth"))
    testImplementation(project(":domain:user"))
    implementation(project(":core:deeplink"))
    implementation(project(":domain:notification"))
    implementation(project(":core:uikit"))
    implementation(project(":core:presentation"))
    implementation(project(":core:domain"))
    implementation(project(":core:remote-compose"))
    implementation(project(":feature:auth"))
    implementation(project(":feature:main"))
    implementation(project(":data:auth"))
    implementation(project(":data:notification"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    testImplementation(libs.junit.jupiter.api)
    testImplementation(libs.junit.jupiter.params)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.assertk)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

tasks.withType<Test> {
    useJUnitPlatform()
}
