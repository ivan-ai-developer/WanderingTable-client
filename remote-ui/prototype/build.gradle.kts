plugins {
    alias(libs.plugins.wanderingtable.android.library)
    alias(libs.plugins.wanderingtable.compose)
}

android {
    namespace = "ru.gohasoft.wanderingtable.remoteui.prototype"
    testOptions.unitTests.isIncludeAndroidResources = true
}

// Keep the JVM-produced bytes in the test APK only. No device is needed for export.
val documents = layout.buildDirectory.dir("documents")
tasks.withType<Test>().configureEach {
    val output = if (name == "testDebugUnitTest") documents else layout.buildDirectory.dir("documents-$name")
    outputs.dir(output)
    systemProperty("saturday.output", output.get().asFile.absolutePath)
    systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
}

val exportSaturday = tasks.register("exportSaturday") {
    group = "verification"
    description = "Capture Saturday at the club in both languages and themes on the local JVM."
    dependsOn("testDebugUnitTest")
}

val fixtures = layout.buildDirectory.dir("player-fixtures")
val playerFixtures = tasks.register<Sync>("playerFixtures") {
    dependsOn(exportSaturday, ":remote-ui:publisher:exportSupport")
    into(fixtures)
    from(documents)
    from(rootProject.layout.projectDirectory.dir("feature/main/src/androidTest/assets")) {
        include("support-*.rc")
        into("v1")
    }
    from(rootProject.layout.projectDirectory.dir("remote-ui/publisher/build/support")) {
        include("support-*.rc")
    }
}

androidComponents.onVariants(androidComponents.selector().withBuildType("debug")) { variant ->
    variant.androidTest?.sources?.assets?.addStaticSourceDirectory(fixtures.get().asFile.path)
}
tasks.matching { it.name == "mergeDebugAndroidTestAssets" }.configureEach {
    dependsOn(playerFixtures)
}

dependencies {
    androidTestImplementation(project(":domain:remote-ui"))
    testImplementation(project(":core:deeplink"))
    androidTestImplementation(project(":core:deeplink"))
    implementation(project(":core:uikit"))
    implementation(project(":remote-ui:content"))
    implementation(libs.androidx.compose.remote.preview)
    implementation(libs.kotlinx.coroutines.core)
    constraints { implementation(libs.androidx.activity.compose) }

    testImplementation(project(":core:remote-compose"))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)

    androidTestImplementation(project(":core:remote-compose"))
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    // Compose UI Test pulls Espresso 3.5, which calls the removed InputManager.getInstance on API 37.
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
