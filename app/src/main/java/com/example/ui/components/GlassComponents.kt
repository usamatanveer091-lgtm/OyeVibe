package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RoomTag
import com.example.data.model.UserProfile
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.DiamondBlue
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.VoidObsidian

@Composable
fun GlassSurfaceBox(
  modifier: Modifier = Modifier,
  shape: Shape = RoundedCornerShape(20.dp),
  backgroundColor: Color = GlassSurface,
  borderBrush: Brush = Brush.linearGradient(
    colors = listOf(GlassBorder, Color(0x1AA855F7))
  ),
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .clip(shape)
      .background(backgroundColor)
      .border(width = 1.dp, brush = borderBrush, shape = shape),
    content = content,
  )
}

@Composable
fun UserAvatarCircle(
  user: UserProfile,
  size: Dp = 48.dp,
  emojiSize: TextUnit = 22.sp,
  isSpeaking: Boolean = false,
  ringColor: Color = CyberCyan,
  showVerifiedBadge: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val infiniteTransition = rememberInfiniteTransition(label = "speaking_pulse")
  val pulseScale by infiniteTransition.animateFloat(
    initialValue = 1.0f,
    targetValue = 1.24f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "pulse_scale",
  )
  val pulseAlpha by infiniteTransition.animateFloat(
    initialValue = 0.75f,
    targetValue = 0f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Restart,
    ),
    label = "pulse_alpha",
  )

  Box(
    modifier = modifier.size(size),
    contentAlignment = Alignment.Center,
  ) {
    if (isSpeaking) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .scale(pulseScale)
          .clip(CircleShape)
          .border(2.dp, ringColor.copy(alpha = pulseAlpha), CircleShape),
      )
      Box(
        modifier = Modifier
          .fillMaxSize()
          .scale(1.09f)
          .clip(CircleShape)
          .border(2.dp, Brush.linearGradient(listOf(ringColor, ElectricPink)), CircleShape),
      )
    }

    Box(
      modifier = Modifier
        .fillMaxSize()
        .clip(CircleShape)
        .background(
          Brush.linearGradient(
            colors = listOf(Color(user.gradientStartHex), Color(user.gradientEndHex))
          )
        )
        .border(
          width = if (isSpeaking) 2.dp else 1.5.dp,
          color = if (isSpeaking) Color.White else Color.White.copy(alpha = 0.25f),
          shape = CircleShape,
        ),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = user.avatarEmoji,
        fontSize = emojiSize,
      )
    }

    if (showVerifiedBadge && user.isHostVerified) {
      Icon(
        imageVector = Icons.Filled.Verified,
        contentDescription = "Verified Host",
        tint = CyberCyan,
        modifier = Modifier
          .align(Alignment.BottomEnd)
          .size((size.value * 0.34f).dp)
          .background(VoidObsidian, CircleShape)
          .padding(1.dp),
      )
    }
  }
}

@Composable
fun AnimatedEqualizerBars(
  isPlaying: Boolean = true,
  barColor: Color = CyberCyan,
  barHeight: Dp = 14.dp,
  modifier: Modifier = Modifier,
) {
  val transition = rememberInfiniteTransition(label = "eq")
  val b1 by transition.animateFloat(
    initialValue = 0.3f,
    targetValue = 1.0f,
    animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
    label = "b1",
  )
  val b2 by transition.animateFloat(
    initialValue = 0.9f,
    targetValue = 0.25f,
    animationSpec = infiniteRepeatable(tween(340), RepeatMode.Reverse),
    label = "b2",
  )
  val b3 by transition.animateFloat(
    initialValue = 0.4f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
    label = "b3",
  )

  val heights = if (isPlaying) listOf(b1, b2, b3) else listOf(0.3f, 0.3f, 0.3f)
  Row(
    modifier = modifier.height(barHeight),
    horizontalArrangement = Arrangement.spacedBy(2.dp),
    verticalAlignment = Alignment.Bottom,
  ) {
    heights.forEach { fraction ->
      Box(
        modifier = Modifier
          .width(3.dp)
          .height(barHeight * fraction)
          .clip(RoundedCornerShape(2.dp))
          .background(barColor),
      )
    }
  }
}

@Composable
fun RoomTagBadge(tag: RoomTag, modifier: Modifier = Modifier) {
  val (bgBrush, dotColor) = when (tag) {
    RoomTag.LIVE -> Brush.horizontalGradient(listOf(LiveCrimson, ElectricPink)) to Color.White
    RoomTag.PK -> Brush.horizontalGradient(listOf(NeonPurple, CyberCyan)) to GoldCoin
    RoomTag.PARTY -> Brush.horizontalGradient(listOf(ElectricPink, Color(0xFFF97316))) to Color.White
    RoomTag.CHILL -> Brush.horizontalGradient(listOf(Color(0xFF0EA5E9), EmeraldLive)) to Color.White
  }

  Row(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(bgBrush)
      .padding(horizontal = 8.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Box(
      modifier = Modifier
        .size(6.dp)
        .clip(CircleShape)
        .background(dotColor),
    )
    Text(
      text = tag.label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = Color.White,
    )
  }
}

@Composable
fun CurrencyPill(
  emoji: String,
  amount: Int,
  accentColor: Color = GoldCoin,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(DeepSpaceSurface.copy(alpha = 0.9f))
      .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(50))
      .padding(horizontal = 10.dp, vertical = 5.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(text = emoji, fontSize = 13.sp)
    Spacer(modifier = Modifier.width(5.dp))
    Text(
      text = formatCompactCount(amount),
      style = MaterialTheme.typography.labelLarge,
      color = TextPrimary,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
fun LevelBadge(level: Int, modifier: Modifier = Modifier) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(
        Brush.horizontalGradient(listOf(NeonPurple, DiamondBlue))
      )
      .padding(horizontal = 7.dp, vertical = 2.dp),
  ) {
    Text(
      text = "Lv.$level",
      style = MaterialTheme.typography.labelSmall,
      color = Color.White,
      fontWeight = FontWeight.Bold,
    )
  }
}

fun formatCompactCount(count: Int): String {
  return when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f)
    count >= 10_000 -> String.format("%.1fK", count / 1_000f)
    count >= 1_000 -> String.format("%,d", count)
    else -> count.toString()
  }
}
