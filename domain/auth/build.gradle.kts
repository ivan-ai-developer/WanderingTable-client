plugins {
    alias(libs.plugins.wanderingtable.domain.module)
}

dependencies {
    api(project(":domain:user"))
    api(project(":core:domain"))
}
