package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.data.model.VirtualGift
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.VoidObsidian
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Custom live animated stage character/vehicle for every gift in OyeVibe:
 * - Lions stride across, hinge open their jaws wide with glowing fangs, and emit sonic roar waves.
 * - Dragons swoop, open jaws, and breathe neon fire.
 * - Falcons flap wings & open beak with supersonic waves.
 * - Supercars race with spinning wheels & exhaust flames; Jets blast plasma thrusters;
 *   Yachts glide on neon waves blowing horns; Crowns/Palaces/Roses/Hearts/Mics animate & pulse sound rings!
 */
@Composable
fun LiveAnimatedGiftCharacter(
  gift: VirtualGift,
  stridePhase: Float,
  jawOpenAmount: Float,
  wavePhase: Float,
  modifier: Modifier = Modifier,
) {
  val accent = Color(gift.accentColorHex)

  Box(
    modifier = modifier.size(230.dp),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      when {
        gift.isLionGift || gift.name.contains("Lion", ignoreCase = true) -> {
          drawRoaringLion(
            isEmperor = gift.name.contains("Emperor", ignoreCase = true),
            accent = accent,
            stridePhase = stridePhase,
            jawOpen = jawOpenAmount,
            wavePhase = wavePhase,
          )
        }
        gift.name.contains("Dragon", ignoreCase = true) -> {
          drawFireDragon(
            accent = accent,
            stridePhase = stridePhase,
            jawOpen = jawOpenAmount,
            wavePhase = wavePhase,
          )
        }
        gift.name.contains("Falcon", ignoreCase = true) -> {
          drawCyberFalcon(
            accent = accent,
            flapPhase = stridePhase,
            beakOpen = jawOpenAmount,
            wavePhase = wavePhase,
          )
        }
        gift.name.contains("Car", ignoreCase = true) -> {
          drawSupercarVip(
            accent = accent,
            wheelPhase = stridePhase,
            turboBoost = jawOpenAmount,
          )
        }
        gift.name.contains("Jet", ignoreCase = true) || gift.name.contains("Rocket", ignoreCase = true) -> {
          drawCosmicJet(
            accent = accent,
            flamePhase = stridePhase,
            boomIntensity = jawOpenAmount,
          )
        }
        gift.name.contains("Yacht", ignoreCase = true) -> {
          drawLuxuryYacht(
            accent = accent,
            wavePhase = stridePhase,
            hornBlast = jawOpenAmount,
          )
        }
        gift.name.contains("Crown", ignoreCase = true) || gift.name.contains("Palace", ignoreCase = true) -> {
          drawRoyalTakeover(
            isPalace = gift.name.contains("Palace", ignoreCase = true),
            accent = accent,
            pulsePhase = stridePhase,
            fanfareOpen = jawOpenAmount,
          )
        }
        else -> {
          drawClassicStagePop(
            gift = gift,
            accent = accent,
            pulsePhase = stridePhase,
            openAmount = jawOpenAmount,
          )
        }
      }
    }

    // For Lion gifts with generated artwork, display a glowing floating royal crest medallion beside the animated lion
    val artRes = gift.artworkRes
    if (artRes != null) {
      val crestBob = sin(stridePhase * 2.0 * PI).toFloat() * 4f
      Box(
        modifier = Modifier
          .align(Alignment.TopStart)
          .offset(x = 12.dp, y = (10f + crestBob).dp)
          .size(56.dp)
          .clip(CircleShape)
          .background(VoidObsidian)
          .border(2.dp, GoldCoin, CircleShape),
      ) {
        Image(
          painter = painterResource(id = artRes),
          contentDescription = gift.name,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

private fun DrawScope.drawRoaringLion(
  isEmperor: Boolean,
  accent: Color,
  stridePhase: Float,
  jawOpen: Float,
  wavePhase: Float,
) {
  val w = size.width
  val h = size.height
  val cx = w * 0.44f
  val cy = h * 0.56f
  val furPrimary = if (isEmperor) Color(0xFFF59E0B) else Color(0xFFFBBF24)
  val furDeep = if (isEmperor) Color(0xFF9333EA) else Color(0xFFB45309)
  val maneColor = if (isEmperor) ElectricPink else Color(0xFFD97706)
  val legSwing = sin(stridePhase * 2f * PI).toFloat() * (w * 0.055f)
  val bodyBob = sin(stridePhase * 4f * PI).toFloat() * (h * 0.018f)

  // Golden motion dust trail behind lion
  for (i in 1..4) {
    val trailX = cx - w * (0.18f + i * 0.07f)
    val trailY = cy + h * 0.14f - i * 4f
    drawCircle(
      color = GoldCoin.copy(alpha = 0.35f / i),
      radius = (10f - i * 1.5f).dp.toPx(),
      center = Offset(trailX, trailY),
    )
  }

  // Sweeping tail
  val tailWave = sin(stridePhase * 2f * PI).toFloat() * 14f
  val tailPath = Path().apply {
    moveTo(cx - w * 0.19f, cy + bodyBob)
    quadraticTo(cx - w * 0.34f, cy - h * 0.08f + tailWave, cx - w * 0.30f, cy - h * 0.19f + tailWave)
  }
  drawPath(tailPath, color = furPrimary, style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round))
  drawCircle(color = maneColor, radius = 8.dp.toPx(), center = Offset(cx - w * 0.30f, cy - h * 0.19f + tailWave))

  // Back legs
  drawLine(
    color = furDeep,
    start = Offset(cx - w * 0.14f, cy + h * 0.07f + bodyBob),
    end = Offset(cx - w * 0.17f - legSwing, cy + h * 0.24f),
    strokeWidth = 10.dp.toPx(),
    cap = StrokeCap.Round,
  )
  drawLine(
    color = furDeep,
    start = Offset(cx + w * 0.06f, cy + h * 0.07f + bodyBob),
    end = Offset(cx + w * 0.04f + legSwing, cy + h * 0.24f),
    strokeWidth = 10.dp.toPx(),
    cap = StrokeCap.Round,
  )

  // Muscular Lion Body
  drawOval(
    brush = Brush.horizontalGradient(listOf(furDeep, furPrimary)),
    topLeft = Offset(cx - w * 0.22f, cy - h * 0.07f + bodyBob),
    size = Size(w * 0.34f, h * 0.20f),
  )

  // Front legs
  drawLine(
    color = furPrimary,
    start = Offset(cx - w * 0.11f, cy + h * 0.08f + bodyBob),
    end = Offset(cx - w * 0.09f + legSwing, cy + h * 0.25f),
    strokeWidth = 10.dp.toPx(),
    cap = StrokeCap.Round,
  )
  drawLine(
    color = furPrimary,
    start = Offset(cx + w * 0.09f, cy + h * 0.08f + bodyBob),
    end = Offset(cx + w * 0.13f - legSwing, cy + h * 0.25f),
    strokeWidth = 10.dp.toPx(),
    cap = StrokeCap.Round,
  )

  // Lion Head + Roaring Jaw
  val headCenter = Offset(cx + w * 0.14f, cy - h * 0.08f + bodyBob)
  val shake = if (jawOpen > 0.35f) sin(wavePhase * 8f * PI).toFloat() * 3.5f else 0f
  val hc = Offset(headCenter.x + shake, headCenter.y + shake * 0.5f)

  // Spiky Royal Mane radiating around head
  val spikeCount = 14
  for (i in 0 until spikeCount) {
    val angle = (i * (360.0 / spikeCount) + wavePhase * 20.0) * (PI / 180.0)
    val outerR = w * (0.175f + jawOpen * 0.025f)
    val aLeft = angle - 0.18
    val aRight = angle + 0.18
    val innerR = w * 0.11f
    val spike = Path().apply {
      moveTo(hc.x + (cos(aLeft) * innerR).toFloat(), hc.y + (sin(aLeft) * innerR).toFloat())
      lineTo(hc.x + (cos(angle) * outerR).toFloat(), hc.y + (sin(angle) * outerR).toFloat())
      lineTo(hc.x + (cos(aRight) * innerR).toFloat(), hc.y + (sin(aRight) * innerR).toFloat())
      close()
    }
    drawPath(spike, brush = Brush.radialGradient(listOf(maneColor, furDeep), center = hc, radius = outerR))
  }

  // Head dome
  drawCircle(color = furPrimary, radius = w * 0.12f, center = hc)

  // Royal Crown on Emperor/Golden Lion
  val crownY = hc.y - w * 0.135f
  val crownPath = Path().apply {
    moveTo(hc.x - w * 0.07f, crownY + 8.dp.toPx())
    lineTo(hc.x - w * 0.08f, crownY - 6.dp.toPx())
    lineTo(hc.x - w * 0.03f, crownY + 1.dp.toPx())
    lineTo(hc.x, crownY - 10.dp.toPx())
    lineTo(hc.x + w * 0.03f, crownY + 1.dp.toPx())
    lineTo(hc.x + w * 0.08f, crownY - 6.dp.toPx())
    lineTo(hc.x + w * 0.07f, crownY + 8.dp.toPx())
    close()
  }
  drawPath(crownPath, color = GoldCoin)

  // Fierce eye + glowing brow
  drawCircle(color = VoidObsidian, radius = 4.2.dp.toPx(), center = Offset(hc.x + w * 0.045f, hc.y - w * 0.04f))
  drawCircle(color = CyberCyan, radius = 1.8.dp.toPx(), center = Offset(hc.x + w * 0.05f, hc.y - w * 0.042f))

  // Animated Upper Snout & Lower Jaw (hinges WIDE OPEN when roaring!)
  val jawDrop = jawOpen * (h * 0.088f)
  val mouthLeftX = hc.x + w * 0.03f
  val mouthRightX = hc.x + w * 0.165f
  val upperMouthY = hc.y + w * 0.01f - jawDrop * 0.22f
  val lowerMouthY = hc.y + w * 0.035f + jawDrop

  // Open mouth dark crimson roar interior (visible whenever mouth opens!)
  if (jawOpen > 0.06f) {
    val mouthCavPath = Path().apply {
      moveTo(mouthLeftX, hc.y + w * 0.015f)
      lineTo(mouthRightX, upperMouthY)
      quadraticTo(mouthRightX + w * 0.02f, (upperMouthY + lowerMouthY) * 0.5f, mouthRightX - w * 0.01f, lowerMouthY)
      lineTo(mouthLeftX, hc.y + w * 0.04f)
      close()
    }
    drawPath(
      mouthCavPath,
      brush = Brush.horizontalGradient(listOf(Color(0xFF450A0A), LiveCrimson, Color(0xFFFF6B35))),
    )

    // Sharp glowing white/gold fangs (upper + lower)
    val upperFang = Path().apply {
      moveTo(mouthRightX - w * 0.035f, upperMouthY)
      lineTo(mouthRightX - w * 0.025f, upperMouthY + 9.dp.toPx() * jawOpen.coerceAtLeast(0.35f))
      lineTo(mouthRightX - w * 0.015f, upperMouthY)
      close()
    }
    val lowerFang = Path().apply {
      moveTo(mouthRightX - w * 0.042f, lowerMouthY)
      lineTo(mouthRightX - w * 0.032f, lowerMouthY - 8.dp.toPx() * jawOpen.coerceAtLeast(0.35f))
      lineTo(mouthRightX - w * 0.022f, lowerMouthY)
      close()
    }
    drawPath(upperFang, color = Color.White)
    drawPath(lowerFang, color = Color.White)
  }

  // Upper muzzle
  drawRoundRect(
    color = furPrimary,
    topLeft = Offset(mouthLeftX, upperMouthY - 12.dp.toPx()),
    size = Size(w * 0.145f, 15.dp.toPx()),
    cornerRadius = CornerRadius(12f, 12f),
  )
  // Nose tip
  drawCircle(color = VoidObsidian, radius = 4.5.dp.toPx(), center = Offset(mouthRightX - 2.dp.toPx(), upperMouthY - 6.dp.toPx()))

  // Hinged Lower Jaw
  drawRoundRect(
    color = furDeep,
    topLeft = Offset(mouthLeftX, lowerMouthY - 4.dp.toPx()),
    size = Size(w * 0.135f, 11.dp.toPx()),
    cornerRadius = CornerRadius(10f, 10f),
  )

  // Sonic Sound-Wave Roar Arcs blasting rightwards out of the open mouth!
  if (jawOpen > 0.18f) {
    val mouthExit = Offset(mouthRightX + 4.dp.toPx(), (upperMouthY + lowerMouthY) * 0.5f)
    for (ring in 1..3) {
      val progress = ((wavePhase * 1.8f + ring * 0.33f) % 1f)
      val arcR = (16f + progress * 68f).dp.toPx()
      drawArc(
        color = (if (ring % 2 == 0) GoldCoin else accent).copy(alpha = (1f - progress) * jawOpen),
        startAngle = -38f,
        sweepAngle = 76f,
        useCenter = false,
        topLeft = Offset(mouthExit.x - arcR * 0.55f, mouthExit.y - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
      )
    }
  }
}

private fun DrawScope.drawFireDragon(
  accent: Color,
  stridePhase: Float,
  jawOpen: Float,
  wavePhase: Float,
) {
  val w = size.width
  val h = size.height
  val cx = w * 0.42f
  val cy = h * 0.54f
  val wingFlap = sin(stridePhase * 4f * PI).toFloat() * (h * 0.16f)
  val bodyBob = sin(stridePhase * 2f * PI).toFloat() * (h * 0.03f)

  // Giant neon wing
  val wingPath = Path().apply {
    moveTo(cx - w * 0.04f, cy - h * 0.04f + bodyBob)
    lineTo(cx - w * 0.24f, cy - h * 0.24f + wingFlap)
    lineTo(cx - w * 0.12f, cy - h * 0.04f + wingFlap * 0.5f)
    lineTo(cx - w * 0.28f, cy + h * 0.02f + wingFlap * 0.4f)
    close()
  }
  drawPath(wingPath, brush = Brush.linearGradient(listOf(EmeraldLive, CyberCyan)))

  // Tail + serpentine torso
  val torsoPath = Path().apply {
    moveTo(cx - w * 0.30f, cy + h * 0.08f - bodyBob)
    quadraticTo(cx - w * 0.10f, cy + h * 0.15f + bodyBob, cx + w * 0.12f, cy - h * 0.02f + bodyBob)
  }
  drawPath(torsoPath, brush = Brush.horizontalGradient(listOf(CyberCyan, EmeraldLive)), style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round))

  // Dragon Head + Open Jaws
  val hx = cx + w * 0.14f
  val hy = cy - h * 0.04f + bodyBob
  val jawDrop = jawOpen * (h * 0.08f)

  // Horns
  drawLine(GoldCoin, Offset(hx - 6.dp.toPx(), hy - 12.dp.toPx()), Offset(hx - 20.dp.toPx(), hy - 28.dp.toPx()), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)

  // Fire breath jet out of open dragon mouth
  if (jawOpen > 0.15f) {
    val flameLen = (w * 0.16f + w * 0.24f * jawOpen) * (0.85f + 0.15f * sin(wavePhase * 10f * PI).toFloat())
    val firePath = Path().apply {
      moveTo(hx + w * 0.08f, hy)
      lineTo(hx + w * 0.08f + flameLen, hy - 22.dp.toPx() * jawOpen)
      lineTo(hx + w * 0.08f + flameLen * 1.15f, hy + 2.dp.toPx())
      lineTo(hx + w * 0.08f + flameLen, hy + 22.dp.toPx() * jawOpen)
      close()
    }
    drawPath(
      firePath,
      brush = Brush.horizontalGradient(listOf(Color.White, GoldCoin, Color(0xFFFF5722), accent.copy(alpha = 0.4f))),
    )
  }

  // Upper & lower dragon jaw
  drawRoundRect(
    color = EmeraldLive,
    topLeft = Offset(hx - 10.dp.toPx(), hy - 16.dp.toPx() - jawDrop * 0.2f),
    size = Size(34.dp.toPx(), 16.dp.toPx()),
    cornerRadius = CornerRadius(10f, 10f),
  )
  drawRoundRect(
    color = CyberCyan,
    topLeft = Offset(hx - 6.dp.toPx(), hy + jawDrop),
    size = Size(30.dp.toPx(), 10.dp.toPx()),
    cornerRadius = CornerRadius(8f, 8f),
  )
  drawCircle(GoldCoin, 3.5.dp.toPx(), Offset(hx + 8.dp.toPx(), hy - 10.dp.toPx() - jawDrop * 0.2f))
}

private fun DrawScope.drawCyberFalcon(
  accent: Color,
  flapPhase: Float,
  beakOpen: Float,
  wavePhase: Float,
) {
  val w = size.width
  val h = size.height
  val cx = w * 0.46f
  val cy = h * 0.52f
  val wingY = sin(flapPhase * 5f * PI).toFloat() * (h * 0.20f)

  // Swept Cyber Wings
  val wing = Path().apply {
    moveTo(cx, cy)
    lineTo(cx - w * 0.26f, cy - h * 0.22f + wingY)
    lineTo(cx - w * 0.06f, cy + h * 0.02f)
    lineTo(cx - w * 0.28f, cy + h * 0.16f - wingY * 0.4f)
    close()
  }
  drawPath(wing, brush = Brush.linearGradient(listOf(accent, CyberCyan, ElectricPink)))

  // Streamlined body + head
  drawOval(
    brush = Brush.horizontalGradient(listOf(NeonPurple, CyberCyan)),
    topLeft = Offset(cx - w * 0.12f, cy - h * 0.07f),
    size = Size(w * 0.28f, h * 0.14f),
  )

  // Opening golden beak + sonic rings
  val bx = cx + w * 0.16f
  val drop = beakOpen * 10.dp.toPx()
  drawPath(
    Path().apply {
      moveTo(bx, cy - 5.dp.toPx())
      lineTo(bx + 20.dp.toPx(), cy - 2.dp.toPx() - drop * 0.25f)
      lineTo(bx, cy + 2.dp.toPx())
      close()
    },
    color = GoldCoin,
  )
  drawPath(
    Path().apply {
      moveTo(bx, cy + 2.dp.toPx())
      lineTo(bx + 17.dp.toPx(), cy + 5.dp.toPx() + drop)
      lineTo(bx, cy + 7.dp.toPx())
      close()
    },
    color = GoldCoin,
  )
  if (beakOpen > 0.2f) {
    for (ring in 1..3) {
      val p = (wavePhase * 2f + ring * 0.33f) % 1f
      val r = (14f + p * 54f).dp.toPx()
      drawArc(
        color = CyberCyan.copy(alpha = (1f - p) * beakOpen),
        startAngle = -35f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(bx + 10.dp.toPx() - r * 0.4f, cy - r),
        size = Size(r * 2f, r * 2f),
        style = Stroke(3.dp.toPx(), cap = StrokeCap.Round),
      )
    }
  }
}

private fun DrawScope.drawSupercarVip(
  accent: Color,
  wheelPhase: Float,
  turboBoost: Float,
) {
  val w = size.width
  val h = size.height
  val cx = w * 0.50f
  val cy = h * 0.58f
  val bounce = sin(wheelPhase * 6f * PI).toFloat() * 2.dp.toPx()

  // Exhaust turbo flame popping out left
  val flameW = (28f + 42f * turboBoost).dp.toPx()
  drawPath(
    Path().apply {
      moveTo(cx - w * 0.27f, cy + bounce)
      lineTo(cx - w * 0.27f - flameW, cy - 12.dp.toPx() + bounce)
      lineTo(cx - w * 0.27f - flameW * 1.15f, cy + bounce)
      lineTo(cx - w * 0.27f - flameW, cy + 12.dp.toPx() + bounce)
      close()
    },
    brush = Brush.horizontalGradient(listOf(ElectricPink, GoldCoin, Color.White)),
  )

  // Headlight beam forward
  drawPath(
    Path().apply {
      moveTo(cx + w * 0.28f, cy + bounce)
      lineTo(cx + w * 0.48f, cy - 22.dp.toPx())
      lineTo(cx + w * 0.48f, cy + 22.dp.toPx())
      close()
    },
    brush = Brush.horizontalGradient(listOf(CyberCyan.copy(alpha = 0.55f), Color.Transparent)),
  )

  // Chassis
  val body = Path().apply {
    moveTo(cx - w * 0.28f, cy + 10.dp.toPx() + bounce)
    lineTo(cx - w * 0.24f, cy - 10.dp.toPx() + bounce)
    lineTo(cx - w * 0.08f, cy - 24.dp.toPx() + bounce)
    lineTo(cx + w * 0.10f, cy - 24.dp.toPx() + bounce)
    lineTo(cx + w * 0.29f, cy - 2.dp.toPx() + bounce)
    lineTo(cx + w * 0.29f, cy + 12.dp.toPx() + bounce)
    close()
  }
  drawPath(body, brush = Brush.linearGradient(listOf(NeonPurple, accent, CyberCyan)))

  // Wheels spinning
  val wheels = listOf(Offset(cx - w * 0.16f, cy + 14.dp.toPx()), Offset(cx + w * 0.17f, cy + 14.dp.toPx()))
  wheels.forEach { wc ->
    drawCircle(VoidObsidian, 16.dp.toPx(), wc)
    drawCircle(GoldCoin, 16.dp.toPx(), wc, style = Stroke(3.dp.toPx()))
    rotate(degrees = wheelPhase * 360f * 4f, pivot = wc) {
      drawLine(CyberCyan, Offset(wc.x - 10.dp.toPx(), wc.y), Offset(wc.x + 10.dp.toPx(), wc.y), strokeWidth = 2.5.dp.toPx())
      drawLine(CyberCyan, Offset(wc.x, wc.y - 10.dp.toPx()), Offset(wc.x, wc.y + 10.dp.toPx()), strokeWidth = 2.5.dp.toPx())
    }
  }
}

private fun DrawScope.drawCosmicJet(
  accent: Color,
  flamePhase: Float,
  boomIntensity: Float,
) {
  val w = size.width
  val h = size.height
  val cx = w * 0.50f
  val cy = h * 0.52f
  val pulse = 0.85f + 0.25f * sin(flamePhase * 8f * PI).toFloat()

  rotate(degrees = -12f, pivot = Offset(cx, cy)) {
    // Plasma thruster flame
    val coneLen = (36f + 46f * boomIntensity).dp.toPx() * pulse
    drawPath(
      Path().apply {
        moveTo(cx - w * 0.20f, cy - 12.dp.toPx())
        lineTo(cx - w * 0.20f - coneLen, cy)
        lineTo(cx - w * 0.20f, cy + 12.dp.toPx())
        close()
      },
      brush = Brush.horizontalGradient(listOf(Color.Transparent, ElectricPink, GoldCoin, Color.White)),
    )

    // Rocket fuselage
    drawPath(
      Path().apply {
        moveTo(cx - w * 0.20f, cy - 16.dp.toPx())
        lineTo(cx + w * 0.18f, cy - 16.dp.toPx())
        lineTo(cx + w * 0.30f, cy)
        lineTo(cx + w * 0.18f, cy + 16.dp.toPx())
        lineTo(cx - w * 0.20f, cy + 16.dp.toPx())
        close()
      },
      brush = Brush.horizontalGradient(listOf(NeonPurple, accent, Color.White)),
    )
    // Cockpit glass
    drawCircle(CyberCyan, 9.dp.toPx(), Offset(cx + w * 0.08f, cy))
  }

  if (boomIntensity > 0.2f) {
    drawCircle(
      color = GoldCoin.copy(alpha = boomIntensity * 0.5f),
      radius = (w * 0.32f * boomIntensity).coerceAtLeast(10f),
      center = Offset(cx, cy),
      style = Stroke(3.dp.toPx()),
    )
  }
}

private fun DrawScope.drawLuxuryYacht(
  accent: Color,
  wavePhase: Float,
  hornBlast: Float,
) {
  val w = size.width
  val h = size.height
  val cx = w * 0.50f
  val cy = h * 0.58f
  val rock = sin(wavePhase * 3f * PI).toFloat() * 4f

  // Ocean waves
  for (i in 0..3) {
    val wy = cy + 20.dp.toPx() + i * 6.dp.toPx()
    drawLine(
      color = CyberCyan.copy(alpha = 0.65f - i * 0.15f),
      start = Offset(w * 0.12f, wy),
      end = Offset(w * 0.88f, wy),
      strokeWidth = 3.dp.toPx(),
      cap = StrokeCap.Round,
    )
  }

  rotate(degrees = rock, pivot = Offset(cx, cy)) {
    // Hull
    drawPath(
      Path().apply {
        moveTo(cx - w * 0.26f, cy + 16.dp.toPx())
        lineTo(cx + w * 0.22f, cy + 16.dp.toPx())
        lineTo(cx + w * 0.32f, cy - 6.dp.toPx())
        lineTo(cx - w * 0.28f, cy - 6.dp.toPx())
        close()
      },
      brush = Brush.horizontalGradient(listOf(CyberCyan, Color.White)),
    )
    // Upper VIP deck
    drawRoundRect(
      brush = Brush.horizontalGradient(listOf(accent, GoldCoin)),
      topLeft = Offset(cx - w * 0.16f, cy - 26.dp.toPx()),
      size = Size(w * 0.30f, 20.dp.toPx()),
      cornerRadius = CornerRadius(12f, 12f),
    )
  }

  // Horn sound rings from deck
  if (hornBlast > 0.2f) {
    for (r in 1..3) {
      val radius = (18f + r * 18f * hornBlast).dp.toPx()
      drawCircle(
        color = GoldCoin.copy(alpha = (1f - r * 0.25f) * hornBlast),
        radius = radius,
        center = Offset(cx, cy - 30.dp.toPx()),
        style = Stroke(2.5.dp.toPx()),
      )
    }
  }
}

private fun DrawScope.drawRoyalTakeover(
  isPalace: Boolean,
  accent: Color,
  pulsePhase: Float,
  fanfareOpen: Float,
) {
  val w = size.width
  val h = size.height
  val cx = w * 0.50f
  val cy = h * 0.54f
  val gateGap = fanfareOpen * 16.dp.toPx()

  // Royal starburst rings
  for (i in 1..3) {
    val radius = (38f + i * 24f * (0.4f + fanfareOpen * 0.6f)).dp.toPx()
    drawCircle(
      color = (if (i % 2 == 0) accent else GoldCoin).copy(alpha = 0.45f / i),
      radius = radius,
      center = Offset(cx, cy),
      style = Stroke(3.dp.toPx()),
    )
  }

  if (isPalace) {
    drawRect(
      brush = Brush.verticalGradient(listOf(GoldCoin, NeonPurple)),
      topLeft = Offset(cx - 46.dp.toPx(), cy - 26.dp.toPx()),
      size = Size(92.dp.toPx(), 64.dp.toPx()),
    )
    // Domes
    drawCircle(GoldCoin, 18.dp.toPx(), Offset(cx, cy - 28.dp.toPx()))
    drawCircle(ElectricPink, 12.dp.toPx(), Offset(cx - 32.dp.toPx(), cy - 24.dp.toPx()))
    drawCircle(ElectricPink, 12.dp.toPx(), Offset(cx + 32.dp.toPx(), cy - 24.dp.toPx()))
    // Opening palace doors revealing golden light
    drawRect(
      color = Color.White.copy(alpha = 0.85f),
      topLeft = Offset(cx - gateGap, cy + 4.dp.toPx()),
      size = Size((gateGap * 2f).coerceAtLeast(4f), 34.dp.toPx()),
    )
  } else {
    // Giant animated Royal Crown with pulsing jewels
    val crownScale = 1f + sin(pulsePhase * 4f * PI).toFloat() * 0.08f + fanfareOpen * 0.14f
    rotate(degrees = sin(pulsePhase * 2f * PI).toFloat() * 6f, pivot = Offset(cx, cy)) {
      val cw = 54.dp.toPx() * crownScale
      val ch = 44.dp.toPx() * crownScale
      drawPath(
        Path().apply {
          moveTo(cx - cw, cy + ch * 0.5f)
          lineTo(cx - cw * 1.1f, cy - ch * 0.6f)
          lineTo(cx - cw * 0.4f, cy)
          lineTo(cx, cy - ch)
          lineTo(cx + cw * 0.4f, cy)
          lineTo(cx + cw * 1.1f, cy - ch * 0.6f)
          lineTo(cx + cw, cy + ch * 0.5f)
          close()
        },
        brush = Brush.verticalGradient(listOf(GoldCoin, accent)),
      )
      drawCircle(ElectricPink, 7.dp.toPx(), Offset(cx, cy - ch * 0.9f))
      drawCircle(CyberCyan, 6.dp.toPx(), Offset(cx - cw * 1.05f, cy - ch * 0.55f))
      drawCircle(CyberCyan, 6.dp.toPx(), Offset(cx + cw * 1.05f, cy - ch * 0.55f))
    }
  }
}

private fun DrawScope.drawClassicStagePop(
  gift: VirtualGift,
  accent: Color,
  pulsePhase: Float,
  openAmount: Float,
) {
  val w = size.width
  val h = size.height
  val cx = w * 0.50f
  val cy = h * 0.52f
  val beat = 1f + sin(pulsePhase * 4f * PI).toFloat() * 0.10f + openAmount * 0.18f

  // Sonic chime waves expanding
  for (i in 1..3) {
    val r = (36f + i * 24f * (0.4f + openAmount * 0.6f)).dp.toPx()
    drawCircle(
      color = accent.copy(alpha = (1f - i * 0.25f) * (0.35f + openAmount * 0.55f)),
      radius = r,
      center = Offset(cx, cy),
      style = Stroke(3.dp.toPx()),
    )
  }

  when {
    gift.name.contains("Mic", ignoreCase = true) -> {
      // Singing Golden Mic with sound-bars & open smile glow
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(GoldCoin, CyberCyan)),
        topLeft = Offset(cx - 18.dp.toPx() * beat, cy - 34.dp.toPx() * beat),
        size = Size(36.dp.toPx() * beat, 52.dp.toPx() * beat),
        cornerRadius = CornerRadius(40f, 40f),
      )
      drawRect(
        color = SilverTone,
        topLeft = Offset(cx - 5.dp.toPx(), cy + 18.dp.toPx()),
        size = Size(10.dp.toPx(), 26.dp.toPx()),
      )
    }
    gift.name.contains("Heart", ignoreCase = true) -> {
      val s = 44.dp.toPx() * beat
      val heart = Path().apply {
        moveTo(cx, cy + s * 0.72f)
        cubicTo(cx - s * 1.3f, cy, cx - s * 0.8f, cy - s * 1.0f, cx, cy - s * 0.35f)
        cubicTo(cx + s * 0.8f, cy - s * 1.0f, cx + s * 1.3f, cy, cx, cy + s * 0.72f)
        close()
      }
      drawPath(heart, brush = Brush.radialGradient(listOf(ElectricPink, LiveCrimson), center = Offset(cx, cy), radius = s))
    }
    else -> {
      // Blooming Rose / Flower petals opening wide
      val petalCount = 8
      val spread = 16.dp.toPx() + openAmount * 14.dp.toPx()
      for (i in 0 until petalCount) {
        val angle = (i * (360.0 / petalCount) + pulsePhase * 45.0) * (PI / 180.0)
        val px = cx + (cos(angle) * spread).toFloat()
        val py = cy + (sin(angle) * spread).toFloat()
        drawCircle(
          brush = Brush.radialGradient(listOf(ElectricPink, accent)),
          radius = 20.dp.toPx() * beat,
          center = Offset(px, py),
        )
      }
      drawCircle(GoldCoin, 14.dp.toPx() * beat, Offset(cx, cy))
    }
  }
}

private val SilverTone = Color(0xFFE2E8F0)
