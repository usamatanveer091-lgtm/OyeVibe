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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ActiveGiftCelebration
import com.example.data.model.GiftTier
import com.example.data.model.UserProfile
import com.example.data.model.VirtualGift
import com.example.ui.audio.GiftSoundPlayer
import com.example.ui.components.CurrencyPill
import com.example.ui.components.UserAvatarCircle
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private enum class GiftFilterTab(val label: String) {
  ALL("All"),
  LIONS("🦁 Lions & VIP"),
  LUXURY("Luxury"),
  CLASSIC("Classic"),
}

private fun formatCoins(amount: Int): String =
  NumberFormat.getNumberInstance(Locale.US).format(amount)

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
  var selectedFilter by remember { mutableStateOf(GiftFilterTab.ALL) }

  val filteredGifts = remember(gifts, selectedFilter) {
    when (selectedFilter) {
      GiftFilterTab.ALL -> gifts
      GiftFilterTab.LIONS -> gifts.filter { it.isLionGift || it.tier == GiftTier.MYTHIC }
      GiftFilterTab.LUXURY -> gifts.filter { it.tier == GiftTier.LEGENDARY || it.tier == GiftTier.MYTHIC }
      GiftFilterTab.CLASSIC -> gifts.filter { it.tier == GiftTier.COMMON || it.tier == GiftTier.RARE }
    }
  }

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
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "Send Luxury Gift",
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
          )
          Text(
            text = "Everyone in the room sees the live entrance!",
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
              .border(1.dp, GoldCoin.copy(alpha = 0.65f), RoundedCornerShape(50))
              .clickable(onClick = onOpenBuyCoins)
              .padding(horizontal = 12.dp, vertical = 7.dp)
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
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Send to:",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
          )
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            items(speakers, key = { it.id }) { speaker ->
              val isSelected = speaker.id == selectedTargetId
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(
                    if (isSelected) NeonPurple.copy(alpha = 0.30f)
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

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items(GiftFilterTab.entries, key = { it.name }) { tab ->
          val active = tab == selectedFilter
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(
                if (active) Brush.horizontalGradient(
                  listOf(GoldCoin.copy(alpha = 0.28f), ElectricPink.copy(alpha = 0.25f))
                ) else Brush.horizontalGradient(
                  listOf(ElevatedCardSurface, ElevatedCardSurface)
                )
              )
              .border(
                width = 1.dp,
                color = if (active) GoldCoin else GlassBorder.copy(alpha = 0.25f),
                shape = RoundedCornerShape(50),
              )
              .clickable { selectedFilter = tab }
              .padding(horizontal = 14.dp, vertical = 7.dp)
              .testTag("gift_filter_${tab.name.lowercase()}"),
          ) {
            Text(
              text = tab.label,
              style = MaterialTheme.typography.labelMedium,
              color = if (active) GoldCoin else TextSecondary,
              fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            )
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
          .height(320.dp),
      ) {
        items(filteredGifts, key = { it.id }) { gift ->
          GiftGridItemCard(
            gift = gift,
            canAfford = coinsBalance >= gift.costCoins,
            onClick = { onSendGift(gift) },
          )
        }
      }
    }
  }
}

@Composable
private fun GiftGridItemCard(
  gift: VirtualGift,
  canAfford: Boolean,
  onClick: () -> Unit,
) {
  val accent = Color(gift.accentColorHex)
  val borderBrush = when {
    gift.isLionGift -> Brush.linearGradient(listOf(GoldCoin, ElectricPink, GoldCoin))
    gift.tier == GiftTier.MYTHIC -> Brush.linearGradient(listOf(ElectricPink, CyberCyan, GoldCoin))
    gift.tier == GiftTier.LEGENDARY -> Brush.linearGradient(listOf(GoldCoin, accent))
    else -> Brush.linearGradient(listOf(accent.copy(alpha = 0.45f), accent.copy(alpha = 0.25f)))
  }
  val badgeLabel = when {
    gift.isLionGift && gift.tier == GiftTier.MYTHIC -> "👑 KING LION"
    gift.isLionGift -> "🦁 LION VIP"
    gift.tier == GiftTier.MYTHIC -> "💎 MYTHIC"
    gift.tier == GiftTier.LEGENDARY -> "✨ LEGEND"
    gift.tier == GiftTier.RARE -> "⚡ RARE"
    else -> null
  }
  val badgeColor = when {
    gift.isLionGift || gift.tier == GiftTier.LEGENDARY -> GoldCoin
    gift.tier == GiftTier.MYTHIC -> ElectricPink
    else -> CyberCyan
  }

  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(18.dp))
      .background(
        Brush.verticalGradient(
          colors = listOf(
            accent.copy(alpha = if (gift.isLionGift || gift.tier == GiftTier.MYTHIC) 0.28f else 0.16f),
            ElevatedCardSurface,
          )
        )
      )
      .border(
        width = if (gift.isLionGift || gift.tier == GiftTier.MYTHIC) 1.4.dp else 1.dp,
        brush = borderBrush,
        shape = RoundedCornerShape(18.dp),
      )
      .clickable(onClick = onClick)
      .padding(horizontal = 8.dp, vertical = 10.dp)
      .testTag("gift_item_${gift.id}"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    if (badgeLabel != null) {
      Text(
        text = badgeLabel,
        style = MaterialTheme.typography.labelSmall,
        color = badgeColor,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
        fontSize = 10.sp,
      )
    } else {
      Spacer(modifier = Modifier.height(12.dp))
    }

    if (gift.artworkRes != null) {
      Box(
        modifier = Modifier
          .size(62.dp)
          .clip(CircleShape)
          .background(VoidObsidian)
          .border(1.8.dp, borderBrush, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = gift.artworkRes),
          contentDescription = gift.name,
          contentScale = ContentScale.Crop,
          modifier = Modifier
            .fillMaxSize()
            .clip(CircleShape),
        )
      }
    } else {
      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(CircleShape)
          .background(
            Brush.radialGradient(
              listOf(accent.copy(alpha = 0.28f), VoidObsidian.copy(alpha = 0.55f))
            )
          ),
        contentAlignment = Alignment.Center,
      ) {
        Text(text = gift.emoji, fontSize = 32.sp)
      }
    }

    Text(
      text = gift.name,
      style = MaterialTheme.typography.labelMedium,
      color = TextPrimary,
      fontWeight = if (gift.isLionGift || gift.tier == GiftTier.MYTHIC) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )

    Box(
      modifier = Modifier
        .clip(RoundedCornerShape(50))
        .background(
          if (canAfford) GoldCoin.copy(alpha = 0.18f)
          else Color.White.copy(alpha = 0.08f)
        )
        .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
      Text(
        text = "🪙 ${formatCoins(gift.costCoins)}",
        style = MaterialTheme.typography.labelSmall,
        color = if (canAfford) GoldCoin else TextSecondary,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
fun GiftCelebrationOverlay(
  celebration: ActiveGiftCelebration?,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  DisposableEffect(celebration?.id) {
    if (celebration != null) {
      GiftSoundPlayer.playForGift(celebration.gift)
    }
    onDispose {
      GiftSoundPlayer.stop()
    }
  }

  AnimatedVisibility(
    visible = celebration != null,
    enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.88f),
    exit = fadeOut(tween(300)) + scaleOut(targetScale = 0.94f),
    modifier = modifier.fillMaxSize(),
  ) {
    if (celebration != null) {
      val gift = celebration.gift
      val giftColor = Color(gift.accentColorHex)
      val isRoyalOrMythic = gift.isLionGift || gift.tier == GiftTier.MYTHIC || gift.tier == GiftTier.LEGENDARY

      // 0.0 -> 0.28: stride/fly in from LEFT; 0.28 -> 0.74: center spotlight (mouth open + roar/blast!); 0.74 -> 1.0: exit RIGHT
      val stageProgress = remember(celebration.id) { Animatable(0f) }
      val totalTravelDuration = when {
        gift.isLionGift || gift.tier == GiftTier.MYTHIC -> 4900
        gift.tier == GiftTier.LEGENDARY -> 4300
        else -> 3900
      }

      val infiniteTransition = rememberInfiniteTransition(label = "gift_celebration_live")
      val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing)),
        label = "sunburst_rotation",
      )
      val stridePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(520, easing = LinearEasing)),
        label = "character_stride",
      )
      val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(680, easing = LinearEasing)),
        label = "sound_wave",
      )
      val shimmerFraction by infiniteTransition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "banner_shimmer",
      )

      LaunchedEffect(celebration.id) {
        stageProgress.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = totalTravelDuration, easing = LinearEasing),
        )
      }

      val p = stageProgress.value
      // Smooth piecewise horizontal trajectory: Left (-0.65w) -> Center (0) -> Right (+0.68w)
      val horizontalFraction = when {
        p < 0.26f -> {
          val t = FastOutSlowInEasing.transform(p / 0.26f)
          -0.65f + 0.65f * t
        }
        p <= 0.74f -> {
          // Slight heroic step forward while roaring/performing
          val t = (p - 0.26f) / 0.48f
          -0.02f + 0.04f * t
        }
        else -> {
          val t = FastOutSlowInEasing.transform((p - 0.74f) / 0.26f)
          0.02f + 0.68f * t
        }
      }

      // Jaw/action opens WIDE during center spotlight (0.22..0.72) with dramatic double roar pulse!
      val jawOpenAmount = when {
        p < 0.18f -> 0.15f
        p < 0.30f -> 0.15f + 0.85f * ((p - 0.18f) / 0.12f)
        p < 0.56f -> 0.82f + 0.18f * abs(sin(((p - 0.30f) / 0.26f) * PI * 2.0)).toFloat()
        p < 0.74f -> 1f - 0.8f * ((p - 0.56f) / 0.18f)
        else -> 0.2f
      }.coerceIn(0f, 1f)

      val centerSpotlightScale = when {
        p < 0.26f -> 0.82f + 0.34f * (p / 0.26f)
        p <= 0.74f -> 1.16f + 0.10f * jawOpenAmount
        else -> 1.16f - 0.24f * ((p - 0.74f) / 0.26f)
      }

      val actionCueLabel = when {
        gift.isLionGift -> "🦁 ROOOAAAR!!"
        gift.name.contains("Dragon", ignoreCase = true) -> "🔥 FIRE BREATH!!"
        gift.name.contains("Falcon", ignoreCase = true) -> "⚡ SONIC SWOOP!!"
        gift.name.contains("Car", ignoreCase = true) -> "🏎️ VROOOOM!!"
        gift.name.contains("Jet", ignoreCase = true) -> "🚀 BLAST OFF!!"
        gift.name.contains("Yacht", ignoreCase = true) -> "🛥️ VIP HORN!!"
        gift.name.contains("Crown", ignoreCase = true) || gift.name.contains("Palace", ignoreCase = true) -> "👑 ROYAL FANFARE!!"
        else -> "${gift.emoji} STAGE BLAST!!"
      }

      val tierHeadline = when {
        gift.isLionGift && gift.tier == GiftTier.MYTHIC -> "👑 EMPEROR LION LIVE ROAR"
        gift.isLionGift -> "🦁 GOLDEN LION STAGE ROAR"
        gift.tier == GiftTier.MYTHIC -> "💎 MYTHIC VIP TAKEOVER"
        gift.tier == GiftTier.LEGENDARY -> "✨ LEGENDARY STAGE BLAST"
        gift.tier == GiftTier.RARE -> "⚡ VIP STAGE GIFT"
        else -> "🎁 LIVE STAGE GIFT"
      }

      val borderGradient = if (gift.isLionGift || gift.tier == GiftTier.MYTHIC) {
        Brush.linearGradient(listOf(GoldCoin, ElectricPink, CyberCyan, GoldCoin))
      } else {
        Brush.linearGradient(listOf(GoldCoin, giftColor, CyberCyan))
      }

      BoxWithConstraints(
        modifier = Modifier
          .fillMaxSize()
          .background(
            Brush.radialGradient(
              colors = listOf(
                giftColor.copy(alpha = if (isRoyalOrMythic) 0.30f else 0.18f),
                VoidObsidian.copy(alpha = 0.84f),
                VoidObsidian.copy(alpha = 0.94f),
              )
            )
          )
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {
              GiftSoundPlayer.stop()
              onDismiss()
            },
          )
          .testTag("gift_celebration_overlay"),
        contentAlignment = Alignment.Center,
      ) {
        val containerW = maxWidth
        // Subtle roar camera shake during peak center action for heavy gifts
        val shakeX = if (jawOpenAmount > 0.55f && isRoyalOrMythic) {
          sin(wavePhase * 12.0 * PI).toFloat() * 4f
        } else 0f
        val shakeY = if (jawOpenAmount > 0.55f && isRoyalOrMythic) {
          cos(wavePhase * 10.0 * PI).toFloat() * 3f
        } else 0f

        // Rotating Royal Sunbeams & Starburst Canvas
        Canvas(
          modifier = Modifier
            .size(380.dp)
            .rotate(rotation),
        ) {
          val center = Offset(size.width / 2f, size.height / 2f)
          val maxRadius = size.minDimension * 0.5f

          drawCircle(
            brush = Brush.radialGradient(
              colors = listOf(
                giftColor.copy(alpha = 0.52f),
                GoldCoin.copy(alpha = 0.22f),
                Color.Transparent,
              ),
              center = center,
              radius = maxRadius,
            ),
            radius = maxRadius,
            center = center,
          )

          val rayCount = if (isRoyalOrMythic) 12 else 8
          val rayAngleStep = 360f / rayCount
          for (i in 0 until rayCount) {
            val startDeg = i * rayAngleStep
            val spreadDeg = if (isRoyalOrMythic) 11f else 8f
            val a1 = Math.toRadians((startDeg - spreadDeg).toDouble())
            val a2 = Math.toRadians((startDeg + spreadDeg).toDouble())
            val rayLen = maxRadius * if (i % 2 == 0) 0.98f else 0.78f
            val path = Path().apply {
              moveTo(center.x, center.y)
              lineTo(center.x + (cos(a1) * rayLen).toFloat(), center.y + (sin(a1) * rayLen).toFloat())
              lineTo(center.x + (cos(a2) * rayLen).toFloat(), center.y + (sin(a2) * rayLen).toFloat())
              close()
            }
            drawPath(
              path = path,
              color = (if (i % 2 == 0) GoldCoin else giftColor).copy(alpha = 0.15f),
            )
          }
        }

        // Expanding Shockwave Ring during center action
        Canvas(modifier = Modifier.size(340.dp)) {
          if (jawOpenAmount > 0.2f) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension * 0.48f
            drawCircle(
              color = GoldCoin.copy(alpha = jawOpenAmount * 0.55f),
              radius = maxR * (0.4f + wavePhase * 0.6f),
              center = center,
              style = Stroke(width = 4.dp.toPx()),
            )
          }
        }

        Column(
          modifier = Modifier
            .offset(x = shakeX.dp, y = shakeY.dp)
            .padding(horizontal = 20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          // Top Live Tier Crown Badge
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(
                Brush.horizontalGradient(
                  listOf(
                    GoldCoin.copy(alpha = 0.28f),
                    giftColor.copy(alpha = 0.34f),
                    ElectricPink.copy(alpha = 0.28f),
                  )
                )
              )
              .border(1.2.dp, GoldCoin.copy(alpha = 0.85f), RoundedCornerShape(50))
              .padding(horizontal = 16.dp, vertical = 6.dp),
          ) {
            Text(
              text = tierHeadline,
              style = MaterialTheme.typography.labelLarge,
              color = GoldCoin,
              fontWeight = FontWeight.ExtraBold,
              letterSpacing = 0.8.sp,
            )
          }

          // Cross-Screen Travelling Live Character / Vehicle / Roaring Lion!
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(235.dp),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier = Modifier
                .offset(x = containerW * horizontalFraction)
                .scale(centerSpotlightScale),
            ) {
              LiveAnimatedGiftCharacter(
                gift = gift,
                stridePhase = stridePhase,
                jawOpenAmount = jawOpenAmount,
                wavePhase = wavePhase,
              )
            }

            if (jawOpenAmount > 0.35f) {
              Box(
                modifier = Modifier
                  .align(Alignment.BottomCenter)
                  .clip(RoundedCornerShape(50))
                  .background(VoidObsidian.copy(alpha = 0.78f))
                  .border(1.dp, GoldCoin, RoundedCornerShape(50))
                  .padding(horizontal = 14.dp, vertical = 4.dp),
              ) {
                Text(
                  text = actionCueLabel,
                  style = MaterialTheme.typography.labelMedium,
                  color = GoldCoin,
                  fontWeight = FontWeight.ExtraBold,
                  letterSpacing = 1.sp,
                )
              }
            }
          }

          // Shimmering Luxury Entrance Banner Card
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(24.dp))
              .background(
                Brush.linearGradient(
                  colors = listOf(
                    DeepSpaceSurface.copy(alpha = 0.96f),
                    ElevatedCardSurface.copy(alpha = 0.96f),
                    DeepSpaceSurface.copy(alpha = 0.96f),
                  )
                )
              )
              .border(1.8.dp, borderGradient, RoundedCornerShape(24.dp)),
          ) {
            Canvas(modifier = Modifier.matchParentSize()) {
              val w = size.width
              val h = size.height
              val startX = w * shimmerFraction
              drawRect(
                brush = Brush.linearGradient(
                  colors = listOf(
                    Color.Transparent,
                    GoldCoin.copy(alpha = 0.14f),
                    Color.Transparent,
                  ),
                  start = Offset(startX - 120f, 0f),
                  end = Offset(startX + 120f, h),
                )
              )
            }

            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
              Text(
                text = gift.name.uppercase(),
                style = MaterialTheme.typography.headlineSmall,
                color = GoldCoin,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp,
                textAlign = TextAlign.Center,
              )

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                  .clip(RoundedCornerShape(50))
                  .background(VoidObsidian.copy(alpha = 0.65f))
                  .border(1.dp, GlassBorder.copy(alpha = 0.3f), RoundedCornerShape(50))
                  .padding(horizontal = 14.dp, vertical = 6.dp),
              ) {
                Text(
                  text = celebration.senderName,
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "➜",
                  style = MaterialTheme.typography.titleMedium,
                  color = GoldCoin,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = celebration.recipientName,
                  style = MaterialTheme.typography.titleMedium,
                  color = CyberCyan,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Text(
                text = gift.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary.copy(alpha = 0.9f),
                textAlign = TextAlign.Center,
              )

              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(GoldCoin.copy(alpha = 0.2f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                  Text(
                    text = "🪙 ${formatCoins(gift.costCoins)} Coins",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldCoin,
                    fontWeight = FontWeight.Bold,
                  )
                }
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(ElectricPink.copy(alpha = 0.2f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                  Text(
                    text = "🔊 LIVE WITH SOUND",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricPink,
                    fontWeight = FontWeight.ExtraBold,
                  )
                }
              }
            }
          }

          Text(
            text = "Tap anywhere to continue",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary.copy(alpha = 0.75f),
          )
        }
      }
    }
  }
}

