package com.madlauncher.ai.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.madlauncher.ai.AgentStore.aiMode
import com.madlauncher.ai.AiService
import com.madlauncher.ai.AiServices

/** MAD Tools → AI Assistant: online services as their own pages, and local agents. */
@Composable
fun AiAssistantPage(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(context.aiMode) }
    Column(modifier = modifier.fillMaxSize().keyboardAware()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AiSmallCorner)
                .background(AiColors.Card2)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf("online" to "Online services", "local" to "Local agents").forEach { (id, label) ->
                val on = mode == id
                Text(
                    label,
                    color = if (on) AiColors.Bg else AiColors.Fg,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(AiSmallCorner)
                        .background(if (on) AiColors.Fg else AiColors.Card2)
                        .clickableNoRipple {
                            mode = id
                            context.aiMode = id
                        }
                        .padding(vertical = 8.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (mode == "local") LocalAgentsRoot() else OnlineServices()
        }
    }
}

@Composable
internal fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.clickable(
        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
        indication = null,
        onClick = onClick,
    )

/** Holds per-page callbacks the WebChromeClient needs; the client itself is made once. */
private class WebHooks {
    var openFiles: ((ValueCallback<Array<Uri>>, WebChromeClient.FileChooserParams) -> Boolean)? = null
    var askPermission: ((PermissionRequest) -> Unit)? = null
    var onNav: ((String?, Boolean) -> Unit)? = null
    var onProgress: ((Int) -> Unit)? = null
}

@Composable
private fun OnlineServices() {
    val context = LocalContext.current
    var services by remember { mutableStateOf(AiServices.load(context)) }
    var selectedId by remember { mutableStateOf(AiServices.selected(context)?.takeIf { id -> services.any { it.id == id } } ?: services.firstOrNull()?.id) }
    var adding by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<AiService?>(null) }
    var canGoBack by remember { mutableStateOf(false) }
    var currentUrl by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableIntStateOf(100) }
    val views = remember { mutableMapOf<String, WebView>() }
    val hooks = remember { WebHooks() }

    var fileCallback by remember { mutableStateOf<ValueCallback<Array<Uri>>?>(null) }
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        fileCallback?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res.resultCode, res.data))
        fileCallback = null
    }
    var pendingPermission by remember { mutableStateOf<PermissionRequest?>(null) }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        pendingPermission?.let { req ->
            if (granted) req.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE)) else req.deny()
        }
        pendingPermission = null
    }
    hooks.openFiles = { cb, params ->
        fileCallback?.onReceiveValue(null)
        fileCallback = cb
        runCatching { fileLauncher.launch(params.createIntent()) }.isSuccess.also { ok ->
            if (!ok) {
                cb.onReceiveValue(null)
                fileCallback = null
            }
        }
    }
    hooks.askPermission = { req ->
        if (PermissionRequest.RESOURCE_AUDIO_CAPTURE in req.resources) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                req.grant(arrayOf(PermissionRequest.RESOURCE_AUDIO_CAPTURE))
            } else {
                pendingPermission?.deny()
                pendingPermission = req
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            req.deny()
        }
    }
    hooks.onNav = { url, back ->
        currentUrl = url
        canGoBack = back
    }
    hooks.onProgress = { progress = it }

    DisposableEffect(Unit) {
        onDispose {
            CookieManager.getInstance().flush()
            views.values.forEach { v ->
                (v.parent as? ViewGroup)?.removeView(v)
                v.destroy()
            }
            views.clear()
        }
    }

    val selected = services.firstOrNull { it.id == selectedId }
    val view = selected?.let { s -> views[s.id] }
    BackHandler(enabled = canGoBack && view != null) { view?.goBack() }

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            services.forEach { s ->
                AiChip(
                    s.name,
                    selected = s.id == selectedId,
                    onLongClick = { removing = s },
                ) {
                    selectedId = s.id
                    AiServices.select(context, s.id)
                    val v = views[s.id]
                    canGoBack = v?.canGoBack() == true
                    currentUrl = v?.url ?: s.url
                }
            }
            AiIconButton(Icons.Outlined.Add, "Add a service") { adding = true }
        }
        if (selected == null) {
            Spacer(Modifier.height(24.dp))
            Text("Add an AI site with +. Hold a name to remove it.", color = AiColors.Muted, fontSize = 15.sp)
            val hidden = AiServices.hiddenBuiltIns(context)
            if (hidden.isNotEmpty()) {
                AiSection("Removed")
                hidden.forEach { s ->
                    AiChip(s.name, selected = false, modifier = Modifier.padding(vertical = 2.dp)) {
                        AiServices.restore(context, s)
                        services = AiServices.load(context)
                        selectedId = s.id
                    }
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                AiIconButton(Icons.AutoMirrored.Outlined.ArrowBack, "Back", enabled = canGoBack) { view?.goBack() }
                AiIconButton(Icons.Outlined.Refresh, "Reload") { view?.reload() }
                Text(
                    (currentUrl ?: selected.url).removePrefix("https://").removePrefix("http://"),
                    color = AiColors.Muted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                )
                AiIconButton(Icons.AutoMirrored.Outlined.OpenInNew, "Open in browser") {
                    val url = view?.url ?: selected.url
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }.onFailure { Toast.makeText(context, "No browser found", Toast.LENGTH_SHORT).show() }
                }
            }
            if (progress in 0..99) {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = AiColors.Fg,
                    trackColor = AiColors.Card,
                )
            } else {
                Spacer(Modifier.height(2.dp))
            }
            androidx.compose.runtime.key(selected.id) {
                AndroidView(
                    factory = { ctx ->
                        val existing = views[selected.id]
                        val web = existing ?: serviceWebView(ctx, hooks).also { created ->
                            views[selected.id] = created
                            created.loadUrl(selected.url)
                        }
                        (web.parent as? ViewGroup)?.removeView(web)
                        web
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(AiSmallCorner),
                )
            }
        }
    }

    if (adding) AddServiceDialog(onDismiss = { adding = false }) { name, url ->
        val created = AiServices.add(context, name, url)
        services = AiServices.load(context)
        selectedId = created.id
        AiServices.select(context, created.id)
        adding = false
    }
    removing?.let { s ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("Remove ${s.name}?") },
            text = { Text(if (s.builtIn) "You can bring it back from the empty list later." else "Your login on that site stays in the page's cookies.") },
            confirmButton = {
                TextButton(onClick = {
                    AiServices.remove(context, s)
                    views.remove(s.id)?.let { v -> (v.parent as? ViewGroup)?.removeView(v); v.destroy() }
                    services = AiServices.load(context)
                    if (selectedId == s.id) selectedId = services.firstOrNull()?.id
                    removing = null
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun AddServiceDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    val context = LocalContext.current
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = AiColors.Card2,
        title = { Text("Add an AI site", color = AiColors.Fg) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("It opens as its own page. You sign in on the page; MAD never sees the password.", color = AiColors.Muted, fontSize = 13.sp)
                AiField(name, "Name") { name = it }
                AiField(url, "https://example.com") { url = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank() || url.isBlank()) {
                    Toast.makeText(context, "Add a name and an address", Toast.LENGTH_SHORT).show()
                } else {
                    onAdd(name, url)
                }
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@SuppressLint("SetJavaScriptEnabled")
private fun serviceWebView(context: Context, hooks: WebHooks): WebView = WebView(context).apply {
    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    setBackgroundColor(android.graphics.Color.BLACK)
    isFocusable = true
    isFocusableInTouchMode = true
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.databaseEnabled = true
    settings.mediaPlaybackRequiresUserGesture = false
    settings.allowFileAccess = false
    settings.useWideViewPort = true
    settings.loadWithOverviewMode = true
    settings.setSupportMultipleWindows(false)
    settings.javaScriptCanOpenWindowsAutomatically = true
    // Some sign-in pages refuse anything that says "wv"; present as the phone's Chrome.
    settings.userAgentString = settings.userAgentString.replace("; wv", "").replace(Regex("Version/\\d+\\.\\d+ "), "")
    CookieManager.getInstance().setAcceptCookie(true)
    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
    webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val scheme = request.url.scheme.orEmpty()
            if (scheme == "http" || scheme == "https" || scheme == "about" || scheme == "blob" || scheme == "data") return false
            // intent:, mailto:, market: and app links go to the phone.
            runCatching {
                val intent = if (scheme == "intent") Intent.parseUri(request.url.toString(), Intent.URI_INTENT_SCHEME) else Intent(Intent.ACTION_VIEW, request.url)
                intent.addCategory(Intent.CATEGORY_BROWSABLE).setComponent(null).setSelector(null)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                view.context.startActivity(intent)
            }
            return true
        }

        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
            hooks.onNav?.invoke(url, view.canGoBack())
        }

        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
            hooks.onNav?.invoke(url, view.canGoBack())
        }

        override fun onPageFinished(view: WebView, url: String?) {
            CookieManager.getInstance().flush()
            hooks.onNav?.invoke(url, view.canGoBack())
        }
    }
    webChromeClient = object : WebChromeClient() {
        override fun onShowFileChooser(view: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean =
            hooks.openFiles?.invoke(callback, params) ?: false

        override fun onPermissionRequest(request: PermissionRequest) {
            hooks.askPermission?.invoke(request) ?: request.deny()
        }

        override fun onProgressChanged(view: WebView, newProgress: Int) {
            hooks.onProgress?.invoke(newProgress)
        }
    }
    setDownloadListener { url, _, _, _, _ ->
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }
}
