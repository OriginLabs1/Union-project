package net.cculture.union

import android.os.Build
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { UnionApp() }
    }
}

private enum class Tab(val label: String) { Home("Home"), AI("AI"), You("You") }

data class ModelUi(
    val id: String, val name: String, val provider: String, val runtime: String,
    val lifecycle: String, val evidence: String, val disclosure: String, val available: Boolean
)

fun loadModels(): List<ModelUi> {
    val arr = JSONArray(UnionCoreBridge.modelCatalogJson())
    return List(arr.length()) { i ->
        val o = arr.getJSONObject(i)
        val privacy = o.optJSONObject("privacy") ?: JSONObject()
        ModelUi(
            id = o.optString("id"),
            name = o.optString("name"),
            provider = o.optString("provider_name"),
            runtime = o.optString("runtime"),
            lifecycle = o.optString("lifecycle"),
            evidence = o.optString("evidence"),
            disclosure = privacy.optString("disclosure"),
            available = UnionCoreBridge.canActivateModel(o.optString("id"))
        )
    }
}

@Composable
fun UnionApp() {
    val colors = darkColorScheme(
        primary = Color(0xFFC8B8FF), onPrimary = Color(0xFF1A102A),
        surface = Color(0xFF111018), onSurface = Color(0xFFF5F1EA),
        surfaceVariant = Color(0xFF1C1A24), onSurfaceVariant = Color(0xFFCFC8BE),
        outline = Color(0xFF3A3745), background = Color(0xFF0B0A10)
    )
    MaterialTheme(colorScheme = colors) {
        var tab by remember { mutableStateOf(Tab.Home) }
        val models = remember { loadModels() }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF15131C), tonalElevation = 0.dp) {
                    NavigationBarItem(selected = tab == Tab.Home, onClick = { tab = Tab.Home }, icon = { Icon(Icons.Outlined.Home, null) }, label = { Text("Home") })
                    NavigationBarItem(selected = tab == Tab.AI, onClick = { tab = Tab.AI }, icon = { Icon(Icons.Outlined.AutoAwesome, null) }, label = { Text("AI") })
                    NavigationBarItem(selected = tab == Tab.You, onClick = { tab = Tab.You }, icon = { Icon(Icons.Outlined.Person, null) }, label = { Text("You") })
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).background(Brush.verticalGradient(listOf(Color(0xFF171326), Color(0xFF0B0A10), Color(0xFF0B0A10))))) {
                when (tab) {
                    Tab.Home -> HomeScreen(models)
                    Tab.AI -> AiScreen(models)
                    Tab.You -> YouScreen()
                }
            }
        }
    }
}

@Composable
fun HomeScreen(models: List<ModelUi>) {
    val native = UnionCoreBridge.isNativeReady()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("Union", fontSize = 14.sp, color = Color(0xFFC8B8FF), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("One connected\nenvironment.", fontSize = 38.sp, lineHeight = 42.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Text("Peer-powered. Truthful. Native.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { StatusCard(models, native) }
        item { SectionTitle("What matters now") }
        item { ActionCard("Model Manager", "Pick a model by identity, runtime, evidence, and data disclosure. No simulated availability.", "P0") }
        item { ActionCard("Import v0.1.0 backup", "Bring identity and records forward with an import report.", "In progress") }
    }
}

@Composable
fun StatusCard(models: List<ModelUi>, native: Boolean) {
    val ctx = LocalContext.current
    val impl = models.count { it.evidence == "implemented" }
    val exp = models.count { it.evidence == "experimental" }
    val unav = models.count { it.evidence == "unavailable" }
    val budget = remember { DeviceBudget.describe(ctx) }
    val agentContract = remember {
        runCatching { JSONObject(UnionCoreBridge.agentLoopContractJson()).optBoolean("valid") }
            .getOrDefault(false)
    }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1828)), shape = RoundedCornerShape(28.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Foundation status", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            StatusRow("Rust core", if (native) "Native loaded" else "Fallback bridge", if (native) Color(0xFF8CE0B0) else Color(0xFFF4C77A))
            StatusRow("Model catalog", "$impl implemented · $exp experimental · $unav unavailable", Color(0xFFC8B8FF))
            val lifecycle = remember { runCatching { JSONObject(UnionCoreBridge.modelLifecycleContractJson()).optBoolean("allowed") }.getOrDefault(false) }
            StatusRow("Lifecycle contract", if (lifecycle) "Rust transitions valid" else "Not verified", if (lifecycle) Color(0xFF8CE0B0) else Color(0xFFFF9BAA))
            StatusRow("Device budget gate", budget, if (budget.startsWith("Budget OK")) Color(0xFFF4C77A) else Color(0xFFFF9BAA))
            StatusRow("Agent loop", if (agentContract) "Rust contract valid · execution unavailable" else "Not verified", if (agentContract) Color(0xFF8CE0B0) else Color(0xFFFF9BAA))
            StatusRow("Local inference", "llama.cpp experimental · BitNet unavailable", Color(0xFFF4C77A))
        }
    }
}

@Composable fun StatusRow(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, color = color, fontWeight = FontWeight.Medium, fontSize = 13.sp)
    }
}
@Composable fun SectionTitle(text: String) { Text(text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold) }

@Composable
fun ActionCard(title: String, body: String, status: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                AssistChip(onClick = {}, label = { Text(status) })
            }
            Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        }
    }
}

@Composable
fun AiScreen(models: List<ModelUi>) {
    val ctx = LocalContext.current
    val stored = remember { ModelStore.load(ctx) }
    val remoteStored = remember { RemoteModelConfigStore.load(ctx) }
    var selected by remember { mutableStateOf(stored?.id ?: models.firstOrNull { it.available }?.id) }
    var endpoint by remember { mutableStateOf(stored?.endpoint ?: remoteStored.endpoint) }
    var remoteModel by remember { mutableStateOf(remoteStored.model) }
    var apiKey by remember { mutableStateOf(SecretVault.loadRemoteKey(ctx)) }
    var pendingDisclosure by remember { mutableStateOf<String?>(null) }
    var chatInput by remember { mutableStateOf("") }
    val db = remember { UnionDatabase(ctx) }
    var messages by remember { mutableStateOf(db.listMessages()) } // role,text
    var provenance by remember { mutableStateOf(ProvenanceLedger.recent(ctx)) }
    var localState by remember { mutableStateOf(LocalModelStore.load(ctx)) }
    var expectedSha by remember { mutableStateOf(localState.expectedSha256) }
    var localStatus by remember {
        mutableStateOf(
            when {
                LocalModelStore.modelFile(ctx).exists() && localState.installed -> "Installed"
                LocalModelStore.modelFile(ctx).exists() -> "Acquired — verify before install"
                else -> "No GGUF imported"
            }
        )
    }
    var localBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val active = models.find { it.id == selected }

    fun appendMessage(role: String, text: String, modelId: String? = null) {
        db.appendMessage(role, text, modelId)
        messages = db.listMessages()
    }

    fun addProvenance(kind: String, detail: String, modelId: String? = null, evidence: String? = null) {
        ProvenanceLedger.record(ctx, ProvenanceEntry(kind = kind, modelId = modelId, evidence = evidence, detail = detail))
        provenance = ProvenanceLedger.recent(ctx)
    }

    fun localGate(): JSONObject = runCatching { JSONObject(DeviceBudget.gateJson(ctx)) }.getOrElse { JSONObject() }

    fun verifyAndInstallLocal() {
        val state = LocalModelStore.load(ctx)
        val sha = state.sha256
        if (sha == null || !LocalModelStore.modelFile(ctx).exists()) {
            localStatus = "Import a GGUF file first."
            return
        }
        val expected = expectedSha.trim().lowercase()
        if (expected.isNotBlank() && expected != sha) {
            localStatus = "SHA-256 mismatch — install blocked."
            addProvenance("local_verify_failed", "Supplied SHA-256 did not match imported GGUF.", "local.llama-cpp", "experimental")
            return
        }
        if (!Build.SUPPORTED_ABIS.contains("arm64-v8a")) {
            localStatus = "Blocked — this build's llama.cpp runtime requires arm64-v8a."
            addProvenance("local_abi_blocked", "Device ABI does not include arm64-v8a.", "local.llama-cpp", "experimental")
            return
        }
        val gate = localGate()
        if (!gate.optBoolean("allowed")) {
            val reason = gate.optString("reason", "Rust gate unavailable")
            localStatus = "Blocked — $reason"
            addProvenance("local_budget_blocked", reason, "local.llama-cpp", "experimental")
            return
        }
        addProvenance(
            "local_verified",
            if (expected.isBlank()) "SHA-256 computed ($sha); no trusted expected value was supplied." else "SHA-256 matched the user-supplied expected value.",
            "local.llama-cpp",
            "experimental",
        )
        scope.launch {
            localBusy = true
            val result = LocalLlamaEngine.load(
                LocalModelStore.modelFile(ctx).absolutePath,
                gate.optLong("max_model_bytes"),
            )
            if (result.isSuccess) {
                val installed = state.copy(expectedSha256 = expected, installed = true)
                LocalModelStore.save(ctx, installed)
                localState = installed
                localStatus = "Installed + activated — ${result.getOrNull()}"
                selected = "local.llama-cpp"
                ModelStore.save(ctx, ActiveModel("local.llama-cpp", null))
                addProvenance("local_activated", "llama.cpp model loaded on device; ${result.getOrNull()}", "local.llama-cpp", "experimental")
            } else {
                localStatus = "Load failed — ${result.exceptionOrNull()?.message}"
                addProvenance("local_load_failed", result.exceptionOrNull()?.message ?: "Unknown load error", "local.llama-cpp", "experimental")
            }
            localBusy = false
        }
    }

    fun removeLocal() {
        scope.launch {
            localBusy = true
            LocalLlamaEngine.release()
            LocalModelStore.clear(ctx)
            localState = LocalModelStore.load(ctx)
            expectedSha = ""
            localStatus = "Removed"
            if (selected == "local.llama-cpp") {
                val fallback = "union.on-device-guide"
                selected = fallback
                ModelStore.save(ctx, ActiveModel(fallback, null))
            }
            addProvenance("local_removed", "Local GGUF removed and native model released.", "local.llama-cpp", "experimental")
            localBusy = false
        }
    }

    fun saveRemoteConfig() {
        RemoteModelConfigStore.save(ctx, RemoteConfig(endpoint.trim(), remoteModel.trim(), remoteStored.consented))
        SecretVault.saveRemoteKey(ctx, apiKey)
    }

    fun activate(model: ModelUi) {
        if (!model.available) return
        if (model.id == "local.llama-cpp") {
            verifyAndInstallLocal()
            return
        }
        if (model.id == "remote.openai-compatible") {
            RemoteModelClient.validateEndpoint(endpoint)?.let { error ->
                addProvenance("activation_blocked", error, model.id, model.evidence)
                return
            }
            if (remoteModel.isBlank()) {
                addProvenance("activation_blocked", "Provider model id required before remote activation.", model.id, model.evidence)
                return
            }
            saveRemoteConfig()
        }
        selected = model.id
        ModelStore.save(ctx, ActiveModel(model.id, endpoint.takeIf { it.isNotBlank() }))
        addProvenance("activated", "Activated ${model.name}", model.id, model.evidence)
    }

    fun performRemoteSend(m: ModelUi, text: String) {
        val destination = endpoint.trim()
        val model = remoteModel.trim()
        val key = apiKey
        RemoteModelConfigStore.save(ctx, RemoteConfig(destination, model, true))
        SecretVault.saveRemoteKey(ctx, key)
        addProvenance("send_authorized", "User consented to one outbound message (chars=${text.length}) via $destination using $model", m.id, m.evidence)
        appendMessage("user", text, m.id)
        Thread {
            val result = RemoteModelClient.sendChat(destination, model, key, text)
            (ctx as? ComponentActivity)?.runOnUiThread {
                if (result.ok) {
                    appendMessage("assistant", result.text, m.id)
                    addProvenance("remote_response", "Remote response received (${result.detail}) from $destination", m.id, m.evidence)
                } else {
                    appendMessage("assistant", result.text, m.id)
                    addProvenance("remote_error", "${result.detail} at $destination", m.id, m.evidence)
                }
            }
        }.start()
    }

    fun send() {
        val m = active ?: return
        val text = chatInput.trim()
        if (text.isBlank()) return
        chatInput = ""
        if (m.id == "remote.openai-compatible") {
            val error = RemoteModelClient.validateEndpoint(endpoint)
            if (error != null || remoteModel.isBlank()) {
                val reason = error ?: "Provider model id required."
                appendMessage("assistant", "Remote send blocked: $reason No data was sent.", m.id)
                addProvenance("send_blocked", reason, m.id, m.evidence)
                return
            }
            pendingDisclosure = text
            addProvenance("pre_send_disclosure", "Disclosure shown for one message (chars=${text.length}) to ${endpoint.trim()} using ${remoteModel.trim()}; no data sent yet.", m.id, m.evidence)
            return
        }
        if (m.id == "local.llama-cpp") {
            val file = LocalModelStore.modelFile(ctx)
            if (!LocalLlamaEngine.isLoaded(file.absolutePath)) {
                appendMessage("assistant", "Local model is not active. Import, verify, and install a GGUF file first. No data left the device.", m.id)
                addProvenance("local_send_blocked", "No loaded local model; no data sent.", m.id, m.evidence)
                return
            }
            appendMessage("user", text, m.id)
            localBusy = true
            scope.launch {
                val result = LocalLlamaEngine.complete(text)
                if (result.isSuccess) {
                    val completion = result.getOrNull()!!
                    appendMessage("assistant", completion.text, m.id)
                    addProvenance(
                        "local_response",
                        "On-device llama.cpp response (${completion.tokensGenerated} tokens, ${"%.1f".format(completion.tokensPerSecond)} tok/s)",
                        m.id,
                        m.evidence,
                    )
                } else {
                    appendMessage("assistant", "Local inference failed: ${result.exceptionOrNull()?.message}", m.id)
                    addProvenance("local_inference_error", result.exceptionOrNull()?.message ?: "Unknown error", m.id, m.evidence)
                }
                localBusy = false
            }
            return
        }
        val reply = if (m.id == "union.on-device-guide") {
            "Union Guide (on-device, deterministic): I can help plan v0.2.0 work. No network used. You asked: ${text.take(120)}"
        } else {
            "This model is unavailable in this build. No simulated response."
        }
        appendMessage("user", text, m.id)
        appendMessage("assistant", reply, m.id)
        addProvenance("response", if (m.id=="union.on-device-guide") "Local deterministic response" else "Blocked unavailable model", m.id, m.evidence)
    }

    val localPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            localBusy = true
            runCatching { withContext(Dispatchers.IO) { LocalModelStore.import(ctx, uri) } }
                .onSuccess { imported ->
                    localState = imported
                    expectedSha = imported.expectedSha256
                    localStatus = "Acquired ${imported.name ?: "GGUF"} (${imported.sizeBytes / (1024 * 1024)} MB) — verify before install"
                    addProvenance(
                        "local_acquired",
                        "Imported ${imported.sizeBytes} bytes; SHA-256 ${imported.sha256 ?: "unknown"}",
                        "local.llama-cpp",
                        "experimental",
                    )
                }
                .onFailure { localStatus = "Import failed — ${it.message}" }
            localBusy = false
        }
    }

    LaunchedEffect(Unit) {
        val s = LocalModelStore.load(ctx)
        if (s.installed && stored?.id == "local.llama-cpp" && LocalModelStore.modelFile(ctx).exists()) {
            if (!Build.SUPPORTED_ABIS.contains("arm64-v8a")) {
                localStatus = "Installed but blocked — arm64-v8a required."
            } else {
                val gate = localGate()
                if (!gate.optBoolean("allowed")) {
                    localStatus = "Installed but blocked — ${gate.optString("reason")}"
                } else {
                    localBusy = true
                    val result = LocalLlamaEngine.load(
                        LocalModelStore.modelFile(ctx).absolutePath,
                        gate.optLong("max_model_bytes"),
                    )
                    localStatus = if (result.isSuccess) "Restored — ${result.getOrNull()}" else "Restore failed — ${result.exceptionOrNull()?.message}"
                    localBusy = false
                }
            }
        }
    }

    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("AI", fontSize = 14.sp, color = Color(0xFFC8B8FF), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("Model freedom,\nmade truthful.", fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Text("Provider, runtime, lifecycle, evidence, and data disclosure are shown before use.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(models) { model ->
            val color = when (model.evidence) { "implemented" -> Color(0xFF8CE0B0); "experimental" -> Color(0xFFF4C77A); else -> Color(0xFFFF9BAA) }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(model.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text(model.evidence, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                    Text("${model.provider} · ${model.runtime} · ${model.lifecycle}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    Text(model.disclosure, fontSize = 14.sp)
                    if (model.id == "remote.openai-compatible") {
                        RemoteModelConfigFields(
                            endpoint = endpoint,
                            onEndpoint = { endpoint = it },
                            model = remoteModel,
                            onModel = { remoteModel = it },
                            apiKey = apiKey,
                            onApiKey = { apiKey = it }
                        )
                    }
                    if (model.id == "local.llama-cpp") {
                        Text("Bring your own GGUF · CPU/NEON · arm64-v8a · no network", fontSize = 12.sp, color = Color(0xFFF4C77A))
                        Text(localStatus, fontSize = 13.sp)
                        localState.sha256?.let { Text("SHA-256: ${it.take(24)}…", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        OutlinedTextField(
                            value = expectedSha,
                            onValueChange = { expectedSha = it },
                            label = { Text("Expected SHA-256 (optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { localPicker.launch(arrayOf("*/*")) }, enabled = !localBusy, modifier = Modifier.weight(1f)) { Text("Import GGUF") }
                            OutlinedButton(onClick = { verifyAndInstallLocal() }, enabled = localState.sha256 != null && !localBusy, modifier = Modifier.weight(1f)) { Text("Verify + install") }
                            OutlinedButton(onClick = { removeLocal() }, enabled = localState.sha256 != null && !localBusy, modifier = Modifier.weight(1f)) { Text("Remove") }
                        }
                        if (localBusy) CircularProgressIndicator(Modifier.height(20.dp))
                    }
                    Button(
                        onClick = { activate(model) },
                        enabled = model.available && (model.id != "local.llama-cpp" || localState.installed),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (!model.available) "Unavailable"
                            else if (model.id == "local.llama-cpp" && !localState.installed) "Install first"
                            else if (selected == model.id) "Active"
                            else "Activate"
                        )
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1828)), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Chat shell", fontWeight = FontWeight.SemiBold)
                    Text(active?.let { "Active: ${it.name} · ${it.evidence}" } ?: "No active model", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(active?.disclosure ?: "Select an available model to see data disclosure.", fontSize = 13.sp)
                    messages.takeLast(6).forEach { (role, text) ->
                        Text("${role.uppercase()}: $text", fontSize = 13.sp, color = if (role=="user") MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedTextField(value = chatInput, onValueChange = { chatInput = it }, label = { Text("Message") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = { send() }, enabled = active != null && !localBusy, modifier = Modifier.fillMaxWidth()) { Text(if (localBusy) "Working…" else "Send") }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1828)), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Provenance (persisted)", fontWeight = FontWeight.SemiBold)
                    if (provenance.isEmpty()) Text("No actions yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    provenance.takeLast(8).forEach { p ->
                        Text("${p.kind}: ${p.detail}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    pendingDisclosure?.let { outbound ->
        AlertDialog(
            onDismissRequest = { pendingDisclosure = null },
            title = { Text("Confirm external send") },
            text = {
                Text(
                    "This sends one message (${outbound.length} characters) to ${endpoint.trim()} using model ${remoteModel.trim()}.\n\n" +
                        "Your prompt will leave this device. Union does not relay or store it. Only the configured provider handles this request.\n\n" +
                        "Preview: ${outbound.take(160)}${if (outbound.length > 160) "…" else ""}"
                )
            },
            confirmButton = {
                Button(onClick = {
                    val text = outbound
                    pendingDisclosure = null
                    active?.let { performRemoteSend(it, text) }
                }) { Text("Send once") }
            },
            dismissButton = { OutlinedButton(onClick = { pendingDisclosure = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun RemoteModelConfigFields(
    endpoint: String,
    onEndpoint: (String) -> Unit,
    model: String,
    onModel: (String) -> Unit,
    apiKey: String,
    onApiKey: (String) -> Unit
) {
    Text("Explicit per-message confirmation is required. No relay is used.", fontSize = 12.sp, color = Color(0xFFF4C77A))
    OutlinedTextField(value = endpoint, onValueChange = onEndpoint, label = { Text("Endpoint URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    OutlinedTextField(value = model, onValueChange = onModel, label = { Text("Provider model id") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
    OutlinedTextField(
        value = apiKey,
        onValueChange = onApiKey,
        label = { Text("API key (optional, Keystore-encrypted on save)") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        visualTransformation = PasswordVisualTransformation()
    )
}

@Composable
fun YouScreen() {
    val ctx = LocalContext.current
    var passphrase by remember { mutableStateOf("") }
    var report by remember { mutableStateOf<ImportReport?>(null) }
    var hasIdentity by remember { mutableStateOf(Vault.hasIdentity(ctx)) }
    var hasKeyring by remember { mutableStateOf(Vault.hasKeyring(ctx)) }
    var audit by remember { mutableStateOf(ProvenanceLedger.recent(ctx, 12)) }
    var recordCount by remember { mutableStateOf(RecordStore.loadAll(ctx).size) }
    val p2pScope = rememberCoroutineScope()
    var p2pStatus by remember { mutableStateOf("Not started") }
    var ownTicket by remember { mutableStateOf("") }
    var peerTicket by remember { mutableStateOf("") }
    var p2pPayload by remember { mutableStateOf("") }
    var p2pBusy by remember { mutableStateOf(false) }
    var payProcessor by remember { mutableStateOf("stripe") }
    var paySecret by remember { mutableStateOf(SecretVault.loadPaymentSecret(ctx)) }
    var payAmount by remember { mutableStateOf("100") }
    var payCurrency by remember { mutableStateOf("usd") }
    var payEmail by remember { mutableStateOf("") }
    var payResult by remember { mutableStateOf<PaymentResult?>(null) }
    var payBusy by remember { mutableStateOf(false) }
    val payScope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (text != null) report = BackupImport.inspectOrImport(text, passphrase)
        }
    }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("You", fontSize = 14.sp, color = Color(0xFFC8B8FF), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("Identity, records,\nand control.", fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Identity vault", fontWeight = FontWeight.SemiBold)
                    Text(if (hasIdentity) "Identity present in Android Keystore-backed vault. Keyring: ${if (hasKeyring) "present" else "absent"}." else "No local identity found. Create or import a v0.1 backup.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "New identity creation: Unavailable — real Ed25519/X25519 key generation is not wired. Restore a v0.1 recovery backup to use a verified identity.",
                        fontSize = 12.sp,
                        color = Color(0xFFFF9BAA),
                    )
                    OutlinedButton(onClick = { Vault.clear(ctx); hasIdentity = false; hasKeyring = false }) { Text("Clear local vault") }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Import v0.1.0 backup", fontWeight = FontWeight.SemiBold)
                    Text("Decrypts union.backup.v1 locally. You choose merge or replace before applying.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(value = passphrase, onValueChange = { passphrase = it }, label = { Text("Backup passphrase") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(onClick = { picker.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Select backup file") }
                    report?.let { r ->
                        val c = if (r.ok) Color(0xFF8CE0B0) else Color(0xFFFF9BAA)
                        Text(r.message, color = c, fontWeight = FontWeight.Medium)
                        Text("schema=${r.schema ?: "unknown"} identity=${r.identityPresent} keyring=${r.keyringPresent} records=${r.recordsCount}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (r.ok && r.payloadJson != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    val apply = RecordStore.importBackupPayload(ctx, r.payloadJson, replace = false)
                                    recordCount = RecordStore.loadAll(ctx).size
                                    audit = ProvenanceLedger.recent(ctx, 12)
                                    report = r.copy(message = apply.message)
                                }) { Text("Merge") }
                                OutlinedButton(onClick = {
                                    val apply = RecordStore.importBackupPayload(ctx, r.payloadJson, replace = true)
                                    recordCount = RecordStore.loadAll(ctx).size
                                    audit = ProvenanceLedger.recent(ctx, 12)
                                    report = r.copy(message = apply.message)
                                }) { Text("Replace") }
                            }
                            if (r.identityJson != null && r.keyringJson != null) {
                                Button(
                                    onClick = {
                                        if (!UnionCoreBridge.validateIdentityKeyring(r.identityJson, r.keyringJson)) {
                                            report = r.copy(message = "Identity/keyring consistency check failed; nothing restored.")
                                        } else {
                                            Vault.saveIdentity(ctx, r.identityJson)
                                            Vault.saveKeyring(ctx, r.keyringJson)
                                            hasIdentity = true
                                            hasKeyring = true
                                            ProvenanceLedger.record(ctx, ProvenanceEntry(kind = "identity_restored", modelId = null, evidence = "implemented", detail = "v0.1 identity and keyring restored into Keystore-backed vault."))
                                            audit = ProvenanceLedger.recent(ctx, 12)
                                            report = r.copy(message = "Identity/keyring restored to local encrypted vault.")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Restore identity + keyring") }
                            }
                            Text("Local records: $recordCount", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1828)), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Local data + audit", fontWeight = FontWeight.SemiBold)
                    Text("SQLite records: $recordCount · provenance entries are persisted locally.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                    audit.takeLast(6).forEach { p -> Text("${p.kind}: ${p.detail}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Peer-to-peer sync (iroh)", fontWeight = FontWeight.SemiBold)
                    Text("Encrypted QUIC over direct addresses. No account, mandatory server, or relay. Exchange tickets explicitly with a trusted peer.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(p2pStatus, fontSize = 13.sp, color = Color(0xFFF4C77A))
                    if (ownTicket.isNotBlank()) Text("Your ticket: ${ownTicket.take(90)}…", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            p2pBusy = true
                            p2pScope.launch(Dispatchers.IO) {
                                val r = runCatching { JSONObject(UnionCoreBridge.p2pStart()) }.getOrElse { JSONObject() }
                                val ok = r.optBoolean("ok")
                                p2pStatus = if (ok) "Active · ${r.optString("node_id")}" else "Start failed: ${r.optString("error", "unknown error")}"
                                ownTicket = if (ok) r.optJSONObject("endpoint_addr")?.toString() ?: "" else ""
                                p2pBusy = false
                            }
                        }, enabled = !p2pBusy, modifier = Modifier.weight(1f)) { Text("Start") }
                        OutlinedButton(onClick = {
                            val arr = JSONArray()
                            RecordStore.loadAll(ctx).forEach { rec ->
                                arr.put(JSONObject().put("id", rec.id).put("type", rec.kind).put("payload", rec.payload).put("updatedAt", rec.updatedAtMs))
                            }
                            p2pPayload = JSONObject().put("schema", "union.p2p.v1").put("records", arr).toString()
                            p2pStatus = "Prepared ${arr.length()} records for sharing"
                        }, modifier = Modifier.weight(1f)) { Text("Share records") }
                    }
                    OutlinedTextField(value = peerTicket, onValueChange = { peerTicket = it }, label = { Text("Peer endpoint ticket (JSON)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(value = p2pPayload, onValueChange = { p2pPayload = it }, label = { Text("Payload (JSON)") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            p2pBusy = true
                            p2pScope.launch(Dispatchers.IO) {
                                val b64 = Base64.encodeToString(p2pPayload.toByteArray(StandardCharsets.UTF_8), Base64.NO_WRAP)
                                val r = runCatching { JSONObject(UnionCoreBridge.p2pSend(peerTicket.trim(), b64)) }.getOrElse { JSONObject() }
                                p2pStatus = if (r.optBoolean("ok")) "Sent ${r.optInt("bytes")} bytes" else "Send failed: ${r.optString("error", "unknown error")}"
                                p2pBusy = false
                            }
                        }, enabled = !p2pBusy && peerTicket.isNotBlank() && p2pPayload.isNotBlank(), modifier = Modifier.weight(1f)) { Text("Send") }
                        OutlinedButton(onClick = {
                            p2pBusy = true
                            p2pScope.launch(Dispatchers.IO) {
                                val r = runCatching { JSONObject(UnionCoreBridge.p2pReceive(60000u)) }.getOrElse { JSONObject() }
                                if (r.optBoolean("ok")) {
                                    val raw = String(Base64.decode(r.optString("payload_b64"), Base64.NO_WRAP), StandardCharsets.UTF_8)
                                    val obj = runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
                                    val records = obj.optJSONArray("records") ?: JSONArray()
                                    val backup = JSONObject().put("schema", "union.backup.v1").put("records", records).toString()
                                    val applied = RecordStore.importBackupPayload(ctx, backup, false)
                                    p2pPayload = raw
                                    recordCount = RecordStore.loadAll(ctx).size
                                    audit = ProvenanceLedger.recent(ctx, 12)
                                    p2pStatus = "Received from ${r.optString("peer")} · ${applied.message}"
                                } else {
                                    p2pStatus = "Receive failed: ${r.optString("error", "unknown error")}"
                                }
                                p2pBusy = false
                            }
                        }, enabled = !p2pBusy, modifier = Modifier.weight(1f)) { Text("Receive (60s)") }
                    }
                    if (p2pBusy) CircularProgressIndicator(Modifier.height(20.dp))
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Economy — test mode only", fontWeight = FontWeight.SemiBold)
                    Text("Live money is unavailable. Only Stripe sk_test_ and Flutterwave FLWSECK_TEST- keys are accepted. Keys are stored in the Android Keystore-encrypted vault and never bundled or written to provenance.", fontSize = 13.sp, color = Color(0xFFF4C77A))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { payProcessor = "stripe" }, modifier = Modifier.weight(1f)) { Text(if (payProcessor == "stripe") "Stripe ✓" else "Stripe") }
                        OutlinedButton(onClick = { payProcessor = "flutterwave" }, modifier = Modifier.weight(1f)) { Text(if (payProcessor == "flutterwave") "Flutterwave ✓" else "Flutterwave") }
                    }
                    OutlinedTextField(value = paySecret, onValueChange = { paySecret = it }, label = { Text("Test secret key") }, modifier = Modifier.fillMaxWidth(), singleLine = true, visualTransformation = PasswordVisualTransformation())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { SecretVault.savePaymentSecret(ctx, paySecret) }, modifier = Modifier.weight(1f)) { Text("Save key") }
                        OutlinedButton(onClick = { SecretVault.clearPaymentSecret(ctx); paySecret = "" }, modifier = Modifier.weight(1f)) { Text("Clear key") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = payAmount, onValueChange = { payAmount = it }, label = { Text(if (payProcessor == "stripe") "Amount (cents)" else "Amount") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = payCurrency, onValueChange = { payCurrency = it }, label = { Text("Currency") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    if (payProcessor == "flutterwave") {
                        OutlinedTextField(value = payEmail, onValueChange = { payEmail = it }, label = { Text("Customer email") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                    Button(onClick = {
                        val amount = payAmount.toIntOrNull() ?: 0
                        payBusy = true
                        payScope.launch(Dispatchers.IO) {
                            val result = if (payProcessor == "stripe") {
                                PaymentClient.createStripeTestIntent(paySecret, amount, payCurrency, "Union test intent")
                            } else {
                                PaymentClient.createFlutterwaveTestCharge(paySecret, amount, payCurrency, payEmail, "union-test-${System.currentTimeMillis()}")
                            }
                            payResult = result
                            ProvenanceLedger.record(ctx, ProvenanceEntry(
                                kind = "payment_test",
                                modelId = null,
                                evidence = "experimental",
                                detail = "${result.processor} test mode: ok=${result.ok}, ref=${result.reference}, ${result.detail}",
                            ))
                            audit = ProvenanceLedger.recent(ctx, 12)
                            payBusy = false
                        }
                    }, enabled = !payBusy && paySecret.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text(if (payBusy) "Working…" else "Create test payment") }
                    payResult?.let { r ->
                        Text("${r.processor} · ${r.mode} · ref=${r.reference.ifBlank { "none" }}", fontSize = 12.sp, color = if (r.ok) Color(0xFF8CE0B0) else Color(0xFFFF9BAA))
                        Text(r.detail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (payBusy) CircularProgressIndicator(Modifier.height(20.dp))
                }
            }
        }
    }
}
