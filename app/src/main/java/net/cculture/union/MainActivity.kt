package net.cculture.union

import android.os.Bundle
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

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
            Text("Local-first. Truthful. Native.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { StatusCard(models, native) }
        item { SectionTitle("What matters now") }
        item { ActionCard("Model Manager", "Pick a model by identity, runtime, evidence, and data disclosure. No simulated availability.", "P0") }
        item { ActionCard("Import v0.1.0 backup", "Bring identity and records forward with an import report.", "In progress") }
    }
}

@Composable
fun StatusCard(models: List<ModelUi>, native: Boolean) {
    val impl = models.count { it.evidence == "implemented" }
    val exp = models.count { it.evidence == "experimental" }
    val unav = models.count { it.evidence == "unavailable" }
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1828)), shape = RoundedCornerShape(28.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Foundation status", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            StatusRow("Rust core", if (native) "Native loaded" else "Fallback bridge", if (native) Color(0xFF8CE0B0) else Color(0xFFF4C77A))
            StatusRow("Model catalog", "$impl implemented · $exp experimental · $unav unavailable", Color(0xFFC8B8FF))
            StatusRow("Local inference", "Unavailable", Color(0xFFFF9BAA))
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
    var selected by remember { mutableStateOf(models.firstOrNull { it.available }?.id) }
    var endpoint by remember { mutableStateOf("") }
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
                    if (model.id == "remote.openai-compatible" && model.available) {
                        OutlinedTextField(value = endpoint, onValueChange = { endpoint = it }, label = { Text("Endpoint URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    }
                    Button(onClick = { if (model.available) selected = model.id }, enabled = model.available, modifier = Modifier.fillMaxWidth()) {
                        Text(if (!model.available) "Unavailable" else if (selected == model.id) "Active" else "Activate")
                    }
                }
            }
        }
        item {
            val active = models.find { it.id == selected }
            Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1828)), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Active model provenance", fontWeight = FontWeight.SemiBold)
                    Text(active?.let { "${it.name} · ${it.evidence} · ${it.provider}" } ?: "No active model", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(active?.disclosure ?: "Select an available model to see data disclosure.", fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun YouScreen() {
    val ctx = LocalContext.current
    var passphrase by remember { mutableStateOf("") }
    var report by remember { mutableStateOf<ImportReport?>(null) }
    var hasIdentity by remember { mutableStateOf(Vault.hasIdentity(ctx)) }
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
                    Text(if (hasIdentity) "Identity present in Android Keystore-backed vault." else "No local identity found. Create or import a v0.1 backup.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val id = JSONObject().put("did", "did:union:pending-${System.currentTimeMillis()}").put("createdAt", System.currentTimeMillis()).toString()
                            Vault.saveIdentity(ctx, id); hasIdentity = true
                        }) { Text(if (hasIdentity) "Identity stored" else "Create local identity") }
                        OutlinedButton(onClick = { Vault.clear(ctx); hasIdentity = false }) { Text("Clear") }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Import v0.1.0 backup", fontWeight = FontWeight.SemiBold)
                    Text("Decrypts union.backup.v1 locally and shows an import report. Full record merge is next.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(value = passphrase, onValueChange = { passphrase = it }, label = { Text("Backup passphrase") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(onClick = { picker.launch(arrayOf("application/json", "*/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Select backup file") }
                    report?.let {
                        val c = if (it.ok) Color(0xFF8CE0B0) else Color(0xFFFF9BAA)
                        Text(it.message, color = c, fontWeight = FontWeight.Medium)
                        Text("schema=${it.schema ?: "unknown"} identity=${it.identityPresent} keyring=${it.keyringPresent} records=${it.recordsCount}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { ActionCard("Economy", "Activation, reactivation, Joy/Giving records. Test mode must be explicit.", "Planned") }
        item { ActionCard("Operations", "Relay, audit, provenance, storage, diagnostics.", "Planned") }
    }
}
