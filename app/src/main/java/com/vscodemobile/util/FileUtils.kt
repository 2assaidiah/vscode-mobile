package com.vscodemobile.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

object FileUtils {

    fun getFileName(context: Context, uri: Uri): String {
        var name = ""
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0) {
                    name = it.getString(nameIndex)
                }
            }
        }
        if (name.isEmpty()) {
            name = uri.lastPathSegment ?: "untitled"
        }
        return name
    }

    fun getDirName(context: Context, uri: Uri): String {
        val name = getFileName(context, uri)
        return name.ifEmpty { "Workspace" }
    }

    fun getLanguageFromFilename(filename: String): String {
        val ext = filename.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "js", "mjs", "cjs" -> "javascript"
            "ts", "mts", "cts" -> "typescript"
            "tsx" -> "typescriptreact"
            "jsx" -> "javascriptreact"
            "py" -> "python"
            "java" -> "java"
            "kt", "kts" -> "kotlin"
            "xml" -> "xml"
            "html", "htm" -> "html"
            "css" -> "css"
            "scss", "sass" -> "scss"
            "less" -> "less"
            "json" -> "json"
            "yaml", "yml" -> "yaml"
            "md", "markdown" -> "markdown"
            "c", "h" -> "c"
            "cpp", "cc", "cxx", "hpp" -> "cpp"
            "cs" -> "csharp"
            "go" -> "go"
            "rs" -> "rust"
            "rb" -> "ruby"
            "php" -> "php"
            "swift" -> "swift"
            "dart" -> "dart"
            "sql" -> "sql"
            "sh", "bash" -> "shell"
            "dockerfile" -> "dockerfile"
            "r" -> "r"
            "lua" -> "lua"
            "perl", "pl" -> "perl"
            "vue" -> "vue"
            "svelte" -> "html"
            "ini", "cfg", "conf" -> "ini"
            "toml" -> "toml"
            "graphql", "gql" -> "graphql"
            "proto" -> "protobuf"
            else -> "plaintext"
        }
    }

    fun listFilesInDir(context: Context, uri: Uri): org.json.JSONArray {
        val files = org.json.JSONArray()
        val childrenUri = android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(
            uri,
            android.provider.DocumentsContract.getDocumentId(uri)
        )

        val cursor = context.contentResolver.query(
            childrenUri,
            arrayOf(
                OpenableColumns.DISPLAY_NAME,
                android.provider.DocumentsContract.Document.COLUMN_MIME_TYPE,
                OpenableColumns.SIZE,
                android.provider.DocumentsContract.Document.COLUMN_LAST_MODIFIED
            ),
            null, null, null
        )

        cursor?.use {
            while (it.moveToNext()) {
                val name = it.getString(0) ?: continue
                val mimeType = it.getString(1) ?: ""
                val size = it.getLong(2)
                val lastModified = it.getLong(3)

                files.put(org.json.JSONObject().apply {
                    put("name", name)
                    put("isDirectory", mimeType == android.provider.DocumentsContract.Document.MIME_TYPE_DIR)
                    put("size", size)
                    put("lastModified", lastModified)
                    put("extension", name.substringAfterLast('.', ""))
                })
            }
        }

        return files
    }

    fun getFileIcon(filename: String): String {
        val ext = filename.substringAfterLast('.', "").lowercase()
        return when (ext) {
            "js", "mjs" -> "javascript"
            "ts" -> "typescript"
            "tsx" -> "react-ts"
            "jsx" -> "react"
            "py" -> "python"
            "java" -> "java"
            "kt" -> "kotlin"
            "json" -> "json"
            "html" -> "html"
            "css" -> "css"
            "scss" -> "sass"
            "md" -> "markdown"
            "svg" -> "svg"
            "vue" -> "vue"
            else -> "default"
        }
    }

    fun formatFileSize(size: Long): String {
        return when {
            size < 1024 -> "$size B"
            size < 1024 * 1024 -> "${"%.1f".format(size / 1024.0)} KB"
            size < 1024 * 1024 * 1024 -> "${"%.1f".format(size / (1024.0 * 1024))} MB"
            else -> "${"%.1f".format(size / (1024.0 * 1024 * 1024))} GB"
        }
    }
}
