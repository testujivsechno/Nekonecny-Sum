package cz.nekonecnysum.radio

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import android.os.Bundle
import android.net.Uri

enum class StreamQuality { HQ, SQ }

data class RadioStation(
    val id: String,
    val name: String,
    val description: String,
    val hqUrl: String,
    val sqUrl: String
) {
    fun toMediaItem(quality: StreamQuality = StreamQuality.HQ): MediaItem {
        val url = if (quality == StreamQuality.HQ) hqUrl else sqUrl
        return MediaItem.Builder()
            .setUri(url)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(name)
                    .setArtist(name)
                    .setArtworkUri(Uri.parse("android.resource://cz.nekonecnysum.radio/drawable/" + when (id) { "dance" -> "logo_dance"; "pop" -> "logo_pop"; "czech" -> "logo_cz"; else -> "logo_radio" }))
                    .setExtras(Bundle().apply {
                        putString("station_id", id)
                        putString("stream_quality", quality.name)
                    })
                    .build()
            )
            .build()
    }
}

object RadioCatalog {
    val stations = listOf(
        RadioStation(
            "main", "Nekonečný Šum", "Hlavní rádio",
            "https://evcast.mediacp.eu:1935/stream",
            "https://evcast.mediacp.eu:1925/stream"
        ),
        RadioStation(
            "dance", "Dance Hits", "Energie na maximum",
            "https://evcast.mediacp.eu:1945/stream",
            "https://evcast.mediacp.eu:1895/stream"
        ),
        RadioStation(
            "pop", "Pop Hits", "To nejlepší z popu",
            "https://evcast.mediacp.eu:1735/stream",
            "https://evcast.mediacp.eu:1155/stream"
        ),
        RadioStation(
            "czech", "České hity", "Domácí hudební výběr",
            "https://evcast.mediacp.eu:1455/stream",
            "https://evcast.mediacp.eu:1145/stream"
        )
    )

    fun find(id: String): RadioStation? = stations.firstOrNull { it.id == id }
}
