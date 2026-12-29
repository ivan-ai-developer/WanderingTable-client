plugins {
    alias(libs.plugins.wanderingtable.android.library)
    alias(libs.plugins.wanderingtable.compose)
}

android {
    namespace = "ru.gohasoft.wanderingtable.core.remotecompose"
}

dependencies {
    api(project(":domain:remote-ui"))
    api(project(":core:deeplink"))

    implementation(libs.androidx.compose.remote.core)
    implementation(libs.androidx.compose.remote.player)
    // Keep the embedded player's transitive Activity dependency aligned with the host.
    constraints { implementation(libs.androidx.activity.compose) }

    testImplementation(libs.junit.jupiter.api)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.assertk)
    testImplementation(libs.kotlinx.coroutines.test)
}

tasks.withType<Test> {
    useJUnitPlatform()
}
