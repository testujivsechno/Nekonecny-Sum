package cz.nekonecnysum.radio

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

/**
 * Stream addresses are deliberately null until verified against the station's
 * official stream source. Do not substitute website page URLs for audio URLs.
 */
data class RadioStation(
    val id: String,
    val name: String,
    val description: String,
    val streamUrl: String? = null
) {
    fun toMediaItem(): MediaItem? {
        val url = streamUrl?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
            ?: return null

        return MediaItem.Builder()
            .setUri(url)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(name)
                    .setArtist("Nekonečný Šum")
                    .setDisplayTitle(name)
                    .build()
            )
            .build()
    }
}

object RadioCatalog {
    val stations = listOf(
        RadioStation("main", "Nekonečný Šum", "Hlavní rádio"),
        RadioStation("dance", "Dance Hits", "Energie na maximum"),
        RadioStation("pop", "Pop Hits", "To nejlepší z popu"),
        RadioStation("czech", "České hity", "Domácí hudební výběr")
    )

    fun find(id: String): RadioStation? = stations.firstOrNull { it.id == id }
}
