plugins {
    alias(libs.plugins.wanderingtable.android.library)
    alias(libs.plugins.wanderingtable.compose)
}

android {
    namespace = "ru.gohasoft.wanderingtable.remoteui.publisher"
    testOptions.unitTests.isIncludeAndroidResources = true
}

dependencies {
    implementation(project(":remote-ui:content"))
    testImplementation(project(":core:remote-compose"))
    testImplementation(project(":core:domain"))
    testImplementation(libs.okhttp.core)
    testImplementation(libs.androidx.core.ktx)
    constraints { implementation(libs.androidx.activity.compose) }

    testImplementation(libs.junit)
    testImplementation(project(":remote-ui:desktop"))
    testImplementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.robolectric)
    testImplementation(libs.okhttp.mockwebserver)
}

val contentRes = rootProject.layout.projectDirectory.dir("remote-ui/content/src/main/res")
tasks.withType<Test>().configureEach {
    inputs.files(contentRes.asFileTree.matching { include("values*/*.xml") })
        .withPathSensitivity(PathSensitivity.RELATIVE)
    systemProperty("news.res", contentRes.asFile.absolutePath)
    systemProperty("robolectric.dependency.repo.url", "https://repo.maven.apache.org/maven2")
    if (name != "exportSupport") exclude("**/ExportSupport.class")
    if (name != "publishSupport") exclude("**/PublishSupport.class")
    if (name != "exportNews") exclude("**/ExportNews.class")
    if (name != "publishNews") exclude("**/PublishNews.class")
}

val source = providers.gradleProperty("file").orElse("")
val destination = layout.buildDirectory.dir("export")

// Use the Android plugin's compiled tests and merged resources, without running a test suite
// on every export or exporting content as a side effect of the normal test task.
fun Test.configureDocument(entry: String) {
    group = "remote ui"
    val debug = project.tasks.named<Test>("testDebugUnitTest").get()
    testClassesDirs = debug.testClassesDirs
    classpath = debug.classpath
    include("**/$entry.class")
    testLogging {
        showStandardStreams = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

fun Test.configureNews(entry: String) {
    configureDocument(entry)
    // PowerShell sometimes splits off .kt as a task name (handled in settings.gradle.kts).
    val file = source.get()
    val selectedFile = if (entry == "PublishNews" && file.isNotBlank() && file != "@choose" && !file.endsWith(".kt")) {
        "$file.kt"
    } else file
    inputs.property("news.file", selectedFile)
    systemProperty("news.file", selectedFile)
    systemProperty("news.root", rootDir.absolutePath)
    doFirst {
        require(selectedFile.isNotBlank()) { "Укажите файл новости, например -Pfile=SummerTournament.kt" }
    }
}

tasks.register<Test>("exportNews") {
    description = "Export one news file locally with Robolectric (-Pfile=SummerTournament.kt)."
    configureNews("ExportNews")
    outputs.dir(destination)
    systemProperty("news.output", destination.get().asFile.absolutePath)
}

val newsServer = providers.gradleProperty("wt.newsServer")
    .orElse(providers.environmentVariable("WT_NEWS_SERVER"))
    .orElse("http://127.0.0.1:8050/")

tasks.register<Test>("publishNews") {
    description = "Publish the selected news item and its Remote UI card (-Pfile=SummerTournament.kt)."
    configureNews("PublishNews")
    configurePublication()
}

fun Test.configurePublication() {
    // Login and network I/O run only inside this dedicated worker, even with the configuration cache.
    doNotTrackState("Publication must always check the current server revision")
    systemProperty("news.server", newsServer.get())
    dependsOn(":remote-ui:desktop:installDist")
    systemProperty("news.dialog.lib", rootProject.layout.projectDirectory.dir("remote-ui/desktop/build/install/desktop/lib").asFile.absolutePath)
}

tasks.register<Test>("exportSupport") {
    description = "Export four support documents with Robolectric (optional -PsupportPhone=...)."
    configureDocument("ExportSupport")
    val output = layout.buildDirectory.dir("support")
    outputs.dir(output)
    systemProperty("support.output", output.get().asFile.absolutePath)
    val phone = providers.gradleProperty("supportPhone").orElse("").get()
    inputs.property("support.phone", phone)
    systemProperty("support.phone", phone)
}

tasks.register<Test>("publishSupport") {
    description = "Publish the support screen with the phone configured on the selected server."
    configureDocument("PublishSupport")
    configurePublication()
}
