package nursing.firstlive.app

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var offlineLayout: LinearLayout
    private val homeUrl = "https://nursing-first-live-nfl.vercel.app"

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Status bar color (Royal Navy Blue)
        window.statusBarColor = Color.parseColor("#0A192F")

        // Main Root Layout
        val rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(Color.WHITE)
        }

        // Top Loading Progress Bar
        progressBar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                10
            )
            max = 100
            visibility = View.GONE
        }
        rootLayout.addView(progressBar)

        // Native Offline Screen (Internet band hone par dikhegi)
        offlineLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 48, 48, 48)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            visibility = View.GONE
            setBackgroundColor(Color.parseColor("#F8FAFC"))
        }

        val offlineTitle = TextView(this).apply {
            text = "No Internet Connection"
            textSize = 20f
            setTextColor(Color.parseColor("#0A192F"))
            gravity = Gravity.CENTER
        }

        val offlineMsg = TextView(this).apply {
            text = "Please check your mobile data or Wi-Fi and try again."
            textSize = 14f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(0, 16, 0, 32)
        }

        val retryBtn = Button(this).apply {
            text = "Retry"
            setBackgroundColor(Color.parseColor("#0A192F"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                offlineLayout.visibility = View.GONE
                webView.visibility = View.VISIBLE
                webView.reload()
            }
        }

        offlineLayout.addView(offlineTitle)
        offlineLayout.addView(offlineMsg)
        offlineLayout.addView(retryBtn)
        rootLayout.addView(offlineLayout)

        // WebView Setup
        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            cacheMode = WebSettings.LOAD_DEFAULT
            useWideViewPort = true
            loadWithOverviewMode = true
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.progress = newProgress
                progressBar.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    if (url.contains("nursing-first-live-nfl.vercel.app")) {
                        return false
                    }
                    // External links (WhatsApp, Telegram, YouTube) bahar khulenge
                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    return true
                }
                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                offlineLayout.visibility = View.GONE
                webView.visibility = View.VISIBLE
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    webView.visibility = View.GONE
                    offlineLayout.visibility = View.VISIBLE
                }
            }
        }

        rootLayout.addView(webView)

        // Native Bottom Navigation Bar
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#0A192F"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setPadding(8, 12, 8, 12)
        }

        fun createNavButton(label: String, onClick: () -> Unit): Button {
            return Button(this).apply {
                text = label
                textSize = 12f
                isAllCaps = false
                setTextColor(Color.WHITE)
                setBackgroundColor(Color.TRANSPARENT)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { onClick() }
            }
        }

        bottomBar.addView(createNavButton("Home") {
            offlineLayout.visibility = View.GONE
            webView.visibility = View.VISIBLE
            webView.loadUrl(homeUrl)
        })

        bottomBar.addView(createNavButton("Refresh") {
            webView.reload()
        })

        bottomBar.addView(createNavButton("Share") {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "Nursing First Live (NFL)")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Free AIIMS NORCET, RRB & CHO CBT Mock Tests aur Nursing Notes ke liye Nursing First Live try karein: $homeUrl"
                )
            }
            startActivity(Intent.createChooser(shareIntent, "Share Nursing First Live"))
        })

        bottomBar.addView(createNavButton("About") {
            AlertDialog.Builder(this)
                .setTitle("Nursing First Live (NFL)")
                .setMessage("Version 1.1.0\n\nDedicated free exam preparation platform for AIIMS NORCET, RRB, PGIMER, ESIC & CHO Nursing Officer aspirants.\n\nDisclaimer: Independent educational platform, not affiliated with any government body.")
                .setPositiveButton("OK", null)
                .show()
        })

        rootLayout.addView(bottomBar)
        setContentView(rootLayout)

        webView.loadUrl(homeUrl)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            AlertDialog.Builder(this)
                .setTitle("Exit App")
                .setMessage("Kya aap Nursing First Live band karna chahte hain?")
                .setPositiveButton("Haan") { _, _ -> super.onBackPressed() }
                .setNegativeButton("Nahi", null)
                .show()
        }
    }
}
