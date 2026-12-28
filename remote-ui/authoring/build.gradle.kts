plugins {
    alias(libs.plugins.wanderingtable.android.library)
    alias(libs.plugins.wanderingtable.compose)
}

android {
    namespace = "ru.gohasoft.wanderingtable.remoteui.authoring"
}

dependencies {
    api(project(":core:deeplink"))
    implementation(project(":core:domain"))
    api(libs.androidx.compose.remote.creation)
    implementation(libs.androidx.compose.remote.preview)
    implementation(project(":core:uikit"))
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.androidx.core.ktx)
    constraints { implementation(libs.androidx.activity.compose) }
}
