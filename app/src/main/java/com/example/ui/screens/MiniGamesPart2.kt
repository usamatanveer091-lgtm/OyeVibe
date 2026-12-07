package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

// --- Game 4: Fishing Hunt ---

private data class FishSpecies(
  val name: String,
  val emoji: String,
  val multiplier: Int,
  val speed: Float,
  val sizeSp: Int,
)

private val fishCatalog = listOf(
  FishSpecies("Clownfish", "🐠", 2, 0.011f, 26),
  FishSpecies("Puffer", "🐡", 3, 0.009f, 28),
  FishSpecies("Cyber Squid", "🐙", 5, 0.012f, 30),
  FishSpecies("Golden Shark", "🦈", 10, 0.015f, 34),
  FishSpecies("Sea Dragon", "🐉", 25, 0.018f, 38),
)

private data class SwimmingFish(
  val id: String,
  val species: FishSpecies,
  val xFraction: Float,
  val yFraction: Float,
  val movingRight: Boolean,
)

private fun spawnFish(startInside: Boolean = false): SwimmingFish {
  val pick = Random.nextInt(100)
  val species = when {
    pick < 42 -> fishCatalog[0]
    pick < 68 -> fishCatalog[1]
    pick < 84 -> fishCatalog[2]
    pick < 95 -> fishCatalog[3]
    else -> fishCatalog[4]
  }
  val right = Random.nextBoolean()
  val x = if (startInside) 0.15f + Random.nextFloat() * 0.7f else if (right) -0.05f else 1.05f
  val y = 0.12f + Random.nextFloat() * 0.72f
  return SwimmingFish(
    id = UUID.randomUUID().toString().take(8),
    species = species,
    xFraction = x,
    yFraction = y,
    movingRight = right,
  )
}

@Composable
fun FishingHuntGame(
  chipsBalance: Int,
  onDeltaChips: (Int) -> Unit,
  onMessage: (String) -> Unit,
) {
  var cannonPower by remember { mutableIntStateOf(50) }
  var statusText by remember { mutableStateOf("Tap any swimming fish to fire your Neon Net!") }
  var blastPos by remember { mutableStateOf<Offset?>(null) }
  val fishes = remember {
    mutableStateListOf<SwimmingFish>().apply {
      repeat(8) { add(spawnFish(startInside = true)) }
    }
  }

  LaunchedEffect(Unit) {
    while (true) {
      delay(55L)
      for (i in fishes.indices) {
        val f = fishes[i]
        val nextX = f.xFraction + (if (f.movingRight) f.species.speed else -f.species.speed)
        fishes[i] = if (nextX < -0.12f || nextX > 1.12f) {
          spawnFish(startInside = false)
        } else {
          f.copy(xFraction = nextX)
        }
      }
    }
  }

  LaunchedEffect(blastPos) {
    if (blastPos != null) {
      delay(220L)
      blastPos = null
    }
  }

  fun shootAt(fx: Float, fy: Float, rawOffset: Offset) {
    if (chipsBalance < cannonPower) {
      onMessage("Not enough Arcade Chips! Tap Free Refill above.")
      return
    }
    onDeltaChips(-cannonPower)
    blastPos = rawOffset

    // Find closest fish within generous tap radius
    val hitIndex = fishes.indices.minByOrNull { idx ->
      hypot(fishes[idx].xFraction - fx, fishes[idx].yFraction - fy)
    }
    val hitFish = hitIndex?.let { fishes[it] }
    val dist = if (hitFish != null) hypot(hitFish.xFraction - fx, hitFish.yFraction - fy) else 99f

    if (hitIndex != null && hitFish != null && dist <= 0.16f) {
      // Catch probability scales inversely with multiplier so sharks/dragons feel exciting
      val catchChance = when {
        hitFish.species.multiplier >= 25 -> 0.45f
        hitFish.species.multiplier >= 10 -> 0.60f
        else -> 0.85f
      }
      if (Random.nextFloat() <= catchChance) {
        val win = cannonPower * hitFish.species.multiplier
        onDeltaChips(win)
        statusText = "🎯 Caught ${hitFish.species.emoji} ${hitFish.species.name} (+${win} Chips!)"
        fishes[hitIndex] = spawnFish(startInside = false)
      } else {
        statusText = "${hitFish.species.emoji} ${hitFish.species.name} dodged! Fire again!"
      }
    } else {
      statusText = "💦 Splash! Aim directly at a fish to catch it."
    }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("game_fishing_hunt"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(CyberCyan.copy(alpha = 0.14f))
        .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
        .padding(10.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = statusText,
        style = MaterialTheme.typography.labelLarge,
        color = CyberCyan,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
    }

    // Ocean Arena
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxWidth()
        .height(265.dp)
        .clip(RoundedCornerShape(22.dp))
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFF041C32), Color(0xFF062C43), Color(0xFF031424))
          )
        )
        .border(1.5.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
        .pointerInput(cannonPower, chipsBalance) {
          detectTapGestures { offset ->
            val fx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
            val fy = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
            shootAt(fx, fy, offset)
          }
        },
    ) {
      val arenaW = maxWidth
      val arenaH = maxHeight

      // Neon underwater rays + blast net visual
      Canvas(modifier = Modifier.fillMaxSize()) {
        val blast = blastPos
        if (blast != null) {
          drawLine(
            color = CyberCyan.copy(alpha = 0.85f),
            start = Offset(size.width / 2f, size.height),
            end = blast,
            strokeWidth = 4.dp.toPx(),
            cap = StrokeCap.Round,
          )
          drawCircle(
            color = GoldCoin.copy(alpha = 0.65f),
            radius = 32.dp.toPx(),
            center = blast,
            style = Stroke(width = 3.dp.toPx()),
          )
        }
      }

      fishes.forEach { fish ->
        val xPos = arenaW * fish.xFraction - 18.dp
        val yPos = arenaH * fish.yFraction - 18.dp
        Column(
          modifier = Modifier.offset(x = xPos, y = yPos),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Text(text = fish.species.emoji, fontSize = fish.species.sizeSp.sp)
          Text(
            text = "x${fish.species.multiplier}",
            style = MaterialTheme.typography.labelSmall,
            color = GoldCoin,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
          )
        }
      }

      // Cannon base at bottom center
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .padding(bottom = 6.dp)
          .clip(RoundedCornerShape(50))
          .background(VoidObsidian.copy(alpha = 0.8f))
          .border(1.dp, GoldCoin, RoundedCornerShape(50))
          .padding(horizontal = 14.dp, vertical = 4.dp),
      ) {
        Text(
          text = "🔫 CANNON: 🪙 $cannonPower",
          style = MaterialTheme.typography.labelSmall,
          color = GoldCoin,
          fontWeight = FontWeight.Bold,
        )
      }
    }

    // Cannon Power Switcher
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(20, 50, 100).forEach { power ->
        val active = power == cannonPower
        Box(
          modifier = Modifier
            .weight(1f)
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) CyberCyan.copy(alpha = 0.25f) else ElevatedCardSurface)
            .border(1.dp, if (active) CyberCyan else GlassBorder.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .clickable { cannonPower = power },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "🔫 $power / shot",
            style = MaterialTheme.typography.labelMedium,
            color = if (active) CyberCyan else TextSecondary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

// --- Game 5: Rocket Crash Multiplier ---

@Composable
fun RocketCrashGame(
  chipsBalance: Int,
  onDeltaChips: (Int) -> Unit,
  onMessage: (String) -> Unit,
) {
  val scope = rememberCoroutineScope()
  var bet by remember { mutableIntStateOf(100) }
  var isFlying by remember { mutableStateOf(false) }
  var crashed by remember { mutableStateOf(false) }
  var cashedOut by remember { mutableStateOf(false) }
  var multiplier by remember { mutableFloatStateOf(1.00f) }
  var statusText by remember { mutableStateOf("Set stake & launch! Cash out before BOOM!") }

  fun generateCrashPoint(): Float {
    val r = Random.nextFloat()
    return when {
      r < 0.14f -> 1.05f + Random.nextFloat() * 0.20f
      r < 0.55f -> 1.30f + Random.nextFloat() * 1.40f
      r < 0.85f -> 2.70f + Random.nextFloat() * 3.00f
      else -> 5.70f + Random.nextFloat() * 7.50f
    }
  }

  fun launchRocket() {
    if (isFlying) return
    if (chipsBalance < bet) {
      onMessage("Not enough Arcade Chips! Tap Free Refill.")
      return
    }
    onDeltaChips(-bet)
    isFlying = true
    crashed = false
    cashedOut = false
    multiplier = 1.00f
    val crashAt = generateCrashPoint()
    statusText = "🚀 Ascending! Tap CASH OUT anytime..."

    scope.launch {
      while (isFlying && !cashedOut) {
        delay(65L)
        if (!isFlying || cashedOut) break
        val step = (0.025f + multiplier * 0.028f)
        val next = multiplier + step
        if (next >= crashAt) {
          multiplier = crashAt
          isFlying = false
          crashed = true
          statusText = "💥 BOOM! Rocket crashed at ${String.format(Locale.US, "%.2fx", crashAt)}"
          break
        } else {
          multiplier = next
        }
      }
    }
  }

  fun cashOut() {
    if (!isFlying || cashedOut) return
    cashedOut = true
    isFlying = false
    val win = (bet * multiplier).roundToInt()
    onDeltaChips(win)
    val fmt = String.format(Locale.US, "%.2fx", multiplier)
    statusText = "🏆 CASHED OUT at $fmt! Won +$win Chips!"
    onMessage("🚀 Rocket Cash Out: +$win Chips ($fmt)!")
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("game_rocket"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(225.dp)
        .clip(RoundedCornerShape(22.dp))
        .background(
          Brush.verticalGradient(
            listOf(Color(0xFF0F0724), VoidObsidian, Color(0xFF1D0D3B))
          )
        )
        .border(
          1.5.dp,
          when {
            crashed -> LiveCrimson
            cashedOut -> EmeraldLive
            else -> ElectricPink.copy(alpha = 0.7f)
          },
          RoundedCornerShape(22.dp),
        )
        .padding(16.dp),
    ) {
      // Trajectory curve Canvas
      Canvas(modifier = Modifier.fillMaxSize()) {
        val progress = ((multiplier - 1f) / 6f).coerceIn(0.02f, 0.96f)
        val start = Offset(16.dp.toPx(), size.height - 16.dp.toPx())
        val end = Offset(
          start.x + (size.width - 40.dp.toPx()) * progress,
          start.y - (size.height - 40.dp.toPx()) * progress,
        )
        val path = Path().apply {
          moveTo(start.x, start.y)
          quadraticTo(start.x + (end.x - start.x) * 0.55f, start.y, end.x, end.y)
        }
        drawPath(
          path = path,
          brush = Brush.linearGradient(
            if (crashed) listOf(LiveCrimson, Color(0xFF991B1B))
            else listOf(CyberCyan, ElectricPink, GoldCoin)
          ),
          style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
        )
      }

      Column(
        modifier = Modifier.align(Alignment.Center),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = if (crashed) "💥" else "🚀",
          fontSize = 44.sp,
        )
        Text(
          text = String.format(Locale.US, "%.2fx", multiplier),
          style = MaterialTheme.typography.displaySmall,
          color = when {
            crashed -> LiveCrimson
            cashedOut -> EmeraldLive
            else -> GoldCoin
          },
          fontWeight = FontWeight.ExtraBold,
        )
        Text(
          text = statusText,
          style = MaterialTheme.typography.bodySmall,
          color = TextPrimary,
          textAlign = TextAlign.Center,
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf(50, 100, 500).forEach { opt ->
        val active = opt == bet
        Box(
          modifier = Modifier
            .weight(1f)
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) GoldCoin.copy(alpha = 0.25f) else ElevatedCardSurface)
            .border(1.dp, if (active) GoldCoin else GlassBorder.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .clickable(enabled = !isFlying) { bet = opt },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "🪙 $opt",
            style = MaterialTheme.typography.labelMedium,
            color = if (active) GoldCoin else TextSecondary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    if (isFlying) {
      val livePayout = (bet * multiplier).roundToInt()
      Button(
        onClick = ::cashOut,
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("rocket_cashout_btn"),
      ) {
        Text(
          text = "CASH OUT  🪙 $livePayout",
          color = VoidObsidian,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 16.sp,
        )
      }
    } else {
      Button(
        onClick = ::launchRocket,
        colors = ButtonDefaults.buttonColors(containerColor = ElectricPink),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("rocket_launch_btn"),
      ) {
        Text(
          text = "🚀 LAUNCH ROCKET (🪙 $bet)",
          color = Color.White,
          fontWeight = FontWeight.ExtraBold,
          fontSize = 16.sp,
        )
      }
    }
  }
}

// --- Game 6: Chicken Run ---

private val chickenLaneMultipliers = listOf(1.30f, 1.75f, 2.40f, 3.60f, 6.00f, 12.00f)

@Composable
fun ChickenRunGame(
  chipsBalance: Int,
  onDeltaChips: (Int) -> Unit,
  onMessage: (String) -> Unit,
) {
  var bet by remember { mutableIntStateOf(100) }
  var hardMode by remember { mutableStateOf(false) }
  var isRunning by remember { mutableStateOf(false) }
  var currentLane by remember { mutableIntStateOf(-1) } // -1 = start curb, 0..5 = highway lanes
  var hitCarLane by remember { mutableIntStateOf(-1) }
  var statusText by remember { mutableStateOf("Cross lanes to multiply chips—collect before a car hits!") }

  val crashChancePerStep = if (hardMode) 0.28f else 0.16f
  val currentMultiplier = if (currentLane in chickenLaneMultipliers.indices) {
    val boost = if (hardMode) 1.35f else 1.0f
    chickenLaneMultipliers[currentLane] * boost
  } else 1.0f

  fun startRun() {
    if (chipsBalance < bet) {
      onMessage("Not enough Arcade Chips! Tap Free Refill.")
      return
    }
    onDeltaChips(-bet)
    isRunning = true
    currentLane = -1
    hitCarLane = -1
    statusText = "🐔 Ready on the curb! Tap STEP FORWARD to cross Lane 1."
  }

  fun collectWinnings() {
    if (!isRunning || currentLane < 0) return
    val win = (bet * currentMultiplier).roundToInt()
    onDeltaChips(win)
    isRunning = false
    statusText = "🥚 Safely banked +$win Chips at ${String.format(Locale.US, "%.2fx", currentMultiplier)}!"
    onMessage("🐔 Chicken Run cashed +$win Chips!")
  }

  fun stepForward() {
    if (!isRunning) return
    val nextLane = currentLane + 1
    if (nextLane >= chickenLaneMultipliers.size) {
      collectWinnings()
      return
    }
    if (Random.nextFloat() < crashChancePerStep) {
      isRunning = false
      hitCarLane = nextLane
      currentLane = nextLane
      statusText = "🚗 BEEP! Traffic hit on Lane ${nextLane + 1}. Try again!"
    } else {
      currentLane = nextLane
      val m = chickenLaneMultipliers[nextLane] * (if (hardMode) 1.35f else 1.0f)
      if (nextLane == chickenLaneMultipliers.lastIndex) {
        val win = (bet * m).roundToInt()
        onDeltaChips(win)
        isRunning = false
        statusText = "👑 GOLDEN EGG FINISH! Won +$win Chips!"
        onMessage("🐔 Golden Egg Finish! +$win Chips!")
      } else {
        statusText = "🐔 Made it to Lane ${nextLane + 1} (${String.format(Locale.US, "%.2fx", m)})! Step or Collect?"
      }
    }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("game_chicken_run"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(EmeraldLive.copy(alpha = 0.14f))
        .border(1.dp, EmeraldLive.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
        .padding(10.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = statusText,
        style = MaterialTheme.typography.labelLarge,
        color = if (hitCarLane >= 0) LiveCrimson else EmeraldLive,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
    }

    // 6-Lane Neon Road Visual
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .height(148.dp)
        .clip(RoundedCornerShape(18.dp))
        .background(Color(0xFF111827))
        .border(1.5.dp, GlassBorder.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
        .padding(8.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      chickenLaneMultipliers.forEachIndexed { idx, baseMult ->
        val mult = baseMult * (if (hardMode) 1.35f else 1.0f)
        val hasChicken = currentLane == idx
        val hasCrash = hitCarLane == idx
        val cleared = currentLane > idx && hitCarLane < 0

        Column(
          modifier = Modifier
            .weight(1f)
            .fillMaxSize()
            .clip(RoundedCornerShape(12.dp))
            .background(
              when {
                hasCrash -> LiveCrimson.copy(alpha = 0.35f)
                hasChicken -> EmeraldLive.copy(alpha = 0.32f)
                cleared -> GoldCoin.copy(alpha = 0.16f)
                else -> Color.White.copy(alpha = 0.06f)
              }
            )
            .border(
              1.dp,
              when {
                hasCrash -> LiveCrimson
                hasChicken -> EmeraldLive
                cleared -> GoldCoin.copy(alpha = 0.5f)
                else -> Color.White.copy(alpha = 0.12f)
              },
              RoundedCornerShape(12.dp),
            )
            .padding(vertical = 8.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = String.format(Locale.US, "%.1fx", mult),
            style = MaterialTheme.typography.labelSmall,
            color = if (cleared || hasChicken) GoldCoin else TextSecondary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = when {
              hasCrash -> "💥"
              hasChicken -> "🐔"
              idx == chickenLaneMultipliers.lastIndex -> "🥚"
              cleared -> "✅"
              else -> "🚧"
            },
            fontSize = 24.sp,
          )
          Text(
            text = "L${idx + 1}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            fontSize = 10.sp,
          )
        }
      }
    }

    // Difficulty + Bet Row
    if (!isRunning) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(false to "Easy (1x)", true to "Pro (1.35x)").forEach { (isHard, label) ->
          val active = hardMode == isHard
          Box(
            modifier = Modifier
              .weight(1f)
              .height(38.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(if (active) NeonPurple.copy(alpha = 0.3f) else ElevatedCardSurface)
              .border(1.dp, if (active) NeonPurple else GlassBorder.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
              .clickable { hardMode = isHard },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelMedium,
              color = if (active) Color.White else TextSecondary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(50, 100, 500).forEach { opt ->
          val active = opt == bet
          Box(
            modifier = Modifier
              .weight(1f)
              .height(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(if (active) GoldCoin.copy(alpha = 0.25f) else ElevatedCardSurface)
              .border(1.dp, if (active) GoldCoin else GlassBorder.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
              .clickable { bet = opt },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "🪙 $opt",
              style = MaterialTheme.typography.labelMedium,
              color = if (active) GoldCoin else TextSecondary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      Button(
        onClick = ::startRun,
        colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("chicken_start_btn"),
      ) {
        Text(
          text = "🐔 START CHICKEN RUN (🪙 $bet)",
          color = VoidObsidian,
          fontWeight = FontWeight.ExtraBold,
        )
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Button(
          onClick = ::stepForward,
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1.3f)
            .height(50.dp)
            .testTag("chicken_step_btn"),
        ) {
          Text(
            text = "STEP LANE ${currentLane + 2} ➜",
            color = VoidObsidian,
            fontWeight = FontWeight.ExtraBold,
          )
        }
        val collectAmt = (bet * currentMultiplier).roundToInt()
        Button(
          onClick = ::collectWinnings,
          enabled = currentLane >= 0,
          colors = ButtonDefaults.buttonColors(containerColor = GoldCoin),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("chicken_collect_btn"),
        ) {
          Text(
            text = if (currentLane >= 0) "COLLECT $collectAmt" else "STEP FIRST",
            color = VoidObsidian,
            fontWeight = FontWeight.ExtraBold,
          )
        }
      }
    }
  }
}
