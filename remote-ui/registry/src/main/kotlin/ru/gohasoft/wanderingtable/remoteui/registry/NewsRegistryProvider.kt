package ru.gohasoft.wanderingtable.remoteui.registry

import com.google.devtools.ksp.processing.Dependencies
import com.google.devtools.ksp.processing.Resolver
import com.google.devtools.ksp.processing.SymbolProcessor
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment
import com.google.devtools.ksp.processing.SymbolProcessorProvider
import com.google.devtools.ksp.symbol.KSAnnotated
import com.google.devtools.ksp.symbol.KSPropertyDeclaration
import java.io.File

class NewsRegistryProvider : SymbolProcessorProvider {
    override fun create(environment: SymbolProcessorEnvironment): SymbolProcessor = NewsRegistryProcessor(environment)
}

// Generate only source paths and Kotlin property references. Layout and resources stay in Kotlin.
private class NewsRegistryProcessor(private val environment: SymbolProcessorEnvironment) : SymbolProcessor {
    private val root = File(environment.options.getValue("news.projectRoot"))
    private var generated = false

    override fun process(resolver: Resolver): List<KSAnnotated> {
        if (generated) return emptyList()
        generated = true
        val entries = sortedMapOf<String, String>()
        for (symbol in resolver.getSymbolsWithAnnotation("ru.gohasoft.wanderingtable.remoteui.authoring.NewsSource")) {
            if (symbol !is KSPropertyDeclaration || symbol.parentDeclaration != null || symbol.isMutable) {
                environment.logger.error("@NewsSource применяется к val верхнего уровня", symbol)
                continue
            }
            val file = requireNotNull(symbol.containingFile)
            val path = File(file.filePath).relativeTo(root).invariantSeparatorsPath
            val property = requireNotNull(symbol.qualifiedName).asString()
            if (entries.put(path, property) != null) {
                environment.logger.error("В файле $path должно быть одно объявление @NewsSource", symbol)
            }
        }

        // Adding, renaming or deleting any source must invalidate the complete index.
        environment.codeGenerator.createNewFile(
            Dependencies.ALL_FILES,
            "ru.gohasoft.wanderingtable.remoteui.content",
            "NewsRegistry",
        ).bufferedWriter().use { out ->
            out.appendLine("package ru.gohasoft.wanderingtable.remoteui.content")
            out.appendLine("import ru.gohasoft.wanderingtable.remoteui.authoring.News")
            out.appendLine("val newsRegistry: Map<String, News> = mapOf(")
            for ((path, property) in entries) {
                val key = path.replace("\"", "\\\"").replace("$", "\\$")
                val reference = property.split('.').joinToString(".") { "`$it`" }
                out.appendLine("    \"$key\" to $reference,")
            }
            out.appendLine(")")
        }
        return emptyList()
    }
}
