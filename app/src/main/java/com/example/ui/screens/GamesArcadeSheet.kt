package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.MiniGameType
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian
import java.text.NumberFormat
import java.util.Locale

@Composable
fun GamesArcadeDialog(
  activeGame: MiniGameType?,
  gameChips: Int,
  coinsBalance: Int,
  onSelectGame: (MiniGameType?) -> Unit,
  onDeltaChips: (Int) -> Unit,
  onRefillFreeChips: () -> Unit,
  onBuyChipsWithCoins: () -> Unit,
  onMessage: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  BackHandler {
    if (activeGame != null) {
      onSelectGame(null)
    } else {
      onDismiss()
    }
  }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFF160E31), VoidObsidian, Color(0xFF0A0716))
          )
        )
        .statusBarsPadding()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      // Top Arcade Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (activeGame != null) {
          IconButton(
            onClick = { onSelectGame(null) },
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.1f))
              .testTag("arcade_back_btn"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back to Games",
              tint = Color.White,
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = activeGame?.let { "${it.emoji} ${it.title}" } ?: "🎮 OyeVibe Game Arcade",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = activeGame?.subtitle ?: "6 Fun Virtual Games • Entertainment Chips Only",
            style = MaterialTheme.typography.labelSmall,
            color = CyberCyan,
            maxLines = 1,
          )
        }

        IconButton(
          onClick = onDismiss,
          modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.1f))
            .testTag("arcade_close_btn"),
        ) {
          Icon(
            imageVector = Icons.Filled.Close,
            contentDescription = "Close Arcade",
            tint = Color.White,
          )
        }
      }

      // Chips Wallet Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(DeepSpaceSurface)
          .border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
          .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column {
          Text(
            text = "ARCADE FUN CHIPS",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            fontSize = 10.sp,
          )
          Text(
            text = "🪙 ${NumberFormat.getNumberInstance(Locale.US).format(gameChips)}",
            style = MaterialTheme.typography.titleMedium,
            color = GoldCoin,
            fontWeight = FontWeight.ExtraBold,
          )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(EmeraldLive.copy(alpha = 0.2f))
              .border(1.dp, EmeraldLive.copy(alpha = 0.65f), RoundedCornerShape(50))
              .clickable(onClick = onRefillFreeChips)
              .padding(horizontal = 10.dp, vertical = 6.dp)
              .testTag("arcade_free_refill_btn"),
          ) {
            Text(
              text = "+ Free Chips",
              style = MaterialTheme.typography.labelSmall,
              color = EmeraldLive,
              fontWeight = FontWeight.Bold,
            )
          }

          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(NeonPurple.copy(alpha = 0.25f))
              .border(1.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(50))
              .clickable(onClick = onBuyChipsWithCoins)
              .padding(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Text(
              text = "100🪙➜5K",
              style = MaterialTheme.typography.labelSmall,
              color = CyberCyan,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      if (activeGame == null) {
        // 6-Game Grid
        LazyVerticalGrid(
          columns = GridCells.Fixed(2),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          contentPadding = PaddingValues(vertical = 4.dp),
          modifier = Modifier.weight(1f),
        ) {
          items(MiniGameType.entries, key = { it.name }) { game ->
            val accent = Color(game.accentColorHex)
            Column(
              modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(
                  Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.26f), ElevatedCardSurface)
                  )
                )
                .border(1.3.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                .clickable { onSelectGame(game) }
                .padding(16.dp)
                .testTag("game_card_${game.name.lowercase()}"),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Box(
                modifier = Modifier
                  .size(62.dp)
                  .clip(CircleShape)
                  .background(VoidObsidian.copy(alpha = 0.65f))
                  .border(1.5.dp, accent, CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                Text(text = game.emoji, fontSize = 32.sp)
              }
              Text(
                text = game.title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = game.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(accent.copy(alpha = 0.24f))
                  .padding(horizontal = 14.dp, vertical = 5.dp),
              ) {
                Text(
                  text = "PLAY NOW",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White,
                  fontWeight = FontWeight.ExtraBold,
                )
              }
            }
          }
        }
      } else {
        Column(
          modifier = Modifier
            .weight(1f)
            .verticalScroll(rememberScrollState()),
        ) {
          when (activeGame) {
            MiniGameType.GREEDY_LION -> GreedyLionGame(
              chipsBalance = gameChips,
              onDeltaChips = onDeltaChips,
              onMessage = onMessage,
            )
            MiniGameType.TEEN_PATTI -> TeenPattiGame(
              isPro = false,
              chipsBalance = gameChips,
              onDeltaChips = onDeltaChips,
              onMessage = onMessage,
            )
            MiniGameType.TEEN_PATTI_PRO -> TeenPattiGame(
              isPro = true,
              chipsBalance = gameChips,
              onDeltaChips = onDeltaChips,
              onMessage = onMessage,
            )
            MiniGameType.FISHING_HUNT -> FishingHuntGame(
              chipsBalance = gameChips,
              onDeltaChips = onDeltaChips,
              onMessage = onMessage,
            )
            MiniGameType.ROCKET -> RocketCrashGame(
              chipsBalance = gameChips,
              onDeltaChips = onDeltaChips,
              onMessage = onMessage,
            )
            MiniGameType.CHICKEN_RUN -> ChickenRunGame(
              chipsBalance = gameChips,
              onDeltaChips = onDeltaChips,
              onMessage = onMessage,
            )
          }
          Spacer(modifier = Modifier.height(16.dp))
        }
      }

      Text(
        text = "My Wallet Coins: 🪙 $coinsBalance • Arcade uses virtual fun chips (no cash payout).",
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
    }
  }
}
