package com.madlauncher.tool

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.madlauncher.R
import com.madlauncher.action.CalcParser
import com.madlauncher.action.InstantAnswer
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Standalone tools app: one screen, a bottom bar, answers that stay on the page. */
class MadToolsActivity : ComponentActivity() {
    private val tab = mutableStateOf(ToolApps.CALC)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        tab.value = openTab(intent.getStringExtra(EXTRA_TOOL))
        applyWidgetChoice(intent)
        val label = getString(R.string.mad_tools_name)
        title = label
        @Suppress("DEPRECATION")
        setTaskDescription(ActivityManager.TaskDescription(label))
        setContent {
            val selected by tab
            ToolsApp(selected, onSelect = { tab.value = it })
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_TOOL)?.let { tab.value = openTab(it) }
        applyWidgetChoice(intent)
    }

    /** A widget button can pick which AI the assistant tab shows. */
    private fun applyWidgetChoice(intent: android.content.Intent) {
        intent.getStringExtra(EXTRA_AI)?.let { com.madlauncher.widget.AiWidgetChoices.apply(this, it) }
    }

    companion object {
        const val EXTRA_TOOL = "tool"
        const val EXTRA_AI = "ai"

        private fun openTab(raw: String?): String {
            val id = raw ?: ToolApps.CALC
            return if (id == "answers") ToolApps.DUCK else id
        }
    }
}

private val Bg = Color(0xFF000000)
private val Fg = Color(0xFFFFFFFF)
private val Muted = Color(0xFF8E8E93)
private val Card = Color(0xFF2C2C2E)
private val Corner = RoundedCornerShape(16.dp)

private val tabs = ToolCatalog.shortcuts

@Composable
private fun ToolsApp(selected: String, onSelect: (String) -> Unit) {
    val tab = tabs.firstOrNull { it.id == selected } ?: tabs.first()
    val insets = WindowInsets.systemBars.asPaddingValues()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Bg)
            .padding(insets),
    ) {
        Text(
            text = androidx.compose.ui.res.stringResource(tab.label),
            color = Fg,
            fontSize = 32.sp,
            modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 8.dp),
        )
        val body = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
        when (tab.id) {
            ToolApps.TEMP -> ConverterPage(
                toolId = ToolApps.TEMP,
                units = listOf("c" to "°C", "f" to "°F", "k" to "K"),
                sensorType = Sensor.TYPE_AMBIENT_TEMPERATURE,
                sensorFormat = { "${CalcParser.formatNumber(it.toDouble())} °C" },
                modifier = body,
            )
            ToolApps.MEASURE -> ConverterPage(
                toolId = ToolApps.MEASURE,
                units = listOf("kg" to "kg", "g" to "g", "lb" to "lb", "oz" to "oz"),
                modifier = body,
            )
            ToolApps.PRESSURE -> ConverterPage(
                toolId = ToolApps.PRESSURE,
                units = listOf("psi" to "psi", "bar" to "bar"),
                sensorType = Sensor.TYPE_PRESSURE,
                sensorFormat = { "${CalcParser.formatNumber(it.toDouble())} hPa" },
                modifier = body,
            )
            ToolApps.CURRENCY -> CurrencyPage(body)
            ToolApps.TRANSLATE -> TranslatePage(body)
            ToolApps.DUCK -> AskPage(R.string.tool_duck_hint, body)
            ToolApps.AWAKE -> AwakePage(body)
            else -> CalculatorPage(body)
        }
        val barState = rememberLazyListState()
        LaunchedEffect(tab.id) {
            val index = tabs.indexOfFirst { it.id == tab.id }
            if (index >= 0) barState.animateScrollToItem(index)
        }
        LazyRow(
            state = barState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        ) {
            items(tabs, key = { it.id }) { item ->
                val on = item.id == tab.id
                Column(
                    modifier = Modifier
                        .clickable { onSelect(item.id) }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        item.icon,
                        contentDescription = androidx.compose.ui.res.stringResource(item.label),
                        tint = if (on) Fg else Muted,
                    )
                    Text(
                        androidx.compose.ui.res.stringResource(item.label),
                        color = if (on) Fg else Muted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private const val CALC_PREFS = "mad_tools"
private const val CALC_PHONE_KEYBOARD = "calc_phone_keyboard"

@Composable
private fun CalculatorPage(modifier: Modifier) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    var expr by remember { mutableStateOf("") }
    var fresh by remember { mutableStateOf(true) }
    var usePhone by remember {
        mutableStateOf(
            context.getSharedPreferences(CALC_PREFS, Context.MODE_PRIVATE)
                .getBoolean(CALC_PHONE_KEYBOARD, false),
        )
    }
    fun rememberChoice(phone: Boolean) {
        usePhone = phone
        context.getSharedPreferences(CALC_PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(CALC_PHONE_KEYBOARD, phone)
            .commit()
        if (!phone) keyboard?.hide()
    }
    fun push(token: String) {
        if (fresh && token.length == 1 && (token[0].isDigit() || token == ".")) {
            expr = if (token == ".") "0." else token
            fresh = false
            return
        }
        fresh = false
        expr += token
    }
    fun evaluate() {
        val parsed = CalcParser.tryParse(expr.replace('×', '*').replace('÷', '/').replace('−', '-'))
        if (parsed != null) {
            ToolMemory.save(context, ToolApps.CALC, ToolMemory.Last(expr + " =", parsed.answer))
            expr = parsed.answer
            fresh = true
        }
    }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (usePhone) {
            NumberField(
                value = expr,
                allowOperators = true,
                hint = "",
                onDone = { evaluate() },
            ) { next ->
                expr = next
                fresh = false
            }
        } else {
            Text(
                expr.ifBlank { "0" },
                color = Fg,
                fontSize = 40.sp,
                textAlign = TextAlign.End,
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
            )
            listOf(
                listOf("C", "(", ")", "⌫"),
                listOf("7", "8", "9", "÷"),
                listOf("4", "5", "6", "×"),
                listOf("1", "2", "3", "−"),
                listOf("0", ".", "=", "+"),
            ).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    row.forEach { key ->
                        val accent = key == "="
                        Text(
                            key,
                            color = if (accent) Bg else Fg,
                            fontSize = 22.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .background(if (accent) Fg else Card, Corner)
                                .clickable {
                                    when (key) {
                                        "C" -> {
                                            expr = ""
                                            fresh = true
                                        }
                                        "⌫" -> {
                                            expr = expr.dropLast(1)
                                            fresh = false
                                        }
                                        "=" -> evaluate()
                                        else -> push(key)
                                    }
                                }
                                .padding(vertical = 14.dp),
                        )
                    }
                }
            }
        }
        Text(
            if (usePhone) context.getString(R.string.tool_calc_pad) else context.getString(R.string.tool_calc_keyboard),
            color = Fg,
            fontSize = 16.sp,
            modifier = Modifier
                .clickable { rememberChoice(!usePhone) }
                .padding(vertical = 8.dp),
        )
        OpenAppButton(context.getString(R.string.tool_open_calculator)) {
            if (!ToolApps.openCalculator(context)) {
                android.widget.Toast.makeText(context, R.string.tool_app_missing, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
private fun ConverterPage(
    toolId: String,
    units: List<Pair<String, String>>,
    sensorType: Int? = null,
    sensorFormat: ((Float) -> String)? = null,
    modifier: Modifier = Modifier,
) {
    var amount by remember { mutableStateOf("") }
    var from by remember { mutableStateOf(units.first().first) }
    val parsed = remember(amount, from) {
        amount.toDoubleOrNull()?.let { CalcParser.tryParse("$amount $from") }
    }
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val widgetContext = LocalContext.current
        LaunchedEffect(parsed?.answer, from) {
            val hit = parsed ?: return@LaunchedEffect
            val unit = units.firstOrNull { it.first == from }?.second ?: from
            ToolMemory.save(widgetContext, toolId, ToolMemory.Last(amount + " " + unit + " =", hit.answer))
        }
        if (sensorType != null && sensorFormat != null) SensorLine(sensorType, sensorFormat)
        AmountField(amount) { amount = it }
        UnitRow(units, from) { from = it }
        Text(parsed?.answer ?: "—", color = Fg, fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
        parsed?.extras.orEmpty().forEach { line -> Text(line, color = Fg, fontSize = 18.sp) }
    }
}

private enum class ConvertKind { FIAT, MIX, COINS }

@Composable
private fun CurrencyPage(modifier: Modifier) {
    val coins = listOf(
        "btc" to "BTC", "eth" to "ETH", "usdt" to "USDT", "usdc" to "USDC", "bnb" to "BNB",
        "sol" to "SOL", "xrp" to "XRP", "ada" to "ADA", "doge" to "DOGE", "ton" to "TON",
        "trx" to "TRX", "dot" to "DOT", "avax" to "AVAX", "ltc" to "LTC", "bch" to "BCH",
        "link" to "LINK", "xlm" to "XLM", "atom" to "ATOM",
    )
    val currencies = listOf(
        "usd" to "USD", "eur" to "EUR", "gbp" to "GBP", "ils" to "ILS", "jpy" to "JPY",
        "cny" to "CNY", "aud" to "AUD", "cad" to "CAD", "chf" to "CHF", "inr" to "INR",
        "rub" to "RUB", "try" to "TRY", "brl" to "BRL", "mxn" to "MXN", "krw" to "KRW",
        "sek" to "SEK", "nok" to "NOK", "dkk" to "DKK", "pln" to "PLN", "thb" to "THB",
        "sgd" to "SGD", "hkd" to "HKD", "nzd" to "NZD", "zar" to "ZAR", "uah" to "UAH",
    )
    var kind by remember { mutableStateOf(ConvertKind.FIAT) }
    var amount by remember { mutableStateOf("") }
    var top by remember { mutableStateOf("usd") }
    var bottom by remember { mutableStateOf("eur") }
    var topCrypto by remember { mutableStateOf(false) }
    var bottomCrypto by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val widgetContext = LocalContext.current
    fun useKind(next: ConvertKind) {
        kind = next
        when (next) {
            ConvertKind.FIAT -> {
                top = "usd"
                bottom = "eur"
                topCrypto = false
                bottomCrypto = false
            }
            ConvertKind.MIX -> {
                top = "usd"
                bottom = "btc"
                topCrypto = false
                bottomCrypto = true
            }
            ConvertKind.COINS -> {
                top = "btc"
                bottom = "sol"
                topCrypto = true
                bottomCrypto = true
            }
        }
    }
    LaunchedEffect(amount, top, bottom) {
        val raw = amount.trim()
        val number = raw.toDoubleOrNull()
        if (number == null) {
            result = ""
            busy = false
            return@LaunchedEffect
        }
        if (top.equals(bottom, ignoreCase = true)) {
            result = raw
            busy = false
            return@LaunchedEffect
        }
        busy = true
        delay(280)
        val hit = withContext(Dispatchers.IO) { ToolAnswers.currency(raw, top, bottom) }
        result = hit?.continueValue.orEmpty()
        if (result.isNotEmpty()) {
            ToolMemory.save(
                widgetContext,
                ToolApps.CURRENCY,
                ToolMemory.Last(
                    raw + " " + top.uppercase() + " =",
                    result + " " + bottom.uppercase(),
                    com.madlauncher.widget.CurrencyPair(raw, top, bottom).encode(),
                ),
            )
        }
        busy = false
    }
    Column(modifier = modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        UnitRow(
            listOf(
                "fiat" to stringResource(R.string.tool_convert_fiat),
                "mix" to stringResource(R.string.tool_convert_mix),
                "coins" to stringResource(R.string.tool_convert_coins),
            ),
            when (kind) {
                ConvertKind.FIAT -> "fiat"
                ConvertKind.MIX -> "mix"
                ConvertKind.COINS -> "coins"
            },
        ) { picked ->
            when (picked) {
                "mix" -> useKind(ConvertKind.MIX)
                "coins" -> useKind(ConvertKind.COINS)
                else -> useKind(ConvertKind.FIAT)
            }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ConvertRow(
                    code = top,
                    crypto = topCrypto,
                    options = if (topCrypto) coins else currencies,
                    value = amount,
                    editable = true,
                    onCode = { top = it },
                    onValue = { amount = it },
                )
                ConvertRow(
                    code = bottom,
                    crypto = bottomCrypto,
                    options = if (bottomCrypto) coins else currencies,
                    value = if (busy) "…" else result,
                    editable = false,
                    onCode = { bottom = it },
                    onValue = {},
                )
            }
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Bg)
                    .border(1.dp, Color(0xFF3A3A3C), CircleShape)
                    .clickable {
                        val code = top
                        top = bottom
                        bottom = code
                        val crypto = topCrypto
                        topCrypto = bottomCrypto
                        bottomCrypto = crypto
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.SwapVert, contentDescription = null, tint = Fg)
            }
        }
    }
}

@Composable
private fun ConvertRow(
    code: String,
    crypto: Boolean,
    options: List<Pair<String, String>>,
    value: String,
    editable: Boolean,
    onCode: (String) -> Unit,
    onValue: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Card, Corner)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CodeMenu(options, code, crypto, onCode)
        if (editable) {
            BasicTextField(
                value = value,
                onValueChange = { next ->
                    val ok = next.isEmpty() || next.toDoubleOrNull() != null || next == "." || next == "-" || next == "-."
                    if (ok) onValue(next)
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                textStyle = TextStyle(
                    color = Fg,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.End,
                ),
                cursorBrush = SolidColor(Fg),
                modifier = Modifier.weight(1f).padding(start = 8.dp),
                decorationBox = { inner ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val sign = moneySign(code)
                        if (sign.isNotEmpty()) {
                            Text(sign, color = Fg, fontSize = 26.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { inner() }
                    }
                },
            )
        } else {
            Text(
                if (value.isBlank()) "—" else moneyLabel(code, value),
                color = Fg,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 8.dp),
            )
        }
    }
}

@Composable
private fun CodeMenu(
    options: List<Pair<String, String>>,
    selected: String,
    crypto: Boolean,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == selected }?.second ?: selected.uppercase()
    Box {
        Row(
            modifier = Modifier.clickable { open = true },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MoneyMark(selected, crypto)
            Text(
                label,
                color = Fg,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 8.dp),
            )
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = Muted)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = Card) {
            options.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name, color = if (id == selected) Fg else Muted) },
                    onClick = {
                        onSelect(id)
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
private fun MoneyMark(code: String, crypto: Boolean) {
    if (!crypto) {
        Text(fiatFlag(code), fontSize = 22.sp)
        return
    }
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(Fg),
        contentAlignment = Alignment.Center,
    ) {
        Text(code.take(1).uppercase(), color = Bg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

private fun fiatFlag(code: String): String = when (code.lowercase()) {
    "usd" -> "🇺🇸"
    "eur" -> "🇪🇺"
    "gbp" -> "🇬🇧"
    "ils" -> "🇮🇱"
    "jpy" -> "🇯🇵"
    "cny" -> "🇨🇳"
    "aud" -> "🇦🇺"
    "cad" -> "🇨🇦"
    "chf" -> "🇨🇭"
    "inr" -> "🇮🇳"
    "rub" -> "🇷🇺"
    "try" -> "🇹🇷"
    "brl" -> "🇧🇷"
    "mxn" -> "🇲🇽"
    "krw" -> "🇰🇷"
    "sek" -> "🇸🇪"
    "nok" -> "🇳🇴"
    "dkk" -> "🇩🇰"
    "pln" -> "🇵🇱"
    "thb" -> "🇹🇭"
    "sgd" -> "🇸🇬"
    "hkd" -> "🇭🇰"
    "nzd" -> "🇳🇿"
    "zar" -> "🇿🇦"
    "uah" -> "🇺🇦"
    else -> "🏳️"
}

private fun moneySign(code: String): String = when (code.lowercase()) {
    "usd" -> "$"
    "eur" -> "€"
    "gbp" -> "£"
    "jpy", "cny" -> "¥"
    "ils" -> "₪"
    "inr" -> "₹"
    "krw" -> "₩"
    "rub" -> "₽"
    "try" -> "₺"
    "uah" -> "₴"
    "btc" -> "₿"
    else -> ""
}

private fun moneyLabel(code: String, number: String): String {
    if (number.toDoubleOrNull() == null) return number
    val sign = moneySign(code)
    return if (sign.isEmpty()) number else "$sign$number"
}

@Composable
private fun TranslatePage(modifier: Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var from by remember { mutableStateOf("auto") }
    var to by remember { mutableStateOf("en") }
    var answer by remember { mutableStateOf<InstantAnswer?>(null) }
    var busy by remember { mutableStateOf(false) }
    var asked by remember { mutableStateOf(false) }
    val codes = listOf("auto", "en", "es", "fr", "de", "ru", "he", "ar", "zh", "ja", "pt")
    Column(modifier = modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PromptField(text, context.getString(R.string.tool_translate_text)) { text = it }
        OptionMenu(codes.map { it to langLabel(context, it) }, from) { from = it }
        OptionMenu(codes.filter { it != "auto" }.map { it to langLabel(context, it) }, to) { to = it }
        ActionButton(context.getString(R.string.action_box_tool_translate)) {
            val body = text
            val installed = ToolApps.translatorInstalled(context)
            scope.launch {
                asked = true
                busy = true
                answer = withContext(Dispatchers.IO) { ToolAnswers.translate(body, from, to, installed) }
                answer?.let { ToolMemory.save(context, ToolApps.TRANSLATE, ToolMemory.Last(it.heading, it.text)) }
                busy = false
            }
        }
        AnswerBlock(answer, busy, showEmpty = asked)
        OpenAppButton(context.getString(R.string.tool_open_translator)) {
            if (!ToolApps.openTranslator(context)) {
                android.widget.Toast.makeText(context, R.string.tool_app_missing, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
private fun AskPage(hint: Int, modifier: Modifier) {
    val context = LocalContext.current
    var ais by remember { mutableStateOf(UserAis.load(context)) }
    var selectedId by remember { mutableStateOf(UserAis.selectedId(context, ais)) }
    var adding by remember { mutableStateOf(ais.isEmpty()) }
    var name by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var needsLogin by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("") }
    var card by remember { mutableStateOf<InstantCard?>(null) }
    var expanded by remember { mutableStateOf(false) }
    var session by remember { mutableIntStateOf(0) }
    var pendingUrl by remember { mutableStateOf<String?>(null) }
    val selected = ais.firstOrNull { it.id == selectedId }
    LaunchedEffect(session) {
        if (session == 0 || question.isBlank()) return@LaunchedEffect
        card = withContext(Dispatchers.IO) { DuckInstant.load(question) }
    }
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AiPicker(
            ais = ais,
            selectedId = selectedId,
            adding = adding,
            onSelect = { id ->
                selectedId = id
                UserAis.select(context, id)
                adding = false
            },
            onRemove = { id ->
                val next = ais.filterNot { it.id == id }
                ais = next
                UserAis.save(context, next)
                if (selectedId == id) {
                    selectedId = next.firstOrNull()?.id
                    UserAis.select(context, selectedId)
                }
            },
            onAdd = { adding = !adding },
        )
        if (adding) {
            Text(stringResource(R.string.tool_ai_empty), color = Muted, fontSize = 14.sp)
            PromptField(name, stringResource(R.string.tool_ai_name)) { name = it }
            PromptField(address, stringResource(R.string.tool_ai_url_hint)) { address = it }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(Corner)
                    .background(Card)
                    .clickable { needsLogin = !needsLogin }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.tool_ai_login), color = Fg, fontSize = 16.sp)
                    Text(stringResource(R.string.tool_ai_login_hint), color = Muted, fontSize = 12.sp)
                }
                Text(
                    stringResource(if (needsLogin) R.string.tool_ai_on else R.string.tool_ai_off),
                    color = Fg,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            ActionButton(stringResource(R.string.tool_ai_add)) {
                val named = name.trim()
                val url = UserAis.normalize(address)
                if (named.isEmpty() || url.isEmpty()) {
                    Toast.makeText(context, R.string.tool_ai_need_name, Toast.LENGTH_SHORT).show()
                    return@ActionButton
                }
                val created = UserAi(UUID.randomUUID().toString(), named, url, needsLogin)
                val next = ais + created
                ais = next
                UserAis.save(context, next)
                selectedId = created.id
                UserAis.select(context, created.id)
                name = ""
                address = ""
                needsLogin = false
                adding = false
            }
        } else {
            PromptField(text, stringResource(hint)) { text = it }
            ActionButton(stringResource(R.string.tool_ask)) {
                val query = text.trim()
                val ai = selected
                if (query.isEmpty() || ai == null) {
                    adding = ai == null
                    return@ActionButton
                }
                question = query
                card = null
                expanded = false
                text = ""
                if (ai.needsLogin && !UserAis.carriesQuery(ai)) {
                    val clip = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clip?.setPrimaryClip(ClipData.newPlainText("MAD", query))
                    Toast.makeText(context, R.string.tool_ai_copied, Toast.LENGTH_SHORT).show()
                }
                pendingUrl = UserAis.askUrl(ai, query)
                session++
            }
        }
        if (session > 0) {
            card?.let { InstantCardView(it, expanded) { expanded = true } }
            if (pendingUrl != null) {
                AndroidView(
                    factory = { aiPageView(it) },
                    update = { view ->
                        val url = pendingUrl ?: return@AndroidView
                        if (view.tag != url) {
                            view.tag = url
                            view.loadUrl(url)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun AiPicker(
    ais: List<UserAi>,
    selectedId: String?,
    adding: Boolean,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onAdd: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ais.forEach { ai ->
            val on = ai.id == selectedId && !adding
            Row(
                modifier = Modifier
                    .clip(Corner)
                    .background(if (on) Fg else Card)
                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    ai.name,
                    color = if (on) Bg else Fg,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { onSelect(ai.id) }
                        .padding(end = 6.dp, top = 4.dp, bottom = 4.dp),
                )
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.tool_ai_remove),
                    tint = if (on) Bg else Muted,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable { onRemove(ai.id) }
                        .padding(2.dp),
                )
            }
        }
        Icon(
            Icons.Outlined.Add,
            contentDescription = stringResource(R.string.tool_ai_add),
            tint = if (adding) Bg else Fg,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (adding) Fg else Card)
                .clickable(onClick = onAdd)
                .padding(6.dp),
        )
    }
}

@Composable
private fun InstantCardView(card: InstantCard, expanded: Boolean, onMore: () -> Unit) {
    val shown = if (expanded) card.senses else card.senses.take(2)
    val more = !expanded && card.senses.size > shown.size
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = if (expanded) 280.dp else 220.dp)
            .clip(Corner)
            .background(Card)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(card.title, color = Fg, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        var lastPart = ""
        shown.forEachIndexed { index, sense ->
            if (sense.partOfSpeech.isNotBlank() && sense.partOfSpeech != lastPart) {
                lastPart = sense.partOfSpeech
                Text(sense.partOfSpeech, color = Fg, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
            Text("${index + 1}. ${sense.text}", color = Fg, fontSize = 15.sp)
        }
        if (card.source.isNotBlank()) {
            Text(card.source, color = Muted, fontSize = 12.sp)
        }
        if (more) {
            Text(
                stringResource(R.string.tool_see_more),
                color = Fg,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(Corner)
                    .background(Bg)
                    .clickable(onClick = onMore)
                    .padding(vertical = 10.dp),
            )
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun aiPageView(context: Context): WebView = WebView(context).apply {
    layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT,
    )
    setBackgroundColor(android.graphics.Color.BLACK)
    isFocusable = true
    isFocusableInTouchMode = true
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.useWideViewPort = true
    settings.loadWithOverviewMode = true
    webViewClient = WebViewClient()
    CookieManager.getInstance().setAcceptCookie(true)
    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
}

@Composable
private fun AnswerBlock(answer: InstantAnswer?, busy: Boolean, showEmpty: Boolean = false) {
    val context = LocalContext.current
    when {
        busy -> Text("…", color = Muted, fontSize = 28.sp)
        answer == null && showEmpty -> Text(context.getString(R.string.tool_no_answer), color = Muted, fontSize = 16.sp)
        answer == null -> Unit
        else -> {
            Text(answer.text, color = Fg, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            val source = answer.source.ifBlank {
                if (answer.fromDuckDuckGo) com.madlauncher.action.InstantAnswerClient.DDG_ATTRIBUTION else ""
            }
            if (source.isNotBlank()) {
                Text(source, color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun ActionButton(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = Bg,
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .background(Fg, Corner)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
    )
}

@Composable
private fun AmountField(value: String, onChange: (String) -> Unit) {
    val hint = androidx.compose.ui.res.stringResource(R.string.tool_amount)
    NumberField(value, allowOperators = false, hint = hint, onChange = onChange)
}

@Composable
private fun NumberField(
    value: String,
    allowOperators: Boolean,
    hint: String,
    onDone: (() -> Unit)? = null,
    onChange: (String) -> Unit,
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    androidx.compose.runtime.LaunchedEffect(Unit) {
        focus.requestFocus()
        keyboard?.show()
    }
    BasicTextField(
        value = value,
        onValueChange = { next ->
            val ok = if (allowOperators) {
                next.all { it.isDigit() || it in ".,+-−×÷*/()" }
            } else {
                next.isEmpty() || next.toDoubleOrNull() != null || next == "-" || next == "." || next == "-."
            }
            if (ok) onChange(next)
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = if (onDone != null) ImeAction.Done else ImeAction.Default,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        textStyle = TextStyle(color = Fg, fontSize = 32.sp),
        cursorBrush = SolidColor(Fg),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focus)
            .background(Card, Corner)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        decorationBox = { inner ->
            if (value.isEmpty() && hint.isNotEmpty()) Text(hint, color = Muted, fontSize = 32.sp)
            inner()
        },
    )
}

@Composable
private fun OptionMenu(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == selected }?.second ?: selected
    Box(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Card, Corner)
                .clickable { open = true }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = Fg, fontSize = 18.sp, modifier = Modifier.weight(1f))
            Icon(Icons.Outlined.ArrowDropDown, contentDescription = null, tint = Fg)
        }
        DropdownMenu(
            expanded = open,
            onDismissRequest = { open = false },
            containerColor = Card,
        ) {
            options.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name, color = if (id == selected) Fg else Muted) },
                    onClick = {
                        onSelect(id)
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
private fun OpenAppButton(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = Fg,
        fontSize = 16.sp,
        modifier = Modifier
            .border(1.dp, Fg, Corner)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
    )
}

@Composable
private fun PromptField(value: String, hint: String, onChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        textStyle = TextStyle(color = Fg, fontSize = 18.sp),
        cursorBrush = SolidColor(Fg),
        modifier = Modifier
            .fillMaxWidth()
            .background(Card, Corner)
            .padding(16.dp),
        decorationBox = { inner ->
            if (value.isEmpty()) Text(hint, color = Muted, fontSize = 18.sp)
            inner()
        },
    )
}

@Composable
private fun UnitRow(units: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        units.forEach { (token, label) ->
            val on = token == selected
            Text(
                label,
                color = if (on) Bg else Fg,
                fontSize = 16.sp,
                modifier = Modifier
                    .background(if (on) Fg else Card, Corner)
                    .clickable { onSelect(token) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun SensorLine(type: Int, format: (Float) -> String) {
    val context = LocalContext.current
    var reading by remember { mutableStateOf<String?>(null) }
    DisposableEffect(type) {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(type)
        if (sm == null || sensor == null) {
            onDispose { }
        } else {
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val value = event.values.firstOrNull() ?: return
                    reading = format(value)
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL, Handler(Looper.getMainLooper()))
            onDispose { sm.unregisterListener(listener) }
        }
    }
    val now = reading
    if (now != null) {
        Text("${context.getString(R.string.tool_sensor_now)} $now", color = Fg, fontSize = 16.sp)
    }
}

private fun langLabel(context: Context, code: String): String {
    if (code == "auto") return context.getString(R.string.tool_lang_auto)
    return Locale.forLanguageTag(code).displayLanguage.replaceFirstChar { ch ->
        if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
    }
}
