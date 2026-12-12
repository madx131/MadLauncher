package com.madlauncher.ai.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.ai.AgentRunner
import com.madlauncher.ai.AgentStore
import com.madlauncher.ai.AgentTool
import com.madlauncher.R
import androidx.compose.ui.res.stringResource
import com.madlauncher.ai.AccessChoice
import com.madlauncher.ai.AccessNote
import com.madlauncher.ai.AccessWhy
import com.madlauncher.ai.AccessHandler
import com.madlauncher.ai.AgentTemplate
import com.madlauncher.ai.AgentTemplates
import com.madlauncher.ai.AgentTools
import com.madlauncher.ai.AiPermissions
import com.madlauncher.ai.PermissionGrants
import com.madlauncher.ai.Scope
import com.madlauncher.ai.ScopeState
import com.madlauncher.ai.Scopes
import com.madlauncher.ai.ChatMessage
import com.madlauncher.ai.ChatStore
import com.madlauncher.ai.EngineState
import com.madlauncher.ai.HfFile
import com.madlauncher.ai.HfRepo
import com.madlauncher.ai.HuggingFace
import com.madlauncher.ai.LocalAgent
import com.madlauncher.ai.LocalLlm
import com.madlauncher.ai.LocalModel
import com.madlauncher.ai.ModelFit
import com.madlauncher.ai.ModelStore
import com.madlauncher.ai.PhoneTools
import com.madlauncher.ai.SecureStore
import com.madlauncher.ai.Skill
import com.madlauncher.ai.Skills
import com.madlauncher.ai.ToolCall
import com.madlauncher.ai.ToolProtocol
import com.madlauncher.ai.formatBytes
import com.madlauncher.platform.MadOsRuntime
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private sealed interface LocalScreen {
    data object List : LocalScreen
    data class Chat(val agentId: String) : LocalScreen
    data class AgentSettings(val agentId: String) : LocalScreen
    data object Models : LocalScreen
    data object SkillsList : LocalScreen
    data class SkillEdit(val skillId: String?) : LocalScreen
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
internal fun LocalAgentsRoot() {
    val stack = remember { mutableStateListOf<LocalScreen>(LocalScreen.List) }
    val screen = stack.last()
    fun go(next: LocalScreen) { stack.add(next) }
    fun back() { if (stack.size > 1) stack.removeAt(stack.lastIndex) }
    BackHandler(enabled = stack.size > 1) { back() }
    when (screen) {
        LocalScreen.List -> AgentList(onOpen = { go(LocalScreen.Chat(it)) }, onSettings = { go(LocalScreen.AgentSettings(it)) }, onModels = { go(LocalScreen.Models) }, onSkills = { go(LocalScreen.SkillsList) })
        is LocalScreen.Chat -> AgentChat(screen.agentId, onBack = ::back, onSettings = { go(LocalScreen.AgentSettings(screen.agentId)) })
        is LocalScreen.AgentSettings -> AgentSettingsScreen(screen.agentId, onBack = ::back, onModels = { go(LocalScreen.Models) }, onSkills = { go(LocalScreen.SkillsList) })
        LocalScreen.Models -> ModelsScreen(onBack = ::back)
        LocalScreen.SkillsList -> SkillsScreen(onBack = ::back, onEdit = { go(LocalScreen.SkillEdit(it)) })
        is LocalScreen.SkillEdit -> SkillEditScreen(screen.skillId, onBack = ::back)
    }
}

@Composable
private fun TopBar(title: String, onBack: (() -> Unit)?, actions: @Composable () -> Unit = {}) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
        if (onBack != null) AiIconButton(Icons.AutoMirrored.Outlined.ArrowBack, "Back", onClick = onBack)
        Text(title, color = AiColors.Fg, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 4.dp))
        actions()
    }
}

// ------------------------------------------------------------------ Agent list

@Composable
private fun AgentList(onOpen: (String) -> Unit, onSettings: (String) -> Unit, onModels: () -> Unit, onSkills: () -> Unit) {
    val context = LocalContext.current
    val version by ModelStore.version.collectAsState()
    val agents = remember { mutableStateListOf<LocalAgent>().apply { addAll(AgentStore.load(context)) } }
    val models = remember(version) { ModelStore.list(context) }
    var picking by remember { mutableStateOf(false) }
    fun create(template: AgentTemplate) {
        val same = agents.count { it.options["template"] == template.id }
        val created = LocalAgent(
            id = UUID.randomUUID().toString(),
            name = templateName(context, template).let { if (same == 0) it else context.getString(R.string.ai_perm_numbered_name, it, same + 1) },
            avatar = template.avatar,
            systemPrompt = template.prompt,
            modelId = models.firstOrNull()?.id,
            options = mapOf("template" to template.id),
        )
        AgentStore.upsert(context, created)
        agents.add(created)
        picking = false
        // A new agent holds no scopes. Templates only suggest some; the chat asks for each one.
        if (template.suggested.isEmpty()) onSettings(created.id) else onOpen(created.id)
    }
    if (picking) {
        AlertDialog(
            onDismissRequest = { picking = false },
            containerColor = AiColors.Card2,
            title = { Text(stringResource(R.string.ai_perm_new_agent), color = AiColors.Fg) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.ai_perm_template_intro), color = AiColors.Muted, fontSize = 13.sp)
                    AgentTemplates.all.forEach { t ->
                        AiCard(onClick = { create(t) }) {
                            Text(t.avatar + "  " + stringResource(templateTitleRes(t.id)), color = AiColors.Fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                stringResource(templateSummaryRes(t.id)) + if (t.suggested.isEmpty()) "" else " " + stringResource(R.string.ai_perm_template_asks, t.suggested.map { scopeTitle(it) }.joinToString(", ")),
                                color = AiColors.Muted,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { picking = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Run AI on this phone. Download a model, then make agents with their own prompt, skills and tools.",
            color = AiColors.Muted,
            fontSize = 14.sp,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AiButton(stringResource(R.string.ai_perm_new_agent)) { picking = true }
            AiButton("Models (${models.size})", primary = false, onClick = onModels)
            AiButton("Skills", primary = false, onClick = onSkills)
        }
        if (models.isEmpty()) {
            AiCard(onClick = onModels) {
                Text("No model yet", color = AiColors.Fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("Get one from Hugging Face. Qwen2.5 0.5B or 1.5B (Q4) is a good first pick.", color = AiColors.Muted, fontSize = 13.sp)
            }
        }
        agents.forEach { agent ->
            val model = models.firstOrNull { it.id == agent.modelId }
            AiCard(onClick = { onOpen(agent.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AiAvatar(agent.avatar, agent.color)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(agent.name, color = AiColors.Fg, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            (model?.displayName ?: "No model picked") + capsLine(context, agent),
                            color = AiColors.Muted,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    AiIconButton(Icons.Outlined.Settings, "Agent settings") { onSettings(agent.id) }
                }
            }
        }
    }
}

private fun capsLine(context: Context, agent: LocalAgent): String {
    val allowed = AiPermissions.grants(context, agent.id).allowed()
    val names = Scopes.all.filter { it.id in allowed }.map { context.getString(scopeTitleRes(it.id)) }
    return if (names.isEmpty()) " · " + context.getString(R.string.ai_perm_no_access) else " · " + names.joinToString(", ")
}

// ------------------------------------------------------------------ Chat

private class PendingConfirm(val tool: AgentTool, val call: ToolCall, val answer: CompletableDeferred<Boolean>)

/** A request card waiting in the chat: "<agent> wants access to <scope>: <why>". */
private class PendingAccess(
    val agent: LocalAgent,
    val scope: Scope,
    val why: String,
    val allowOnce: Boolean,
    val answer: CompletableDeferred<AccessChoice>,
)

/** Asks Android for runtime permissions and waits for the answer. */
@Composable
private fun rememberAndroidPermissionAsker(): suspend (List<String>) -> Boolean {
    var pending by remember { mutableStateOf<CompletableDeferred<Boolean>?>(null) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        pending?.complete(res.isNotEmpty() && res.values.all { it })
        pending = null
    }
    return remember {
        val ask: suspend (List<String>) -> Boolean = { perms ->
            val d = CompletableDeferred<Boolean>()
            pending = d
            launcher.launch(perms.toTypedArray())
            d.await()
        }
        ask
    }
}

@Composable
private fun AgentChat(agentId: String, onBack: () -> Unit, onSettings: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var agent by remember { mutableStateOf(AgentStore.get(context, agentId)) }
    val messages = remember { mutableStateListOf<ChatMessage>().apply { addAll(ChatStore.load(context, agentId)) } }
    var input by remember { mutableStateOf("") }
    var partial by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var job by remember { mutableStateOf<Job?>(null) }
    var confirm by remember { mutableStateOf<PendingConfirm?>(null) }
    var access by remember { mutableStateOf<PendingAccess?>(null) }
    var clearAsk by remember { mutableStateOf(false) }
    val askAndroid = rememberAndroidPermissionAsker()
    val handler = remember {
        object : AccessHandler {
            override suspend fun request(agent: LocalAgent, scope: Scope, why: String): AccessChoice {
                val p = PendingAccess(agent, scope, why, allowOnce = true, answer = CompletableDeferred())
                access = p
                return try { p.answer.await() } finally { access = null }
            }
            override suspend fun ensureAndroid(permissions: List<String>) = askAndroid(permissions)
        }
    }
    val engine by LocalLlm.state.collectAsState()
    val listState = rememberLazyListState()
    val a = agent ?: run {
        Text("This agent was deleted.", color = AiColors.Muted)
        return
    }
    val model = remember(a.modelId) { ModelStore.find(context, a.modelId) }

    DisposableEffect(agentId) {
        onDispose {
            LocalLlm.stop()
            LocalLlm.unloadLater()
        }
    }
    // A template only suggests scopes. Each one is shown as a request the first time the chat opens.
    LaunchedEffect(agentId) {
        val current = agent ?: return@LaunchedEffect
        val tpl = AgentTemplates.byId(current.options["template"])
        if (tpl == null || current.options["setup"] == "done") return@LaunchedEffect
        val store = AiPermissions.store(context)
        for (sid in tpl.suggested) {
            val scope = Scopes.byId[sid] ?: continue
            if (store.load(current.id).state(sid) != ScopeState.ASK) continue
            val p = PendingAccess(current, scope, AccessWhy.scope(scope.id), allowOnce = false, answer = CompletableDeferred())
            access = p
            val choice = try { p.answer.await() } finally { access = null }
            when (choice) {
                AccessChoice.ALWAYS -> {
                    store.set(current.id, sid, ScopeState.ALLOWED)
                    val need = AiPermissions.missingAndroid(context, sid)
                    if (need.isNotEmpty()) askAndroid(need)
                    messages += ChatMessage("access", AccessNote.encode(AccessNote.ALWAYS, sid, current.name), tool = sid)
                }
                AccessChoice.DENY -> {
                    store.set(current.id, sid, ScopeState.NOT_ALLOWED)
                    messages += ChatMessage("access", AccessNote.encode(AccessNote.DENY, sid, current.name), tool = sid)
                }
                else -> {}
            }
            ChatStore.save(context, agentId, messages)
        }
        val done = current.copy(options = current.options + ("setup" to "done"))
        AgentStore.upsert(context, done)
        agent = done
    }
    LaunchedEffect(messages.size, partial.length, access) {
        val count = messages.size + (if (busy) 1 else 0) + (if (access != null) 1 else 0)
        if (count > 0) listState.scrollToItem(count - 1)
    }

    fun send() {
        val text = input.trim()
        if (text.isEmpty() || busy) return
        input = ""
        messages += ChatMessage("user", text)
        ChatStore.save(context, agentId, messages)
        busy = true
        partial = ""
        val runner = AgentRunner(context, a, context.findActivity())
        job = scope.launch {
            val result = runner.reply(
                history = messages.toList(),
                confirm = { tool, call ->
                    val pending = PendingConfirm(tool, call, CompletableDeferred())
                    confirm = pending
                    pending.answer.await()
                },
                access = handler,
                events = object : AgentRunner.Events {
                    override fun onPartial(text: String) { partial = text }
                    override fun onMessage(message: ChatMessage) {
                        partial = ""
                        messages += message
                        ChatStore.save(context, agentId, messages)
                    }
                },
            )
            result.onFailure { e ->
                messages += ChatMessage("assistant", e.message ?: "Something went wrong", error = true)
                ChatStore.save(context, agentId, messages)
            }
            partial = ""
            busy = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            AiIconButton(Icons.AutoMirrored.Outlined.ArrowBack, "Back", onClick = onBack)
            AiAvatar(a.avatar, a.color, size = 34)
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(a.name, color = AiColors.Fg, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                val status = when (val e = engine) {
                    is EngineState.Loading -> "Loading ${e.model}…"
                    is EngineState.Failed -> e.message
                    else -> model?.displayName ?: "No model"
                }
                Text(status, color = if (engine is EngineState.Failed) AiColors.Bad else AiColors.Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            AiIconButton(Icons.Outlined.DeleteOutline, "Clear chat", enabled = !busy && messages.isNotEmpty()) { clearAsk = true }
            AiIconButton(Icons.Outlined.Settings, "Agent settings", enabled = !busy, onClick = onSettings)
        }
        if (engine is EngineState.Loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(2.dp), color = AiColors.Fg, trackColor = AiColors.Card)
        }
        if (model == null) {
            AiCard(onClick = onSettings) {
                Text("Pick a model for ${a.name}", color = AiColors.Fg, fontWeight = FontWeight.SemiBold)
                Text("Open settings and choose a downloaded model.", color = AiColors.Muted, fontSize = 13.sp)
            }
        }
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (messages.isEmpty() && !busy) {
                item {
                    Text(
                        "Say hi to ${a.name}. Everything stays on this phone" + if (Scopes.INTERNET in AiPermissions.grants(context, a.id).allowed()) ", unless it searches the web." else ".",
                        color = AiColors.Muted,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
            }
            itemsIndexed(messages) { _, m -> MessageRow(m) }
            if (access != null) {
                item { access?.let { p -> AccessCard(p) } }
            }
            if (busy) {
                item {
                    val showing = when {
                        partial.isEmpty() -> "…"
                        ToolProtocol.looksLikeCall(partial) -> "Working…"
                        else -> partial
                    }
                    Bubble(showing, mine = false)
                }
            }
        }
        Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp)) {
            AiField(input, "Message ${a.name}", modifier = Modifier.weight(1f), singleLine = false) { input = it }
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (busy || input.isNotBlank()) AiColors.Fg else AiColors.Card)
                    .clickable(enabled = busy || (input.isNotBlank() && model != null)) {
                        if (busy) {
                            LocalLlm.stop()
                            confirm?.answer?.complete(false)
                            access?.answer?.complete(AccessChoice.SKIP)
                        } else {
                            send()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (busy) Icons.Outlined.Stop else Icons.AutoMirrored.Outlined.Send,
                    contentDescription = if (busy) "Stop" else "Send",
                    tint = if (busy || input.isNotBlank()) AiColors.Bg else AiColors.Muted,
                )
            }
        }
    }

    confirm?.let { p ->
        AlertDialog(
            onDismissRequest = {},
            containerColor = AiColors.Card2,
            title = { Text("${a.name} wants to", color = AiColors.Fg) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(p.tool.describe(p.call.args), color = AiColors.Fg, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text("Tool: ${p.tool.name}", color = AiColors.Muted, fontSize = 12.sp)
                    TextButton(onClick = {
                        val updated = a.copy(autoApprove = true)
                        AgentStore.upsert(context, updated)
                        agent = updated
                        confirm = null
                        p.answer.complete(true)
                    }) { Text("Always allow for this agent") }
                }
            },
            confirmButton = { TextButton(onClick = { confirm = null; p.answer.complete(true) }) { Text("Allow") } },
            dismissButton = { TextButton(onClick = { confirm = null; p.answer.complete(false) }) { Text("Don't") } },
        )
    }
    if (clearAsk) {
        AlertDialog(
            onDismissRequest = { clearAsk = false },
            title = { Text("Clear this chat?") },
            confirmButton = {
                TextButton(onClick = {
                    messages.clear()
                    ChatStore.clear(context, agentId)
                    clearAsk = false
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { clearAsk = false }) { Text("Cancel") } },
        )
    }
}

/** "<Agent> wants access to <Scope>: <why>" with Allow once / Always for this agent / Deny. */
@Composable
private fun AccessCard(p: PendingAccess) {
    AiCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = AiColors.Warn, modifier = Modifier.size(18.dp))
            Text(
                stringResource(R.string.ai_perm_wants_access, p.agent.name, scopeTitle(p.scope.id)),
                color = AiColors.Fg,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        Text(accessWhyText(p.scope, p.why), color = AiColors.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (p.allowOnce) AiButton(stringResource(R.string.ai_perm_allow_once), primary = false) { p.answer.complete(AccessChoice.ONCE) }
            AiButton(stringResource(R.string.ai_perm_always)) { p.answer.complete(AccessChoice.ALWAYS) }
            if (p.allowOnce) {
                AiButton(stringResource(R.string.ai_perm_deny), primary = false) { p.answer.complete(AccessChoice.DENY) }
            } else {
                AiButton(stringResource(R.string.ai_perm_not_now), primary = false) { p.answer.complete(AccessChoice.SKIP) }
                AiButton(stringResource(R.string.ai_perm_deny), primary = false) { p.answer.complete(AccessChoice.DENY) }
            }
        }
    }
}

@Composable
private fun MessageRow(m: ChatMessage) {
    when {
        m.role == "user" -> Bubble(m.text, mine = true)
        m.role == "assistant" && m.tool != null -> {
            val before = ToolProtocol.parse(m.text, setOf(m.tool))?.before.orEmpty()
            if (before.isNotBlank()) Bubble(before, mine = false)
            ToolLine("Using ${m.tool}", null)
        }
        m.role == "tool" -> ToolLine(m.tool ?: "tool", m.text)
        m.role == "access" -> ToolLine(accessNoteText(m.text), null, Icons.Outlined.Lock)
        m.error -> Bubble(m.text, mine = false, error = true)
        else -> Bubble(m.text, mine = false)
    }
}

@Composable
private fun Bubble(text: String, mine: Boolean, error: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
        SelectionContainer {
            Text(
                text,
                color = if (error) AiColors.Bad else AiColors.Fg,
                fontSize = 16.sp,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .clip(AiCorner)
                    .background(if (mine) AiColors.Accent else AiColors.Card)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun ToolLine(title: String, detail: String?, icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.Build) {
    var open by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AiSmallCorner)
            .border(1.dp, AiColors.Card, AiSmallCorner)
            .clickable(enabled = detail != null) { open = !open }
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = AiColors.Muted, modifier = Modifier.size(16.dp))
            Text(
                if (detail == null) title else "Result from $title",
                color = AiColors.Muted,
                fontSize = 13.sp,
                modifier = Modifier.padding(start = 6.dp),
            )
        }
        if (detail != null) {
            Text(
                detail,
                color = AiColors.Muted,
                fontSize = 12.sp,
                maxLines = if (open) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ------------------------------------------------------------------ Agent settings

private val avatars = listOf("🤖", "🧠", "🦊", "🐙", "🧙", "👩‍💻", "📚", "🛠️", "⚡", "🌙", "🎧", "🍳")
private val colors = listOf(0xFF5E5CE6, 0xFF0A84FF, 0xFF30D158, 0xFFFF9F0A, 0xFFFF453A, 0xFFBF5AF2, 0xFF64D2FF, 0xFF8E8E93)
private val contextSizes = listOf(1024, 2048, 4096, 8192, 16384, 32768)

@Composable
private fun AgentSettingsScreen(agentId: String, onBack: () -> Unit, onModels: () -> Unit, onSkills: () -> Unit) {
    val context = LocalContext.current
    var agent by remember { mutableStateOf(AgentStore.get(context, agentId)) }
    var deleting by remember { mutableStateOf(false) }
    val version by ModelStore.version.collectAsState()
    val models = remember(version) { ModelStore.list(context) }
    val skills = remember { Skills.list(context) }
    val a = agent ?: run { onBack(); return }
    fun update(next: LocalAgent) {
        agent = next
        AgentStore.upsert(context, next)
    }
    var grants by remember(agentId) { mutableStateOf(AiPermissions.grants(context, agentId)) }
    val cs = rememberCoroutineScope()
    val askAndroid = rememberAndroidPermissionAsker()
    fun setScope(s: Scope, next: ScopeState) {
        grants = AiPermissions.store(context).set(agentId, s.id, next)
        if (next == ScopeState.ALLOWED) {
            // MAD itself may still lack the Android permission: ask right after the user allows.
            val need = AiPermissions.missingAndroid(context, s.id)
            if (need.isNotEmpty()) cs.launch { askAndroid(need) }
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar("${a.name} settings", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AiSection("Name and look")
            AiField(a.name, "Name") { update(a.copy(name = it)) }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                avatars.forEach { e ->
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (e == a.avatar) Color(a.color) else AiColors.Card)
                            .clickable { update(a.copy(avatar = e)) },
                        contentAlignment = Alignment.Center,
                    ) { Text(e, fontSize = 20.sp) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                colors.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(c))
                            .then(if (c == a.color) Modifier.border(2.dp, AiColors.Fg, CircleShape) else Modifier)
                            .clickable { update(a.copy(color = c)) },
                    )
                }
            }

            AiSection("Model")
            ModelPicker(models, a.modelId, onPick = { update(a.copy(modelId = it)) }, onModels = onModels)

            AiSection("System prompt")
            AiField(a.systemPrompt, "How this agent should behave", singleLine = false, minHeight = 110) { update(a.copy(systemPrompt = it)) }

            AiSection("Generation")
            var temp by remember(a.id) { mutableStateOf(a.temperature) }
            AiSlider("Temperature", temp, 0f..2f, 39, { String.format(java.util.Locale.US, "%.2f", it) }, { temp = it }) { update(a.copy(temperature = temp)) }
            var topP by remember(a.id) { mutableStateOf(a.topP) }
            AiSlider("Top-p", topP, 0.05f..1f, 18, { String.format(java.util.Locale.US, "%.2f", it) }, { topP = it }) { update(a.copy(topP = topP)) }
            var topK by remember(a.id) { mutableStateOf(a.topK.toFloat()) }
            AiSlider("Top-k (0 = off)", topK, 0f..100f, 19, { it.toInt().toString() }, { topK = it }) { update(a.copy(topK = topK.toInt())) }
            var rep by remember(a.id) { mutableStateOf(a.repeatPenalty) }
            AiSlider("Repeat penalty", rep, 1f..1.5f, 9, { String.format(java.util.Locale.US, "%.2f", it) }, { rep = it }) { update(a.copy(repeatPenalty = rep)) }
            var maxTok by remember(a.id) { mutableStateOf(a.maxTokens.toFloat()) }
            AiSlider("Max reply tokens", maxTok, 64f..4096f, 62, { it.toInt().toString() }, { maxTok = it }) { update(a.copy(maxTokens = maxTok.toInt())) }
            Text("Context length (memory the chat can use)", color = AiColors.Fg, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                contextSizes.forEach { n ->
                    AiChip(if (n >= 1024) "${n / 1024}K" else n.toString(), selected = n == a.contextLength) { update(a.copy(contextLength = n)) }
                }
            }

            AiSection(stringResource(R.string.ai_perm_section))
            Text(
                stringResource(R.string.ai_perm_help, a.name),
                color = AiColors.Muted,
                fontSize = 12.sp,
            )
            Scopes.all.forEach { s ->
                val state = grants.state(s.id)
                val scopeTools = AgentTools.all.filter { s.id in it.scopes }
                PermissionRow(s, state, scopeTools.map { it.name.replace('_', ' ') }) { next -> setScope(s, next) }
                if (state == ScopeState.ALLOWED) {
                    if (s.id == Scopes.SKILLS) {
                        if (skills.isEmpty()) {
                            Text("No skills yet.", color = AiColors.Muted, fontSize = 13.sp, modifier = Modifier.padding(start = 12.dp))
                        }
                        skills.forEach { sk ->
                            CheckRow(sk.name, sk.description, sk.id in a.skills) { checked ->
                                update(a.copy(skills = if (checked) a.skills + sk.id else a.skills - sk.id))
                            }
                        }
                        AiButton("Manage skills", primary = false, modifier = Modifier.padding(start = 12.dp), onClick = onSkills)
                    } else {
                        scopeTools.forEach { t ->
                            ToolToggle(t, enabled = t.name !in a.disabledTools) { enabled ->
                                update(a.copy(disabledTools = if (enabled) a.disabledTools - t.name else a.disabledTools + t.name))
                            }
                        }
                    }
                    PhoneHints(a, s.id)
                }
            }
            AiButton(stringResource(R.string.ai_perm_reset), primary = false, modifier = Modifier.padding(top = 4.dp)) {
                AiPermissions.store(context).reset(a.id)
                grants = PermissionGrants()
                Toast.makeText(context, context.getString(R.string.ai_perm_reset_toast, a.name), Toast.LENGTH_SHORT).show()
            }
            AiSwitchRow(
                "Auto-approve actions",
                "Run phone actions without asking first. Reading things never asks.",
                a.autoApprove,
            ) { update(a.copy(autoApprove = it)) }
            var steps by remember(a.id) { mutableStateOf(a.maxToolSteps.toFloat()) }
            AiSlider("Tool steps per message", steps, 1f..8f, 6, { it.toInt().toString() }, { steps = it }) { update(a.copy(maxToolSteps = steps.toInt())) }

            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiButton("Clear chat", primary = false) {
                    ChatStore.clear(context, a.id)
                    Toast.makeText(context, "Chat cleared", Toast.LENGTH_SHORT).show()
                }
                AiButton("Delete agent", primary = false) { deleting = true }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("Delete ${a.name}?") },
            text = { Text("Its chat goes too. Models and skills stay.") },
            confirmButton = {
                TextButton(onClick = {
                    AgentStore.delete(context, a.id)
                    deleting = false
                    onBack()
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun ModelPicker(models: List<LocalModel>, selected: String?, onPick: (String) -> Unit, onModels: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    val current = models.firstOrNull { it.id == selected }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AiSmallCorner)
                .background(AiColors.Card)
                .clickable { open = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(current?.displayName ?: "Choose a model", color = AiColors.Fg, fontSize = 16.sp)
                if (current != null) Text(formatBytes(current.size) + if (current.repo.isNotBlank()) " · " + current.repo else "", color = AiColors.Muted, fontSize = 12.sp)
            }
            Text("▾", color = AiColors.Fg)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = AiColors.Card) {
            models.forEach { m ->
                DropdownMenuItem(
                    text = { Text("${m.displayName}  (${formatBytes(m.size)})", color = if (m.id == selected) AiColors.Fg else AiColors.Muted) },
                    onClick = { onPick(m.id); open = false },
                )
            }
            DropdownMenuItem(text = { Text("Get models…", color = AiColors.Accent) }, onClick = { open = false; onModels() })
        }
    }
}

/** One scope: its name, what it unlocks, and a Not allowed / Ask / Allowed choice. */
@Composable
private fun PermissionRow(scope: Scope, state: ScopeState, toolNames: List<String>, onChange: (ScopeState) -> Unit) {
    AiCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(scopeTitle(scope.id), color = AiColors.Fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text(
                stringResource(scopeStateRes(state)),
                color = when (state) {
                    ScopeState.ALLOWED -> AiColors.Good
                    ScopeState.NOT_ALLOWED -> AiColors.Bad
                    ScopeState.ASK -> AiColors.Muted
                },
                fontSize = 12.sp,
            )
        }
        Text(stringResource(scopeSummaryRes(scope.id)), color = AiColors.Muted, fontSize = 12.sp)
        Text(
            if (toolNames.isEmpty()) stringResource(R.string.ai_perm_no_tool) else stringResource(R.string.ai_perm_tools, toolNames.joinToString(", ")),
            color = AiColors.Muted,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 2.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
            ScopeState.values().forEach { st -> AiChip(stringResource(scopeStateRes(st)), selected = st == state) { onChange(st) } }
        }
    }
}

@Composable
private fun ToolToggle(tool: AgentTool, enabled: Boolean, onChange: (Boolean) -> Unit) {
    CheckRow(
        tool.name.replace('_', ' '),
        tool.description + if (tool.needsConfirm) " Asks first." else "",
        enabled,
        onChange,
    )
}

@Composable
private fun CheckRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp)
            .clip(AiSmallCorner)
            .clickable { onChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onChange,
            colors = CheckboxDefaults.colors(checkedColor = AiColors.Fg, checkmarkColor = AiColors.Bg, uncheckedColor = AiColors.Muted),
        )
        Column(Modifier.weight(1f)) {
            Text(title, color = AiColors.Fg, fontSize = 14.sp)
            if (subtitle.isNotBlank()) Text(subtitle, color = AiColors.Muted, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Permissions are asked only once the matching tool is on. */
@Composable
private fun PhoneHints(agent: LocalAgent, scopeId: String) {
    val context = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    val lifecycle = androidx.compose.ui.platform.LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) tick++ }
        lifecycle.lifecycle.addObserver(obs)
        onDispose { lifecycle.lifecycle.removeObserver(obs) }
    }
    if (tick < 0) return
    if (scopeId == Scopes.DEVICE && PhoneTools.SetBrightness.name !in agent.disabledTools && !Settings.System.canWrite(context)) {
        HintRow("System brightness needs “Modify system settings” for MAD. Without it, brightness only changes on this screen.", "Allow") {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + context.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }
    if (scopeId == Scopes.NAVIGATION && PhoneTools.NavAction.name !in agent.disabledTools &&
        com.madlauncher.a11y.MadAccessibilityService.instance == null &&
        !MadOsRuntime.isMadOs(context)
    ) {
        HintRow("Back, Home and Recents use MAD's accessibility service, which is off.", "Turn on") {
            runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}

@Composable
private fun HintRow(text: String, action: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp)
            .clip(AiSmallCorner)
            .background(AiColors.Card)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = AiColors.Warn, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        AiButton(action, onClick = onClick)
    }
}

// ------------------------------------------------------------------ Models

@Composable
private fun ModelsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val version by ModelStore.version.collectAsState()
    val downloads by ModelStore.downloads.collectAsState()
    val models = remember(version) { ModelStore.list(context) }
    val ram = remember {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
        android.app.ActivityManager.MemoryInfo().also { am.getMemoryInfo(it) }.totalMem
    }
    var token by remember { mutableStateOf(SecureStore.hfToken(context).orEmpty()) }
    var query by remember { mutableStateOf("") }
    var repos by remember { mutableStateOf<List<HfRepo>?>(null) }
    var searching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    var openRepo by remember { mutableStateOf<String?>(null) }
    var files by remember { mutableStateOf<List<HfFile>?>(null) }
    var filesError by remember { mutableStateOf<String?>(null) }
    var link by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<LocalModel?>(null) }
    LaunchedEffect(Unit) { ModelStore.restorePaused(context) }
    LaunchedEffect(openRepo) {
        val repo = openRepo ?: return@LaunchedEffect
        files = null
        filesError = null
        runCatching { HuggingFace.files(repo, token.ifBlank { null }) }
            .onSuccess { files = it }
            .onFailure { filesError = it.message }
    }
    fun search() {
        searching = true
        searchError = null
        openRepo = null
        scope.launch {
            runCatching { HuggingFace.search(query, token.ifBlank { null }) }
                .onSuccess { repos = it }
                .onFailure { searchError = it.message ?: "Search failed" }
            searching = false
        }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar("Models", onBack)
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item { Text("This phone has ${formatBytes(ram)} of RAM. Smaller files answer faster.", color = AiColors.Muted, fontSize = 13.sp) }
            if (models.isNotEmpty()) item { AiSection("On this phone") }
            items(models, key = { "m:" + it.id }) { m ->
                AiCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(m.displayName, color = AiColors.Fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(formatBytes(m.size) + " · " + HuggingFace.quantOf(m.file) + if (m.repo.isNotBlank()) " · " + m.repo else "", color = AiColors.Muted, fontSize = 12.sp)
                        }
                        AiIconButton(Icons.Outlined.DeleteOutline, "Delete model") { deleting = m }
                    }
                }
            }
            if (downloads.isNotEmpty()) item { AiSection("Downloads") }
            items(downloads.values.toList(), key = { "d:" + it.key }) { d ->
                AiCard {
                    Text(d.file.substringAfterLast('/'), color = AiColors.Fg, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    LinearProgressIndicator(progress = { d.fraction }, modifier = Modifier.fillMaxWidth(), color = AiColors.Fg, trackColor = AiColors.Card)
                    Text(
                        "${formatBytes(d.bytes)} of ${formatBytes(d.total)}" + (d.error?.let { " · $it" } ?: if (!d.running) " · paused" else ""),
                        color = if (d.error != null) AiColors.Bad else AiColors.Muted,
                        fontSize = 12.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (d.running) {
                            AiButton("Pause", primary = false) { ModelStore.cancel(d.key) }
                        } else {
                            AiButton("Resume") { ModelStore.resume(context, d.key, token.ifBlank { null }) }
                        }
                        AiButton("Cancel", primary = false) { ModelStore.discard(context, d.key) }
                    }
                }
            }
            item { AiSection("Get models from Hugging Face") }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AiField(query, "Search GGUF models, e.g. qwen", modifier = Modifier.weight(1f)) { query = it }
                    Spacer(Modifier.width(6.dp))
                    AiButton(if (searching) "…" else "Search", enabled = !searching) { search() }
                }
            }
            searchError?.let { e -> item { Text(e, color = AiColors.Bad, fontSize = 13.sp) } }
            val shown: List<HfRepo> = repos ?: HuggingFace.suggested.map { HfRepo(it, 0, 0, false) }
            if (repos == null) item { Text("Good first picks", color = AiColors.Muted, fontSize = 12.sp) }
            items(shown, key = { "r:" + it.id }) { repo ->
                AiCard(onClick = { openRepo = if (openRepo == repo.id) null else repo.id }) {
                    Text(repo.id, color = AiColors.Fg, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    if (repo.downloads > 0 || repo.gated) {
                        Text(
                            (if (repo.downloads > 0) "${repo.downloads} downloads" else "") + if (repo.gated) " · needs a token" else "",
                            color = AiColors.Muted,
                            fontSize = 12.sp,
                        )
                    }
                    if (openRepo == repo.id) {
                        when {
                            filesError != null -> Text(filesError.orEmpty(), color = AiColors.Bad, fontSize = 13.sp)
                            files == null -> LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = AiColors.Fg, trackColor = AiColors.Card)
                            files.orEmpty().isEmpty() -> Text("No GGUF files here.", color = AiColors.Muted, fontSize = 13.sp)
                            else -> files.orEmpty().forEach { f -> FileRow(f, ram, models, downloads.keys, token) }
                        }
                    }
                }
            }
            item { AiSection("Add from a link") }
            item { Column {
                Text("Any direct link to a .gguf file, from Hugging Face or elsewhere.", color = AiColors.Muted, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AiField(link, "https://…/model.gguf", modifier = Modifier.weight(1f)) { link = it }
                    Spacer(Modifier.width(6.dp))
                    AiButton("Get") {
                        if (link.startsWith("http")) {
                            ModelStore.startFromUrl(context, link, token.ifBlank { null })
                            link = ""
                        } else {
                            Toast.makeText(context, "Paste a full https:// link", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } }
            item { AiSection("Hugging Face token (optional)") }
            item { Column {
                Text("Only for gated models. Saved encrypted on this phone and sent only to huggingface.co.", color = AiColors.Muted, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AiField(token, "hf_…", modifier = Modifier.weight(1f), password = true) { token = it }
                    Spacer(Modifier.width(6.dp))
                    AiButton("Save") {
                        SecureStore.setHfToken(context, token.ifBlank { null })
                        Toast.makeText(context, if (token.isBlank()) "Token removed" else "Token saved", Toast.LENGTH_SHORT).show()
                    }
                }
                Spacer(Modifier.height(24.dp))
            } }
        }
    }
    deleting?.let { m ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${m.displayName}?") },
            text = { Text("Frees ${formatBytes(m.size)}. Agents using it will need another model.") },
            confirmButton = { TextButton(onClick = { ModelStore.delete(context, m); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun FileRow(f: HfFile, ram: Long, models: List<LocalModel>, downloading: Set<String>, token: String) {
    val context = LocalContext.current
    val fit = HuggingFace.fit(f.size, ram)
    val name = ModelStore.fileNameFor(f.path)
    val have = models.any { it.id == name }
    val busy = name in downloading
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(AiSmallCorner)
            .background(AiColors.Card)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(f.name, color = AiColors.Fg, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${f.quant} · ${formatBytes(f.size)} · ", color = AiColors.Muted, fontSize = 12.sp)
                val (label, color) = when (fit) {
                    ModelFit.GOOD -> "fits well" to AiColors.Good
                    ModelFit.TIGHT -> "tight" to AiColors.Warn
                    ModelFit.TOO_BIG -> "too big" to AiColors.Bad
                    ModelFit.UNKNOWN -> "size unknown" to AiColors.Muted
                }
                Text(label, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.width(6.dp))
        AiButton(
            when {
                have -> "Saved"
                busy -> "…"
                else -> "Get"
            },
            enabled = !have && !busy,
        ) {
            ModelStore.start(context, f.repo, f.path, HuggingFace.downloadUrl(f.repo, f.path), f.size, token.ifBlank { null })
        }
    }
}

// ------------------------------------------------------------------ Skills

@Composable
private fun SkillsScreen(onBack: () -> Unit, onEdit: (String?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var skills by remember { mutableStateOf(Skills.list(context)) }
    var link by remember { mutableStateOf("") }
    var importing by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (text.isBlank() || text.length > 200_000) throw IllegalStateException("That file is empty or too big")
            Skills.importText(context, text)
        }.onSuccess {
            skills = Skills.list(context)
            Toast.makeText(context, "Added ${it.name}", Toast.LENGTH_SHORT).show()
        }.onFailure { Toast.makeText(context, it.message ?: "Couldn't read that file", Toast.LENGTH_SHORT).show() }
    }
    LaunchedEffect(Unit) { skills = Skills.list(context) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Skills", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "A skill is a markdown file with a name, a description and instructions (SKILL.md style). Turn skills on per agent in its settings.",
                color = AiColors.Muted,
                fontSize = 13.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiButton("New skill") { onEdit(null) }
                AiButton("Import file", primary = false) { picker.launch(arrayOf("text/*", "application/octet-stream")) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                AiField(link, "Import from a link (raw or GitHub)", modifier = Modifier.weight(1f)) { link = it }
                Spacer(Modifier.width(6.dp))
                AiButton(if (importing) "…" else "Import", enabled = !importing && link.isNotBlank()) {
                    importing = true
                    scope.launch {
                        runCatching { Skills.importUrl(context, link) }
                            .onSuccess {
                                skills = Skills.list(context)
                                link = ""
                                Toast.makeText(context, "Added ${it.name}", Toast.LENGTH_SHORT).show()
                            }
                            .onFailure { Toast.makeText(context, it.message ?: "Import failed", Toast.LENGTH_SHORT).show() }
                        importing = false
                    }
                }
            }
            skills.forEach { s ->
                AiCard(onClick = { onEdit(s.id) }) {
                    Text(s.name, color = AiColors.Fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    if (s.description.isNotBlank()) Text(s.description, color = AiColors.Muted, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun SkillEditScreen(skillId: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    val existing = remember(skillId) { skillId?.let { id -> Skills.list(context).firstOrNull { it.id == id } } }
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var body by remember { mutableStateOf(existing?.instructions.orEmpty()) }
    Column(Modifier.fillMaxSize()) {
        TopBar(if (existing == null) "New skill" else "Edit skill", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AiField(name, "Name, e.g. Packing list") { name = it }
            AiField(description, "When to use it (one line)") { description = it }
            AiField(body, "Instructions the agent follows", singleLine = false, minHeight = 220) { body = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AiButton("Save") {
                    if (name.isBlank() || body.isBlank()) {
                        Toast.makeText(context, "Add a name and instructions", Toast.LENGTH_SHORT).show()
                        return@AiButton
                    }
                    Skills.save(context, Skill(existing?.id ?: UUID.randomUUID().toString(), name.trim(), description.trim(), body.trim()))
                    onBack()
                }
                if (existing != null) {
                    AiButton("Delete", primary = false) {
                        Skills.delete(context, existing.id)
                        onBack()
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}


// ------------------------------------------------------------------ Permission strings

internal fun scopeTitleRes(id: String): Int = when (id) {
    Scopes.INTERNET -> R.string.ai_scope_internet
    Scopes.CONTACTS -> R.string.ai_scope_contacts
    Scopes.PHOTOS -> R.string.ai_scope_photos
    Scopes.FILES -> R.string.ai_scope_files
    Scopes.CALENDAR -> R.string.ai_scope_calendar
    Scopes.LOCATION -> R.string.ai_scope_location
    Scopes.CAMERA -> R.string.ai_scope_camera
    Scopes.MICROPHONE -> R.string.ai_scope_microphone
    Scopes.PHONE_SMS -> R.string.ai_scope_phone_sms
    Scopes.NOTIFICATIONS -> R.string.ai_scope_notifications
    Scopes.ALARMS -> R.string.ai_scope_alarms
    Scopes.DEVICE -> R.string.ai_scope_device
    Scopes.NAVIGATION -> R.string.ai_scope_navigation
    else -> R.string.ai_scope_skills
}

private fun scopeSummaryRes(id: String): Int = when (id) {
    Scopes.INTERNET -> R.string.ai_scope_internet_summary
    Scopes.CONTACTS -> R.string.ai_scope_contacts_summary
    Scopes.PHOTOS -> R.string.ai_scope_photos_summary
    Scopes.FILES -> R.string.ai_scope_files_summary
    Scopes.CALENDAR -> R.string.ai_scope_calendar_summary
    Scopes.LOCATION -> R.string.ai_scope_location_summary
    Scopes.CAMERA -> R.string.ai_scope_camera_summary
    Scopes.MICROPHONE -> R.string.ai_scope_microphone_summary
    Scopes.PHONE_SMS -> R.string.ai_scope_phone_sms_summary
    Scopes.NOTIFICATIONS -> R.string.ai_scope_notifications_summary
    Scopes.ALARMS -> R.string.ai_scope_alarms_summary
    Scopes.DEVICE -> R.string.ai_scope_device_summary
    Scopes.NAVIGATION -> R.string.ai_scope_navigation_summary
    else -> R.string.ai_scope_skills_summary
}

private fun scopeWhyRes(id: String): Int = when (id) {
    Scopes.INTERNET -> R.string.ai_scope_internet_why
    Scopes.CONTACTS -> R.string.ai_scope_contacts_why
    Scopes.PHOTOS -> R.string.ai_scope_photos_why
    Scopes.FILES -> R.string.ai_scope_files_why
    Scopes.CALENDAR -> R.string.ai_scope_calendar_why
    Scopes.LOCATION -> R.string.ai_scope_location_why
    Scopes.CAMERA -> R.string.ai_scope_camera_why
    Scopes.MICROPHONE -> R.string.ai_scope_microphone_why
    Scopes.PHONE_SMS -> R.string.ai_scope_phone_sms_why
    Scopes.NOTIFICATIONS -> R.string.ai_scope_notifications_why
    Scopes.ALARMS -> R.string.ai_scope_alarms_why
    Scopes.DEVICE -> R.string.ai_scope_device_why
    Scopes.NAVIGATION -> R.string.ai_scope_navigation_why
    else -> R.string.ai_scope_skills_why
}

private fun scopeStateRes(state: ScopeState): Int = when (state) {
    ScopeState.NOT_ALLOWED -> R.string.ai_perm_state_not_allowed
    ScopeState.ASK -> R.string.ai_perm_state_ask
    ScopeState.ALLOWED -> R.string.ai_perm_state_allowed
}

private fun templateTitleRes(id: String): Int = when (id) {
    "search" -> R.string.ai_tpl_search
    "files" -> R.string.ai_tpl_files
    "phone" -> R.string.ai_tpl_phone
    else -> R.string.ai_tpl_blank
}

private fun templateSummaryRes(id: String): Int = when (id) {
    "search" -> R.string.ai_tpl_search_summary
    "files" -> R.string.ai_tpl_files_summary
    "phone" -> R.string.ai_tpl_phone_summary
    else -> R.string.ai_tpl_blank_summary
}

/** The name a new agent gets from its template, in the phone's language. */
private fun templateName(context: Context, t: AgentTemplate): String =
    context.getString(if (t.id == "blank") R.string.ai_tpl_blank_name else templateTitleRes(t.id))

@Composable
private fun scopeTitle(id: String): String = stringResource(scopeTitleRes(id))

/** The reason line on a request card, translated when it is one of the fixed texts. */
@Composable
private fun accessWhyText(scope: Scope, why: String): String {
    val text = when (val p = AccessWhy.decode(why, scope)) {
        AccessWhy.Parsed.Message -> stringResource(R.string.ai_perm_why_message)
        is AccessWhy.Parsed.Wants -> stringResource(R.string.ai_perm_why_wants, p.action)
        is AccessWhy.Parsed.ScopeWhy -> stringResource(scopeWhyRes(p.scopeId))
        is AccessWhy.Parsed.Free -> p.text
    }
    return text.replaceFirstChar { it.uppercase() }
}

/** A saved lock-line note in the phone's language. Unknown text is shown as it was saved. */
@Composable
private fun accessNoteText(saved: String): String {
    val p = AccessNote.decode(saved) ?: return saved
    val scope = scopeTitle(p.scopeId)
    return when (p.kind) {
        AccessNote.ONCE -> stringResource(R.string.ai_perm_note_once, scope)
        AccessNote.ALWAYS -> stringResource(R.string.ai_perm_note_always, scope, p.agentName)
        AccessNote.DENY -> stringResource(R.string.ai_perm_note_deny, scope, p.agentName)
        AccessNote.SKIP -> stringResource(R.string.ai_perm_note_skip, scope)
        else -> saved
    }
}
