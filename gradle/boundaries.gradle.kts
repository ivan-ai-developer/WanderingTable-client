import org.gradle.api.artifacts.component.ProjectComponentIdentifier
import org.gradle.api.artifacts.result.ResolvedComponentResult
import org.gradle.api.artifacts.result.ResolvedDependencyResult
import org.gradle.api.artifacts.result.UnresolvedDependencyResult

// Store only strings on the task so execution is independent of the configuration model.
abstract class CheckModuleBoundaries : DefaultTask() {
    @get:Input
    abstract val edges: MapProperty<String, List<String>>

    @get:Input
    abstract val classpaths: MapProperty<String, List<String>>

    @get:Input
    abstract val libraries: MapProperty<String, List<String>>

    private fun permitted(owner: String, dependency: String): Boolean {
        if (dependency.startsWith(":data:")) return owner == ":app"
        val shared = setOf(":core:domain", ":core:deeplink")
        val ui = shared + setOf(":core:presentation", ":core:uikit", ":core:remote-compose")
        return when {
            owner == ":app" -> true
            owner == ":core:domain" || owner == ":core:deeplink" -> false
            owner == ":core:presentation" -> dependency in shared
            owner == ":core:remote-compose" -> dependency in shared || dependency == ":domain:remote-ui"
            owner in setOf(":core:image", ":core:data", ":core:network") -> dependency in shared + setOf(":core:data", ":core:network")
            owner.startsWith(":core:") -> dependency in shared + setOf(":core:presentation", ":core:uikit")
            owner.startsWith(":feature:") -> dependency in ui || dependency.startsWith(":domain:")
            owner.startsWith(":domain:") -> dependency == ":core:domain" ||
                owner == ":domain:auth" && dependency == ":domain:user" ||
                owner in setOf(":domain:notification", ":domain:remote-ui") && dependency == ":core:deeplink"
            owner.startsWith(":data:") -> dependency == owner.replaceFirst(":data:", ":domain:") ||
                owner == ":data:auth" && dependency == ":domain:user" ||
                dependency in shared + setOf(":core:data", ":core:network", ":core:image")
            owner.startsWith(":remote-ui:") -> dependency.startsWith(":remote-ui:") ||
                dependency in shared + setOf(":core:uikit", ":domain:remote-ui")
            else -> !dependency.startsWith(":feature:")
        }
    }

    private fun validate(graph: Map<String, List<String>>) {
        val visited = mutableSetOf<String>()
        val visiting = linkedSetOf<String>()
        fun walk(node: String) {
            if (node in visited) return
            check(visiting.add(node)) { "Dependency cycle $visiting -> $node" }
            for (child in graph[node].orEmpty()) {
                check(permitted(node, child)) { "Forbidden dependency $node -> $child" }
                walk(child)
            }
            visiting.remove(node)
            visited.add(node)
        }
        for (node in graph.keys) {
            check(node != ":database" && !node.startsWith(":database:") && node != ":core:database" && !node.startsWith(":core:database:"))
            walk(node)
        }
    }

    @TaskAction
    fun verify() {
        val invalid = mapOf(":feature:main" to listOf(":data:news"))
        check(runCatching { validate(invalid) }.exceptionOrNull()?.message ==
            "Forbidden dependency :feature:main -> :data:news") { "Boundary negative test failed" }
        validate(edges.get())
        for ((key, modules) in classpaths.get()) {
            val owner = key.substringBefore("/")
            for (module in modules) {
                val forbidden = when {
                    owner.startsWith(":feature:") -> !permitted(owner, module) ||
                        owner == ":feature:auth" && module.startsWith(":domain:") &&
                        module !in setOf(":domain:auth", ":domain:user")
                    owner == ":core:remote-compose" -> !permitted(owner, module) ||
                        module.startsWith("androidx.room:") || module.startsWith("com.squareup.retrofit2:")
                    else -> false
                }
                check(!forbidden) { "$key includes $module" }
            }
        }
        for ((owner, deps) in libraries.get()) {
            if (owner.startsWith(":domain:") || owner == ":core:domain") {
                check(deps.none { it.startsWith("androidx.") || it.startsWith("com.squareup.retrofit2:") ||
                    it.startsWith("com.google.dagger:") }) { "Framework in $owner" }
            }
        }
        logger.lifecycle("Verified ${edges.get().size} projects and ${classpaths.get().size} classpaths")
    }
}

val boundaries = tasks.register<CheckModuleBoundaries>("checkModuleBoundaries") {
    group = "verification"
}

tasks.register("check") { dependsOn(boundaries) }
subprojects {
    tasks.matching { it.name == "check" }.configureEach { dependsOn(boundaries) }
}

gradle.projectsEvaluated {
    rootProject.subprojects.forEach { module ->
        val owner = module.path
        val main = module.configurations.filter {
            it.name.matches(Regex("(?i)(?:debug|release)?(?:api|implementation|compileOnly|compileOnlyApi|runtimeOnly)"))
        }.flatMap { it.dependencies }
        val projects = main.filterIsInstance<ProjectDependency>().map { it.path }.distinct()
        val libraries = main.filterIsInstance<ExternalModuleDependency>().map { "${it.group}:${it.name}" }
        boundaries.configure {
            edges.put(owner, projects)
            this.libraries.put(owner, libraries)
        }
        if (owner.startsWith(":feature:") || owner == ":core:remote-compose") {
            for (variant in listOf("debug", "release")) {
                for (kind in listOf("Compile", "Runtime")) {
                    val name = "$variant${kind}Classpath"
                    val result = module.configurations.getByName(name).incoming.resolutionResult
                    val modules = result.rootComponent.map { root ->
                        val seen = mutableSetOf<ResolvedComponentResult>()
                        val found = mutableSetOf<String>()
                        fun visit(component: ResolvedComponentResult) {
                            if (!seen.add(component)) return
                            component.dependencies.filterIsInstance<UnresolvedDependencyResult>().forEach {
                                if (it.attempted is org.gradle.api.artifacts.component.ProjectComponentSelector) {
                                    throw GradleException("Unresolved project in $owner/$name", it.failure)
                                }
                            }
                            component.dependencies.filterIsInstance<ResolvedDependencyResult>().forEach {
                                val child = it.selected
                                val id = child.id
                                if (id is ProjectComponentIdentifier) {
                                    found.add(id.projectPath)
                                } else if (owner == ":core:remote-compose") {
                                    child.moduleVersion?.let { v ->
                                        if (v.group in setOf("androidx.room", "com.squareup.retrofit2")) {
                                            found.add("${v.group}:${v.name}")
                                        }
                                    }
                                }
                                visit(child)
                            }
                        }
                        visit(root)
                        found.sorted()
                    }
                    boundaries.configure { classpaths.put("$owner/$name", modules) }
                }
            }
        }
    }
}
