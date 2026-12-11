package cz.nekonecnysum.radio

import android.os.Bundle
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF0F0F12)
private val Panel = Color(0xFF161622)
private val Yellow = Color(0xFFF9D831)
private val SoftWhite = Color(0xFFE4E4E7)

private data class Station(val name: String, val subtitle: String)
private val stations = listOf(
    Station("Nekonečný Šum", "Hlavní rádio"),
    Station("Dance Hits", "Energie na maximum"),
    Station("Pop Hits", "To nejlepší z popu"),
    Station("České hity", "Domácí hudební výběr")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RadioApp() }
    }
}

@Composable
private fun RadioApp() {
    var selectedStation by remember { mutableStateOf(stations.first()) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var isPlaying by remember { mutableStateOf(false) }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Ink,
            surface = Panel,
            primary = Yellow,
            onPrimary = Ink,
            onBackground = Color.White,
            onSurface = Color.White
        )
    ) {
        Scaffold(
            containerColor = Ink,
            bottomBar = {
                Column {
                    MiniPlayer(selectedStation, isPlaying) { isPlaying = !isPlaying }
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
                                    selectedIconColor = Yellow,
                                    selectedTextColor = Yellow,
                                    indicatorColor = Ink,
                                    unselectedIconColor = SoftWhite,
                                    unselectedTextColor = SoftWhite
                                )
                            )
                        }
                    }
                }
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(42.dp).background(Yellow, RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Ink, modifier = Modifier.size(27.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("NEKONEČNÝ ŠUM", fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                            Text("Rádio, které nekončí.", color = SoftWhite.copy(alpha = .65f), fontSize = 12.sp)
                        }
                        Spacer(Modifier.weight(1f))
                        Icon(Icons.Default.NotificationsNone, contentDescription = "Upozornění", tint = SoftWhite)
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Právě pro tebe", color = Yellow, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text("Nech se unést
hudbou.", fontSize = 31.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(26.dp)).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(color = Yellow.copy(alpha = .15f), shape = CircleShape) {
                                Text("ON AIR", color = Yellow, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            Icon(Icons.Default.Equalizer, contentDescription = null, tint = Yellow)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(76.dp).background(Yellow, RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Ink, modifier = Modifier.size(48.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column {
                                Text(selectedStation.name, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                                Text(selectedStation.subtitle, color = SoftWhite.copy(alpha = .65f), fontSize = 13.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Nekonečný výběr hudby", color = SoftWhite.copy(alpha = .6f), fontSize = 12.sp)
                            Spacer(Modifier.weight(1f))
                            FilledIconButton(
                                onClick = { isPlaying = !isPlaying },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Yellow, contentColor = Ink),
                                modifier = Modifier.size(58.dp)
                            ) {
                                Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (isPlaying) "Pozastavit" else "Přehrát", modifier = Modifier.size(32.dp))
                            }
                        }
                        Text("Přehrávání bude aktivováno po ověření streamovací adresy.", color = SoftWhite.copy(alpha = .48f), fontSize = 11.sp)
                    }
                }
                item { SectionTitle("Vyber si rádio", "VŠECHNY STANICE") }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        stations.forEach { station ->
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .background(if (station == selectedStation) Yellow.copy(alpha = .12f) else Panel, RoundedCornerShape(16.dp))
                                    .clickable { selectedStation = station; isPlaying = false }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Radio, contentDescription = null, tint = Yellow, modifier = Modifier.size(25.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(station.name, fontWeight = FontWeight.SemiBold)
                                    Text(station.subtitle, color = SoftWhite.copy(alpha = .55f), fontSize = 12.sp)
                                }
                                if (station == selectedStation) Icon(Icons.Default.CheckCircle, contentDescription = "Vybráno", tint = Yellow)
                                else Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SoftWhite.copy(alpha = .5f))
                            }
                        }
                    }
                }
                item { SectionTitle("Rychlé přístupy", "PROZKOUMEJ") }
                item {
                    val shortcuts = listOf(
                        Icons.Default.HowToVote to "Anketa",
                        Icons.Default.EmojiEvents to "Hitparáda",
                        Icons.Default.Info to "O nás",
                        Icons.Default.CalendarMonth to "Program",
                        Icons.Default.History to "Co šumělo",
                        Icons.Default.Headphones to "Jak nás naladit",
                        Icons.Default.Mail to "Kontakty",
                        Icons.Default.PlayCircle to "Přehrávač"
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        shortcuts.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { shortcut ->
                                    Row(
                                        modifier = Modifier.weight(1f).background(Panel, RoundedCornerShape(15.dp)).padding(13.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(shortcut.first, contentDescription = null, tint = Yellow, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(shortcut.second, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text("CO PRÁVĚ HRAJE?", color = Yellow, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text("Hudební historie se brzy objeví tady.", fontWeight = FontWeight.SemiBold)
                        Text("Po napojení datového zdroje zobrazíme posledních 15 skladeb.", color = SoftWhite.copy(alpha = .55f), fontSize = 12.sp)
                    }
                }
            }
        }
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
private fun MiniPlayer(station: Station, playing: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().background(Color(0xFF20202B)).padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Yellow, modifier = Modifier.size(26.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(station.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(if (playing) "Připraveno k přehrávání" else "Přehrávač je pozastaven", color = SoftWhite.copy(alpha = .55f), fontSize = 11.sp)
        }
        IconButton(onClick = onToggle) {
            Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Ovládání přehrávače", tint = Yellow)
        }
    }
}
