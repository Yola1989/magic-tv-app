package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.EpgProgramEntity
import com.example.ui.theme.MagicBorderSubtle
import com.example.ui.theme.MagicCardElevated
import com.example.ui.theme.MagicCyanGlow
import com.example.ui.theme.MagicElectricBlue
import com.example.ui.theme.MagicPurple
import com.example.ui.theme.MagicSurfaceNavy
import com.example.ui.theme.MagicTextPrimary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class EpgSnapshot(
    val current: EpgProgramEntity?,
    val upcoming: List<EpgProgramEntity>,
    val progress: Float
)

object EpgHelper {
    fun resolveSnapshot(
        programs: List<EpgProgramEntity>?,
        nowEpochSec: Long = System.currentTimeMillis() / 1_000L
    ): EpgSnapshot {
        if (programs.isNullOrEmpty()) return EpgSnapshot(null, emptyList(), 0f)
        val sorted = programs.sortedBy { it.startEpochSec }
        val current = sorted.firstOrNull { nowEpochSec in it.startEpochSec..it.endEpochSec }
        val upcoming = sorted.filter { it.startEpochSec > nowEpochSec }.take(6)
        val progress = if (current != null && current.endEpochSec > current.startEpochSec) {
            ((nowEpochSec - current.startEpochSec).toFloat() /
                (current.endEpochSec - current.startEpochSec).toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
        return EpgSnapshot(current = current, upcoming = upcoming, progress = progress)
    }

    fun formatTimeRange(startEpochSec: Long, endEpochSec: Long): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        return "${fmt.format(Date(startEpochSec * 1_000L))} - ${fmt.format(Date(endEpochSec * 1_000L))}"
    }

    fun formatTime(epochSec: Long): String {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        return fmt.format(Date(epochSec * 1_000L))
    }
}

@Composable
fun ChannelLogoAvatar(
    name: String,
    logoUrl: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    cornerRadius: Dp = 12.dp
) {
    val initials = remember(name) {
        name.trim()
            .split(" ", "-", "_", "|")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "TV" }
    }
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(MagicCardElevated, MagicSurfaceNavy)
                )
            )
            .border(1.dp, MagicBorderSubtle.copy(alpha = 0.8f), shape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelLarge,
            color = MagicCyanGlow,
            fontWeight = FontWeight.Bold
        )
        if (logoUrl.startsWith("http://", ignoreCase = true) ||
            logoUrl.startsWith("https://", ignoreCase = true)
        ) {
            AsyncImage(
                model = logoUrl,
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MagicElectricBlue.copy(alpha = 0.08f),
                                MagicPurple.copy(alpha = 0.08f)
                            )
                        )
                    )
            )
        }
    }
}
