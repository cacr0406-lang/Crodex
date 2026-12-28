package com.crodex.app.agent

import android.content.Context
import com.crodex.app.model.FileDiff
import com.crodex.app.model.WorkspaceFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.TimeUnit

class LocalWorkspaceEngine(private val context: Context) {

    val workspacesRoot: File
        get() = File(context.filesDir, "workspaces").apply { if (!exists()) mkdirs() }

    fun ensureDefaultProject(): File {
        val defaultDir = File(workspacesRoot, "mi-proyecto")
        if (!defaultDir.exists()) {
            defaultDir.mkdirs()
            File(defaultDir, "README.md").writeText(
                "# Mi Proyecto Crodex\n\nWorkspace local listo para programar con Crodex.\n"
            )
            File(defaultDir, "main.py").writeText(
                "def saludar(nombre: str) -> str:\n    return f\"Hola desde Crodex, {nombre}!\"\n\nif __name__ == \"__main__\":\n    print(saludar(\"Mundo\"))\n"
            )
        }
        return defaultDir
    }

    fun listProjects(): List<File> {
        ensureDefaultProject()
        return workspacesRoot.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name } ?: emptyList()
    }

    fun createProject(name: String): File {
        val safeName = name.trim().replace(Regex("[^a-zA-Z0-9._-]"), "-").ifBlank { "proyecto" }
        val dir = File(workspacesRoot, safeName)
        if (!dir.exists()) {
            dir.mkdirs()
            File(dir, "README.md").writeText("# $safeName\n\nCreado con Crodex.\n")
        }
        return dir
    }

    fun listTree(projectDir: File, maxDepth: Int = 4): List<WorkspaceFile> {
        val result = mutableListOf<WorkspaceFile>()
        fun walk(dir: File, depth: Int) {
            if (depth > maxDepth) return
            val children = dir.listFiles()?.sortedWith(
                compareBy<File> { !it.isDirectory }.thenBy { it.name.lowercase() }
            ) ?: return
            for (child in children) {
                if (child.name.startsWith(".git")) continue
                val relPath = child.relativeTo(projectDir).path
                result.add(
                    WorkspaceFile(
                        name = child.name,
                        path = relPath,
                        isDirectory = child.isDirectory,
                        sizeBytes = if (child.isFile) child.length() else 0L,
                        depth = depth
                    )
                )
                if (child.isDirectory) {
                    walk(child, depth + 1)
                }
            }
        }
        walk(projectDir, 0)
        return result
    }

    fun listDirectory(projectDir: File, relativePath: String): String {
        val target = resolveSafe(projectDir, relativePath) ?: return "Error: Ruta fuera del proyecto."
        if (!target.exists()) return "Error: El directorio '$relativePath' no existe."
        if (!target.isDirectory) return "Error: '$relativePath' es un archivo, no un directorio."
        val items = target.listFiles()?.sortedWith(
            compareBy<File> { !it.isDirectory }.thenBy { it.name }
        ) ?: emptyList()
        if (items.isEmpty()) return "(directorio vacío)"
        return items.joinToString("\n") { f ->
            if (f.isDirectory) "[DIR]  ${f.name}/" else "[FILE] ${f.name} (${f.length()} B)"
        }
    }

    fun readFile(projectDir: File, relativePath: String): String {
        val target = resolveSafe(projectDir, relativePath) ?: return "Error: Ruta fuera del proyecto."
        if (!target.exists() || !target.isFile) return "Error: Archivo '$relativePath' no encontrado."
        return runCatching { target.readText().take(64_000) }
            .getOrElse { "Error leyendo archivo: ${it.localizedMessage}" }
    }

    fun writeFileWithDiff(projectDir: File, relativePath: String, newContent: String): Pair<String, FileDiff?> {
        val target = resolveSafe(projectDir, relativePath)
            ?: return "Error: Ruta fuera del proyecto." to null
        val oldContent = if (target.exists() && target.isFile) target.readText() else ""
        target.parentFile?.mkdirs()
        target.writeText(newContent)

        val diff = computeDiff(relativePath, oldContent, newContent)
        return "Archivo '$relativePath' guardado (+${diff.additions} -${diff.deletions})." to diff
    }

    fun searchCode(projectDir: File, query: String): String {
        if (query.isBlank()) return "Error: Consulta vacía."
        val matches = mutableListOf<String>()
        projectDir.walkTopDown()
            .filter { it.isFile && it.length() < 512_000 && !it.path.contains("/.git") }
            .forEach { file ->
                val rel = file.relativeTo(projectDir).path
                file.readLines().forEachIndexed { idx, line ->
                    if (line.contains(query, ignoreCase = true)) {
                        matches.add("$rel:${idx + 1}: ${line.trim()}")
                        if (matches.size >= 60) return@forEach
                    }
                }
            }
        return if (matches.isEmpty()) "Sin coincidencias para '$query'." else matches.joinToString("\n")
    }

    suspend fun runShellCommand(projectDir: File, command: String): String = withContext(Dispatchers.IO) {
        try {
            val process = ProcessBuilder("sh", "-c", command)
                .directory(projectDir)
                .redirectErrorStream(true)
                .start()

            val finished = process.waitFor(20, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return@withContext "Tiempo de espera agotado (20s) para: $command"
            }
            val output = process.inputStream.bufferedReader().readText().take(16_000)
            val code = process.exitValue()
            if (output.isBlank()) "(exit $code)" else "$output\n(exit $code)"
        } catch (e: Exception) {
            "Error ejecutando comando: ${e.localizedMessage ?: e.javaClass.simpleName}"
        }
    }

    fun computeDiff(path: String, oldContent: String, newContent: String): FileDiff {
        val oldLines = if (oldContent.isEmpty()) emptyList() else oldContent.lines()
        val newLines = if (newContent.isEmpty()) emptyList() else newContent.lines()
        val oldSet = oldLines.toSet()
        val newSet = newLines.toSet()
        val additions = newLines.count { it !in oldSet }
        val deletions = oldLines.count { it !in newSet }
        return FileDiff(
            filePath = path,
            oldContent = oldContent,
            newContent = newContent,
            additions = additions,
            deletions = deletions
        )
    }

    private fun resolveSafe(projectDir: File, relativePath: String): File? {
        val clean = relativePath.trim().ifEmpty { "." }
        val candidate = if (clean.startsWith("/")) File(clean) else File(projectDir, clean)
        val canonicalRoot = projectDir.canonicalFile
        val canonicalTarget = candidate.canonicalFile
        return if (canonicalTarget.path == canonicalRoot.path ||
            canonicalTarget.path.startsWith(canonicalRoot.path + File.separator)
        ) {
            canonicalTarget
        } else {
            null
        }
    }
}
