package com.vscodemobile.bridge

import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.util.Log
import android.webkit.JavascriptInterface
import com.google.gson.Gson
import com.vscodemobile.App
import com.vscodemobile.MainActivity
import com.vscodemobile.model.FileItem
import com.vscodemobile.model.ExtensionInfo
import com.vscodemobile.util.FileUtils
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * JavaScript Bridge - connects the WebView editor to native Android APIs.
 * All methods annotated with @JavascriptInterface can be called from JS via AndroidBridge.methodName()
 */
class WebAppBridge(private val activity: MainActivity) {

    private val gson = Gson()
    private val TAG = "WebAppBridge"

    // ===================== File System Operations =====================

    @JavascriptInterface
    fun openFilePicker() {
        activity.runOnUiThread { activity.openFilePicker() }
    }

    @JavascriptInterface
    fun openDirectoryPicker() {
        activity.runOnUiThread { activity.openDirectoryPicker() }
    }

    @JavascriptInterface
    fun saveFile(filename: String, content: String) {
        activity.runOnUiThread { activity.saveFile(filename, content) }
    }

    @JavascriptInterface
    fun readFile(path: String): String {
        return try {
            val file = File(path)
            if (file.exists() && file.canRead()) {
                file.readText()
            } else {
                JSONObject().put("error", "File not found or cannot be read: $path").toString()
            }
        } catch (e: Exception) {
            JSONObject().put("error", e.message).toString()
        }
    }

    @JavascriptInterface
    fun writeFile(path: String, content: String): String {
        return try {
            val file = File(path)
            file.parentFile?.mkdirs()
            file.writeText(content)
            JSONObject().put("success", true).toString()
        } catch (e: Exception) {
            JSONObject().put("error", e.message).toString()
        }
    }

    @JavascriptInterface
    fun createFile(path: String): String {
        return try {
            val file = File(path)
            file.parentFile?.mkdirs()
            file.createNewFile()
            JSONObject().put("success", true).toString()
        } catch (e: Exception) {
            JSONObject().put("error", e.message).toString()
        }
    }

    @JavascriptInterface
    fun createDirectory(path: String): String {
        return try {
            val dir = File(path)
            dir.mkdirs()
            JSONObject().put("success", true).toString()
        } catch (e: Exception) {
            JSONObject().put("error", e.message).toString()
        }
    }

    @JavascriptInterface
    fun deleteFile(path: String): String {
        return try {
            val file = File(path)
            val deleted = file.deleteRecursively()
            JSONObject().put("success", deleted).toString()
        } catch (e: Exception) {
            JSONObject().put("error", e.message).toString()
        }
    }

    @JavascriptInterface
    fun renameFile(oldPath: String, newPath: String): String {
        return try {
            val oldFile = File(oldPath)
            val newFile = File(newPath)
            val renamed = oldFile.renameTo(newFile)
            JSONObject().put("success", renamed).toString()
        } catch (e: Exception) {
            JSONObject().put("error", e.message).toString()
        }
    }

    @JavascriptInterface
    fun listDirectory(path: String): String {
        return try {
            val dir = File(path)
            if (!dir.exists() || !dir.isDirectory) {
                return JSONObject().put("error", "Directory not found: $path").toString()
            }
            val files = dir.listFiles()?.map { file ->
                JSONObject().apply {
                    put("name", file.name)
                    put("path", file.absolutePath)
                    put("isDirectory", file.isDirectory)
                    put("size", file.length())
                    put("lastModified", file.lastModified())
                    put("extension", if (file.isFile) file.extension else "")
                }
            } ?: emptyList()
            JSONArray(files).toString()
        } catch (e: Exception) {
            JSONObject().put("error", e.message).toString()
        }
    }

    @JavascriptInterface
    fun fileExists(path: String): Boolean {
        return File(path).exists()
    }

    @JavascriptInterface
    fun getFileStats(path: String): String {
        return try {
            val file = File(path)
            JSONObject().apply {
                put("exists", file.exists())
                put("isDirectory", file.isDirectory)
                put("isFile", file.isFile)
                put("size", file.length())
                put("lastModified", file.lastModified())
                put("canRead", file.canRead())
                put("canWrite", file.canWrite())
                put("extension", file.extension)
                put("name", file.name)
                put("parent", file.parent)
            }.toString()
        } catch (e: Exception) {
            JSONObject().put("error", e.message).toString()
        }
    }

    // ===================== Workspace Operations =====================

    @JavascriptInterface
    fun getWorkspaceRoot(): String {
        return App.getWorkspaceRoot()
    }

    @JavascriptInterface
    fun getProjectsDir(): String {
        return App.getProjectsDir()
    }

    @JavascriptInterface
    fun getExtensionsDir(): String {
        return App.getExtensionsDir()
    }

    @JavascriptInterface
    fun getExternalStorageDir(): String {
        return Environment.getExternalStorageDirectory().absolutePath
    }

    @JavascriptInterface
    fun getDownloadsDir(): String {
        return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).absolutePath
    }

    @JavascriptInterface
    fun getDocumentsDir(): String {
        return Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS).absolutePath
    }

    // ===================== Extension Management =====================

    @JavascriptInterface
    fun getInstalledExtensions(): String {
        return try {
            val extDir = File(App.getExtensionsDir())
            if (!extDir.exists()) return "[]"

            val extensions = extDir.listFiles()?.map { dir ->
                val packageJson = File(dir, "package.json")
                if (packageJson.exists()) {
                    val json = JSONObject(packageJson.readText())
                    JSONObject().apply {
                        put("id", json.optString("name", dir.name))
                        put("name", json.optString("displayName", json.optString("name", dir.name)))
                        put("publisher", json.optString("publisher", "unknown"))
                        put("version", json.optString("version", "1.0.0"))
                        put("description", json.optString("description", ""))
                        put("path", dir.absolutePath)
                        put("enabled", true)
                    }
                } else null
            }?.filterNotNull() ?: emptyList()

            JSONArray(extensions).toString()
        } catch (e: Exception) {
            Log.e(TAG, "Error getting extensions", e)
            "[]"
        }
    }

    @JavascriptInterface
    fun searchExtensions(query: String): String {
        return try {
            // Use Open VSX Registry API
            val url = "https://open-vsx.org/api/-/search?query=${java.net.URLEncoder.encode(query, "UTF-8")}&size=50"
            val connection = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/json")
            connection.connectTimeout = 15000
            connection.readTimeout = 15000

            val response = connection.inputStream.bufferedReader().readText()
            connection.disconnect()
            response
        } catch (e: Exception) {
            Log.e(TAG, "Error searching extensions", e)
            JSONObject().put("error", e.message).toString()
        }
    }

    @JavascriptInterface
    fun installExtension(extensionId: String): String {
        return try {
            // Parse publisher.name format
            val parts = extensionId.split(".")
            if (parts.size != 2) return JSONObject().put("error", "Invalid extension ID format. Use publisher.name").toString()

            val publisher = parts[0]
            val name = parts[1]

            // Download extension from Open VSX
            val url = "https://open-vsx.org/api/$publisher/$name/latest"
            val connection = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            connection.requestMethod = "GET"
            connection.setRequestProperty("Accept", "application/json")
            connection.connectTimeout = 30000
            connection.readTimeout = 30000

            val response = connection.inputStream.bufferedReader().readText()
            connection.disconnect()

            val json = JSONObject(response)
            val downloadUrl = json.optJSONObject("files")?.optString("download", null)

            if (downloadUrl == null) {
                return JSONObject().put("error", "Download URL not found for extension").toString()
            }

            // Download the VSIX file
            val extDir = File(App.getExtensionsDir(), "$publisher.$name")
            extDir.mkdirs()

            val vsixFile = File(extDir, "extension.vsix")
            val dlConnection = java.net.URL(downloadUrl).openConnection() as java.net.HttpURLConnection
            dlConnection.connectTimeout = 60000
            dlConnection.readTimeout = 60000

            dlConnection.inputStream.use { input ->
                vsixFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            dlConnection.disconnect()

            // Extract VSIX (it's a ZIP file)
            extractVsix(vsixFile, extDir)

            JSONObject().put("success", true).put("path", extDir.absolutePath).toString()
        } catch (e: Exception) {
            Log.e(TAG, "Error installing extension", e)
            JSONObject().put("error", e.message).toString()
        }
    }

    @JavascriptInterface
    fun uninstallExtension(extensionPath: String): String {
        return try {
            val dir = File(extensionPath)
            if (dir.exists()) {
                dir.deleteRecursively()
                JSONObject().put("success", true).toString()
            } else {
                JSONObject().put("error", "Extension directory not found").toString()
            }
        } catch (e: Exception) {
            JSONObject().put("error", e.message).toString()
        }
    }

    private fun extractVsix(vsixFile: File, targetDir: File) {
        try {
            val zipInput = java.util.zip.ZipInputStream(vsixFile.inputStream())
            var entry = zipInput.nextEntry
            while (entry != null) {
                // Extract only the extension/ directory contents
                if (entry.name.startsWith("extension/") && !entry.isDirectory) {
                    val relativePath = entry.name.removePrefix("extension/")
                    val outFile = File(targetDir, relativePath)
                    outFile.parentFile?.mkdirs()
                    outFile.outputStream().use { output ->
                        zipInput.copyTo(output)
                    }
                }
                entry = zipInput.nextEntry
            }
            zipInput.close()
            vsixFile.delete()
        } catch (e: Exception) {
            Log.e(TAG, "Error extracting VSIX", e)
        }
    }

    // ===================== Settings =====================

    @JavascriptInterface
    fun getSettings(): String {
        return try {
            val prefs = activity.getSharedPreferences("vscode_settings", 0)
            val settings = JSONObject()
            for (key in prefs.all.keys) {
                settings.put(key, prefs.all[key])
            }
            settings.toString()
        } catch (e: Exception) {
            "{}"
        }
    }

    @JavascriptInterface
    fun setSetting(key: String, value: String) {
        try {
            val prefs = activity.getSharedPreferences("vscode_settings", 0)
            prefs.edit().putString(key, value).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Error setting preference", e)
        }
    }

    @JavascriptInterface
    fun getSetting(key: String, defaultValue: String): String {
        val prefs = activity.getSharedPreferences("vscode_settings", 0)
        return prefs.getString(key, defaultValue) ?: defaultValue
    }

    // ===================== Utility =====================

    @JavascriptInterface
    fun showToast(message: String) {
        activity.showToast(message)
    }

    @JavascriptInterface
    fun hapticFeedback() {
        activity.hapticFeedback()
    }

    @JavascriptInterface
    fun openSettings() {
        activity.runOnUiThread { activity.openSettings() }
    }

    @JavascriptInterface
    fun openInBrowser(url: String) {
        activity.runOnUiThread {
            try {
                activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: Exception) {
                activity.showToast("Cannot open URL: ${e.message}")
            }
        }
    }

    @JavascriptInterface
    fun shareContent(content: String) {
        activity.runOnUiThread {
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, content)
            }
            activity.startActivity(Intent.createChooser(intent, "Share via"))
        }
    }

    @JavascriptInterface
    fun getDeviceInfo(): String {
        return JSONObject().apply {
            put("model", android.os.Build.MODEL)
            put("manufacturer", android.os.Build.MANUFACTURER)
            put("sdkVersion", android.os.Build.VERSION.SDK_INT)
            put("release", android.os.Build.VERSION.RELEASE)
            put("isPhysicalDevice", true)
        }.toString()
    }

    @JavascriptInterface
    fun exitApp() {
        activity.runOnUiThread { activity.finish() }
    }
}
