package com.android.purebilibili.architecture

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * 防止模块化（app / core-data / core-database 等）后再次出现同名 FQCN 顶层声明。
 * 重复定义在 JVM 单测阶段可能被 classpath 顺序掩盖，但 R8 构建会直接报
 * "Type ... is defined multiple times"（例如历史遗留的 PlayHistoryEntry / LocalPlaylist）。
 */
class DuplicateTopLevelDeclarationTest {

    private val declarationPattern = Regex(
        """^(?:(?:public|internal|private|protected|abstract|open|sealed|data|value|inline|enum|annotation|expect|actual|external|tailrec|operator|infix|suspend|const|lateinit|override)\s+)*(?:class|object|interface|typealias)\s+([A-Za-z_][A-Za-z0-9_]*)"""
    )
    private val packagePattern = Regex("""^package\s+([A-Za-z_][A-Za-z0-9_.]*)""")

    @Test
    fun topLevelDeclarationsHaveUniqueFullyQualifiedNamesAcrossModules() {
        val root = locateProjectRoot()
        val sourceRoots = root.listFiles()
            ?.filter { it.isDirectory && !it.name.startsWith(".") && it.name != "build" }
            ?.flatMap { module ->
                listOf(
                    File(module, "src/main/java"),
                    File(module, "src/main/kotlin"),
                ).filter { it.isDirectory }
            }
            .orEmpty()
        assertTrue(sourceRoots.isNotEmpty(), "No module source roots found under $root")

        val declarations = linkedMapOf<String, MutableList<String>>()
        var scannedFiles = 0
        var scannedDeclarations = 0
        sourceRoots.forEach { sourceRoot ->
            sourceRoot.walkTopDown()
                .filter { it.isFile && it.extension == "kt" }
                .forEach { file ->
                    scannedFiles++
                    var pkg: String? = null
                    file.forEachLine { rawLine ->
                        if (pkg == null) {
                            packagePattern.matchEntire(rawLine)?.let { pkg = it.groupValues[1] }
                        }
                        if (rawLine.isEmpty() || rawLine.first().isWhitespace()) return@forEachLine
                        val match = declarationPattern.matchAt(rawLine, 0) ?: return@forEachLine
                        val simpleName = match.groupValues[1]
                        val qualified = if (pkg.isNullOrEmpty()) simpleName else "$pkg.$simpleName"
                        declarations.getOrPut(qualified) { mutableListOf() }
                            .add(file.relativeTo(root).path)
                        scannedDeclarations++
                    }
                }
        }

        assertTrue(
            scannedFiles > 100 && scannedDeclarations > 500,
            "Unexpectedly small scan (files=$scannedFiles, declarations=$scannedDeclarations) from $root",
        )

        val duplicates = declarations.filterValues { it.size > 1 }
        if (duplicates.isNotEmpty()) {
            fail(
                buildString {
                    appendLine("Found duplicate top-level FQCN declarations:")
                    duplicates.forEach { (fqcn, files) ->
                        appendLine("  $fqcn")
                        files.forEach { appendLine("    - $it") }
                    }
                },
            )
        }
    }

    private fun locateProjectRoot(): File {
        var current: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        while (current != null) {
            if (File(current, "settings.gradle.kts").isFile || File(current, "settings.gradle").isFile) {
                return current
            }
            current = current.parentFile
        }
        fail("Cannot locate project root from ${System.getProperty("user.dir")}")
        error("unreachable")
    }
}
