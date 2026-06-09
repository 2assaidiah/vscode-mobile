package com.vscodemobile

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.preference.PreferenceManager
import com.vscodemobile.bridge.WebAppBridge
import com.vscodemobile.ui.settings.SettingsActivity
import com.vscodemobile.util.FileUtils
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var bridge: WebAppBridge

    private val openFileLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let { handleFileOpen(it) }
    }

    private val openDirLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let { handleDirectoryOpen(it) }
    }

    private val saveFileLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        uri?.let { handleFileSave(it) }
    }

    private var pendingSaveContent: String? = null
    private var pendingSaveFilename: String? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Full immersive mode
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContentView(R.layout.activity_main)

        progressBar = findViewById(R.id.progressBar)
        webView = findViewById(R.id.webView)

        // Initialize bridge
        bridge = WebAppBridge(this)

        // Configure WebView
        setupWebView()

        // Request permissions
        requestStoragePermissions()

        // Handle back press
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })

        // Load the editor
        loadEditor()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowFileAccessFromFileURLs = true
            allowUniversalAccessFromFileURLs = true
            allowContentAccess = true
            loadsImagesAutomatically = true
            blockNetworkImage = false
            javaScriptCanOpenWindowsAutomatically = true
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            cacheMode = android.webkit.WebSettings.LOAD_DEFAULT
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
            mediaPlaybackRequiresUserGesture = false
            textZoom = 100
        }

        webView.addJavascriptInterface(bridge, "AndroidBridge")
        webView.isScrollContainer = true
        webView.isVerticalScrollBarEnabled = false
        webView.isHorizontalScrollBarEnabled = false
        webView.overScrollMode = View.OVER_SCROLL_NEVER

        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                progressBar.visibility = View.GONE
                // Notify editor that native bridge is ready
                webView.evaluateJavascript(
                    "if(typeof onNativeBridgeReady === 'function') onNativeBridgeReady();",
                    null
                )
            }

            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                // Allow local files and VS Code web resources
                if (url != null && (url.startsWith("file://") || url.startsWith("https://cdn.jsdelivr.net") || url.startsWith("https://unpkg.com"))) {
                    return false
                }
                // Open external URLs in browser
                url?.let {
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it)))
                }
                return true
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.progress = newProgress
                progressBar.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: android.webkit.ValueCallback<Uri[]>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                return true
            }
        }
    }

    private fun loadEditor() {
        // Load local editor HTML
        webView.loadUrl("file:///android_asset/editor.html")
    }

    // ===================== Permission Handling =====================

    private fun requestStoragePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                try {
                    val intent = Intent(android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                    intent.data = Uri.parse("package:$packageName")
                    startActivity(intent)
                } catch (e: Exception) {
                    val intent = Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                    startActivity(intent)
                }
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(
                        android.Manifest.permission.READ_EXTERNAL_STORAGE,
                        android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                    ),
                    100
                )
            }
        }
    }

    // ===================== File Operations =====================

    private fun handleFileOpen(uri: Uri) {
        try {
            val content = contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: return
            val filename = FileUtils.getFileName(this, uri)
            val language = FileUtils.getLanguageFromFilename(filename)

            val json = JSONObject().apply {
                put("filename", filename)
                put("language", language)
                put("content", content)
                put("uri", uri.toString())
            }

            webView.evaluateJavascript(
                "if(typeof onFileOpened === 'function') onFileOpened('${JSONObject.quote(json.toString())}');",
                null
            )
        } catch (e: Exception) {
            Toast.makeText(this, "Error opening file: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleDirectoryOpen(uri: Uri) {
        try {
            val dirName = FileUtils.getDirName(this, uri)
            val files = FileUtils.listFilesInDir(this, uri)

            val json = JSONObject().apply {
                put("dirname", dirName)
                put("uri", uri.toString())
                put("files", files)
            }

            webView.evaluateJavascript(
                "if(typeof onDirectoryOpened === 'function') onDirectoryOpened('${JSONObject.quote(json.toString())}');",
                null
            )
        } catch (e: Exception) {
            Toast.makeText(this, "Error opening directory: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun handleFileSave(uri: Uri) {
        try {
            val content = pendingSaveContent ?: return
            contentResolver.openOutputStream(uri)?.use { os ->
                os.write(content.toByteArray())
                os.flush()
            }
            Toast.makeText(this, "File saved successfully", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Error saving file: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // ===================== Public API for Bridge =====================

    fun openFilePicker() {
        try {
            openFileLauncher.launch(arrayOf("*/*"))
        } catch (e: Exception) {
            Toast.makeText(this, "File picker not available: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun openDirectoryPicker() {
        try {
            openDirLauncher.launch(null)
        } catch (e: Exception) {
            Toast.makeText(this, "Directory picker not available: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun saveFile(filename: String, content: String) {
        pendingSaveContent = content
        pendingSaveFilename = filename
        try {
            saveFileLauncher.launch(filename)
        } catch (e: Exception) {
            Toast.makeText(this, "Save dialog not available: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    fun openSettings() {
        startActivity(Intent(this, SettingsActivity::class.java))
    }

    fun showToast(message: String) {
        runOnUiThread {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
        }
    }

    fun hapticFeedback() {
        runOnUiThread {
            webView.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    // ===================== Keyboard / Hardware =====================

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Forward keyboard shortcuts to WebView
        if (event.action == KeyEvent.ACTION_DOWN && event.isCtrlPressed) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_S -> {
                    webView.evaluateJavascript(
                        "if(typeof onKeyboardShortcut === 'function') onKeyboardShortcut('ctrl+s');",
                        null
                    )
                    return true
                }
                KeyEvent.KEYCODE_P -> {
                    webView.evaluateJavascript(
                        "if(typeof onKeyboardShortcut === 'function') onKeyboardShortcut('ctrl+p');",
                        null
                    )
                    return true
                }
                KeyEvent.KEYCODE_F -> {
                    webView.evaluateJavascript(
                        "if(typeof onKeyboardShortcut === 'function') onKeyboardShortcut('ctrl+f');",
                        null
                    )
                    return true
                }
                KeyEvent.KEYCODE_H -> {
                    webView.evaluateJavascript(
                        "if(typeof onKeyboardShortcut === 'function') onKeyboardShortcut('ctrl+h');",
                        null
                    )
                    return true
                }
                KeyEvent.KEYCODE_G -> {
                    webView.evaluateJavascript(
                        "if(typeof onKeyboardShortcut === 'function') onKeyboardShortcut('ctrl+g');",
                        null
                    )
                    return true
                }
                KeyEvent.KEYCODE_N -> {
                    webView.evaluateJavascript(
                        "if(typeof onKeyboardShortcut === 'function') onKeyboardShortcut('ctrl+n');",
                        null
                    )
                    return true
                }
                KeyEvent.KEYCODE_TAB -> {
                    webView.evaluateJavascript(
                        "if(typeof onKeyboardShortcut === 'function') onKeyboardShortcut('ctrl+tab');",
                        null
                    )
                    return true
                }
                KeyEvent.KEYCODE_BACKSLASH -> {
                    webView.evaluateJavascript(
                        "if(typeof onKeyboardShortcut === 'function') onKeyboardShortcut('ctrl+\\\\');",
                        null
                    )
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onResume() {
        super.onResume()
        webView.evaluateJavascript(
            "if(typeof onAppResume === 'function') onAppResume();",
            null
        )
    }

    override fun onPause() {
        super.onPause()
        webView.evaluateJavascript(
            "if(typeof onAppPause === 'function') onAppPause();",
            null
        )
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            // Re-apply immersive mode
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
            )
        }
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }
}
