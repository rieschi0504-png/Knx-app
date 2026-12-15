package de.sraufzug.knx.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.lifecycleScope
import de.sraufzug.knx.data.AppConfig
import de.sraufzug.knx.data.ConfigRepository
import de.sraufzug.knx.ui.Amber
import de.sraufzug.knx.ui.Category
import de.sraufzug.knx.ui.KnxTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Erscheint beim Platzieren eines Widgets und später über „Widget lange drücken → Einstellungen“. */
class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appWidgetId = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val resultIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_CANCELED, resultIntent)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val providerClass = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)?.provider?.className
        val kind = when (providerClass) {
            RoomWidgetReceiver::class.java.name -> WidgetKind.ROOM
            FavoritesWidgetReceiver::class.java.name -> WidgetKind.FAVORITES
            HouseWidgetReceiver::class.java.name -> WidgetKind.HOUSE
            else -> WidgetKind.DEVICE
        }
        val app = ConfigRepository(this).load()
        val initial = (WidgetStore.load(this, appWidgetId) ?: WidgetConfig(kind)).copy(kind = kind)

        enableEdgeToEdge()
        setContent {
            KnxTheme {
                WidgetConfigScreen(
                    kind = kind,
                    app = app,
                    initial = initial,
                    onCancel = { finish() },
                    onSave = { config -> save(appWidgetId, config, resultIntent) },
                )
            }
        }
    }

    private fun save(appWidgetId: Int, config: WidgetConfig, resultIntent: Intent) {
        WidgetStore.save(this, appWidgetId, config)
        val appContext = applicationContext
        lifecycleScope.launch {
            val glanceId = GlanceAppWidgetManager(appContext).getGlanceIdBy(appWidgetId)
            WidgetUpdater.update(appContext, WidgetUpdater.widgetFor(config.kind), glanceId)
            setResult(RESULT_OK, resultIntent)
            finish()
        }
        // Status der gewählten Geräte gleich frisch vom Bus holen
        val ids = when (config.kind) {
            WidgetKind.ROOM -> ConfigRepository(appContext).load().rooms
                .firstOrNull { it.id == config.roomId }?.devices?.map { it.id }.orEmpty()
            else -> config.deviceIds
        }
        if (ids.isNotEmpty()) {
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                WidgetKnx.perform(appContext, ids, WidgetKnx.OP_REFRESH)
                WidgetUpdater.updateAll(appContext)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WidgetConfigScreen(
    kind: WidgetKind,
    app: AppConfig,
    initial: WidgetConfig,
    onCancel: () -> Unit,
    onSave: (WidgetConfig) -> Unit,
) {
    var deviceIds by remember { mutableStateOf(initial.deviceIds) }
    var roomId by remember { mutableStateOf(initial.roomId ?: app.rooms.firstOrNull()?.id) }
    var category by remember { mutableStateOf(initial.category) }
    var style by remember { mutableStateOf(initial.style) }
    var showTitle by remember { mutableStateOf(initial.showTitle) }
    var title by remember { mutableStateOf(initial.title) }

    val valid = when (kind) {
        WidgetKind.DEVICE -> deviceIds.size == 1
        WidgetKind.ROOM -> roomId != null
        WidgetKind.FAVORITES -> deviceIds.isNotEmpty()
        WidgetKind.HOUSE -> true
    }
    val heading = when (kind) {
        WidgetKind.DEVICE -> "Widget: Gerät"
        WidgetKind.ROOM -> "Widget: Raum"
        WidgetKind.FAVORITES -> "Widget: Favoriten"
        WidgetKind.HOUSE -> "Widget: Ganzes Haus"
    }
    val noDevices = app.rooms.all { it.devices.isEmpty() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(heading) },
                navigationIcon = {
                    IconButton(onClick = onCancel) { Icon(Icons.Filled.Close, contentDescription = "Abbrechen") }
                },
                actions = {
                    TextButton(
                        enabled = valid,
                        onClick = {
                            onSave(
                                WidgetConfig(
                                    kind = kind,
                                    deviceIds = if (kind == WidgetKind.ROOM) emptyList() else deviceIds,
                                    roomId = if (kind == WidgetKind.ROOM) roomId else null,
                                    category = category,
                                    style = style,
                                    showTitle = showTitle,
                                    title = title.trim(),
                                ),
                            )
                        },
                    ) { Text("Fertig") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        ) {
            if (noDevices) {
                item {
                    Text(
                        "Es sind noch keine Geräte angelegt. Öffne zuerst die App KNX Zuhause und lege Räume und Geräte an.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                }
            }

            when (kind) {
                WidgetKind.DEVICE, WidgetKind.FAVORITES -> {
                    item {
                        Section(if (kind == WidgetKind.DEVICE) "Gerät wählen" else "Geräte wählen (bis zu 6)")
                    }
                    app.rooms.filter { it.devices.isNotEmpty() }.forEach { room ->
                        item(key = "room-${room.id}") { SubHeading(room.name) }
                        items(room.devices, key = { it.id }) { d ->
                            val selected = d.id in deviceIds
                            ChoiceRow(
                                label = d.name.ifBlank { "Ohne Namen" },
                                sub = d.type.label,
                                selected = selected,
                                multi = kind == WidgetKind.FAVORITES,
                            ) {
                                deviceIds = when {
                                    kind == WidgetKind.DEVICE -> listOf(d.id)
                                    selected -> deviceIds - d.id
                                    deviceIds.size < 6 -> deviceIds + d.id
                                    else -> deviceIds
                                }
                            }
                        }
                    }
                }
                WidgetKind.HOUSE -> {
                    item {
                        Text(
                            "Schaltet alle Lichter und fährt alle Jalousien, die in der App angelegt sind.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                }
                WidgetKind.ROOM -> {
                    item { Section("Raum") }
                    items(app.rooms, key = { it.id }) { r ->
                        ChoiceRow(r.name, "${r.devices.size} Geräte", roomId == r.id, multi = false) { roomId = r.id }
                    }
                    item { Section("Anzeigen") }
                    val options = listOf(WidgetConfig.CATEGORY_ALL to "Alle Geräte") + Category.entries.map { it.name to it.title }
                    items(options) { (key, label) ->
                        ChoiceRow(label, null, category == key, multi = false) { category = key }
                    }
                }
            }

            item { Section("Aussehen") }
            items(WidgetStyle.entries) { s ->
                ChoiceRow(s.label, null, style == s, multi = false) { style = s }
            }
            if (kind != WidgetKind.DEVICE) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Titel anzeigen", modifier = Modifier.weight(1f))
                        Switch(checked = showTitle, onCheckedChange = { showTitle = it })
                    }
                }
            }
            item {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (kind == WidgetKind.DEVICE) "Eigener Name (optional)" else "Eigener Titel (optional)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                )
            }
            item {
                Text(
                    "Tipp: Später änderst du alles über „Widget lange drücken → Einstellungen“.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun Section(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        color = Amber,
        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun SubHeading(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
    )
}

@Composable
private fun ChoiceRow(label: String, sub: String?, selected: Boolean, multi: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (multi) Checkbox(checked = selected, onCheckedChange = null) else RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label)
            if (sub != null) {
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
