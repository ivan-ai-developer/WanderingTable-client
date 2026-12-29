plugins {
    alias(libs.plugins.wanderingtable.domain.module)
}


dependencies {
    api(project(":core:domain"))
    implementation(libs.kotlinx.serialization.core)
    implementation(libs.retrofit.core)
}