package cz.nekonecnysum.radio

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

@Composable
internal fun FullPlayerScreen(
    station: RadioStation,
    trackTitle: String,
    artist: String,
    coverUrl: String?,
    status: String,
    playing: Boolean,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onPreviousStation: () -> Unit,
    onNextStation: () -> Unit
) {
    var dragDistance by remember { mutableFloatStateOf(0f) }
    Column(
        Modifier.fillMaxSize()
            .background(Color(0xFF0F0F12))
            .pointerInput(station.id) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { _, amount -> dragDistance += amount },
                    onDragEnd = {
                        if (dragDistance < -75f) onNextStation()
                        if (dragDistance > 75f) onPreviousStation()
                        dragDistance = 0f
                    },
                    onDragCancel = { dragDistance = 0f }
                )
            }
            .padding(horizontal = 24.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onClose) {
                Icon(Icons.Default.ExpandMore, contentDescription = "Zavřít přehrávač", tint = Color.White, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.weight(1f))
            Text("PRÁVĚ HRAJE", color = Color(0xFFF9D831), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Spacer(Modifier.weight(1f))
            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = Color(0xFFF9D831), modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.weight(0.7f))
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .background(Color(0xFF191923), RoundedCornerShape(24.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (!coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = coverUrl,
                    contentDescription = "Obal alba",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                StationLogo(station = station, size = 240.dp)
            }
        }
        Spacer(Modifier.height(34.dp))
        Text(
            trackTitle.ifBlank { "Živý přenos" },
            color = Color.White,
            fontSize = 25.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
        Spacer(Modifier.height(8.dp))
        Text(
            artist.ifBlank { station.name },
            color = Color(0xFFF9D831),
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Spacer(Modifier.height(5.dp))
        Text(station.name, color = Color.White.copy(alpha = .7f), fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(5.dp))
        Text(status, color = Color(0xFFE4E4E7).copy(alpha = .58f), fontSize = 12.sp)
        Spacer(Modifier.weight(0.65f))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onPreviousStation, modifier = Modifier.size(58.dp)) {
                Icon(Icons.Default.SkipPrevious, contentDescription = "Předchozí stanice", tint = Color.White, modifier = Modifier.size(34.dp))
            }
            FilledIconButton(
                onClick = onToggle,
                modifier = Modifier.size(78.dp),
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(0xFFF9D831), contentColor = Color(0xFF0F0F12))
            ) {
                Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = if (playing) "Pozastavit" else "Přehrát", modifier = Modifier.size(42.dp))
            }
            IconButton(onClick = onNextStation, modifier = Modifier.size(58.dp)) {
                Icon(Icons.Default.SkipNext, contentDescription = "Další stanice", tint = Color.White, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Přejetím doleva nebo doprava přepneš stanici", color = Color(0xFFE4E4E7).copy(alpha = .45f), fontSize = 11.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.weight(0.35f))
    }
}
