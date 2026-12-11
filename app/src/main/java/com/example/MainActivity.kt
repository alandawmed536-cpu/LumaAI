package com.example

import android.annotation.SuppressLint
import android.app.Application
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.assets.HuggingFaceZipSync
import com.example.server.LocalZipWebServer
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.Luma8Theme
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaElectricBlue
import com.example.ui.theme.LumaGold
import com.example.ui.theme.LumaPanelDark
import com.example.ui.theme.LumaSlate
import com.example.ui.theme.TekoFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface LaunchUiState {
    data class Loading(
        val progress: Float,
        val stage: String,
        val detail: String
    ) : LaunchUiState

    data class Ready(
        val entryUrl: String,
        val extractedCount: Int
    ) : LaunchUiState

    data class Error(
        val message: String
    ) : LaunchUiState
}

class ZipLauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow<LaunchUiState>(
        LaunchUiState.Loading(0.02f, "Initializing...", "Preparing Hugging Face ZIP loader")
    )
    val uiState: StateFlow<LaunchUiState> = _uiState.asStateFlow()

    private var server: LocalZipWebServer? = null
    private var syncJob: Job? = null

    init {
        startSync(forceRedownload = false)
    }

    fun startSync(forceRedownload: Boolean) {
        syncJob?.cancel()
        syncJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                _uiState.value = LaunchUiState.Loading(
                    progress = 0.03f,
                    stage = "Connecting to Hugging Face...",
                    detail = "aland1/Luma8"
                )
                val result = HuggingFaceZipSync.syncAndUnpack(
                    context = getApplication(),
                    forceRedownload = forceRedownload
                ) { frac, stage, detail ->
                    _uiState.value = LaunchUiState.Loading(frac.coerceIn(0f, 1f), stage, detail)
                }

                val entryName = result.entryFileName
                if (entryName.isNullOrBlank()) {
                    _uiState.value = LaunchUiState.Error(
                        "ZIP archive (${result.extractedCount} files) unpacked, but no index.html entry file was found."
                    )
                    return@launch
                }

                server?.stop()
                val srv = LocalZipWebServer(
                    docRoot = result.docRootDir,
                    fallbackRoot = result.rootDir,
                    defaultEntryName = entryName
                )
                val port = srv.start()
                server = srv

                val url = "http://127.0.0.1:$port/$entryName"
                _uiState.value = LaunchUiState.Ready(
                    entryUrl = url,
                    extractedCount = result.extractedCount
                )
            } catch (t: Throwable) {
                _uiState.value = LaunchUiState.Error(
                    t.message ?: "Failed to download or unpack ZIP from Hugging Face (aland1/Luma8)."
                )
            }
        }
    }

    override fun onCleared() {
        syncJob?.cancel()
        server?.stop()
        server = null
        super.onCleared()
    }
}

class MainActivity : ComponentActivity() {
    private val launcherViewModel: ZipLauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureImmersiveMode()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            Luma8Theme {
                LumaZipGameRoot(viewModel = launcherViewModel)
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) configureImmersiveMode()
    }

    private fun configureImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }
}

@Composable
private fun LumaZipGameRoot(viewModel: ZipLauncherViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val s = state) {
        is LaunchUiState.Loading -> ZipLoadingScreen(s)
        is LaunchUiState.Ready -> FullscreenZipGameView(
            entryUrl = s.entryUrl,
            onCrashRecover = { viewModel.startSync(forceRedownload = false) }
        )
        is LaunchUiState.Error -> ZipErrorScreen(
            message = s.message,
            onRetry = { viewModel.startSync(forceRedownload = true) }
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun FullscreenZipGameView(
    entryUrl: String,
    onCrashRecover: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    BackHandler(enabled = webViewRef?.canGoBack() == true) {
        webViewRef?.goBack()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    webViewRef?.onResume()
                    webViewRef?.resumeTimers()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    webViewRef?.onPause()
                    webViewRef?.pauseTimers()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            webViewRef?.destroy()
            webViewRef = null
        }
    }

    AndroidView(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("game_webview"),
        factory = { ctx ->
            WebView(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(AndroidColor.BLACK)
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                isFocusable = true
                isFocusableInTouchMode = true

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    databaseEnabled = true
                    allowFileAccess = true
                    allowContentAccess = true
                    mediaPlaybackRequiresUserGesture = false
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    setSupportZoom(false)
                    builtInZoomControls = false
                    displayZoomControls = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    cacheMode = WebSettings.LOAD_DEFAULT
                }

                webChromeClient = object : WebChromeClient() {
                    override fun onPermissionRequest(request: PermissionRequest?) {
                        request?.grant(request.resources)
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean = false

                    override fun onRenderProcessGone(
                        view: WebView?,
                        detail: RenderProcessGoneDetail?
                    ): Boolean {
                        onCrashRecover()
                        return true
                    }
                }

                webViewRef = this
                loadUrl(entryUrl)
            }
        },
        update = { wv ->
            if (wv.url != entryUrl) {
                wv.loadUrl(entryUrl)
            }
        }
    )
}

@Composable
private fun ZipLoadingScreen(state: LaunchUiState.Loading) {
    val pct = (state.progress * 100f).roundToInt().coerceIn(0, 100)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF030712), Color(0xFF0B1426), Color(0xFF02040A))
                )
            )
            .safeDrawingPadding()
            .padding(24.dp)
            .testTag("zip_loading_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            color = LumaPanelDark,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "GTA · LUMA V",
                    color = LumaGold,
                    fontFamily = TekoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    lineHeight = 36.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.stage,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "$pct%",
                        color = LumaGold,
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .background(Color(0xFF0F172A), RoundedCornerShape(999.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(999.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(state.progress.coerceIn(0.02f, 1f))
                            .height(14.dp)
                            .background(
                                Brush.horizontalGradient(listOf(LumaElectricBlue, LumaCyan, LumaGold)),
                                RoundedCornerShape(999.dp)
                            )
                    )
                }

                if (state.detail.isNotBlank()) {
                    Text(
                        text = state.detail,
                        color = LumaSlate,
                        fontFamily = JetBrainsMonoFont,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ZipErrorScreen(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050A14))
            .safeDrawingPadding()
            .padding(24.dp)
            .testTag("zip_error_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            color = LumaPanelDark,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0x44EF4444))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "PACKAGE LOAD FAILED",
                    color = LumaGold,
                    fontFamily = TekoFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 30.sp
                )
                Text(
                    text = message,
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("retry_sync_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LumaGold,
                        contentColor = Color(0xFF0B1120)
                    ),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Retry download")
                    Spacer(modifier = Modifier.height(0.dp).padding(horizontal = 4.dp))
                    Text("RETRY DOWNLOAD", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
