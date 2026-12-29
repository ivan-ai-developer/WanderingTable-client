plugins {
    alias(libs.plugins.wanderingtable.domain.module)
}

dependencies {
    api(project(":core:deeplink"))
    api(project(":core:domain"))
}
