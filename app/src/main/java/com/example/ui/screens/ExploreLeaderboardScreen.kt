package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LeaderboardPeriod
import com.example.data.model.LeaderboardTab
import com.example.data.model.UserProfile
import com.example.data.model.VoiceRoom
import com.example.ui.components.GlassSurfaceBox
import com.example.ui.components.LevelBadge
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.formatCompactCount
import com.example.ui.state.OyeVibeUiState
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.DiamondBlue
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NeonPrimaryGradient
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ExploreLeaderboardScreen(
  state: OyeVibeUiState,
  onSelectTab: (LeaderboardTab) -> Unit,
  onSelectPeriod: (LeaderboardPeriod) -> Unit,
  onToggleFollow: (UserProfile) -> Unit,
  onChatWithUser: (UserProfile) -> Unit,
  onJoinRoom: (VoiceRoom) -> Unit,
  modifier: Modifier = Modifier,
) {
  val entries = state.leaderboardEntries
  val topThree = entries.take(3)
  val remaining = entries.drop(3)

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Explore & Rankings",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Text(
            text = "Celebrate top voices & generous supporters",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
        Icon(
          imageVector = Icons.Filled.EmojiEvents,
          contentDescription = "Leaderboard Trophy",
          tint = GoldCoin,
          modifier = Modifier.size(30.dp),
        )
      }
    }

    // Trending PK Quick Banner
    val pkRoom = state.rooms.firstOrNull()
    if (pkRoom != null) {
      item {
        GlassSurfaceBox(
          modifier = Modifier
            .fillMaxWidth()
            .clickable { onJoinRoom(pkRoom) }
            .testTag("explore_hot_room_banner"),
          borderBrush = Brush.horizontalGradient(listOf(ElectricPink, CyberCyan)),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Box(
              modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(ElectricPink, NeonPurple))),
              contentAlignment = Alignment.Center,
            ) {
              Text(text = "⚡", fontSize = 22.sp)
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "HOT PK ARENA LIVE NOW",
                style = MaterialTheme.typography.labelSmall,
                color = CyberCyan,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = pkRoom.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(NeonPrimaryGradient)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            ) {
              Text(
                text = "Watch",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }

    // Tab Switcher: Top Gifters / Top Hosts
    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(18.dp))
          .background(DeepSpaceSurface)
          .border(1.dp, GlassBorder.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
          .padding(4.dp),
      ) {
        LeaderboardTab.entries.forEach { tab ->
          val selected = tab == state.leaderboardTab
          Box(
            modifier = Modifier
              .weight(1f)
              .height(42.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(
                if (selected) NeonPrimaryGradient
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
              )
              .clickable { onSelectTab(tab) }
              .testTag("leaderboard_tab_${tab.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = tab.label,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) Color.White else TextSecondary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    // Daily / Weekly Toggle
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        LeaderboardPeriod.entries.forEach { period ->
          val selected = period == state.leaderboardPeriod
          Box(
            modifier = Modifier
              .height(36.dp)
              .clip(RoundedCornerShape(50))
              .background(if (selected) CyberCyan.copy(alpha = 0.22f) else DeepSpaceSurface)
              .border(
                1.dp,
                if (selected) CyberCyan else GlassBorder.copy(alpha = 0.3f),
                RoundedCornerShape(50),
              )
              .clickable { onSelectPeriod(period) }
              .padding(horizontal = 18.dp)
              .testTag("leaderboard_period_${period.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = period.label,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) CyberCyan else TextSecondary,
            )
          }
        }
      }
    }

    if (entries.isEmpty()) {
      item {
        GlassSurfaceBox(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(text = "🏆", fontSize = 32.sp)
            Text(
              text = "Be the first creator on the leaderboard!",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Text(
              text = "Host a room or send gifts to climb the live community rankings.",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          }
        }
      }
    } else {
      // Top Podium (1, 2, or 3+ users)
      item {
        PodiumRow(
          first = topThree.getOrNull(0),
          second = topThree.getOrNull(1),
          third = topThree.getOrNull(2),
          tab = state.leaderboardTab,
        )
      }

      // Show all ranked rows below Podium (or #4+ when 3+ users exist, plus interactive follow rows for #2/#3 if <4)
      val listEntries = if (entries.size > 3) remaining else entries
      items(listEntries, key = { "${state.leaderboardTab}_${state.leaderboardPeriod}_${it.user.id}" }) { entry ->
        val isFollowed = entry.user.id in state.followedUserIds
        LeaderboardRowCard(
          entry = entry,
          tab = state.leaderboardTab,
          isSelf = entry.user.id == state.currentUser.id,
          isFollowed = isFollowed,
          onToggleFollow = { onToggleFollow(entry.user) },
          onChat = { onChatWithUser(entry.user) },
        )
      }
    }
  }
}

@Composable
private fun PodiumRow(
  first: LeaderboardEntry?,
  second: LeaderboardEntry?,
  third: LeaderboardEntry?,
  tab: LeaderboardTab,
) {
  GlassSurfaceBox(
    modifier = Modifier.fillMaxWidth(),
    borderBrush = Brush.linearGradient(listOf(GoldCoin.copy(alpha = 0.55f), NeonPurple.copy(alpha = 0.45f))),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 10.dp, vertical = 18.dp),
      horizontalArrangement = Arrangement.SpaceEvenly,
      verticalAlignment = Alignment.Bottom,
    ) {
      if (second != null) {
        PodiumSlot(
          entry = second,
          medalEmoji = "🥈",
          ringColor = Color(0xFFE2E8F0),
          avatarSize = 58.dp,
          tab = tab,
          modifier = Modifier.weight(1f),
        )
      } else {
        Spacer(modifier = Modifier.weight(1f))
      }
      if (first != null) {
        PodiumSlot(
          entry = first,
          medalEmoji = "👑",
          ringColor = GoldCoin,
          avatarSize = 74.dp,
          tab = tab,
          modifier = Modifier
            .weight(1.1f)
            .padding(bottom = 12.dp),
        )
      }
      if (third != null) {
        PodiumSlot(
          entry = third,
          medalEmoji = "🥉",
          ringColor = Color(0xFFF59E0B),
          avatarSize = 54.dp,
          tab = tab,
          modifier = Modifier.weight(1f),
        )
      } else {
        Spacer(modifier = Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun PodiumSlot(
  entry: LeaderboardEntry,
  medalEmoji: String,
  ringColor: Color,
  avatarSize: androidx.compose.ui.unit.Dp,
  tab: LeaderboardTab,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Text(text = medalEmoji, fontSize = if (entry.rank == 1) 24.sp else 18.sp)
    UserAvatarCircle(
      user = entry.user,
      size = avatarSize,
      emojiSize = if (entry.rank == 1) 30.sp else 22.sp,
      isSpeaking = entry.rank == 1,
      ringColor = ringColor,
      showVerifiedBadge = true,
    )
    Text(
      text = entry.user.name,
      style = MaterialTheme.typography.titleSmall,
      color = TextPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    LevelBadge(level = entry.user.level)
    val icon = if (tab == LeaderboardTab.TOP_GIFTERS) "🪙" else "💎"
    Text(
      text = "$icon ${formatCompactCount(entry.score)}",
      style = MaterialTheme.typography.labelMedium,
      color = if (tab == LeaderboardTab.TOP_GIFTERS) GoldCoin else DiamondBlue,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun LeaderboardRowCard(
  entry: LeaderboardEntry,
  tab: LeaderboardTab,
  isSelf: Boolean,
  isFollowed: Boolean,
  onToggleFollow: () -> Unit,
  onChat: () -> Unit,
) {
  GlassSurfaceBox(modifier = Modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier
          .size(30.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.08f)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "#${entry.rank}",
          style = MaterialTheme.typography.labelLarge,
          color = TextSecondary,
          fontWeight = FontWeight.Bold,
        )
      }

      UserAvatarCircle(user = entry.user, size = 44.dp, emojiSize = 20.sp, showVerifiedBadge = true)

      Column(modifier = Modifier.weight(1f)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = entry.user.name,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          LevelBadge(level = entry.user.level)
        }
        val icon = if (tab == LeaderboardTab.TOP_GIFTERS) "🪙" else "💎"
        Text(
          text = "$icon ${formatCompactCount(entry.score)} ${entry.metricLabel}",
          style = MaterialTheme.typography.bodySmall,
          color = if (tab == LeaderboardTab.TOP_GIFTERS) GoldCoin else DiamondBlue,
        )
      }

      if (isSelf) {
        Box(
          modifier = Modifier
            .height(34.dp)
            .clip(RoundedCornerShape(50))
            .background(CyberCyan.copy(alpha = 0.16f))
            .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(50))
            .padding(horizontal = 14.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "You",
            style = MaterialTheme.typography.labelMedium,
            color = CyberCyan,
            fontWeight = FontWeight.Bold,
          )
        }
      } else {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Box(
            modifier = Modifier
              .height(34.dp)
              .clip(RoundedCornerShape(50))
              .background(CyberCyan.copy(alpha = 0.18f))
              .border(1.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(50))
              .clickable(onClick = onChat)
              .padding(horizontal = 10.dp)
              .testTag("chat_button_${entry.user.id}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "💬",
              fontSize = 14.sp,
            )
          }

          Box(
            modifier = Modifier
              .height(34.dp)
              .clip(RoundedCornerShape(50))
              .background(
                if (isFollowed) Color.White.copy(alpha = 0.1f)
                else NeonPurple.copy(alpha = 0.25f)
              )
              .border(
                1.dp,
                if (isFollowed) GlassBorder.copy(alpha = 0.35f) else NeonPurple,
                RoundedCornerShape(50),
              )
              .clickable(onClick = onToggleFollow)
              .padding(horizontal = 14.dp)
              .testTag("follow_button_${entry.user.id}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (isFollowed) "Following" else "Follow",
              style = MaterialTheme.typography.labelMedium,
              color = if (isFollowed) TextSecondary else Color.White,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }
    }
  }
}
