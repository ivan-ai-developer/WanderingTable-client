plugins {
    alias(libs.plugins.wanderingtable.domain.module)
}

dependencies {
    testImplementation(libs.junit.jupiter.api)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
    testImplementation(libs.assertk)

    api(project(":core:deeplink"))
    api(project(":core:domain"))
}
