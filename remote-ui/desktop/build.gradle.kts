plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

application {
    mainClass.set("ru.gohasoft.wanderingtable.remoteui.desktop.DialogProcess")
}

kotlin {
    jvmToolchain(11)
}

dependencies {
    implementation(libs.okhttp.core)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
