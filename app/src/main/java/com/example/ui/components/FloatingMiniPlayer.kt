package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.VoiceRoom
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun FloatingMiniPlayer(
  room: VoiceRoom,
  isMicMuted: Boolean,
  isSeated: Boolean,
  onExpand: () -> Unit,
  onToggleMic: () -> Unit,
  onLeave: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .clip(RoundedCornerShape(22.dp))
      .background(
        Brush.horizontalGradient(
          colors = listOf(
            DeepSpaceSurface.copy(alpha = 0.96f),
            Color(0xFF231846).copy(alpha = 0.96f),
          )
        )
      )
      .border(
        width = 1.dp,
        brush = Brush.horizontalGradient(listOf(NeonPurple, ElectricPink, CyberCyan)),
        shape = RoundedCornerShape(22.dp),
      )
      .clickable(onClick = onExpand)
      .padding(horizontal = 10.dp, vertical = 8.dp)
      .testTag("floating_mini_player"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Image(
        painter = painterResource(id = room.wallpaper.drawableRes),
        contentDescription = room.title,
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .border(1.5.dp, CyberCyan, CircleShape),
      )
    }

    Column(modifier = Modifier.weight(1f)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        AnimatedEqualizerBars(isPlaying = true, barColor = CyberCyan, barHeight = 12.dp)
        Text(
          text = room.title,
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = "${room.host.name} • ${room.listenerCount} listening",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    if (isSeated) {
      IconButton(
        onClick = onToggleMic,
        modifier = Modifier
          .size(48.dp)
          .testTag("mini_player_mic_button"),
      ) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(if (isMicMuted) LiveCrimson.copy(alpha = 0.25f) else EmeraldLive.copy(alpha = 0.25f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
            contentDescription = if (isMicMuted) "Unmute microphone" else "Mute microphone",
            tint = if (isMicMuted) LiveCrimson else EmeraldLive,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }

    IconButton(
      onClick = onLeave,
      modifier = Modifier
        .size(48.dp)
        .testTag("mini_player_close_button"),
    ) {
      Box(
        modifier = Modifier
          .size(34.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.1f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Close,
          contentDescription = "Leave voice room",
          tint = TextPrimary,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}
