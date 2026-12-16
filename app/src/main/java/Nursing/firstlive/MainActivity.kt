package Nursing.firstlive

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.onesignal.OneSignal
import com.onesignal.debug.LogLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var offlineLayout: LinearLayout
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    private val appUrl = "https://nursing-first-live-nfl.vercel.app"
    private val oneSignalAppId = "7deb776a-5cd7-4350-bca9-fa1b0a151fe4"

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        filePathCallback?.onReceiveValue(uris)
        filePathCallback = null
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 1. Poore app mein screenshot & screen recording hamesha block
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        // 2. Test ya notes padhte waqt screen apne aap off nahi hogi
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // 3. OneSignal Push Notifications
        OneSignal.Debug.logLevel = LogLevel.VERBOSE
        OneSignal.initWithContext(this, oneSignalAppId)
        CoroutineScope(Dispatchers.Main).launch {
            OneSignal.Notifications.requestPermission(true)
        }

        val rootLayout = FrameLayout(this).apply {
            setBackgroundColor(Color.parseColor("#0B1E3F"))
        }

        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                8
            )
            max = 100
            visibility = View.GONE
        }

        // Offline Screen Layout ("Internet Connection Band Hai")
        offlineLayout = LinearLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#0B1E3F"))
            setPadding(48, 48, 48, 48)
            visibility = View.GONE

            val cardLayout = LinearLayout(this@MainActivity).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(56, 64, 56, 64)
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#13294B"))
                    cornerRadius = 36f
                    setStroke(2, Color.parseColor("#2A4B7C"))
                }
            }

            val titleText = TextView(this@MainActivity).apply {
                text = "Internet Connection Band Hai"
                setTextColor(Color.WHITE)
                textSize = 20f
                setTypeface(null, Typeface.BOLD)
                gravity = Gravity.CENTER
            }

            val subtitleText = TextView(this@MainActivity).apply {
                text = "Apna mobile data ya Wi-Fi check karein aur dobara koshish karein."
                setTextColor(Color.parseColor("#CBD5E1"))
                textSize = 14f
                gravity = Gravity.CENTER
                setPadding(0, 24, 0, 48)
            }

            val retryButton = Button(this@MainActivity).apply {
                text = "Retry / Dobara Koshish Karein"
                setTextColor(Color.WHITE)
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                isAllCaps = false
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#00A8FF"))
                    cornerRadius = 24f
                }
                setOnClickListener {
                    offlineLayout.visibility = View.GONE
                    webView.visibility = View.VISIBLE
                    val currentUrl = webView.url
                    if (currentUrl.isNullOrEmpty() || currentUrl == "about:blank") {
                        webView.loadUrl(appUrl)
                    } else {
                        webView.reload()
                    }
                }
            }

            cardLayout.addView(titleText)
            cardLayout.addView(subtitleText)
            cardLayout.addView(retryButton)
            addView(cardLayout)
        }

        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            overScrollMode = View.OVER_SCROLL_NEVER
            isHorizontalScrollBarEnabled = false

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = true
                allowContentAccess = true
                loadsImagesAutomatically = true
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                setSupportMultipleWindows(false)
                userAgentString = "$userAgentString NFLAndroidApp"
            }

            addJavascriptInterface(NFLAppBridge(), "AndroidApp")
            addJavascriptInterface(NFLAppBridge(), "NFLApp")

            webViewClient = object : WebViewClient() {

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val url = request?.url?.toString() ?: return false

                    // Intent URLs handle karein
                    if (url.startsWith("intent://")) {
                        try {
                            val intent = Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                            if (intent.resolveActivity(packageManager) != null) {
                                startActivity(intent)
                            } else {
                                val fallbackUrl = intent.getStringExtra("browser_fallback_url")
                                if (!fallbackUrl.isNullOrEmpty()) {
                                    view?.loadUrl(fallbackUrl)
                                }
                            }
                        } catch (e: Exception) {
                            Toast.makeText(this@MainActivity, "Link open nahi ho paya", Toast.LENGTH_SHORT).show()
                        }
                        return true
                    }

                    // WhatsApp, Telegram, Call, Email, Play Store, YouTube, Instagram ko bahar app mein kholein
                    val isExternalLink = url.startsWith("whatsapp://") ||
                            url.startsWith("https://wa.me/") ||
                            url.startsWith("https://api.whatsapp.com/") ||
                            url.startsWith("tg://") ||
                            url.startsWith("https://t.me/") ||
                            url.startsWith("tel:") ||
                            url.startsWith("mailto:") ||
                            url.startsWith("market://") ||
                            url.contains("play.google.com") ||
                            url.contains("youtube.com") ||
                            url.contains("youtu.be") ||
                            url.contains("instagram.com")

                    if (isExternalLink) {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            startActivity(intent)
                        } catch (e: ActivityNotFoundException) {
                            Toast.makeText(
                                this@MainActivity,
                                "Yeh app phone mein install nahi hai",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        return true
                    }

                    return false
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (isNetworkAvailable(this@MainActivity)) {
                        offlineLayout.visibility = View.GONE
                        webView.visibility = View.VISIBLE
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    // Sirf main page aur asli internet error par hi offline screen dikhayein
                    if (request?.isForMainFrame == true &&
                        error?.errorCode != ERROR_UNSUPPORTED_SCHEME &&
                        error?.errorCode != ERROR_FAILED_SSL_HANDSHAKE &&
                        !isNetworkAvailable(this@MainActivity)
                    ) {
                        webView.visibility = View.GONE
                        offlineLayout.visibility = View.VISIBLE
                    }
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    if (newProgress < 100) {
                        progressBar.visibility = View.VISIBLE
                        progressBar.progress = newProgress
                    } else {
                        progressBar.visibility = View.GONE
                    }
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?
                ): Boolean {
                    this@MainActivity.filePathCallback?.onReceiveValue(null)
                    this@MainActivity.filePathCallback = filePathCallback
                    return try {
                        val intent = fileChooserParams?.createIntent()
                        if (intent != null) {
                            fileChooserLauncher.launch(intent)
                            true
                        } else {
                            false
                        }
                    } catch (e: Exception) {
                        this@MainActivity.filePathCallback = null
                        false
                    }
                }
            }

            setDownloadListener { url, _, _, _, _ ->
                try {
                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(this@MainActivity, "Download start nahi ho paya", Toast.LENGTH_SHORT).show()
                }
            }
        }

        rootLayout.addView(webView)
        rootLayout.addView(offlineLayout)
        rootLayout.addView(progressBar)
        setContentView(rootLayout)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                } else {
                    finish()
                }
            }
        })

        if (isNetworkAvailable(this)) {
            webView.loadUrl(appUrl)
        } else {
            webView.visibility = View.GONE
            offlineLayout.visibility = View.VISIBLE
        }
    }

    private fun isNetworkAvailable(context: Context): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    inner class NFLAppBridge {
        @JavascriptInterface
        fun isApp(): Boolean = true

        @JavascriptInterface
        fun getPlatform(): String = "android"
    }
}
