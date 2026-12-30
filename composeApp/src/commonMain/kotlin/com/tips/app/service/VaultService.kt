package com.tips.app.service

import com.tips.app.model.VaultNode
import java.io.File
import java.nio.file.Files

/** Single-vault filesystem CRUD and recursive scanner. */
class VaultService {
    companion object {
        val ignoredNames = setOf(
            ".git",
            ".obsidian",
            ".tips_backup",
            ".DS_Store",
            ".trash",
            ".idea",
            ".vscode",
            "node_modules",
        )
        val supportedExtensions = setOf("md", "markdown", "txt")
    }

    fun scanVault(rootPath: String): List<VaultNode> {
        val root = File(rootPath)
        if (!root.exists() || !root.isDirectory) return emptyList()
        return scanDir(root, root)
    }

    private fun scanDir(root: File, dir: File): List<VaultNode> {
        val children = dir.listFiles() ?: return emptyList()
        val result = mutableListOf<VaultNode>()

        for (entity in children) {
            val name = entity.name
            if (name.startsWith(".") || name in ignoredNames) continue

            val rel = entity.relativeTo(root).path.replace('\\', '/')
            if (entity.isDirectory) {
                result.add(
                    VaultNode(
                        name = name,
                        path = entity.absolutePath,
                        relativePath = rel,
                        isDirectory = true,
                        modifiedAtMs = entity.lastModified(),
                        children = scanDir(root, entity),
                    ),
                )
            } else if (entity.isFile) {
                val ext = entity.extension.lowercase()
                if (ext !in supportedExtensions) continue
                result.add(
                    VaultNode(
                        name = name,
                        path = entity.absolutePath,
                        relativePath = rel,
                        isDirectory = false,
                        modifiedAtMs = entity.lastModified(),
                    ),
                )
            }
        }

        result.sortWith(
            compareByDescending<VaultNode> { it.isDirectory }
                .thenBy { it.name.lowercase() },
        )
        return result
    }

    fun flattenFiles(nodes: List<VaultNode>): List<VaultNode> {
        val out = mutableListOf<VaultNode>()
        fun visit(list: List<VaultNode>) {
            for (node in list) {
                if (node.isDirectory) visit(node.children) else out.add(node)
            }
        }
        visit(nodes)
        return out
    }

    fun readNote(filePath: String): String {
        val file = File(filePath)
        require(file.exists()) { "文件不存在：$filePath" }
        return file.readText(Charsets.UTF_8)
    }

    fun writeNote(filePath: String, content: String) {
        val file = File(filePath)
        file.parentFile?.mkdirs()
        file.writeText(content, Charsets.UTF_8)
    }

    fun createNote(dirPath: String, fileName: String, initialContent: String = ""): String {
        val trimmed = validateEntryName(fileName)

        val ext = File(trimmed).extension.lowercase()
        val finalName = if (ext in supportedExtensions) trimmed else "$trimmed.md"
        val file = File(dirPath, finalName)
        require(!file.exists()) { "文件已存在：${file.name}" }
        file.parentFile?.mkdirs()
        file.writeText(initialContent, Charsets.UTF_8)
        return file.absolutePath
    }

    fun createFolder(parentDir: String, folderName: String): String {
        val trimmed = validateEntryName(folderName)
        val dir = File(parentDir, trimmed)
        require(!dir.exists()) { "文件夹已存在：${dir.name}" }
        check(dir.mkdirs()) { "创建文件夹失败" }
        return dir.absolutePath
    }

    fun renameEntry(oldPath: String, newName: String): String {
        val trimmed = validateEntryName(newName)
        val oldFile = File(oldPath)
        require(oldFile.exists()) { "目标不存在" }

        val finalName = if (oldFile.isFile) {
            val newExt = File(trimmed).extension.lowercase()
            if (newExt.isEmpty() && oldFile.extension.isNotEmpty()) {
                "$trimmed.${oldFile.extension}"
            } else {
                trimmed
            }
        } else {
            trimmed
        }

        val target = File(oldFile.parentFile, finalName)
        if (oldFile.name == finalName) return oldFile.absolutePath

        // Handle case-only renames on case-insensitive filesystems (macOS APFS/HFS+)
        if (oldFile.name.equals(finalName, ignoreCase = true)) {
            val temp = File(oldFile.parentFile, ".tips_rename_${System.nanoTime()}_$finalName")
            check(oldFile.renameTo(temp)) { "重命名失败" }
            if (!temp.renameTo(target)) {
                temp.renameTo(oldFile)
                error("重命名失败")
            }
            return target.absolutePath
        }

        require(!target.exists()) { "目标名称已存在" }
        check(oldFile.renameTo(target)) { "重命名失败" }
        return target.absolutePath
    }

    private fun validateEntryName(rawName: String): String {
        val trimmed = rawName.trim()
        require(trimmed.isNotEmpty()) { "名称不能为空" }
        require(!trimmed.startsWith('/') && !trimmed.startsWith('\\')) { "名称不能以斜杠开头" }
        require(!trimmed.contains('\\')) { "名称不能包含反斜杠" }
        val segments = trimmed.split('/')
        require(segments.all { it.isNotEmpty() && it != "." && it != ".." }) {
            "名称不能包含路径穿越或空层级（.. / .）"
        }
        return trimmed
    }

    fun deleteEntry(targetPath: String) {
        val target = File(targetPath)
        if (!target.exists()) return
        if (target.isDirectory) {
            target.deleteRecursively()
        } else {
            target.delete()
        }
    }

    fun moveEntry(sourcePath: String, targetDirPath: String): String {
        val source = File(sourcePath).absoluteFile
        val targetDir = File(targetDirPath).absoluteFile
        require(source.exists()) { "源路径不存在" }
        require(targetDir.exists() && targetDir.isDirectory) { "目标目录不存在" }

        if (source.parentFile?.absolutePath == targetDir.absolutePath) {
            return source.absolutePath
        }
        if (source.isDirectory) {
            val srcAbs = source.absolutePath
            val dstAbs = targetDir.absolutePath
            require(dstAbs != srcAbs && !dstAbs.startsWith("$srcAbs/")) {
                "不能移动到自身或子目录中"
            }
        }

        val target = File(targetDir, source.name)
        require(!target.exists()) { "目标目录已存在同名项：${source.name}" }
        if (!source.renameTo(target)) {
            Files.move(source.toPath(), target.toPath())
        }
        return target.absolutePath
    }
}
