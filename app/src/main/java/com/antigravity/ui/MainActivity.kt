package com.antigravity.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch

private val BgDark = Color(0xFF0B0F19)
private val SurfaceDark = Color(0xFF131A2A)
private val CardDark = Color(0xFF1B2438)
private val AccentBlue = Color(0xFF60A5FA)
private val AccentPurple = Color(0xFFA78BFA)

private val AntigravityColors = darkColorScheme(
    primary = AccentBlue,
    secondary = AccentPurple,
    background = BgDark,
    surface = SurfaceDark,
    surfaceVariant = CardDark,
    onPrimary = Color(0xFF050811),
    onBackground = Color(0xFFF1F5F9),
    onSurface = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF94A3B8)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = PrefsManager(this)
        setContent {
            MaterialTheme(colorScheme = AntigravityColors) {
                AntigravityApp(prefs)
            }
        }
    }
}

@Composable
fun AntigravityApp(prefs: PrefsManager) {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = BgDark,
        bottomBar = {
            NavigationBar(containerColor = SurfaceDark) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Default.Public, contentDescription = "Workspace") },
                    label = { Text("Workspace") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.SmartToy, contentDescription = "Free Agent") },
                    label = { Text("Free Agent") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                0 -> AntigravityWebScreen(prefs)
                1 -> AgentChatScreen(prefs, onOpenSettings = { selectedTab = 2 })
                2 -> SettingsScreen(prefs)
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AntigravityWebScreen(prefs: PrefsManager) {
    val context = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var isDesktopMode by remember { mutableStateOf(false) }
    var currentUrl by remember { mutableStateOf(prefs.webUrl) }

    BackHandler(enabled = webViewRef?.canGoBack() == true) {
        webViewRef?.goBack()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Compact Control Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceDark)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Antigravity",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = AccentBlue,
                modifier = Modifier.padding(start = 8.dp, end = 8.dp)
            )
            Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { webViewRef?.goBack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            IconButton(onClick = { webViewRef?.goForward() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Forward")
            }
            IconButton(onClick = { webViewRef?.reload() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Reload")
            }
            IconButton(onClick = {
                isDesktopMode = !isDesktopMode
                webViewRef?.let { wv ->
                    val baseUa = WebSettings.getDefaultUserAgent(context).replace("; wv", "")
                    wv.settings.userAgentString = if (isDesktopMode) {
                        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                    } else {
                        baseUa
                    }
                    wv.settings.useWideViewPort = isDesktopMode
                    wv.settings.loadWithOverviewMode = isDesktopMode
                    wv.reload()
                }
            }) {
                Icon(
                    Icons.Default.Computer,
                    contentDescription = "Desktop Mode",
                    tint = if (isDesktopMode) AccentPurple else LocalContentColor.current
                )
            }
            IconButton(onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(currentUrl))
                context.startActivity(intent)
            }) {
                Icon(Icons.Default.OpenInBrowser, contentDescription = "Open External")
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = AccentBlue
            )
        }

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            factory = { ctx ->
                WebView(ctx).apply {
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.databaseEnabled = true
                    settings.allowFileAccess = true
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    settings.userAgentString = WebSettings.getDefaultUserAgent(ctx).replace("; wv", "")

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val url = request?.url?.toString() ?: return false
                            currentUrl = url
                            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                                return try {
                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    true
                                } catch (_: Exception) {
                                    false
                                }
                            }
                            return false
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            if (url != null) currentUrl = url
                        }
                    }

                    loadUrl(prefs.webUrl)
                    webViewRef = this
                }
            }
        )
    }
}

@Composable
fun AgentChatScreen(prefs: PrefsManager, onOpenSettings: () -> Unit) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current

    var input by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var useBridge by remember { mutableStateOf(prefs.useLocalBridge) }
    var messages by remember {
        mutableStateOf(
            listOf(
                ChatMessage(
                    id = 1L,
                    isUser = false,
                    text = "Welcome to Antigravity Free UI.\n\n• Use Gemini Free API (add your free Google AI Studio key in Settings)\n• Or toggle Local Bridge to connect to Termux agy / SDK on 127.0.0.1:8080"
                )
            )
        )
    }

    fun sendMessage(promptText: String) {
        val trimmed = promptText.trim()
        if (trimmed.isEmpty() || isLoading) return

        val userMsg = ChatMessage(System.currentTimeMillis(), true, trimmed)
        val updated = messages + userMsg
        messages = updated
        input = ""
        isLoading = true

        scope.launch {
            listState.animateScrollToItem(updated.size - 1)
            val result = if (useBridge) {
                AgentClient.sendToLocalBridge(prefs.bridgeUrl, prefs.systemPrompt, trimmed)
            } else {
                AgentClient.sendToGemini(prefs.apiKey, prefs.modelName, prefs.systemPrompt, updated)
            }

            val replyText = result.fold(
                onSuccess = { it },
                onFailure = { "Error: ${it.message ?: "Unknown failure"}" }
            )
            messages = messages + ChatMessage(System.currentTimeMillis() + 1, false, replyText)
            isLoading = false
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceDark)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Antigravity Agent",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (useBridge) "Bridge: ${prefs.bridgeUrl}" else "Free API: ${prefs.modelName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FilterChip(
                selected = useBridge,
                onClick = {
                    useBridge = !useBridge
                    prefs.useLocalBridge = useBridge
                },
                label = { Text(if (useBridge) "Local" else "Gemini") }
            )

            IconButton(onClick = {
                messages = listOf(
                    ChatMessage(System.currentTimeMillis(), false, "Conversation cleared. Ready for your next task.")
                )
            }) {
                Icon(Icons.Default.Delete, contentDescription = "Clear Chat")
            }
        }

        if (!useBridge && prefs.apiKey.isBlank()) {
            Surface(
                color = CardDark,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, tint = AccentPurple)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Add a free Gemini API Key in Settings to start chatting.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onOpenSettings) {
                        Text("Settings")
                    }
                }
            }
        }

        // Chat History
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 310.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (msg.isUser) Color(0xFF1D4ED8) else CardDark)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFF8FAFC)
                        )
                        if (!msg.isUser) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = { clipboard.setText(AnnotatedString(msg.text)) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = "Copy",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Agent Commands
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("/plan ", "/code ", "/fix ", "/explain ").forEach { cmd ->
                AssistChip(
                    onClick = { input = cmd + input },
                    label = { Text(cmd.trim()) }
                )
            }
        }

        if (isLoading) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = AccentPurple
            )
        }

        // Input Box
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SurfaceDark)
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask Antigravity agent...") },
                modifier = Modifier.weight(1f),
                maxLines = 4,
                shape = RoundedCornerShape(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = { sendMessage(input) },
                enabled = input.isNotBlank() && !isLoading
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
            }
        }
    }
}

@Composable
fun SettingsScreen(prefs: PrefsManager) {
    val context = LocalContext.current
    var apiKey by remember { mutableStateOf(prefs.apiKey) }
    var showKey by remember { mutableStateOf(false) }
    var modelName by remember { mutableStateOf(prefs.modelName) }
    var webUrl by remember { mutableStateOf(prefs.webUrl) }
    var bridgeUrl by remember { mutableStateOf(prefs.bridgeUrl) }
    var systemPrompt by remember { mutableStateOf(prefs.systemPrompt) }
    var savedBanner by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Antigravity Configuration",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = AccentBlue
        )

        OutlinedTextField(
            value = apiKey,
            onValueChange = { apiKey = it; savedBanner = false },
            label = { Text("Free Gemini API Key (Google AI Studio)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showKey = !showKey }) {
                    Icon(
                        if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle Key"
                    )
                }
            }
        )

        OutlinedButton(
            onClick = {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/apikey"))
                context.startActivity(intent)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.OpenInBrowser, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Get Free API Key from Google AI Studio")
        }

        OutlinedTextField(
            value = modelName,
            onValueChange = { modelName = it; savedBanner = false },
            label = { Text("Model ID (e.g. gemini-2.5-flash)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = webUrl,
            onValueChange = { webUrl = it; savedBanner = false },
            label = { Text("Antigravity Web URL") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = bridgeUrl,
            onValueChange = { bridgeUrl = it; savedBanner = false },
            label = { Text("Local Termux Bridge URL") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )

        OutlinedTextField(
            value = systemPrompt,
            onValueChange = { systemPrompt = it; savedBanner = false },
            label = { Text("Agent System Instruction") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 5
        )

        Button(
            onClick = {
                prefs.apiKey = apiKey
                prefs.modelName = modelName
                prefs.webUrl = webUrl
                prefs.bridgeUrl = bridgeUrl
                prefs.systemPrompt = systemPrompt
                savedBanner = true
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Save Settings")
        }

        if (savedBanner) {
            Text(
                text = "Settings saved!",
                color = AccentPurple,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = CardDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Termux Local Bridge Tip", fontWeight = FontWeight.Bold, color = AccentBlue)
                Text(
                    text = "If you install the Google Antigravity SDK (pip install google-antigravity) in Termux and expose a simple HTTP POST endpoint on port 8080 returning JSON {\"response\": \"...\"}, toggle 'Local' in the Free Agent tab to drive it from this app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
