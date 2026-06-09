package com.vscodemobile

import android.app.Application
import android.os.Environment

class App : Application() {

    override fun onCreate() {
        super.onCreate()
        instance = this

        // Create workspace directories
        createWorkspaceDirs()
    }

    private fun createWorkspaceDirs() {
        val workspaceRoot = getWorkspaceRoot()
        listOf(
            "$workspaceRoot/projects",
            "$workspaceRoot/.vscode",
            "$workspaceRoot/.vscode/extensions",
            "$workspaceRoot/.vscode/settings",
            "$workspaceRoot/temp"
        ).forEach { dir ->
            java.io.File(dir).mkdirs()
        }
    }

    companion object {
        lateinit var instance: App
            private set

        fun getWorkspaceRoot(): String {
            return "${instance.getExternalFilesDir(null)?.absolutePath ?: Environment.getExternalStorageDirectory().absolutePath}/VSCodeMobile"
        }

        fun getExtensionsDir(): String = "${getWorkspaceRoot()}/.vscode/extensions"
        fun getSettingsDir(): String = "${getWorkspaceRoot()}/.vscode/settings"
        fun getProjectsDir(): String = "${getWorkspaceRoot()}/projects"
    }
}
