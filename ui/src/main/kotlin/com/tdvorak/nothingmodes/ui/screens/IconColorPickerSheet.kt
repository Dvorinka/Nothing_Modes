package com.tdvorak.nothingmodes.ui.screens

import com.tdvorak.nothingmodes.strings.R as StringsR
import androidx.compose.ui.res.stringResource
import com.tdvorak.nothingmodes.ui.theme.SpaceGrotesk
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.tdvorak.nothingmodes.ui.theme.NothingColors
import com.tdvorak.nothingmodes.ui.theme.NothingDragHandle
import com.tdvorak.nothingmodes.ui.theme.NothingFonts
import com.tdvorak.nothingmodes.ui.theme.NothingIconCircle
import com.tdvorak.nothingmodes.ui.theme.NothingInput
import com.tdvorak.nothingmodes.ui.theme.NothingPillButton
import com.tdvorak.nothingmodes.ui.theme.NothingSecondaryButton
import com.tdvorak.nothingmodes.ui.theme.NothingShapes
import com.tdvorak.nothingmodes.ui.theme.NothingSpacing
import com.tdvorak.nothingmodes.ui.theme.NothingToggle

private data class IconEntry(
    val name: String,
    val icon: ImageVector,
    val keywords: List<String>,
)

private val iconOptions =
    listOf(
        IconEntry("star", Icons.Rounded.Star, listOf("star", "favorite", "rate")),
        IconEntry("home", Icons.Rounded.Home, listOf("home", "house", "start")),
        IconEntry("wifi", Icons.Rounded.Wifi, listOf("wifi", "wireless", "network", "internet")),
        IconEntry("bluetooth", Icons.Rounded.Bluetooth, listOf("bluetooth", "wireless", "bt")),
        IconEntry("sun", Icons.Rounded.WbSunny, listOf("sun", "day", "light", "bright", "morning")),
        IconEntry("dark_mode", Icons.Rounded.DarkMode, listOf("dark", "night", "moon", "sleep")),
        IconEntry("brightness", Icons.Rounded.Brightness6, listOf("brightness", "screen", "dim")),
        IconEntry("bolt", Icons.Rounded.Bolt, listOf("bolt", "zap", "flash", "lightning")),
        IconEntry("lightbulb", Icons.Rounded.Lightbulb, listOf("light", "bulb", "idea", "lamp")),
        IconEntry("notification", Icons.Rounded.Notifications, listOf("notification", "alert", "bell", "notify")),
        IconEntry("volume", Icons.AutoMirrored.Rounded.VolumeUp, listOf("volume", "sound", "audio", "loud")),
        IconEntry("music", Icons.Rounded.MusicNote, listOf("music", "song", "audio", "play", "media")),
        IconEntry("alarm", Icons.Rounded.Alarm, listOf("alarm", "wake", "clock", "time")),
        IconEntry("timer", Icons.Rounded.Timer, listOf("timer", "countdown", "stopwatch", "time")),
        IconEntry("clock", Icons.Rounded.AccessTime, listOf("clock", "time", "watch", "hour")),
        IconEntry("location", Icons.Rounded.LocationOn, listOf("location", "gps", "map", "place", "pin")),
        IconEntry("language", Icons.Rounded.Language, listOf("language", "translate", "global", "world")),
        IconEntry("airplane", Icons.Rounded.Flight, listOf("airplane", "flight", "travel", "plane")),
        IconEntry("power", Icons.Rounded.PowerSettingsNew, listOf("power", "off", "shutdown", "reboot")),
        IconEntry("battery", Icons.Rounded.BatteryFull, listOf("battery", "charge", "power", "energy")),
        IconEntry("flashlight", Icons.Rounded.FlashlightOn, listOf("flashlight", "torch", "light", "led")),
        IconEntry("campaign", Icons.Rounded.Campaign, listOf("campaign", "announce", "broadcast", "megaphone")),
        IconEntry("message", Icons.Rounded.Textsms, listOf("message", "sms", "text", "chat")),
        IconEntry("email", Icons.Rounded.Email, listOf("email", "mail", "inbox", "letter")),
        IconEntry("phone", Icons.Rounded.Phone, listOf("phone", "call", "dial", "ring")),
        IconEntry("settings", Icons.Rounded.Settings, listOf("settings", "gear", "config", "preferences")),
        IconEntry("speed", Icons.Rounded.Speed, listOf("speed", "fast", "performance", "gauge")),
        IconEntry("lock", Icons.Rounded.Lock, listOf("lock", "secure", "password", "screen lock")),
        IconEntry("vibration", Icons.Rounded.Vibration, listOf("vibration", "vibrate", "haptic", "buzz")),
        IconEntry("mic", Icons.Rounded.Mic, listOf("mic", "microphone", "record", "voice")),
        IconEntry("cloud", Icons.Rounded.Cloud, listOf("cloud", "weather", "sync", "sky")),
        IconEntry("air", Icons.Rounded.Air, listOf("air", "wind", "breeze", "fan")),
        IconEntry("work", Icons.Rounded.Work, listOf("work", "office", "business", "briefcase", "job")),
        IconEntry("fitness", Icons.Rounded.FitnessCenter, listOf("fitness", "gym", "workout", "exercise", "health")),
        IconEntry("food", Icons.Rounded.Fastfood, listOf("food", "eat", "meal", "lunch", "dinner", "restaurant")),
        IconEntry("shopping", Icons.Rounded.ShoppingCart, listOf("shopping", "cart", "buy", "store", "shop")),
        IconEntry("game", Icons.Rounded.Gamepad, listOf("game", "play", "controller", "gaming")),
        IconEntry("person", Icons.Rounded.AccountCircle, listOf("person", "user", "account", "profile", "contact")),
        IconEntry("check", Icons.Rounded.CheckCircle, listOf("check", "done", "complete", "confirm", "ok")),
        IconEntry("bed", Icons.Rounded.Bed, listOf("bed", "sleep", "night", "rest")),
        IconEntry("nights", Icons.Rounded.NightsStay, listOf("night", "moon", "sleep", "dark")),
        IconEntry("dnd", Icons.Rounded.DoNotDisturb, listOf("dnd", "do not disturb", "silent", "quiet")),
        IconEntry("coffee", Icons.Rounded.Coffee, listOf("coffee", "morning", "wake", "drink", "cafe")),
        IconEntry("car", Icons.Rounded.DirectionsCar, listOf("car", "drive", "commute", "travel")),
        IconEntry("hospital", Icons.Rounded.LocalHospital, listOf("hospital", "health", "medical", "doctor")),
        IconEntry("movie", Icons.Rounded.Movie, listOf("movie", "film", "cinema", "video")),
        IconEntry("book", Icons.AutoMirrored.Rounded.MenuBook, listOf("book", "read", "study", "library")),
        // Nature & weather
        IconEntry("ac_unit", Icons.Rounded.AcUnit, listOf("ac", "cold", "snow", "winter", "freeze")),
        IconEntry("beach", Icons.Rounded.BeachAccess, listOf("beach", "summer", "sun", "vacation")),
        IconEntry("cloud", Icons.Rounded.Cloud, listOf("cloud", "weather", "sync", "sky")),
        IconEntry("cyclone", Icons.Rounded.Cyclone, listOf("cyclone", "storm", "wind", "weather")),
        IconEntry("eco", Icons.Rounded.Eco, listOf("eco", "leaf", "green", "nature")),
        IconEntry("fire", Icons.Rounded.LocalFireDepartment, listOf("fire", "flame", "hot", "burn")),
        IconEntry("nature", Icons.Rounded.Nature, listOf("nature", "tree", "plant", "forest")),
        IconEntry("park", Icons.Rounded.Park, listOf("park", "nature", "tree", "garden")),
        IconEntry("storm", Icons.Rounded.Storm, listOf("storm", "thunder", "weather", "rain")),
        IconEntry("umbrella", Icons.Rounded.Umbrella, listOf("umbrella", "rain", "weather", "dry")),
        IconEntry("water", Icons.Rounded.Water, listOf("water", "drop", "aqua", "drink")),
        IconEntry("waves", Icons.Rounded.Waves, listOf("waves", "ocean", "water", "sea")),
        IconEntry("wb_cloudy", Icons.Rounded.WbCloudy, listOf("cloudy", "weather", "overcast")),
        // Transport & places
        IconEntry("airplane", Icons.Rounded.Flight, listOf("airplane", "flight", "travel", "plane")),
        IconEntry("airport", Icons.Rounded.LocalAirport, listOf("airport", "travel", "plane", "fly")),
        IconEntry("bike", Icons.Rounded.PedalBike, listOf("bike", "bicycle", "cycle", "sport")),
        IconEntry("boat", Icons.Rounded.DirectionsBoat, listOf("boat", "ship", "ferry", "sea")),
        IconEntry("bus", Icons.Rounded.DirectionsBus, listOf("bus", "transport", "public", "commute")),
        IconEntry("car", Icons.Rounded.DirectionsCar, listOf("car", "drive", "commute", "travel")),
        IconEntry("electric_car", Icons.Rounded.ElectricCar, listOf("electric", "car", "ev", "green")),
        IconEntry("gas", Icons.Rounded.LocalGasStation, listOf("gas", "fuel", "station", "petrol")),
        IconEntry("grocery", Icons.Rounded.LocalGroceryStore, listOf("grocery", "store", "shop", "food")),
        IconEntry("hotel", Icons.Rounded.LocalHotel, listOf("hotel", "sleep", "travel", "room")),
        IconEntry("mall", Icons.Rounded.LocalMall, listOf("mall", "shopping", "store", "buy")),
        IconEntry("parking", Icons.Rounded.LocalParking, listOf("parking", "car", "spot", "park")),
        IconEntry("pizza", Icons.Rounded.LocalPizza, listOf("pizza", "food", "dinner", "fast food")),
        IconEntry("railway", Icons.Rounded.DirectionsRailway, listOf("train", "railway", "transport")),
        IconEntry("restaurant", Icons.Rounded.Restaurant, listOf("restaurant", "dinner", "food", "eat")),
        IconEntry("rocket", Icons.Rounded.Rocket, listOf("rocket", "space", "launch", "startup")),
        IconEntry("run", Icons.AutoMirrored.Rounded.DirectionsRun, listOf("run", "jog", "exercise", "sport")),
        IconEntry("subway", Icons.Rounded.Subway, listOf("subway", "metro", "train", "transport")),
        IconEntry("taxi", Icons.Rounded.LocalTaxi, listOf("taxi", "cab", "transport", "car")),
        IconEntry("train", Icons.Rounded.Train, listOf("train", "rail", "transport", "travel")),
        IconEntry("tram", Icons.Rounded.Tram, listOf("tram", "transport", "city", "rail")),
        IconEntry("walk", Icons.AutoMirrored.Rounded.DirectionsWalk, listOf("walk", "steps", "hike", "pedestrian")),
        // Activities & objects
        IconEntry("bath", Icons.Rounded.Bathtub, listOf("bath", "shower", "bathroom", "clean")),
        IconEntry("brush", Icons.Rounded.Brush, listOf("brush", "paint", "art", "design")),
        IconEntry("camera", Icons.Rounded.CameraAlt, listOf("camera", "photo", "picture", "shoot")),
        IconEntry("celebration", Icons.Rounded.Celebration, listOf("celebration", "party", "event", "confetti")),
        IconEntry("cookie", Icons.Rounded.Cookie, listOf("cookie", "sweet", "biscuit", "snack")),
        IconEntry("dining", Icons.Rounded.DinnerDining, listOf("dining", "dinner", "restaurant", "fork")),
        IconEntry("edit", Icons.Rounded.Edit, listOf("edit", "write", "pencil", "modify")),
        IconEntry("event", Icons.Rounded.Event, listOf("event", "calendar", "date", "schedule")),
        IconEntry("flower", Icons.Rounded.LocalFlorist, listOf("flower", "florist", "plant", "rose")),
        IconEntry("gift", Icons.Rounded.CardGiftcard, listOf("gift", "present", "card", "birthday")),
        IconEntry("icecream", Icons.Rounded.Icecream, listOf("icecream", "dessert", "sweet", "cold")),
        IconEntry("laptop", Icons.Rounded.Laptop, listOf("laptop", "computer", "work", "device")),
        IconEntry("light", Icons.Rounded.Lightbulb, listOf("light", "bulb", "lamp", "idea")),
        IconEntry("medical", Icons.Rounded.MedicalServices, listOf("medical", "health", "doctor", "care")),
        IconEntry("money", Icons.Rounded.AttachMoney, listOf("money", "cash", "dollar", "finance")),
        IconEntry("movie", Icons.Rounded.Movie, listOf("movie", "film", "cinema", "video")),
        IconEntry("pets", Icons.Rounded.Pets, listOf("pets", "dog", "cat", "animal")),
        IconEntry("photo", Icons.Rounded.PhotoCamera, listOf("photo", "camera", "picture", "image")),
        IconEntry("pool", Icons.Rounded.Pool, listOf("pool", "swim", "water", "sport")),
        IconEntry("science", Icons.Rounded.Science, listOf("science", "lab", "chemistry", "test")),
        IconEntry("shopping_bag", Icons.Rounded.ShoppingBag, listOf("shopping", "bag", "buy", "store")),
        IconEntry("shopping_basket", Icons.Rounded.ShoppingBasket, listOf("basket", "shopping", "buy", "cart")),
        IconEntry("shower", Icons.Rounded.Shower, listOf("shower", "bath", "clean", "water")),
        IconEntry("skateboard", Icons.Rounded.Skateboarding, listOf("skateboard", "skate", "sport")),
        IconEntry("smartphone", Icons.Rounded.Smartphone, listOf("smartphone", "phone", "mobile", "device")),
        IconEntry("sports_bar", Icons.Rounded.SportsBar, listOf("sports bar", "bar", "drink", "pub")),
        IconEntry("sports_baseball", Icons.Rounded.SportsBaseball, listOf("baseball", "sport", "ball")),
        IconEntry("sports_basketball", Icons.Rounded.SportsBasketball, listOf("basketball", "sport", "ball")),
        IconEntry("sports_football", Icons.Rounded.SportsFootball, listOf("football", "sport", "ball", "soccer")),
        IconEntry("sports_golf", Icons.Rounded.SportsGolf, listOf("golf", "sport", "club")),
        IconEntry("sports_soccer", Icons.Rounded.SportsSoccer, listOf("soccer", "football", "sport", "ball")),
        IconEntry("sports_tennis", Icons.Rounded.SportsTennis, listOf("tennis", "sport", "racket")),
        IconEntry("stadium", Icons.Rounded.Stadium, listOf("stadium", "arena", "sport", "event")),
        IconEntry("store", Icons.Rounded.Store, listOf("store", "shop", "market", "buy")),
        IconEntry("storefront", Icons.Rounded.Storefront, listOf("storefront", "shop", "market", "business")),
        IconEntry("surfing", Icons.Rounded.Surfing, listOf("surfing", "surf", "beach", "sport")),
        IconEntry("theater", Icons.Rounded.TheaterComedy, listOf("theater", "comedy", "show", "entertainment")),
        IconEntry("toys", Icons.Rounded.Toys, listOf("toys", "play", "kids", "game")),
        IconEntry("train", Icons.Rounded.Train, listOf("train", "rail", "transport", "travel")),
        IconEntry("wallet", Icons.Rounded.Wallet, listOf("wallet", "money", "cash", "pay")),
        IconEntry("watch", Icons.Rounded.Watch, listOf("watch", "time", "wearable", "clock")),
        IconEntry("wine", Icons.Rounded.WineBar, listOf("wine", "bar", "drink", "alcohol")),
    )

private val iconAliases =
    mapOf(
        "moon" to Icons.Rounded.DarkMode,
        "headphones" to Icons.Rounded.Headphones,
        "earbuds" to Icons.Rounded.Headphones,
        "buds" to Icons.Rounded.Headphones,
        "school" to Icons.Rounded.School,
        "desk" to Icons.Rounded.School,
        "study" to Icons.Rounded.School,
        "zap" to Icons.Rounded.Bolt,
        "lightning" to Icons.Rounded.Bolt,
        "shield" to Icons.Rounded.Shield,
        "dim" to Icons.Rounded.Brightness2,
        "ultradim" to Icons.Rounded.Brightness2,
    )

fun iconForName(name: String): ImageVector =
    iconOptions.find { it.name == name }?.icon ?: iconAliases[name] ?: Icons.Rounded.Star

private val emojiToIconName =
    mapOf(
        "🌙" to "dark_mode",
        "💡" to "lightbulb",
        "⚡" to "bolt",
        "🎧" to "music",
        "🏠" to "home",
        "🏡" to "home",
        "✈️" to "airplane",
        "🛫" to "airplane",
        "📍" to "location",
        "🗺️" to "location",
        "⏰" to "alarm",
        "🕐" to "clock",
        "⏱️" to "timer",
        "⏲️" to "timer",
        "🔕" to "notification",
        "🔔" to "notification",
        "💼" to "work",
        "🎮" to "game",
        "🎯" to "game",
        "🏋️" to "fitness",
        "💪" to "fitness",
        "🍔" to "food",
        "🍽️" to "food",
        "🛒" to "shopping",
        "☀️" to "sun",
        "🌅" to "sun",
        "🔆" to "brightness",
        "📶" to "wifi",
        "🔊" to "volume",
        "🎵" to "music",
        "📱" to "phone",
        "☎️" to "phone",
        "💬" to "message",
        "📧" to "email",
        "⚙️" to "settings",
        "🔧" to "settings",
        "⭐" to "star",
        "🌐" to "language",
        "👤" to "person",
        "✅" to "check",
        "🔒" to "lock",
        "📳" to "vibration",
        "🎤" to "mic",
        "☁️" to "cloud",
        "💨" to "air",
        "🔦" to "flashlight",
        "📢" to "campaign",
        "⏻" to "power",
        "🔋" to "battery",
        "🌡️" to "air",
    )

fun iconForEmoji(emoji: String): ImageVector = iconForName(emojiToIconName[emoji.trim()] ?: "")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IconColorPickerSheet(
    initialIcon: String,
    initialColor: String,
    initialTint: String,
    onDone: (String, String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedIcon by remember { mutableStateOf(initialIcon.ifBlank { "star" }) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedColor by remember { mutableStateOf(initialColor) }
    var selectedTint by remember { mutableStateOf(initialTint) }
    // Colour pickers stay hidden behind this toggle — most picks use the defaults.
    var showAdvanced by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val filteredIcons =
        remember(searchQuery) {
            if (searchQuery.isBlank()) {
                iconOptions
            } else {
                iconOptions.filter { entry ->
                    entry.name.contains(searchQuery, ignoreCase = true) ||
                        entry.keywords.any { it.contains(searchQuery, ignoreCase = true) }
                }
            }
        }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = NothingShapes.sheet,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.8f),
        dragHandle = { NothingDragHandle() },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(NothingSpacing.md)
                    .padding(bottom = NothingSpacing.xl)
                    .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(StringsR.string.icon_pick_choose),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontFamily = SpaceGrotesk,
            )

            Spacer(modifier = Modifier.height(NothingSpacing.lg))

            // Live preview — selected background + tint.
            val bgColor =
                selectedColor
                    .takeIf { it.isNotBlank() }
                    ?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
            val tintColor =
                selectedTint
                    .takeIf { it.isNotBlank() }
                    ?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
                    ?: MaterialTheme.colorScheme.onSurface
            NothingIconCircle(size = 80f, backgroundColor = bgColor) {
                Icon(
                    imageVector = iconForName(selectedIcon),
                    contentDescription = selectedIcon,
                    tint = tintColor,
                    modifier = Modifier.size(40.dp),
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.lg))

            // Icon search
            NothingInput(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = stringResource(StringsR.string.action_search),
                placeholder = stringResource(StringsR.string.icon_pick_search_ph),
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(NothingSpacing.sm))

            Text(
                text = stringResource(StringsR.string.icon_pick_icon_count, filteredIcons.size),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = NothingFonts.mono(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(NothingSpacing.sm))
            LazyVerticalGrid(
                columns = GridCells.Fixed(6),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm, Alignment.Start),
                verticalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
                contentPadding = PaddingValues(bottom = NothingSpacing.md),
            ) {
                items(filteredIcons) { entry ->
                    IconOption(
                        icon = entry.icon,
                        selected = selectedIcon == entry.name,
                        onClick = { selectedIcon = entry.name },
                    )
                }
            }

            Spacer(modifier = Modifier.height(NothingSpacing.lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(StringsR.string.icon_pick_colors),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFamily = NothingFonts.mono(),
                )
                NothingToggle(
                    checked = showAdvanced,
                    onCheckedChange = { showAdvanced = it },
                )
            }

            if (showAdvanced) {
                Spacer(modifier = Modifier.height(NothingSpacing.md))
                ColorSwatches(
                    label = stringResource(StringsR.string.icon_pick_background),
                    selected = selectedColor,
                    onSelect = { selectedColor = it },
                )
                Spacer(modifier = Modifier.height(NothingSpacing.md))
                ColorSwatches(
                    label = stringResource(StringsR.string.icon_pick_tint),
                    selected = selectedTint,
                    onSelect = { selectedTint = it },
                )
            }

            Spacer(modifier = Modifier.height(NothingSpacing.lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NothingSpacing.md),
            ) {
                NothingSecondaryButton(
                    text = stringResource(StringsR.string.action_cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                NothingPillButton(
                    text = stringResource(StringsR.string.action_save),
                    onClick = { onDone(selectedIcon, selectedColor, selectedTint) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun IconOption(
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(56.dp)
                .background(
                    if (selected) {
                        NothingColors.accent.copy(alpha = 0.16f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    NothingShapes.iconChip,
                ).border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) NothingColors.accent else MaterialTheme.colorScheme.outline,
                    shape = NothingShapes.iconChip,
                ).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(28.dp),
        )
    }
}

private val colorPresets =
    listOf(
        "#FF1C1C1C" to "Black",
        "#FFFFFFFF" to "White",
        "#FFD71921" to "Red",
        "#FF4A90E2" to "Blue",
        "#FFF5A623" to "Yellow",
        "#FF7ED321" to "Green",
        "#FF9013FE" to "Purple",
        "#FF000000" to "Pure black",
    )

@Composable
private fun ColorSwatches(
    label: String,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(StringsR.string.icon_pick_preset_count, label, colorPresets.size),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = NothingFonts.mono(),
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(NothingSpacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
        ) {
            colorPresets.forEach { (hex, _) ->
                val color =
                    runCatching { Color(android.graphics.Color.parseColor(hex)) }
                        .getOrDefault(Color.Transparent)
                Box(
                    modifier =
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (selected == hex) 2.dp else 1.dp,
                                color = if (selected == hex) NothingColors.accent else MaterialTheme.colorScheme.outline,
                                shape = CircleShape,
                            ).clickable { onSelect(hex) },
                )
            }
        }

        Spacer(modifier = Modifier.height(NothingSpacing.md))

        var customHex by remember(selected) {
            mutableStateOf(
                selected.takeIf { it.isNotBlank() && it !in colorPresets.map { it.first } } ?: "",
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NothingSpacing.sm),
        ) {
            NothingInput(
                value = customHex,
                onValueChange = { customHex = it },
                label = stringResource(StringsR.string.icon_pick_custom_hex),
                placeholder = "#FF0000",
                modifier = Modifier.weight(1f),
            )
            NothingPillButton(
                text = stringResource(StringsR.string.icon_pick_apply),
                onClick = {
                    if (customHex.isNotBlank() &&
                        runCatching { android.graphics.Color.parseColor(customHex) }.isSuccess
                    ) {
                        onSelect(customHex)
                    }
                },
                enabled =
                    customHex.isNotBlank() &&
                        runCatching { android.graphics.Color.parseColor(customHex) }.isSuccess,
            )
        }
    }
}
