package com.shr.hse.portal

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.print.PrintAttributes
import android.print.PrintManager
import android.provider.MediaStore
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.webkit.WebViewAssetLoader
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var cameraPhotoUri: Uri? = null
    private var pendingAcceptTypes: Array<String> = arrayOf("image/*")

    private val fileChooserLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            val callback = filePathCallback
            filePathCallback = null
            if (callback == null) return@registerForActivityResult

            if (result.resultCode != RESULT_OK) {
                cameraPhotoUri = null
                callback.onReceiveValue(null)
                return@registerForActivityResult
            }

            val data = result.data
            val parsed = WebChromeClient.FileChooserParams.parseResult(result.resultCode, data)
            if (parsed != null && parsed.isNotEmpty()) {
                cameraPhotoUri = null
                callback.onReceiveValue(parsed)
            } else {
                val photoUri = cameraPhotoUri
                cameraPhotoUri = null
                if (photoUri != null) {
                    callback.onReceiveValue(arrayOf(photoUri))
                } else {
                    callback.onReceiveValue(null)
                }
            }
        }

    private val cameraPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            launchFileChooser(includeCamera = granted)
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        webView = WebView(this)
        setContentView(webView)

        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
            allowContentAccess = true
            cacheMode = WebSettings.LOAD_DEFAULT
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
        }

        webView.addJavascriptInterface(AndroidBridge(), "AndroidBridge")

        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                view: WebView,
                request: WebResourceRequest
            ): WebResourceResponse? {
                return assetLoader.shouldInterceptRequest(request.url)
            }

            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {
                val uri = request.url
                val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: ""
                val host = uri.host?.lowercase(Locale.ROOT) ?: ""

                if (scheme == "mailto") {
                    openExternalUri(Intent(Intent.ACTION_SENDTO, uri))
                    return true
                }
                if (scheme in listOf("tel", "sms", "whatsapp") || host.contains("wa.me")) {
                    openExternalUri(Intent(Intent.ACTION_VIEW, uri))
                    return true
                }
                if (host == "appassets.androidplatform.net") {
                    return false
                }
                return false
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                this@MainActivity.filePathCallback?.onReceiveValue(null)
                this@MainActivity.filePathCallback = filePathCallback

                val types = fileChooserParams?.acceptTypes
                    ?.filter { it.isNotBlank() }
                    ?.toTypedArray()
                pendingAcceptTypes = if (!types.isNullOrEmpty()) types else arrayOf("image/*")

                val hasCameraPerm = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED

                if (hasCameraPerm) {
                    launchFileChooser(includeCamera = true)
                } else {
                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
                return true
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                webView.evaluateJavascript(
                    "(function(){var d=document.querySelector('dialog[open]');if(d&&typeof closeDialogSafely==='function'){closeDialogSafely(d);return 'closed';}return '';})()"
                ) { result ->
                    if (result != "\"closed\"") {
                        if (webView.canGoBack()) {
                            webView.goBack()
                        } else {
                            finish()
                        }
                    }
                }
            }
        })

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
        } else {
            webView.loadUrl("https://appassets.androidplatform.net/assets/index.html")
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    private fun launchFileChooser(includeCamera: Boolean) {
        val contentIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = if (pendingAcceptTypes.size == 1) pendingAcceptTypes[0] else "*/*"
            if (pendingAcceptTypes.size > 1) {
                putExtra(Intent.EXTRA_MIME_TYPES, pendingAcceptTypes)
            }
        }

        val initialIntents = mutableListOf<Intent>()
        if (includeCamera) {
            createCameraIntent()?.let { initialIntents.add(it) }
        }

        val chooser = Intent(Intent.ACTION_CHOOSER).apply {
            putExtra(Intent.EXTRA_INTENT, contentIntent)
            putExtra(Intent.EXTRA_TITLE, "Pilih Foto atau Ambil dari Kamera")
            if (initialIntents.isNotEmpty()) {
                putExtra(Intent.EXTRA_INITIAL_INTENTS, initialIntents.toTypedArray())
            }
        }

        try {
            fileChooserLauncher.launch(chooser)
        } catch (_: Exception) {
            cameraPhotoUri = null
            filePathCallback?.onReceiveValue(null)
            filePathCallback = null
        }
    }

    private fun createCameraIntent(): Intent? {
        return try {
            val dir = File(cacheDir, "camera").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val photoFile = File.createTempFile("HSE_${stamp}_", ".jpg", dir)
            val uri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                photoFile
            )
            cameraPhotoUri = uri
            Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, uri)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } catch (_: Exception) {
            cameraPhotoUri = null
            null
        }
    }

    private fun openExternalUri(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: Exception) {
            // No matching external app installed
        }
    }

    inner class AndroidBridge {
        @JavascriptInterface
        fun printPage(jobName: String?) {
            runOnUiThread {
                val printManager =
                    getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return@runOnUiThread
                val safeName = if (jobName.isNullOrBlank()) "Laporan_HSE_SHR" else jobName
                val adapter = webView.createPrintDocumentAdapter(safeName)
                printManager.print(safeName, adapter, PrintAttributes.Builder().build())
            }
        }
    }
}
