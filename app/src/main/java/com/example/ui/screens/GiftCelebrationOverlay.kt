package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActiveGiftCelebration
import com.example.data.model.GiftTier
import com.example.data.model.UserProfile
import com.example.data.model.VirtualGift
import com.example.ui.components.CurrencyPill
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NeonPrimaryGradient
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiftDrawerSheet(
  gifts: List<VirtualGift>,
  speakers: List<UserProfile>,
  selectedTargetId: String?,
  coinsBalance: Int,
  onSelectTarget: (String) -> Unit,
  onSendGift: (VirtualGift) -> Unit,
  onOpenBuyCoins: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = DeepSpaceSurface,
    contentColor = TextPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 16.dp)
        .padding(bottom = 20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Send Virtual Gift",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
          )
          Text(
            text = "Celebrate your favorite speaker on stage",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CurrencyPill(emoji = "🪙", amount = coinsBalance, accentColor = GoldCoin)
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(GoldCoin.copy(alpha = 0.2f))
              .border(1.dp, GoldCoin.copy(alpha = 0.6f), RoundedCornerShape(50))
              .clickable(onClick = onOpenBuyCoins)
              .padding(horizontal = 10.dp, vertical = 6.dp)
              .testTag("gift_drawer_buy_coins"),
          ) {
            Text(
              text = "+ Buy",
              style = MaterialTheme.typography.labelMedium,
              color = GoldCoin,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      if (speakers.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Send to:",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
          )
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            items(speakers, key = { it.id }) { speaker ->
              val isSelected = speaker.id == selectedTargetId
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(
                    if (isSelected) NeonPurple.copy(alpha = 0.28f)
                    else ElevatedCardSurface
                  )
                  .border(
                    width = 1.2.dp,
                    color = if (isSelected) CyberCyan else GlassBorder.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(50),
                  )
                  .clickable { onSelectTarget(speaker.id) }
                  .padding(horizontal = 10.dp, vertical = 6.dp)
                  .testTag("gift_target_${speaker.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                UserAvatarCircle(user = speaker, size = 24.dp, emojiSize = 12.sp)
                Text(
                  text = speaker.name,
                  style = MaterialTheme.typography.labelMedium,
                  color = if (isSelected) Color.White else TextSecondary,
                )
              }
            }
          }
        }
      }

      LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(270.dp),
      ) {
        items(gifts, key = { it.id }) { gift ->
          val canAfford = coinsBalance >= gift.costCoins
          val accent = Color(gift.accentColorHex)
          Column(
            modifier = Modifier
              .clip(RoundedCornerShape(18.dp))
              .background(
                Brush.verticalGradient(
                  colors = listOf(
                    accent.copy(alpha = 0.16f),
                    ElevatedCardSurface,
                  )
                )
              )
              .border(
                width = 1.dp,
                color = if (gift.tier == GiftTier.LEGENDARY) GoldCoin.copy(alpha = 0.65f)
                else accent.copy(alpha = 0.4f),
                shape = RoundedCornerShape(18.dp),
              )
              .clickable { onSendGift(gift) }
              .padding(horizontal = 8.dp, vertical = 12.dp)
              .testTag("gift_item_${gift.id}"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            if (gift.tier == GiftTier.LEGENDARY) {
              Text(
                text = "LEGENDARY",
                style = MaterialTheme.typography.labelSmall,
                color = GoldCoin,
                fontWeight = FontWeight.Bold,
              )
            } else {
              Spacer(modifier = Modifier.height(12.dp))
            }
            Text(text = gift.emoji, fontSize = 34.sp)
            Text(
              text = gift.name,
              style = MaterialTheme.typography.labelMedium,
              color = TextPrimary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(if (canAfford) GoldCoin.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
              Text(
                text = "🪙 ${gift.costCoins}",
                style = MaterialTheme.typography.labelSmall,
                color = if (canAfford) GoldCoin else TextSecondary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun GiftCelebrationOverlay(
  celebration: ActiveGiftCelebration?,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  AnimatedVisibility(
    visible = celebration != null,
    enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.85f),
    exit = fadeOut(tween(300)) + scaleOut(targetScale = 0.9f),
    modifier = modifier.fillMaxSize(),
  ) {
    if (celebration != null) {
      val giftColor = Color(celebration.gift.accentColorHex)
      val bounceScale = remember(celebration.id) { Animatable(0.35f) }
      val infiniteTransition = rememberInfiniteTransition(label = "gift_celebration")
      val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4500, easing = LinearEasing)),
        label = "sparkle_orbit",
      )
      val floatOffset by infiniteTransition.animateFloat(
        initialValue = -10f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "gift_float",
      )

      LaunchedEffect(celebration.id) {
        bounceScale.animateTo(
          targetValue = 1f,
          animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
          ),
        )
      }

      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(VoidObsidian.copy(alpha = 0.72f))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onDismiss,
          )
          .testTag("gift_celebration_overlay"),
        contentAlignment = Alignment.Center,
      ) {
        // Particle burst Canvas
        Canvas(
          modifier = Modifier
            .size(300.dp)
            .rotate(rotation),
        ) {
          val center = Offset(size.width / 2f, size.height / 2f)
          val ringRadius = size.minDimension * 0.42f
          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                giftColor.copy(alpha = 0.45f),
                ElectricPink.copy(alpha = 0.18f),
                Color.Transparent,
              ),
              center = center,
              radius = size.minDimension * 0.5f,
            ),
            radius = size.minDimension * 0.5f,
            center = center,
          )

          for (i in 0 until 16) {
            val angleRad = (i * 22.5) * (Math.PI / 180.0)
            val dist = if (i % 2 == 0) ringRadius else ringRadius * 0.68f
            val px = center.x + (cos(angleRad) * dist).toFloat()
            val py = center.y + (sin(angleRad) * dist).toFloat()
            drawCircle(
              color = if (i % 3 == 0) GoldCoin else if (i % 2 == 0) CyberCyan else ElectricPink,
              radius = if (i % 2 == 0) 7.dp.toPx() else 4.dp.toPx(),
              center = Offset(px, py),
            )
          }
        }

        Column(
          modifier = Modifier
            .scale(bounceScale.value)
            .padding(horizontal = 24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier = Modifier
              .size(138.dp)
              .clip(CircleShape)
              .background(
                Brush.radialGradient(
                  listOf(giftColor.copy(alpha = 0.5f), DeepSpaceSurface.copy(alpha = 0.9f))
                )
              )
              .border(2.5.dp, Brush.linearGradient(listOf(GoldCoin, ElectricPink, CyberCyan)), CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = celebration.gift.emoji,
              fontSize = 68.sp,
              modifier = Modifier.padding(top = (floatOffset.coerceAtLeast(0f)).dp),
            )
          }

          Column(
            modifier = Modifier
              .clip(RoundedCornerShape(22.dp))
              .background(
                Brush.horizontalGradient(
                  listOf(
                    DeepSpaceSurface.copy(alpha = 0.95f),
                    ElevatedCardSurface.copy(alpha = 0.95f),
                  )
                )
              )
              .border(1.5.dp, NeonPrimaryGradient, RoundedCornerShape(22.dp))
              .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = celebration.gift.name.uppercase(),
              style = MaterialTheme.typography.titleLarge,
              color = GoldCoin,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${celebration.senderName}  ➜  ${celebration.recipientName}",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
              textAlign = TextAlign.Center,
            )
            Text(
              text = celebration.gift.tagline,
              style = MaterialTheme.typography.bodySmall,
              color = CyberCyan,
            )
          }
        }
      }
    }
  }
}
