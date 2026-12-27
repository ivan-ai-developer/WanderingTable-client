plugins {
    alias(libs.plugins.wanderingtable.android.library)
    alias(libs.plugins.wanderingtable.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "ru.gohasoft.wanderingtable.remoteui.content"
}

ksp {
    arg("news.projectRoot", rootDir.absolutePath)
}

dependencies {
    api(project(":remote-ui:authoring"))
    ksp(project(":remote-ui:registry"))
    constraints { implementation(libs.androidx.activity.compose) }
}
