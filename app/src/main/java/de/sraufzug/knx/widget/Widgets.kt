package de.sraufzug.knx.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import de.sraufzug.knx.R
import de.sraufzug.knx.data.AppConfig
import de.sraufzug.knx.data.ConfigRepository
import de.sraufzug.knx.data.Device
import de.sraufzug.knx.data.DeviceType
import de.sraufzug.knx.ui.Category
import de.sraufzug.knx.ui.BlindState
import de.sraufzug.knx.ui.Values
import de.sraufzug.knx.ui.blindState
import de.sraufzug.knx.ui.isActive
import de.sraufzug.knx.ui.statusText

// ---------------------------------------------------------------- Zustand & Aktualisierung

internal val TickKey = longPreferencesKey("tick")
private val OpKey = ActionParameters.Key<String>("op")
private val DevicesKey = ActionParameters.Key<String>("devices")

/** Wird beim Antippen eines Widget-Knopfs ausgeführt. */
class WidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val ids = parameters[DevicesKey]?.split(",")?.filter { it.isNotBlank() } ?: return
        val op = parameters[OpKey] ?: return
        WidgetKnx.perform(context, ids, op)
        WidgetUpdater.updateAll(context)
    }
}

private fun knxAction(op: String, deviceIds: List<String>): Action =
    actionRunCallback<WidgetAction>(actionParametersOf(OpKey to op, DevicesKey to deviceIds.joinToString(",")))

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        val manager = GlanceAppWidgetManager(context)
        val widgets: List<GlanceAppWidget> = listOf(DeviceWidget(), RoomWidget(), FavoritesWidget(), HouseWidget())
        for (widget in widgets) {
            for (id in manager.getGlanceIds(widget.javaClass)) {
                update(context, widget, id)
            }
        }
    }

    suspend fun update(context: Context, widget: GlanceAppWidget, id: GlanceId) {
        updateAppWidgetState(context, id) { it[TickKey] = System.currentTimeMillis() }
        widget.update(context, id)
    }

    fun widgetFor(kind: WidgetKind): GlanceAppWidget = when (kind) {
        WidgetKind.DEVICE -> DeviceWidget()
        WidgetKind.ROOM -> RoomWidget()
        WidgetKind.FAVORITES -> FavoritesWidget()
        WidgetKind.HOUSE -> HouseWidget()
    }
}

/** Alles, was ein Widget zum Zeichnen braucht – neu geladen bei jeder Aktualisierung. */
private class WidgetData(
    val config: WidgetConfig?,
    val app: AppConfig,
    val values: Values,
    val error: String?,
) {
    val allDevices: List<Device> get() = app.rooms.flatMap { it.devices }

    companion object {
        fun load(context: Context, appWidgetId: Int) = WidgetData(
            config = WidgetStore.load(context, appWidgetId),
            app = ConfigRepository(context).load(),
            values = ValueCache.all(context),
            error = WidgetStore.recentError(context),
        )
    }
}

@Composable
private fun rememberWidgetData(context: Context, appWidgetId: Int): WidgetData {
    val tick = currentState<Preferences>()[TickKey] ?: 0L
    return remember(tick) { WidgetData.load(context, appWidgetId) }
}

// ---------------------------------------------------------------- Farben

private class WidgetColors(val bg: Color, val row: Color, val button: Color, val text: Color, val sub: Color)

private val WidgetAmber = Color(0xFFFFB547)
private val WidgetRed = Color(0xFFE57373)
private val WidgetCyan = Color(0xFF4FD8FF)

private fun colorsFor(style: WidgetStyle?): WidgetColors = when (style ?: WidgetStyle.DARK) {
    WidgetStyle.DARK -> WidgetColors(Color(0xF00E1422), Color(0xFF151D2E), Color(0xFF1C2436), Color(0xFFE8EEF8), Color(0xFF8A9BB8))
    WidgetStyle.TRANSPARENT -> WidgetColors(Color(0x66000000), Color(0x33FFFFFF), Color(0x44FFFFFF), Color.White, Color(0xFFE0E0E0))
    WidgetStyle.LIGHT -> WidgetColors(Color(0xFFF5F5F5), Color(0xFFFFFFFF), Color(0xFFE4E4E4), Color(0xFF1A1A1A), Color(0xFF666666))
}

private fun iconFor(type: DeviceType): Int = when (type) {
    DeviceType.SWITCH, DeviceType.DIMMER -> R.drawable.ic_w_bulb
    DeviceType.BLIND -> R.drawable.ic_w_blind
    DeviceType.THERMOSTAT -> R.drawable.ic_w_thermo
    DeviceType.SCENE -> R.drawable.ic_w_scene
    DeviceType.VALUE -> R.drawable.ic_w_info
}

/** Was passiert beim Antippen des Geräts selbst. */
private fun mainOp(type: DeviceType): String = when (type) {
    DeviceType.SWITCH, DeviceType.DIMMER -> WidgetKnx.OP_TOGGLE
    DeviceType.SCENE -> WidgetKnx.OP_SCENE
    DeviceType.BLIND, DeviceType.THERMOSTAT, DeviceType.VALUE -> WidgetKnx.OP_REFRESH
}

// ---------------------------------------------------------------- Bausteine

@Composable
private fun Label(text: String, color: Color, size: Int = 13, bold: Boolean = false, maxLines: Int = 1) {
    Text(
        text = text,
        maxLines = maxLines,
        style = TextStyle(
            color = ColorProvider(color),
            fontSize = size.sp,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        ),
    )
}

@Composable
private fun ActionIcon(res: Int, description: String, action: Action, colors: WidgetColors, size: Int = 34) {
    Box(
        modifier = GlanceModifier
            .size(size.dp)
            .cornerRadius((size / 2).dp)
            .background(colors.button)
            .clickable(action),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(res),
            contentDescription = description,
            modifier = GlanceModifier.size((size * 0.62f).dp),
            colorFilter = ColorFilter.tint(ColorProvider(colors.text)),
        )
    }
}

@Composable
private fun DeviceIcon(device: Device, active: Boolean, colors: WidgetColors, size: Int = 36) {
    Box(
        modifier = GlanceModifier
            .size(size.dp)
            .cornerRadius((size / 2).dp)
            .background(if (active) WidgetAmber.copy(alpha = 0.28f) else colors.button)
            .clickable(knxAction(mainOp(device.type), listOf(device.id))),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            provider = ImageProvider(iconFor(device.type)),
            contentDescription = device.name,
            modifier = GlanceModifier.size((size * 0.6f).dp),
            colorFilter = ColorFilter.tint(ColorProvider(if (active) WidgetAmber else colors.sub)),
        )
    }
}

/** Zusätzliche Knöpfe rechts: Jalousie auf/stopp/ab, Heizung −/+. */
@Composable
private fun DeviceControls(device: Device, colors: WidgetColors, size: Int = 34) {
    val ids = listOf(device.id)
    when (device.type) {
        DeviceType.BLIND -> Row(verticalAlignment = Alignment.CenterVertically) {
            ActionIcon(R.drawable.ic_w_up, "Auf", knxAction(WidgetKnx.OP_UP, ids), colors, size)
            Spacer(GlanceModifier.width(6.dp))
            ActionIcon(R.drawable.ic_w_stop, "Stopp", knxAction(WidgetKnx.OP_STOP, ids), colors, size)
            Spacer(GlanceModifier.width(6.dp))
            ActionIcon(R.drawable.ic_w_down, "Ab", knxAction(WidgetKnx.OP_DOWN, ids), colors, size)
        }
        DeviceType.THERMOSTAT -> Row(verticalAlignment = Alignment.CenterVertically) {
            ActionIcon(R.drawable.ic_w_minus, "Kälter", knxAction(WidgetKnx.OP_MINUS, ids), colors, size)
            Spacer(GlanceModifier.width(6.dp))
            ActionIcon(R.drawable.ic_w_plus, "Wärmer", knxAction(WidgetKnx.OP_PLUS, ids), colors, size)
        }
        else -> Unit
    }
}

@Composable
private fun Hint(text: String, colors: WidgetColors) {
    Box(GlanceModifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
        Label(text, colors.sub, size = 12, maxLines = 3)
    }
}

// ---------------------------------------------------------------- Widget: einzelnes Gerät

class DeviceWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            DeviceWidgetContent(rememberWidgetData(context, appWidgetId))
        }
    }
}

@Composable
private fun DeviceWidgetContent(data: WidgetData) {
    val config = data.config
    val colors = colorsFor(config?.style)
    val device = config?.deviceIds?.firstOrNull()?.let { id -> data.allDevices.firstOrNull { it.id == id } }
    val narrow = LocalSize.current.width < 170.dp
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(20.dp)
            .background(colors.bg)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (device == null) {
            Hint("Widget lange drücken → Einstellungen, um ein Gerät zu wählen", colors)
        } else {
            val active = device.isActive(data.values)
            val hasControls = device.type == DeviceType.BLIND || device.type == DeviceType.THERMOSTAT
            Row(
                modifier = GlanceModifier.fillMaxSize().clickable(knxAction(mainOp(device.type), listOf(device.id))),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!(narrow && hasControls)) {
                    DeviceIcon(device, active, colors)
                    Spacer(GlanceModifier.width(8.dp))
                }
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Label(config?.title.orEmpty().ifBlank { device.name }, colors.text, size = 14, bold = true)
                    Label(device.statusText(data.values), if (active) WidgetAmber else colors.sub, size = 12)
                    data.error?.let { Label(it, WidgetRed, size = 10) }
                }
                DeviceControls(device, colors, size = if (narrow) 30 else 34)
            }
        }
    }
}

// ---------------------------------------------------------------- Widgets: Raum und Favoriten (Liste)

abstract class ListWidget(private val kind: WidgetKind) : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            ListWidgetContent(rememberWidgetData(context, appWidgetId), kind)
        }
    }
}

class RoomWidget : ListWidget(WidgetKind.ROOM)

class FavoritesWidget : ListWidget(WidgetKind.FAVORITES)

@Composable
private fun ListWidgetContent(data: WidgetData, kind: WidgetKind) {
    val config = data.config
    val colors = colorsFor(config?.style)

    val room = config?.roomId?.let { id -> data.app.rooms.firstOrNull { it.id == id } }
    val category = config?.category?.let { c -> Category.entries.firstOrNull { it.name == c } }
    val devices: List<Device> = when {
        config == null -> emptyList()
        kind == WidgetKind.ROOM -> room?.devices?.let { list -> category?.devicesIn(list) ?: list }.orEmpty()
        else -> config.deviceIds.mapNotNull { id -> data.allDevices.firstOrNull { it.id == id } }
    }
    val defaultTitle = when (kind) {
        WidgetKind.ROOM -> listOfNotNull(room?.name, category?.title).joinToString(" · ").ifBlank { "Raum" }
        else -> "Favoriten"
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(20.dp)
            .background(colors.bg)
            .padding(10.dp),
    ) {
        if (config == null) {
            Hint("Widget lange drücken → Einstellungen", colors)
            return@Column
        }
        if (config.showTitle) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Label(config.title.ifBlank { defaultTitle }, colors.text, size = 15, bold = true)
                    data.error?.let { Label(it, WidgetRed, size = 10) }
                }
                if (devices.isNotEmpty()) {
                    ActionIcon(
                        R.drawable.ic_w_refresh, "Aktualisieren",
                        knxAction(WidgetKnx.OP_REFRESH, devices.map { it.id }), colors, size = 30,
                    )
                }
            }
            Spacer(GlanceModifier.height(6.dp))
        }
        if (devices.isEmpty()) {
            Hint("Keine Geräte – in der App anlegen oder Widget neu einstellen", colors)
        } else {
            LazyColumn(modifier = GlanceModifier.fillMaxSize()) {
                items(devices, itemId = { it.id.hashCode().toLong() }) { device ->
                    DeviceRow(device, data.values, colors)
                }
            }
        }
    }
}

@Composable
private fun DeviceRow(device: Device, values: Values, colors: WidgetColors) {
    val active = device.isActive(values)
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .cornerRadius(14.dp)
                .background(colors.row)
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .clickable(knxAction(mainOp(device.type), listOf(device.id))),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DeviceIcon(device, active, colors, size = 32)
            Spacer(GlanceModifier.width(8.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Label(device.name, colors.text, size = 13, bold = true)
                Label(device.statusText(values), if (active) WidgetAmber else colors.sub, size = 11)
            }
            DeviceControls(device, colors, size = 30)
        }
        Spacer(GlanceModifier.height(5.dp))
    }
}

// ---------------------------------------------------------------- Receiver

class DeviceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DeviceWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetStore.delete(context, it) }
    }
}

class RoomWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RoomWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetStore.delete(context, it) }
    }
}

class FavoritesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FavoritesWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetStore.delete(context, it) }
    }
}

// ---------------------------------------------------------------- Widget: ganzes Haus

class HouseWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        provideContent {
            HouseWidgetContent(rememberWidgetData(context, appWidgetId))
        }
    }
}

@Composable
private fun HouseWidgetContent(data: WidgetData) {
    val config = data.config
    val colors = colorsFor(config?.style)
    val lights = Category.LIGHT.devicesIn(data.allDevices)
    val blinds = Category.BLIND.devicesIn(data.allDevices)
    val lightsOn = lights.count { it.isActive(data.values) }
    val blindsDown = blinds.count { it.blindState(data.values).let { s -> s == BlindState.DOWN || s == BlindState.PARTLY } }
    val lightIds = listOf(WidgetKnx.ALL_LIGHTS)
    val blindIds = listOf(WidgetKnx.ALL_BLINDS)
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
            .background(colors.bg)
            .padding(12.dp),
    ) {
        if (config?.showTitle != false) {
            Label(config?.title.orEmpty().ifBlank { "Ganzes Haus" }, colors.text, size = 15, bold = true)
            Label(
                "$lightsOn von ${lights.size} Lichtern an · $blindsDown/${blinds.size} Jalousien unten",
                if (lightsOn > 0) WidgetAmber else colors.sub,
                size = 11,
            )
            data.error?.let { Label(it, WidgetRed, size = 10) }
            Spacer(GlanceModifier.height(8.dp))
        }
        HouseRow(
            icon = R.drawable.ic_w_bulb,
            label = "Licht",
            active = lightsOn > 0,
            colors = colors,
            first = "An" to knxAction(WidgetKnx.OP_ON, lightIds),
            firstColor = WidgetAmber,
            second = "Aus" to knxAction(WidgetKnx.OP_OFF, lightIds),
        )
        Spacer(GlanceModifier.height(8.dp))
        HouseRow(
            icon = R.drawable.ic_w_blind,
            label = "Jalousien",
            active = false,
            colors = colors,
            first = "Auf" to knxAction(WidgetKnx.OP_UP, blindIds),
            firstColor = WidgetCyan,
            second = "Ab" to knxAction(WidgetKnx.OP_DOWN, blindIds),
        )
    }
}

@Composable
private fun HouseRow(
    icon: Int,
    label: String,
    active: Boolean,
    colors: WidgetColors,
    first: Pair<String, Action>,
    firstColor: Color,
    second: Pair<String, Action>,
) {
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .cornerRadius(16.dp)
            .background(colors.row)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            provider = ImageProvider(icon),
            contentDescription = null,
            modifier = GlanceModifier.size(22.dp),
            colorFilter = ColorFilter.tint(ColorProvider(if (active) WidgetAmber else colors.sub)),
        )
        Spacer(GlanceModifier.width(8.dp))
        Box(modifier = GlanceModifier.defaultWeight()) {
            Label(label, colors.text, size = 14, bold = true)
        }
        HouseKey(first.first, first.second, background = firstColor, textColor = Color(0xFF101418))
        Spacer(GlanceModifier.width(8.dp))
        HouseKey(second.first, second.second, background = colors.button, textColor = colors.text)
    }
}

@Composable
private fun HouseKey(text: String, action: Action, background: Color, textColor: Color) {
    Box(
        modifier = GlanceModifier
            .width(64.dp)
            .height(40.dp)
            .cornerRadius(14.dp)
            .background(background)
            .clickable(action),
        contentAlignment = Alignment.Center,
    ) {
        Label(text, textColor, size = 14, bold = true)
    }
}

class HouseWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HouseWidget()

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { WidgetStore.delete(context, it) }
    }
}
