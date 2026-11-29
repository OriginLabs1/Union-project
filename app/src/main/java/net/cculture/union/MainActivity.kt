package net.cculture.union

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { UnionApp() }
    }
}

private enum class Tab(val label: String) { Home("Home"), AI("AI"), You("You") }

@Composable
fun UnionApp() {
    val colors = darkColorScheme(
        primary = Color(0xFFC8B8FF),
        onPrimary = Color(0xFF1A102A),
        surface = Color(0xFF111018),
        onSurface = Color(0xFFF5F1EA),
        surfaceVariant = Color(0xFF1C1A24),
        onSurfaceVariant = Color(0xFFCFC8BE),
        outline = Color(0xFF3A3745),
        background = Color(0xFF0B0A10)
    )
    MaterialTheme(colorScheme = colors) {
        var tab by remember { mutableStateOf(Tab.Home) }
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = Color(0xFF15131C), tonalElevation = 0.dp) {
                    NavigationBarItem(selected = tab == Tab.Home, onClick = { tab = Tab.Home },
                        icon = { Icon(Icons.Outlined.Home, null) }, label = { Text("Home") })
                    NavigationBarItem(selected = tab == Tab.AI, onClick = { tab = Tab.AI },
                        icon = { Icon(Icons.Outlined.AutoAwesome, null) }, label = { Text("AI") })
                    NavigationBarItem(selected = tab == Tab.You, onClick = { tab = Tab.You },
                        icon = { Icon(Icons.Outlined.Person, null) }, label = { Text("You") })
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).background(
                Brush.verticalGradient(listOf(Color(0xFF171326), Color(0xFF0B0A10), Color(0xFF0B0A10)))
            )) {
                when (tab) {
                    Tab.Home -> HomeScreen()
                    Tab.AI -> AiScreen()
                    Tab.You -> YouScreen()
                }
            }
        }
    }
}

@Composable
fun HomeScreen() {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("Union", fontSize = 14.sp, color = Color(0xFFC8B8FF), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("One connected\nenvironment.", fontSize = 38.sp, lineHeight = 42.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Text("Local-first. Truthful. Yours.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        item { StatusCard() }
        item { SectionTitle("What matters now") }
        item { ActionCard("Set up your model", "Choose a truthful model/provider/runtime. No simulated capabilities.", "Required") }
        item { ActionCard("Import v0.1.0 backup", "Bring your identity and records into Union v0.2.0.", "Planned") }
        item { ActionCard("Review privacy", "See what stays on device and what leaves only with your consent.", "Implemented") }
    }
}

@Composable
fun StatusCard() {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1828)), shape = RoundedCornerShape(28.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Foundation status", fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
            StatusRow("Rust core", "Bootstrapped", Color(0xFF8CE0B0))
            StatusRow("Native Android UI", "In progress", Color(0xFFF4C77A))
            StatusRow("Local model runtime", "Unavailable", Color(0xFFFF9BAA))
            StatusRow("P2P transport", "Unavailable", Color(0xFFFF9BAA))
        }
    }
}

@Composable
fun StatusRow(label: String, value: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(10.dp))
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, color = color, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
}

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

data class ModelCard(val name: String, val provider: String, val runtime: String, val evidence: String, val detail: String, val available: Boolean)

@Composable
fun AiScreen() {
    val models = listOf(
        ModelCard("Union Guide", "Union (on device)", "on-device-guide", "Implemented", "Deterministic, local, no network. No model weights.", true),
        ModelCard("OpenAI-compatible endpoint", "User-configured", "openai-compatible-http", "Experimental", "Configure URL/model/key. Data leaves device only when you use it.", true),
        ModelCard("Local GGUF model (llama.cpp)", "Local runtime", "llama-cpp", "Unavailable", "Local runtime not integrated in this build.", false),
    )
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("AI", fontSize = 14.sp, color = Color(0xFFC8B8FF), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("Model freedom,\nmade truthful.", fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Text("Every model shows provider, runtime, lifecycle, evidence, capabilities, and data disclosure.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(models) { ModelRow(it) }
    }
}

@Composable
fun ModelRow(model: ModelCard) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(model.name, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                val color = when (model.evidence) { "Implemented" -> Color(0xFF8CE0B0); "Experimental" -> Color(0xFFF4C77A); else -> Color(0xFFFF9BAA) }
                Text(model.evidence, color = color, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            Text("${model.provider} · ${model.runtime}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            Text(model.detail, fontSize = 14.sp)
            Button(onClick = {}, enabled = model.available, modifier = Modifier.fillMaxWidth()) {
                Text(if (model.available) "Configure / Activate" else "Unavailable")
            }
        }
    }
}

@Composable
fun YouScreen() {
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 20.dp), contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Text("You", fontSize = 14.sp, color = Color(0xFFC8B8FF), fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Text("Identity, records,\nand control.", fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold)
        }
        item { ActionCard("Identity", "Local keys, consent, backup/import. No account required.", "Planned") }
        item { ActionCard("Economy", "Activation, reactivation, Joy/Giving records. Test mode must be explicit.", "Planned") }
        item { ActionCard("Operations", "Relay, audit, provenance, storage, diagnostics.", "Planned") }
    }
}
