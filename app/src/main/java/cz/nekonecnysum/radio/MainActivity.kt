package cz.nekonecnysum.radio

import android.content.ComponentName
import android.content.Intent
import android.provider.Settings
import android.os.Bundle
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import java.net.HttpURLConnection
import java.net.URL
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.media3.common.Metadata
import androidx.media3.extractor.metadata.icy.IcyInfo
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture

private val Ink = Color(0xFF0F0F12)
private val Panel = Color(0xFF191923)
private val Yellow = Color(0xFFF9D831)
private val SoftWhite = Color(0xFFE4E4E7)

class MainActivity : ComponentActivity() {
    private var mediaController by mutableStateOf<MediaController?>(null)
    private var controllerFuture: ListenableFuture<MediaController>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RadioApp(mediaController) {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                }
                runCatching { startActivity(intent) }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val token = SessionToken(this, ComponentName(this, RadioPlaybackService::class.java))
        val future = MediaController.Builder(this, token).buildAsync()
        controllerFuture = future
        future.addListener({
            if (!isFinishing && !isDestroyed) runCatching { future.get() }.onSuccess { mediaController = it }
        }, ContextCompat.getMainExecutor(this))
    }

    override fun onStop() {
        mediaController = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
        super.onStop()
    }
}

@Composable
private fun RadioApp(controller: MediaController?, onNotificationSettings: () -> Unit) {
    var selectedStation by remember { mutableStateOf(RadioCatalog.stations.first()) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showFullPlayer by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentTrackTitle by remember { mutableStateOf("Živý přenos") }
    var currentArtist by remember { mutableStateOf("") }
    var currentCoverUrl by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(currentTrackTitle, currentArtist, controller, selectedStation.id) {
        currentCoverUrl = null
        if (currentTrackTitle.isNotBlank() && currentTrackTitle != "Živý přenos") {
            val artworkUrl = findTrackArtwork(
                listOf(currentArtist, currentTrackTitle).filter { it.isNotBlank() }.joinToString(" ")
            )
            currentCoverUrl = artworkUrl
            if (artworkUrl != null) {
                val artworkData = downloadTrackArtwork(artworkUrl)
                val player = controller
                val item = player?.currentMediaItem
                val itemStationId = item?.mediaMetadata?.extras?.getString("station_id")
                if (artworkData != null && item != null &&
                    itemStationId == selectedStation.id &&
                    player.mediaMetadata.title?.toString()?.trim() == currentTrackTitle
                ) {
                    val stationName = selectedStation.name
                    val updatedMetadata = item.mediaMetadata.buildUpon()
                        .setTitle(currentTrackTitle)
                        .setArtist(currentArtist.ifBlank { stationName })
                        .setAlbumTitle(stationName)
                        .setArtworkUri(Uri.parse(artworkUrl))
                        .setArtworkData(
                            artworkData,
                            androidx.media3.common.MediaMetadata.PICTURE_TYPE_FRONT_COVER
                        )
                        .build()
                    player.replaceMediaItem(
                        player.currentMediaItemIndex,
                        item.buildUpon().setMediaMetadata(updatedMetadata).build()
                    )
                }
            }
        }
    }
    val appContext = LocalContext.current
    val trackHistory = remember {
        mutableStateListOf<String>().apply {
            val saved = appContext.getSharedPreferences("radio_history", android.content.Context.MODE_PRIVATE).getString("tracks", "[]")
            runCatching {
                val array = org.json.JSONArray(saved)
                for (i in 0 until array.length()) add(array.getString(i))
            }
        }
    }
    var playerStatus by remember { mutableStateOf("Připraveno k přehrávání") }
    var usedFallback by remember { mutableStateOf(false) }
    var dialogTitle by remember { mutableStateOf<String?>(null) }
    var dialogMessage by remember { mutableStateOf("") }
    var highQualityPreferred by remember { mutableStateOf(true) }
    var sleepTimerMinutes by remember { mutableIntStateOf(0) }

    LaunchedEffect(sleepTimerMinutes, controller) {
        if (sleepTimerMinutes > 0) {
            delay(sleepTimerMinutes * 60_000L)
            controller?.pause()
            sleepTimerMinutes = 0
        }
    }

    fun showInfo(title: String, message: String) {
        dialogTitle = title
        dialogMessage = message
    }

    fun startStation(station: RadioStation, quality: StreamQuality = if (highQualityPreferred) StreamQuality.HQ else StreamQuality.SQ) {
        val player = controller
        if (player == null) {
            playerStatus = "Připojuji přehrávač…"
            return
        }
        selectedStation = station
        currentTrackTitle = "Živý přenos"
        usedFallback = quality == StreamQuality.SQ
        playerStatus = if (quality == StreamQuality.HQ) "Spouštím vysílání · HQ" else "Spouštím vysílání · SQ"
        // A radio stream is continuous; never queue the other stations as playlist items.
        // Station switching is handled explicitly by the app's previous/next controls.
        player.setMediaItem(station.toMediaItem(quality))
        player.prepare()
        player.play()
    }

    fun togglePlayback() {
        val player = controller
        if (player == null) {
            playerStatus = "Přehrávač se právě připojuje"
        } else if (player.isPlaying) {
            player.pause()
        } else if (player.currentMediaItem != null) {
            player.play()
        } else {
            startStation(selectedStation)
        }
    }

    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onMediaMetadataChanged(mediaMetadata: androidx.media3.common.MediaMetadata) {
                val title = mediaMetadata.title?.toString()?.trim().orEmpty()
                if (title.isNotBlank() && title != selectedStation.name) currentTrackTitle = title
                val artist = mediaMetadata.artist?.toString()?.trim().orEmpty()
                if (artist.isNotBlank() && artist != selectedStation.name) currentArtist = artist
            }

            override fun onMetadata(metadata: Metadata) {
                for (index in 0 until metadata.length()) {
                    val icyInfo = metadata[index] as? IcyInfo ?: continue
                    val rawTitle = icyInfo.title?.trim().orEmpty()
                    if (rawTitle.isBlank()) continue

                    val parts = rawTitle.split(Regex("\\s+-\\s+"), limit = 2)
                    val artist = if (parts.size == 2) parts[0].trim() else ""
                    val title = if (parts.size == 2) parts[1].trim() else rawTitle
                    currentArtist = artist
                    currentTrackTitle = title

                    val historyEntry = if (artist.isNotBlank()) "$artist – $title" else title
                    if (historyEntry !in trackHistory) {
                        trackHistory.add(0, historyEntry)
                        while (trackHistory.size > 30) trackHistory.removeAt(trackHistory.lastIndex)
                        val array = org.json.JSONArray().apply { trackHistory.forEach { put(it) } }
                        appContext.getSharedPreferences("radio_history", android.content.Context.MODE_PRIVATE)
                            .edit().putString("tracks", array.toString()).apply()
                    }

                    val player = controller ?: continue
                    val currentItem = player.currentMediaItem ?: continue
                    val stationName = selectedStation.name
                    val updatedMetadata = currentItem.mediaMetadata.buildUpon()
                        .setTitle(title)
                        .setArtist(artist.ifBlank { stationName })
                        .setAlbumTitle(stationName)
                        .build()
                    if (currentItem.mediaMetadata.title?.toString() != title ||
                        currentItem.mediaMetadata.artist?.toString() != artist.ifBlank { stationName } ||
                        currentItem.mediaMetadata.albumTitle?.toString() != stationName
                    ) {
                        player.replaceMediaItem(
                            player.currentMediaItemIndex,
                            currentItem.buildUpon().setMediaMetadata(updatedMetadata).build()
                        )
                    }
                }
            }
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                if (playing) playerStatus = if (usedFallback) "Vysílání · SQ" else "Vysílání · HQ"
                else if (controller?.playbackState == Player.STATE_READY && controller?.currentMediaItem != null) playerStatus = "Přehrávání pozastaveno"
            }
            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                val stationId = mediaItem?.mediaMetadata?.extras?.getString("station_id")
                stationId?.let { RadioCatalog.find(it) }?.let { selectedStation = it }
                usedFallback = mediaItem?.mediaMetadata?.extras?.getString("stream_quality") == StreamQuality.SQ.name
                controller?.let { player ->
                    val metadataTitle = player.mediaMetadata.title?.toString()?.trim().orEmpty()
                    currentTrackTitle = if (metadataTitle.isBlank() || metadataTitle == selectedStation.name) "Živý přenos" else metadataTitle
                    currentArtist = player.mediaMetadata.artist?.toString().orEmpty()
                        .takeUnless { it == selectedStation.name }.orEmpty()
                    isPlaying = player.isPlaying
                }
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_BUFFERING) playerStatus = "Načítám vysílání…"
                if (playbackState == Player.STATE_READY && controller?.isPlaying != true) playerStatus = "Připraveno"
            }
            override fun onPlayerError(error: PlaybackException) {
                if (!usedFallback) {
                    playerStatus = "HQ není dostupné, zkouším SQ…"
                    startStation(selectedStation, StreamQuality.SQ)
                } else {
                    isPlaying = false
                    playerStatus = "Stream se nepodařilo načíst"
                }
            }
        }
        fun syncFromPlayer(player: MediaController) {
            val item = player.currentMediaItem
            val stationId = item?.mediaMetadata?.extras?.getString("station_id")
            val currentStation = stationId?.let { RadioCatalog.find(it) }
            if (currentStation != null) selectedStation = currentStation
            val quality = item?.mediaMetadata?.extras?.getString("stream_quality")
            usedFallback = quality == StreamQuality.SQ.name
            isPlaying = player.isPlaying
            val metadataTitle = player.mediaMetadata.title?.toString()?.trim().orEmpty()
            currentTrackTitle = if (metadataTitle.isBlank() || metadataTitle == selectedStation.name) "Živý přenos" else metadataTitle
            currentArtist = player.mediaMetadata.artist?.toString().orEmpty().takeUnless { it == selectedStation.name }.orEmpty()
            playerStatus = when {
                player.playbackState == Player.STATE_BUFFERING -> "Načítám vysílání…"
                player.playbackState == Player.STATE_READY && player.isPlaying -> if (usedFallback) "Vysílání · SQ" else "Vysílání · HQ"
                player.playbackState == Player.STATE_READY && item != null -> "Přehrávání pozastaveno"
                else -> "Připraveno k přehrávání"
            }
        }
        controller?.let { player ->
            syncFromPlayer(player)
            player.addListener(listener)
        }
        onDispose { controller?.removeListener(listener) }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Ink, surface = Panel, primary = Yellow, onPrimary = Ink,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                if (!showFullPlayer) Column {
                    MiniPlayer(selectedStation.name, currentTrackTitle, currentCoverUrl, playerStatus, isPlaying, ::togglePlayback, onOpen = { showFullPlayer = true })
                    NavigationBar(containerColor = Panel, contentColor = SoftWhite) {
                        val tabs = listOf(
                            Icons.Default.Home to "Domů",
                            Icons.Default.Radio to "Rádia",
                            Icons.Default.CalendarMonth to "Program",
                            Icons.Default.MoreHoriz to "Více"
                        )
                        tabs.forEachIndexed { index, item ->
                            NavigationBarItem(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                icon = { Icon(item.first, contentDescription = item.second) },
                                label = { Text(item.second, fontSize = 11.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Yellow, selectedTextColor = Yellow,
                                    indicatorColor = Ink, unselectedIconColor = SoftWhite,
                                    unselectedTextColor = SoftWhite
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
            if (showFullPlayer) {
                FullPlayerScreen(
                    station = selectedStation, trackTitle = currentTrackTitle, artist = currentArtist, coverUrl = currentCoverUrl,
                    status = playerStatus, playing = isPlaying,
                    onClose = { showFullPlayer = false }, onToggle = ::togglePlayback,
                    onPreviousStation = { val i = RadioCatalog.stations.indexOfFirst { it.id == selectedStation.id }; startStation(RadioCatalog.stations[(i - 1 + RadioCatalog.stations.size) % RadioCatalog.stations.size]) },
                    onNextStation = { val i = RadioCatalog.stations.indexOfFirst { it.id == selectedStation.id }; startStation(RadioCatalog.stations[(i + 1) % RadioCatalog.stations.size]) }
                )
            } else when (selectedTab) {
                0 -> HomeScreen(
                    selectedStation, currentTrackTitle, currentCoverUrl, playerStatus, isPlaying, ::togglePlayback,
                    onOpenRadios = { selectedTab = 1 },
                    onOpenProgram = { selectedTab = 2 },
                    onSelectStation = { startStation(it) },
                    onInfo = ::showInfo,
                    trackHistory = trackHistory
                )
                1 -> RadioScreen(
                    selectedStation, isPlaying, playerStatus, highQualityPreferred,
                    onSelect = { startStation(it) },
                    onQuality = { highQualityPreferred = it; startStation(selectedStation, if (it) StreamQuality.HQ else StreamQuality.SQ) }
                )
                2 -> ProgramScreen()
                else -> MoreScreen(
                    onNotificationSettings = onNotificationSettings,
                    highQualityPreferred = highQualityPreferred,
                    onQuality = {
                        highQualityPreferred = it
                        if (controller?.currentMediaItem != null) {
                            startStation(selectedStation, if (it) StreamQuality.HQ else StreamQuality.SQ)
                        }
                    },
                    onInfo = ::showInfo,
                    sleepTimerMinutes = sleepTimerMinutes,
                    onSleepTimer = { sleepTimerMinutes = it }
                )
            }
            }
        }
    }

    if (dialogTitle != null) {
        AlertDialog(
            onDismissRequest = { dialogTitle = null },
            containerColor = Panel,
            title = { Text(dialogTitle!!, color = Yellow, fontWeight = FontWeight.Bold) },
            text = { Text(dialogMessage, color = SoftWhite) },
            confirmButton = { TextButton(onClick = { dialogTitle = null }) { Text("Zavřít", color = Yellow) } }
        )
    }
}

@Composable
private fun ScreenColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        content = content
    )
}

@Composable
private fun HomeScreen(
    station: RadioStation, trackTitle: String, coverUrl: String?, status: String, playing: Boolean, onToggle: () -> Unit,
    onOpenRadios: () -> Unit, onOpenProgram: () -> Unit,
    onSelectStation: (RadioStation) -> Unit,
    onInfo: (String, String) -> Unit,
    trackHistory: List<String>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).background(Yellow, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Ink, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("NEKONEČNÝ ŠUM", fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                    Text("Rádio, které nekončí.", color = SoftWhite.copy(alpha = .65f), fontSize = 12.sp)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("PRÁVĚ PRO TEBE", color = Yellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Nech se unést\nhudbou.", fontSize = 31.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(24.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("ON AIR", color = Yellow, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.Equalizer, contentDescription = null, tint = Yellow)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(70.dp).background(Yellow, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) {
                        if (coverUrl != null) {
                            AsyncImage(model = coverUrl, contentDescription = "Obal právě přehrávané skladby", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        } else {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Ink, modifier = Modifier.size(44.dp))
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(station.name, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text(trackTitle, color = Yellow, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                        Text(station.description, color = SoftWhite.copy(alpha = .65f), fontSize = 12.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(status, color = SoftWhite.copy(alpha = .65f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                    FilledIconButton(onClick = onToggle, colors = IconButtonDefaults.filledIconButtonColors(containerColor = Yellow, contentColor = Ink)) {
                        Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Přehrát nebo pozastavit")
                    }
                }
            }
        }
        item { SectionTitle("Rychlé spuštění", "VYBER STANICI") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RadioCatalog.stations.forEach { quickStation ->
                    StationActionTile(
                        station = quickStation,
                        selected = quickStation.id == station.id,
                        onClick = { onSelectStation(quickStation) }
                    )
                }
                ActionTile(Icons.Default.List, "Všechna rádia", "Zobrazit přehled stanic a nastavení kvality", onOpenRadios)
            }
        }
        item { SectionTitle("Co se děje v rádiu", "NEKONEČNÝ ŠUM") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ActionTile(Icons.Default.CalendarMonth, "Program vysílání", "Přehled pořadů a vysílacích časů", onOpenProgram)
                ActionTile(Icons.Default.HowToVote, "Anketa posluchačů", "Hlasování zatím není připojeno", { onInfo("Anketa", "Anketa zatím nemá připojený datový zdroj. Tuto funkci doplníme, až bude k dispozici hlasovací systém.") })
                ActionTile(Icons.Default.EmojiEvents, "Hitparáda", "Žebříček oblíbených skladeb", { onInfo("Hitparáda", "Hitparáda zatím nemá připojený zdroj výsledků. Nechceme zobrazovat vymyšlené pořadí skladeb.") })
                ActionTile(Icons.Default.History, "Co právě hrálo?", "Historie naposledy rozpoznaných skladeb", {
                    val historyText = if (trackHistory.isEmpty()) "Zatím nebyly zachyceny žádné názvy skladeb. Historie se začne plnit, jakmile rádio pošle hudební metadata." else trackHistory.joinToString("\n") { "• $it" }
                    onInfo("Historie skladeb", historyText)
                })
            }
        }
    }
}

@Composable
private fun RadioScreen(
    selected: RadioStation, playing: Boolean, status: String, highQualityPreferred: Boolean,
    onSelect: (RadioStation) -> Unit, onQuality: (Boolean) -> Unit
) {
    ScreenColumn {
        Text("Rádia", fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
        Text("Vyber stanici a nalaď si svůj oblíbený zvuk.", color = SoftWhite.copy(alpha = .65f))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RadioCatalog.stations.forEach { station ->
                Row(
                    Modifier.fillMaxWidth().background(if (station.id == selected.id) Yellow.copy(alpha = .12f) else Panel, RoundedCornerShape(18.dp))
                        .clickable { onSelect(station) }.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StationLogo(station = station, size = 54.dp)
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(station.name, fontWeight = FontWeight.Bold)
                        Text(station.description, color = SoftWhite.copy(alpha = .6f), fontSize = 12.sp)
                    }
                    if (station.id == selected.id && playing) Icon(Icons.Default.VolumeUp, contentDescription = "Právě hraje", tint = Yellow)
                    else if (station.id == selected.id) Icon(Icons.Default.CheckCircle, contentDescription = "Vybráno", tint = Yellow)
                    else Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SoftWhite)
                }
            }
        }
        Text("STAV PŘEHRÁVÁNÍ", color = Yellow, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        Text(status, color = SoftWhite)
        Text("Kvalita streamu", fontWeight = FontWeight.Bold)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("HQ", color = Yellow, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Text("Preferovat vysokou kvalitu", modifier = Modifier.weight(1f), fontSize = 13.sp)
            // Default HQ/SQ selection is controlled by the parent preference.
            Switch(checked = highQualityPreferred, onCheckedChange = onQuality)
        }
        Text("Při potížích s HQ se aplikace pokusí přepnout na SQ.", color = SoftWhite.copy(alpha = .55f), fontSize = 12.sp)
    }
}

@Composable
private fun ProgramScreen() {
    ScreenColumn {
        Text("Program", fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
        Text("Co právě vysíláme a co tě čeká.", color = SoftWhite.copy(alpha = .65f))
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Default.CalendarMonth, tint = Yellow, contentDescription = null, modifier = Modifier.size(34.dp))
            Text("Program připravujeme", fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("V aplikaci zatím není napojený aktuální vysílací rozpis. Jakmile bude k dispozici oficiální program rádia, zobrazíme zde pořady a jejich časy.", color = SoftWhite.copy(alpha = .7f), fontSize = 13.sp)
        }
        Text("Nechceme zobrazovat smyšlené pořady ani časy vysílání.", color = SoftWhite.copy(alpha = .5f), fontSize = 12.sp)
    }
}

@Composable
private fun MoreScreen(
    highQualityPreferred: Boolean,
    onNotificationSettings: () -> Unit, onQuality: (Boolean) -> Unit,
    onInfo: (String, String) -> Unit,
    sleepTimerMinutes: Int,
    onSleepTimer: (Int) -> Unit
) {
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    ScreenColumn {
        Text("Více", fontSize = 29.sp, fontWeight = FontWeight.ExtraBold)
        Text("Informace a nastavení aplikace.", color = SoftWhite.copy(alpha = .65f))
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Preferovat HQ stream", fontWeight = FontWeight.SemiBold)
                    Text("Při problému se zkusí SQ", color = SoftWhite.copy(alpha = .55f), fontSize = 12.sp)
                }
                Switch(checked = highQualityPreferred, onCheckedChange = onQuality)
            }
            Divider(color = SoftWhite.copy(alpha = .1f))
            Row(
                Modifier.fillMaxWidth().clickable(onClick = onNotificationSettings).padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Nastavení oznámení", fontWeight = FontWeight.SemiBold)
                    Text("Otevřít systémové nastavení Androidu", color = SoftWhite.copy(alpha = .55f), fontSize = 12.sp)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = "Otevřít nastavení oznámení", tint = Yellow)
            }
        }
        ActionTile(Icons.Default.Timer, "Časovač vypnutí", if (sleepTimerMinutes > 0) "Rádio se vypne za $sleepTimerMinutes min" else "Automaticky pozastavit rádio", { showSleepTimerDialog = true })
        Text("O APLIKACI", color = Yellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        ActionTile(Icons.Default.Info, "O Nekonečném Šumu", "Verze aplikace 0.2.1", { onInfo("Nekonečný Šum", "Nekonečný Šum – rádio, které nekončí.\n\nVerze aplikace 0.2.1\n\nČtyři online hudební stanice na jednom místě.") })
        ActionTile(Icons.Default.Headphones, "Jak nás naladit", "Poslech přes internet", { onInfo("Jak nás naladit", "Vyber stanici v sekci Rádia a stiskni tlačítko Přehrát. Pro poslech je potřeba internetové připojení.") })
        ActionTile(Icons.Default.Mail, "Kontakty", "Kontakt na provozovatele", { onInfo("Kontakty", "Kontaktní údaje zatím nejsou v aplikaci nastavené. Doplníme oficiální e-mail a web rádia.") })
        ActionTile(Icons.Default.Policy, "Soukromí", "Informace o datech", { onInfo("Soukromí", "Aplikace potřebuje internetové připojení pro streamování rádií. Podrobné zásady ochrany osobních údajů doplníme před zveřejněním aplikace.") })
    }
    if (showSleepTimerDialog) {
        AlertDialog(
            onDismissRequest = { showSleepTimerDialog = false },
            containerColor = Panel,
            title = { Text("Časovač vypnutí", color = Yellow, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Za jak dlouho se má rádio automaticky pozastavit?", color = SoftWhite)
                    listOf(15, 30, 45, 60, 90).forEach { minutes ->
                        TextButton(onClick = { onSleepTimer(minutes); showSleepTimerDialog = false }) {
                            Text("$minutes minut", color = Yellow)
                        }
                    }
                    if (sleepTimerMinutes > 0) {
                        TextButton(onClick = { onSleepTimer(0); showSleepTimerDialog = false }) {
                            Text("Zrušit časovač", color = SoftWhite)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSleepTimerDialog = false }) {
                    Text("Zavřít", color = Yellow)
                }
            }
        )
    }
}

@Composable
private fun StationActionTile(station: RadioStation, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(if (selected) Yellow.copy(alpha = .12f) else Panel, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StationLogo(station = station, size = 54.dp)
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(station.name, fontWeight = FontWeight.SemiBold)
            Text(
                if (selected) "Vybraná stanice · klepnutím spustíš" else station.description,
                color = SoftWhite.copy(alpha = .6f),
                fontSize = 12.sp
            )
        }
        Icon(Icons.Default.ChevronRight, contentDescription = "Spustit stanici", tint = Yellow)
    }
}

@Composable
internal fun StationLogo(station: RadioStation, size: androidx.compose.ui.unit.Dp) {
    val logo = when (station.id) {
        "main" -> R.drawable.logo_radio
        "dance" -> R.drawable.logo_dance
        "pop" -> R.drawable.logo_pop
        "czech" -> R.drawable.logo_cz
        else -> R.drawable.logo_radio
    }
    Box(
        Modifier.size(size).background(Color.Black, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(logo),
            contentDescription = "Logo stanice ${station.name}",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun ActionTile(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(15.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Yellow, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = SoftWhite.copy(alpha = .55f), fontSize = 12.sp)
        }
        Icon(Icons.Default.ChevronRight, contentDescription = "Otevřít", tint = SoftWhite.copy(alpha = .5f))
    }
}

@Composable
private fun SectionTitle(title: String, action: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, fontSize = 19.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text(action, color = Yellow, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
    }
}

@Composable
private fun MiniPlayer(stationName: String, trackTitle: String, coverUrl: String?, status: String, playing: Boolean, onToggle: () -> Unit, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(Color(0xFF20202B)).clickable(onClick = onOpen).padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(42.dp).background(Panel, RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
            if (coverUrl != null) AsyncImage(model = coverUrl, contentDescription = "Obal právě přehrávané skladby", modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Yellow, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(trackTitle, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            Text("$stationName · $status", color = SoftWhite.copy(alpha = .55f), fontSize = 11.sp, maxLines = 1)
        }
        IconButton(onClick = onToggle) {
            Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Ovládání přehrávače", tint = Yellow)
        }
    }
}


private suspend fun downloadTrackArtwork(artworkUrl: String): ByteArray? = withContext(Dispatchers.IO) {
    var connection: HttpURLConnection? = null
    try {
        connection = (URL(artworkUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            requestMethod = "GET"
        }
        if (connection.responseCode !in 200..299) return@withContext null
        connection.inputStream.use { it.readBytes() }
    } catch (_: Exception) {
        null
    } finally {
        connection?.disconnect()
    }
}

private suspend fun findTrackArtwork(trackTitle: String): String? = withContext(Dispatchers.IO) {
    var connection: HttpURLConnection? = null
    try {
        val query = Uri.encode(trackTitle)
        connection = (URL("https://itunes.apple.com/search?term=$query&entity=song&limit=5").openConnection() as HttpURLConnection).apply {
            connectTimeout = 5000
            readTimeout = 5000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        if (connection.responseCode !in 200..299) return@withContext null
        val response = connection.inputStream.bufferedReader().use { it.readText() }
        val results = org.json.JSONObject(response).optJSONArray("results") ?: return@withContext null
        for (index in 0 until results.length()) {
            val result = results.optJSONObject(index) ?: continue
            val artwork = result.optString("artworkUrl100")
            if (artwork.startsWith("https://")) return@withContext artwork.replace("100x100bb", "600x600bb")
        }
        null
    } catch (_: Exception) {
        null
    } finally {
        connection?.disconnect()
    }
}
