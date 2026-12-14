package de.sraufzug.knx.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import kotlin.math.roundToInt
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.sraufzug.knx.AppViewModel
import de.sraufzug.knx.data.AppConfig
import de.sraufzug.knx.data.Device
import de.sraufzug.knx.data.DeviceType
import de.sraufzug.knx.data.Room
import de.sraufzug.knx.knx.Dpt
import de.sraufzug.knx.knx.ConnectionState

private data class TileEdit(val roomId: String, val category: Category, val title: String, val deviceCount: Int)

private val CATEGORY_TILE_HEIGHT = 110.dp

private data class RoomEdit(val roomId: String?, val name: String)
private data class DeviceEdit(val roomId: String, val device: Device, val isNew: Boolean, val category: Category)

private fun categoryOf(device: Device): Category = Category.entries.first { device.type in it.types }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KnxApp(vm: AppViewModel) {
    val config by vm.config.collectAsStateWithLifecycle()
    val connection by vm.connection.collectAsStateWithLifecycle()
    val values by vm.values.collectAsStateWithLifecycle()
    val message by vm.message.collectAsStateWithLifecycle()

    var showSettings by rememberSaveable { mutableStateOf(false) }
    var editMode by rememberSaveable { mutableStateOf(false) }
    var roomIndex by rememberSaveable { mutableIntStateOf(0) }
    var roomOpen by rememberSaveable { mutableStateOf(false) }
    var controlDeviceId by remember { mutableStateOf<String?>(null) }
    var deviceEdit by remember { mutableStateOf<DeviceEdit?>(null) }
    var roomEdit by remember { mutableStateOf<RoomEdit?>(null) }
    var tileEdit by remember { mutableStateOf<TileEdit?>(null) }
    var addTileRoomId by remember { mutableStateOf<String?>(null) }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        val m = message
        if (m != null) {
            snackbar.showSnackbar(m)
            vm.clearMessage()
        }
    }

    if (showSettings) {
        BackHandler { showSettings = false }
        SettingsScreen(vm = vm, config = config, connection = connection, onBack = { showSettings = false })
        return
    }

    val rooms = config.rooms
    val index = if (rooms.isEmpty()) 0 else roomIndex.coerceIn(0, rooms.size - 1)
    val openRoom = if (roomOpen) rooms.getOrNull(index) else null

    // Zurück: erst Bearbeiten beenden, dann Raum schließen
    BackHandler(enabled = openRoom != null) { roomOpen = false }
    BackHandler(enabled = editMode) { editMode = false }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Column(
                        modifier = if (openRoom != null && editMode) {
                            Modifier.clickable { roomEdit = RoomEdit(openRoom.id, openRoom.name) }
                        } else {
                            Modifier
                        },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                openRoom?.name ?: "KNX Zuhause",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                            if (openRoom != null && editMode) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Filled.Edit, contentDescription = "Raum bearbeiten", modifier = Modifier.size(16.dp))
                            }
                        }
                        ConnectionLabel(connection)
                    }
                },
                navigationIcon = {
                    if (openRoom != null) {
                        Row {
                            Spacer(Modifier.width(8.dp))
                            GlassIconButton(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                description = "Zur Raumübersicht",
                                onClick = { roomOpen = false },
                            )
                            Spacer(Modifier.width(4.dp))
                        }
                    }
                },
                actions = {
                    GlassIconButton(
                        icon = if (editMode) Icons.Filled.Check else Icons.Filled.Edit,
                        description = if (editMode) "Bearbeiten beenden" else "Bearbeiten",
                        tint = if (editMode) Cyan else TextBright,
                        highlighted = editMode,
                        onClick = { editMode = !editMode },
                    )
                    Spacer(Modifier.width(8.dp))
                    GlassIconButton(
                        icon = Icons.Filled.Settings,
                        description = "Einstellungen",
                        onClick = { showSettings = true },
                    )
                    Spacer(Modifier.width(8.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            ConnectionBanner(config, connection, onOpenSettings = { showSettings = true }, onRetry = vm::reconnect)

            if (rooms.isEmpty()) {
                EmptyHint(
                    text = "Noch keine Räume angelegt.",
                    button = "Raum anlegen",
                    onClick = { roomEdit = RoomEdit(null, "") },
                )
                return@Column
            }

            if (openRoom == null) {
                RoomOverview(
                    rooms = rooms,
                    values = values,
                    editMode = editMode,
                    onOpen = { i -> roomIndex = i; roomOpen = true },
                    onEdit = { r -> roomEdit = RoomEdit(r.id, r.name) },
                    onAdd = { roomEdit = RoomEdit(null, "") },
                    onAllLights = { on ->
                        Category.LIGHT.devicesIn(rooms.flatMap { it.devices }).forEach { vm.switch(it, on) }
                    },
                    onAllBlinds = { down ->
                        Category.BLIND.devicesIn(rooms.flatMap { it.devices }).forEach { vm.blindMove(it, down) }
                    },
                )
                return@Column
            }

            // Im geöffneten Raum: Wischen nach links/rechts wechselt zum nächsten Raum
            val pagerState = rememberPagerState(initialPage = index) { rooms.size }
            LaunchedEffect(pagerState.settledPage) {
                if (pagerState.settledPage in rooms.indices) roomIndex = pagerState.settledPage
            }
            LaunchedEffect(index) {
                if (pagerState.settledPage != index && index < pagerState.pageCount) pagerState.animateScrollToPage(index)
            }
            HorizontalPager(
                state = pagerState,
                key = { page -> rooms.getOrNull(page)?.id ?: page },
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val room = rooms[page]
                var selectedCategory by rememberSaveable(room.id) { mutableStateOf(Category.LIGHT) }
                val tiles = room.roomTiles()
                val missing = room.missingCategories()
                val category = tiles.firstOrNull { it.category == selectedCategory }?.category
                    ?: tiles.firstOrNull()?.category ?: Category.LIGHT
                val categoryTitle = tiles.firstOrNull { it.category == category }?.title ?: category.title
                val categoryDevices = category.devicesIn(room.devices)
                val addNew = {
                    deviceEdit = DeviceEdit(room.id, Device(type = category.types.first()), isNew = true, category = category)
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 150.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    // Große Kategorie-Kacheln: Licht · Jalousie · Temperatur (· Weitere)
                    item(key = "categories", span = { GridItemSpan(maxLineSpan) }) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            tiles.forEach { tile ->
                                val c = tile.category
                                val devs = c.devicesIn(room.devices)
                                CategoryTile(
                                    category = c,
                                    title = tile.title,
                                    summary = c.summary(devs, values),
                                    active = c.isActive(devs, values),
                                    selected = c == category,
                                    editMode = editMode,
                                    onClick = { selectedCategory = c },
                                    onEdit = { tileEdit = TileEdit(room.id, c, tile.title, devs.size) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (editMode && missing.isNotEmpty()) {
                                OutlinedCard(
                                    onClick = { addTileRoomId = room.id },
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier
                                        .width(48.dp)
                                        .height(CATEGORY_TILE_HEIGHT),
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Add, contentDescription = "Kachel hinzufügen", tint = Cyan)
                                    }
                                }
                            }
                        }
                    }

                    if (tiles.isEmpty()) {
                        item(key = "no-tiles", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                if (editMode) "Keine Kacheln in diesem Raum. Tippe auf „+“, um eine hinzuzufügen."
                                else "Keine Kacheln in diesem Raum. Tippe oben auf den Stift und dann auf „+“.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    } else {

                    // Überschrift der gewählten Kategorie mit Sammelbefehlen
                    item(key = "header-${category.name}", span = { GridItemSpan(maxLineSpan) }) {
                        CategoryHeader(
                            category = category,
                            title = categoryTitle,
                            hasDevices = categoryDevices.isNotEmpty(),
                            onAllOff = { categoryDevices.forEach { vm.switch(it, false) } },
                            onAllUp = { categoryDevices.forEach { vm.blindMove(it, down = false) } },
                            onAllDown = { categoryDevices.forEach { vm.blindMove(it, down = true) } },
                        )
                    }

                    if (categoryDevices.isEmpty()) {
                        item(key = "empty-${category.name}", span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                category.emptyText + if (editMode) " Tippe auf „${category.addLabel}“ und trag die Gruppenadressen ein."
                                else " Tippe oben auf den Stift, um etwas hinzuzufügen.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }

                    items(categoryDevices, key = { it.id }) { device ->
                            DeviceTile(
                                device = device,
                                values = values,
                                editMode = editMode,
                                onClick = {
                                    if (editMode) {
                                        deviceEdit = DeviceEdit(room.id, device, isNew = false, category = categoryOf(device))
                                    } else {
                                        when (device.type) {
                                            DeviceType.SWITCH, DeviceType.DIMMER ->
                                                vm.toggle(device, device.isActive(values))
                                            DeviceType.SCENE -> vm.triggerScene(device)
                                            DeviceType.VALUE -> Unit
                                            DeviceType.BLIND, DeviceType.THERMOSTAT -> controlDeviceId = device.id
                                        }
                                    }
                                },
                                onLongClick = {
                                    if (editMode) {
                                        deviceEdit = DeviceEdit(room.id, device, isNew = false, category = categoryOf(device))
                                    } else if (device.type != DeviceType.VALUE && device.type != DeviceType.SCENE) {
                                        controlDeviceId = device.id
                                    }
                                },
                                onMove = { delta ->
                                    val i = categoryDevices.indexOfFirst { it.id == device.id }
                                    categoryDevices.getOrNull(i + delta)?.let { other ->
                                        vm.swapDevices(room.id, device.id, other.id)
                                    }
                                },
                            )
                        }
                        // Neues Gerät nur im Bearbeiten-Modus – dort werden die Adressen eingetragen
                        if (editMode) {
                            item(key = "add-${category.name}") {
                                AddTile(category.addLabel, onClick = addNew)
                            }
                        }
                    }
                    }
            }
        }
    }

    // Steuer-Fenster (unten)
    val controlled = controlDeviceId?.let { id -> rooms.flatMap { it.devices }.firstOrNull { it.id == id } }
    if (controlled != null) {
        ControlSheet(device = controlled, values = values, vm = vm, onDismiss = { controlDeviceId = null })
    }

    deviceEdit?.let { edit ->
        DeviceEditor(
            initial = edit.device,
            isNew = edit.isNew,
            onSave = { vm.upsertDevice(edit.roomId, it); deviceEdit = null },
            onDelete = { vm.deleteDevice(edit.roomId, edit.device.id); deviceEdit = null },
            onDismiss = { deviceEdit = null },
            allowedTypes = edit.category.types,
            title = if (edit.isNew) edit.category.newTitle else "${edit.category.title} bearbeiten",
        )
    }

    tileEdit?.let { edit ->
        TileDialog(
            title = edit.title,
            defaultTitle = edit.category.title,
            deviceCount = edit.deviceCount,
            onSave = { vm.renameTile(edit.roomId, edit.category, it); tileEdit = null },
            onMove = { vm.moveTile(edit.roomId, edit.category, it) },
            onDelete = { vm.deleteTile(edit.roomId, edit.category); tileEdit = null },
            onDismiss = { tileEdit = null },
        )
    }

    addTileRoomId?.let { roomId ->
        val options = rooms.firstOrNull { it.id == roomId }?.missingCategories().orEmpty()
        AddTileDialog(
            options = options,
            onAdd = { vm.addTile(roomId, it); addTileRoomId = null },
            onDismiss = { addTileRoomId = null },
        )
    }

    roomEdit?.let { edit ->
        RoomDialog(
            initialName = edit.name,
            isNew = edit.roomId == null,
            onSave = { name ->
                if (edit.roomId == null) {
                    vm.addRoom(name)
                    roomIndex = rooms.size
                } else {
                    vm.renameRoom(edit.roomId, name)
                }
                roomEdit = null
            },
            onDelete = {
                edit.roomId?.let { vm.deleteRoom(it) }
                roomIndex = 0
                roomOpen = false
                roomEdit = null
            },
            onMove = { delta ->
                edit.roomId?.let { vm.moveRoom(it, delta) }
                roomIndex = (index + delta).coerceIn(0, (rooms.size - 1).coerceAtLeast(0))
            },
            onDismiss = { roomEdit = null },
        )
    }
}

@Composable
private fun ConnectionLabel(state: ConnectionState) {
    val (color, text) = when (state) {
        is ConnectionState.Connected -> OnlineGreen to "Verbunden (${state.individualAddress})"
        ConnectionState.Connecting -> Amber to "Verbinde …"
        is ConnectionState.Failed -> OfflineRed to "Keine Verbindung"
        ConnectionState.Disconnected -> MaterialTheme.colorScheme.onSurfaceVariant to "Getrennt"
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ConnectionBanner(
    config: AppConfig,
    state: ConnectionState,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
) {
    val text: String
    val action: String
    val onAction: () -> Unit
    when {
        config.host.isBlank() -> {
            text = "Trage zuerst die IP-Adresse deiner KNX-Schnittstelle ein."
            action = "Einstellungen"
            onAction = onOpenSettings
        }
        state is ConnectionState.Failed -> {
            text = state.message
            action = "Neu verbinden"
            onAction = onRetry
        }
        else -> return
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF3A2424)),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.WifiOff, contentDescription = null, tint = OfflineRed)
            Spacer(Modifier.width(12.dp))
            Text(text, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onAction) { Text(action) }
        }
    }
}

@Composable
private fun EmptyHint(text: String, button: String, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Button(onClick = onClick) { Text(button) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DeviceTile(
    device: Device,
    values: Values,
    editMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMove: (Int) -> Unit,
) {
    val active = device.isActive(values)
    val container = if (active) AmberPanel else Panel
    val shape = RoundedCornerShape(22.dp)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, if (active) AmberBorder else PanelBorder),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.05f)
            .glow(active, shape)
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier
                        .size(44.dp)
                        .glow(active, CircleShape, radius = 14.dp)
                        .clip(CircleShape)
                        .background(if (active) Amber.copy(alpha = 0.16f) else Cyan.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        iconFor(device.type),
                        contentDescription = null,
                        tint = if (active) Amber else Muted,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (!editMode) {
                    when (device.type) {
                        DeviceType.SWITCH -> SwitchPill(active)
                        DeviceType.DIMMER -> device.level(values)?.takeIf { active }?.let {
                            Text("${it.roundToInt()} %", style = MaterialTheme.typography.titleMedium, color = Amber)
                        } ?: SwitchPill(active)
                        else -> Unit
                    }
                }
                if (editMode) {
                    Column {
                        SmallIcon(Icons.Filled.KeyboardArrowLeft, "Nach vorne") { onMove(-1) }
                        SmallIcon(Icons.Filled.KeyboardArrowRight, "Nach hinten") { onMove(1) }
                    }
                }
            }
            Column {
                Text(
                    device.name.ifBlank { "Ohne Namen" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    device.statusText(values),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (active) Amber else Muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (device.type == DeviceType.DIMMER && active) {
                    device.level(values)?.let { LevelBar(it / 100f) }
                }
            }
        }
    }
}

@Composable
private fun SmallIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, description: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(32.dp)) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun AddTile(label: String, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Cyan.copy(alpha = 0.4f)),
        colors = CardDefaults.outlinedCardColors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.1f),
    ) {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = Cyan, modifier = Modifier.size(32.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryTile(
    category: Category,
    title: String,
    summary: String,
    active: Boolean,
    selected: Boolean,
    editMode: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Card(
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = if (selected) PanelHigh else Panel),
        border = when {
            selected -> BorderStroke(1.5.dp, Cyan)
            active -> BorderStroke(1.dp, AmberBorder)
            else -> BorderStroke(1.dp, PanelBorder)
        },
        modifier = modifier
            .height(CATEGORY_TILE_HEIGHT)
            .glow(selected, shape, color = Cyan),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Icon(
                    category.icon,
                    contentDescription = null,
                    tint = if (active) Amber else if (selected) Cyan else Muted,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.weight(1f))
                if (editMode) {
                    IconButton(onClick = onEdit, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Kachel bearbeiten", modifier = Modifier.size(18.dp))
                    }
                }
            }
            Column {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (active) Amber else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun CategoryHeader(
    category: Category,
    title: String,
    hasDevices: Boolean,
    onAllOff: () -> Unit,
    onAllUp: () -> Unit,
    onAllDown: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
        )
        if (hasDevices) {
            when (category) {
                Category.LIGHT -> PillButton("Alle aus", Amber, onAllOff)
                Category.BLIND -> {
                    PillButton("Alle auf", Cyan, onAllUp)
                    Spacer(Modifier.width(8.dp))
                    PillButton("Alle ab", Cyan, onAllDown)
                }
                Category.CLIMATE, Category.MORE -> Unit
            }
        }
    }
}

// ---------------------------------------------------------------- Raumübersicht

@Composable
private fun RoomOverview(
    rooms: List<Room>,
    values: Values,
    editMode: Boolean,
    onOpen: (Int) -> Unit,
    onEdit: (Room) -> Unit,
    onAdd: () -> Unit,
    onAllLights: (Boolean) -> Unit,
    onAllBlinds: (Boolean) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 150.dp),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "house-controls", span = { GridItemSpan(maxLineSpan) }) {
            HouseControls(rooms, values, onAllLights, onAllBlinds)
        }
        item(key = "rooms-heading", span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.Bottom) {
                Text("Räume", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Text(
                    if (rooms.size == 1) "1 Raum" else "${rooms.size} Räume",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                )
            }
        }
        itemsIndexed(rooms, key = { _, r -> r.id }) { i, room ->
            RoomCard(
                room = room,
                values = values,
                editMode = editMode,
                onClick = { if (editMode) onEdit(room) else onOpen(i) },
            )
        }
        if (editMode) {
            item(key = "add-room") { AddTile("Raum hinzufügen", onClick = onAdd) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoomCard(room: Room, values: Values, editMode: Boolean, onClick: () -> Unit) {
    val lightsOn = Category.LIGHT.devicesIn(room.devices).count { it.isActive(values) }
    val active = lightsOn > 0
    val shape = RoundedCornerShape(22.dp)
    Card(
        onClick = onClick,
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = if (active) AmberPanel else Panel),
        border = BorderStroke(1.dp, if (active) AmberBorder else PanelBorder),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.15f)
            .glow(active, shape),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (active) Amber.copy(alpha = 0.14f) else Cyan.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        roomIcon(room.name),
                        contentDescription = null,
                        tint = if (active) Amber else Muted,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (editMode) {
                    Icon(Icons.Filled.Edit, contentDescription = "Raum bearbeiten", modifier = Modifier.size(18.dp), tint = Cyan)
                } else if (lightsOn > 0) {
                    Text("● $lightsOn an", style = MaterialTheme.typography.labelMedium, color = Amber)
                }
            }
            Column {
                Text(
                    room.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    roomSummary(room, values),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (active) AmberMuted else Muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun roomSummary(room: Room, values: Values): String {
    val parts = mutableListOf<String>()
    val lights = Category.LIGHT.devicesIn(room.devices)
    if (lights.isNotEmpty()) {
        val on = lights.count { it.isActive(values) }
        parts += when (on) {
            0 -> "Licht aus"
            1 -> "1 Licht an"
            else -> "$on Lichter an"
        }
    }
    Category.CLIMATE.devicesIn(room.devices).firstNotNullOfOrNull { it.actualTemp(values) }
        ?.let { parts += "${Dpt.oneDecimal(it)} °C" }
    if (parts.isEmpty()) parts += if (room.devices.isEmpty()) "Keine Geräte" else "${room.devices.size} Geräte"
    return parts.joinToString(" · ")
}

/** Passendes Symbol nach Raumname. */
private fun roomIcon(name: String): androidx.compose.ui.graphics.vector.ImageVector {
    val n = name.lowercase()
    return when {
        "küche" in n || "kueche" in n -> Icons.Filled.Kitchen
        "bad" in n || "wc" in n || "dusche" in n -> Icons.Filled.Bathtub
        "schlaf" in n -> Icons.Filled.Hotel
        "kind" in n -> Icons.Filled.ChildCare
        "wohn" in n -> Icons.Filled.Weekend
        "büro" in n || "buero" in n || "arbeit" in n -> Icons.Filled.Computer
        "garten" in n || "terrasse" in n || "balkon" in n -> Icons.Filled.LocalFlorist
        "garage" in n || "carport" in n -> Icons.Filled.DirectionsCar
        else -> Icons.Filled.Home
    }
}

// ---------------------------------------------------------------- Futuristic-Bausteine

/** Leichtes farbiges Leuchten um aktive Elemente (ab Android 9 farbig). */
fun Modifier.glow(on: Boolean, shape: Shape, color: Color = Amber, radius: Dp = 18.dp): Modifier =
    if (on) this.shadow(radius, shape, clip = false, ambientColor = color, spotColor = color) else this

@Composable
private fun GlassIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color = TextBright,
    highlighted: Boolean = false,
) {
    OutlinedIconButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (highlighted) Cyan else PanelBorder),
        colors = IconButtonDefaults.outlinedIconButtonColors(containerColor = Panel, contentColor = tint),
        modifier = Modifier.size(44.dp),
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PillButton(label: String, color: Color, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = Modifier.height(36.dp),
    ) { Text(label, style = MaterialTheme.typography.labelLarge) }
}

@Composable
private fun SwitchPill(on: Boolean) {
    Box(
        Modifier
            .size(width = 40.dp, height = 22.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(if (on) Amber else Color(0xFF1C2436))
            .padding(3.dp),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .size(16.dp)
                .clip(CircleShape)
                .background(if (on) AmberPanel else Muted),
        )
    }
}

@Composable
private fun LevelBar(fraction: Float) {
    Box(
        Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Amber.copy(alpha = 0.18f)),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Amber),
        )
    }
}

/** Oben auf der Startseite: alle Lichter an/aus und alle Jalousien auf/ab im ganzen Haus. */
@Composable
private fun HouseControls(
    rooms: List<Room>,
    values: Values,
    onAllLights: (Boolean) -> Unit,
    onAllBlinds: (Boolean) -> Unit,
) {
    val devices = rooms.flatMap { it.devices }
    val lights = Category.LIGHT.devicesIn(devices)
    val lightsOn = lights.count { it.isActive(values) }
    val blinds = Category.BLIND.devicesIn(devices)
    val blindsDown = blinds.count { it.blindState(values).let { s -> s == BlindState.DOWN || s == BlindState.PARTLY } }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        HouseCard(
            title = "Alle Lichter",
            status = if (lights.isEmpty()) "keine angelegt" else "$lightsOn von ${lights.size} an",
            warm = lightsOn > 0,
            enabled = lights.isNotEmpty(),
            firstLabel = "An",
            secondLabel = "Aus",
            accent = Amber,
            onFirst = { onAllLights(true) },
            onSecond = { onAllLights(false) },
            modifier = Modifier.weight(1f),
        )
        HouseCard(
            title = "Alle Jalousien",
            status = if (blinds.isEmpty()) "keine angelegt" else "$blindsDown von ${blinds.size} unten",
            warm = false,
            enabled = blinds.isNotEmpty(),
            firstLabel = "Auf",
            secondLabel = "Ab",
            accent = Cyan,
            onFirst = { onAllBlinds(false) },
            onSecond = { onAllBlinds(true) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun HouseCard(
    title: String,
    status: String,
    warm: Boolean,
    enabled: Boolean,
    firstLabel: String,
    secondLabel: String,
    accent: Color,
    onFirst: () -> Unit,
    onSecond: () -> Unit,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (warm) AmberPanel else Panel)
            .border(1.dp, if (warm) AmberBorder else PanelBorder, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                status,
                style = MaterialTheme.typography.labelSmall,
                color = if (warm) Amber else Muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onFirst,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Night),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.weight(1f).height(44.dp),
            ) { Text(firstLabel, style = MaterialTheme.typography.labelLarge) }
            OutlinedButton(
                onClick = onSecond,
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.weight(1f).height(44.dp),
            ) { Text(secondLabel, style = MaterialTheme.typography.labelLarge) }
        }
    }
}
