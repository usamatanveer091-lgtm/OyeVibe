package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlin.random.Random

private data class LionSlot(
  val id: Int,
  val label: String,
  val emoji: String,
  val multiplier: Int,
  val weight: Int,
  val colorHex: Long,
)

private val greedyLionSlots = listOf(
  LionSlot(0, "Lion", "🦁", 45, 3, 0xFFF59E0B),
  LionSlot(1, "Crown", "👑", 25, 6, 0xFFD946EF),
  LionSlot(2, "Roast", "🍗", 15, 10, 0xFFEF4444),
  LionSlot(3, "Burger", "🍔", 10, 14, 0xFF06B6D4),
  LionSlot(4, "Pizza", "🍕", 8, 17, 0xFFA855F7),
  LionSlot(5, "Fries", "🍟", 5, 18, 0xFF10B981),
  LionSlot(6, "Corn", "🌽", 5, 16, 0xFF22D3EE),
  LionSlot(7, "Cherry", "🍒", 5, 16, 0xFFEC4899),
)

@Composable
fun GreedyLionGame(
  chipsBalance: Int,
  onDeltaChips: (Int) -> Unit,
  onMessage: (String) -> Unit,
) {
  val scope = rememberCoroutineScope()
  var selectedStake by remember { mutableIntStateOf(100) }
  var isSpinning by remember { mutableStateOf(false) }
  var highlightedSlot by remember { mutableIntStateOf(0) }
  var lastResultText by remember { mutableStateOf("Place chips on any slot & tap SPIN!") }
  val bets = remember { mutableStateMapOf<Int, Int>() }

  // Ring layout indices around 3x3 matrix:
  // [0][1][2]
  // [7] C [3]
  // [6][5][4]
  val gridMapping = listOf(
    0, 1, 2,
    7, -1, 3,
    6, 5, 4,
  )

  fun placeBet(slotId: Int) {
    if (isSpinning) return
    if (chipsBalance < selectedStake) {
      onMessage("Not enough Arcade Chips! Tap Free Refill above.")
      return
    }
    onDeltaChips(-selectedStake)
    bets[slotId] = (bets[slotId] ?: 0) + selectedStake
  }

  fun clearBets() {
    if (isSpinning) return
    val refund = bets.values.sum()
    if (refund > 0) {
      onDeltaChips(refund)
      bets.clear()
    }
  }

  fun spinWheel() {
    if (isSpinning) return
    if (bets.values.sum() == 0) {
      onMessage("Tap at least one slot (e.g. 🦁 Lion or 🍔 Burger) to bet!")
      return
    }
    isSpinning = true
    lastResultText = "Spinning the Greedy Lion Wheel..."
    scope.launch {
      val totalWeight = greedyLionSlots.sumOf { it.weight }
      var pick = Random.nextInt(totalWeight)
      var winner = greedyLionSlots.first()
      for (slot in greedyLionSlots) {
        pick -= slot.weight
        if (pick < 0) {
          winner = slot
          break
        }
      }
      val totalSteps = 24 + ((winner.id - highlightedSlot + 8) % 8)
      for (step in 1..totalSteps) {
        highlightedSlot = (highlightedSlot + 1) % 8
        val pause = when {
          step > totalSteps - 4 -> 220L
          step > totalSteps - 9 -> 130L
          else -> 65L
        }
        delay(pause)
      }
      val winningBet = bets[winner.id] ?: 0
      val payout = winningBet * winner.multiplier
      if (payout > 0) {
        onDeltaChips(payout)
        lastResultText = "${winner.emoji} ${winner.label} (x${winner.multiplier}) HIT! Won +$payout Chips!"
        onMessage("🦁 Greedy Lion paid +$payout Chips!")
      } else {
        lastResultText = "${winner.emoji} ${winner.label} (x${winner.multiplier}) landed. Try again!"
      }
      bets.clear()
      isSpinning = false
    }
  }

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("game_greedy_lion"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Result Banner
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(GoldCoin.copy(alpha = 0.14f))
        .border(1.dp, GoldCoin.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
        .padding(12.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = lastResultText,
        style = MaterialTheme.typography.labelLarge,
        color = GoldCoin,
        fontWeight = FontWeight.Bold,
        textAlign = TextAlign.Center,
      )
    }

    // 3x3 Ring Wheel
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      gridMapping.chunked(3).forEach { rowIds ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          rowIds.forEach { slotId ->
            if (slotId == -1) {
              // Center Spin Core
              val totalBet = bets.values.sum()
              Column(
                modifier = Modifier
                  .weight(1f)
                  .height(92.dp)
                  .clip(RoundedCornerShape(18.dp))
                  .background(
                    Brush.radialGradient(
                      listOf(GoldCoin.copy(alpha = 0.35f), ElectricPink.copy(alpha = 0.25f), VoidObsidian)
                    )
                  )
                  .border(1.5.dp, GoldCoin, RoundedCornerShape(18.dp))
                  .clickable(enabled = !isSpinning, onClick = ::spinWheel)
                  .padding(6.dp)
                  .testTag("greedy_lion_spin_btn"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Text(text = if (isSpinning) "⏳" else "🦁", fontSize = 24.sp)
                Text(
                  text = if (isSpinning) "SPINNING" else "SPIN",
                  style = MaterialTheme.typography.labelLarge,
                  color = GoldCoin,
                  fontWeight = FontWeight.ExtraBold,
                )
                Text(
                  text = "Bet: $totalBet",
                  style = MaterialTheme.typography.labelSmall,
                  color = TextPrimary,
                )
              }
            } else {
              val slot = greedyLionSlots[slotId]
              val isActive = highlightedSlot == slotId
              val betAmount = bets[slotId] ?: 0
              val scale by animateFloatAsState(if (isActive) 1.05f else 1f, label = "slot_scale")
              val slotColor = Color(slot.colorHex)

              Column(
                modifier = Modifier
                  .weight(1f)
                  .height(92.dp)
                  .scale(scale)
                  .clip(RoundedCornerShape(18.dp))
                  .background(
                    if (isActive) slotColor.copy(alpha = 0.36f) else ElevatedCardSurface
                  )
                  .border(
                    width = if (isActive) 2.2.dp else if (betAmount > 0) 1.4.dp else 1.dp,
                    color = if (isActive) GoldCoin else if (betAmount > 0) CyberCyan else GlassBorder.copy(alpha = 0.3f),
                    shape = RoundedCornerShape(18.dp),
                  )
                  .clickable(enabled = !isSpinning) { placeBet(slotId) }
                  .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
              ) {
                Text(text = slot.emoji, fontSize = 24.sp)
                Text(
                  text = "${slot.label} x${slot.multiplier}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isActive) Color.White else TextPrimary,
                  fontWeight = FontWeight.Bold,
                )
                if (betAmount > 0) {
                  Text(
                    text = "🪙 $betAmount",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                  )
                }
              }
            }
          }
        }
      }
    }

    // Stake Selector + Clear
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      listOf(50, 100, 500).forEach { stake ->
        val active = stake == selectedStake
        Box(
          modifier = Modifier
            .weight(1f)
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) GoldCoin.copy(alpha = 0.25f) else ElevatedCardSurface)
            .border(1.dp, if (active) GoldCoin else GlassBorder.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
            .clickable(enabled = !isSpinning) { selectedStake = stake },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "🪙 $stake",
            style = MaterialTheme.typography.labelMedium,
            color = if (active) GoldCoin else TextSecondary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
      OutlinedButton(
        onClick = ::clearBets,
        enabled = !isSpinning && bets.isNotEmpty(),
      ) {
        Text("Clear", color = TextSecondary)
      }
    }
  }
}

// --- Teen Patti & Teen Patti Pro (3-Card Flash with Real Hand Evaluator) ---

private data class PlayingCard(
  val rank: Int, // 2..14 (14 = Ace)
  val suit: String,
  val isRed: Boolean,
) {
  val rankLabel: String
    get() = when (rank) {
      14 -> "A"
      13 -> "K"
      12 -> "Q"
      11 -> "J"
      else -> rank.toString()
    }
}

private data class HandScore(
  val categoryRank: Int, // 6=Trail, 5=PureSeq, 4=Seq, 3=Color, 2=Pair, 1=HighCard
  val tieBreaker: Int,
  val label: String,
) : Comparable<HandScore> {
  override fun compareTo(other: HandScore): Int {
    if (categoryRank != other.categoryRank) return categoryRank.compareTo(other.categoryRank)
    return tieBreaker.compareTo(other.tieBreaker)
  }
}

private fun buildShuffledDeck(): List<PlayingCard> {
  val suits = listOf("♠️" to false, "♥️" to true, "♦️" to true, "♣️" to false)
  val deck = mutableListOf<PlayingCard>()
  for ((suit, isRed) in suits) {
    for (r in 2..14) {
      deck.add(PlayingCard(r, suit, isRed))
    }
  }
  deck.shuffle()
  return deck
}

private fun evaluateExactThreeCards(cards: List<PlayingCard>): HandScore {
  val sorted = cards.sortedByDescending { it.rank }
  val r0 = sorted[0].rank
  val r1 = sorted[1].rank
  val r2 = sorted[2].rank
  val sameSuit = cards[0].suit == cards[1].suit && cards[1].suit == cards[2].suit
  val isNormalSeq = (r0 == r1 + 1 && r1 == r2 + 1)
  val isA23Seq = (r0 == 14 && r1 == 3 && r2 == 2)
  val isQKA = (r0 == 14 && r1 == 13 && r2 == 12)
  val isSeq = isNormalSeq || isA23Seq
  val seqScore = when {
    isQKA -> 14
    isA23Seq -> 13 // A-2-3 is 2nd highest sequence in Teen Patti
    else -> r0
  }
  val tb = r0 * 400 + r1 * 20 + r2

  return when {
    r0 == r1 && r1 == r2 -> HandScore(6, r0, "Trail (${sorted[0].rankLabel})")
    sameSuit && isSeq -> HandScore(5, seqScore, "Pure Sequence")
    isSeq -> HandScore(4, seqScore, "Sequence")
    sameSuit -> HandScore(3, tb, "Color")
    r0 == r1 || r1 == r2 -> {
      val pairRank = if (r0 == r1) r0 else r1
      val kicker = if (r0 == r1) r2 else r0
      HandScore(2, pairRank * 20 + kicker, "Pair")
    }
    else -> HandScore(1, tb, "High Card (${sorted[0].rankLabel})")
  }
}

private fun evaluateTeenPattiHand(cards: List<PlayingCard>, jokerRank: Int?): HandScore {
  if (jokerRank == null || cards.none { it.rank == jokerRank }) {
    return evaluateExactThreeCards(cards)
  }
  val jokerIndices = cards.mapIndexedNotNull { idx, c -> if (c.rank == jokerRank) idx else null }
  val suits = listOf("♠️" to false, "♥️" to true, "♦️" to true, "♣️" to false)
  var best = evaluateExactThreeCards(cards)
  val mutable = cards.toMutableList()
  // Substitute first joker greedily (handles 1 or 2 jokers cleanly)
  if (jokerIndices.size >= 2) {
    return HandScore(6, 14, "Wild Trail (A) 🔥")
  }
  val jIdx = jokerIndices.first()
  for ((suit, isRed) in suits) {
    for (r in 2..14) {
      mutable[jIdx] = PlayingCard(r, suit, isRed)
      val score = evaluateExactThreeCards(mutable)
      if (score > best) best = score.copy(label = "${score.label} (Joker)")
    }
  }
  return best
}

@Composable
fun TeenPattiGame(
  isPro: Boolean,
  chipsBalance: Int,
  onDeltaChips: (Int) -> Unit,
  onMessage: (String) -> Unit,
) {
  var ante by remember(isPro) { mutableIntStateOf(if (isPro) 250 else 100) }
  var inRound by remember { mutableStateOf(false) }
  var playerSeen by remember { mutableStateOf(false) }
  var dealerRevealed by remember { mutableStateOf(false) }
  var pot by remember { mutableIntStateOf(0) }
  var playerCards by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
  var dealerCards by remember { mutableStateOf<List<PlayingCard>>(emptyList()) }
  var jokerRank by remember { mutableStateOf<Int?>(null) }
  var statusBanner by remember(isPro) {
    mutableStateOf(
      if (isPro) "Teen Patti Pro: Wild Joker active! Choose ante & tap DEAL."
      else "Classic 3-Card Teen Patti! Choose ante & tap DEAL."
    )
  }

  fun dealNewRound() {
    if (chipsBalance < ante) {
      onMessage("Not enough Arcade Chips! Tap Free Refill.")
      return
    }
    onDeltaChips(-ante)
    val deck = buildShuffledDeck()
    playerCards = deck.subList(0, 3)
    dealerCards = deck.subList(3, 6)
    jokerRank = if (isPro) deck[6].rank else null
    pot = ante * 2 // Player + Dealer match
    inRound = true
    playerSeen = false
    dealerRevealed = false
    statusBanner = "Cards dealt! Play BLIND or tap SEE CARDS."
  }

  fun chaal(multiplier: Int) {
    val cost = ante * multiplier
    if (chipsBalance < cost) {
      onMessage("Need $cost Chips to Chaal!")
      return
    }
    onDeltaChips(-cost)
    pot += cost * 2 // Dealer matches
    statusBanner = "Pot raised to $pot Chips! Tap SHOW to compare hands."
  }

  fun showdown() {
    playerSeen = true
    dealerRevealed = true
    inRound = false
    val pScore = evaluateTeenPattiHand(playerCards, jokerRank)
    val dScore = evaluateTeenPattiHand(dealerCards, jokerRank)
    if (pScore >= dScore) {
      onDeltaChips(pot)
      statusBanner = "YOU WIN +$pot Chips! (${pScore.label} vs ${dScore.label})"
      onMessage("🃏 Won +$pot Chips with ${pScore.label}!")
    } else {
      statusBanner = "Dealer wins pot ($pot). (${dScore.label} vs ${pScore.label})"
    }
  }

  fun packHand() {
    inRound = false
    dealerRevealed = true
    playerSeen = true
    statusBanner = "Packed! Tap DEAL for the next hand."
  }

  val anteOptions = if (isPro) listOf(250, 500, 1000) else listOf(50, 100, 250)

  Column(
    modifier = Modifier
      .fillMaxWidth()
      .testTag(if (isPro) "game_teen_patti_pro" else "game_teen_patti"),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Pot + Joker Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(
          Brush.horizontalGradient(
            listOf(
              if (isPro) NeonPurple.copy(alpha = 0.28f) else ElectricPink.copy(alpha = 0.22f),
              DeepSpaceSurface,
            )
          )
        )
        .border(1.dp, if (isPro) GoldCoin else CyberCyan, RoundedCornerShape(16.dp))
        .padding(12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = if (isPro) "👑 PRO POT: 🪙 $pot" else "🃏 TABLE POT: 🪙 $pot",
          style = MaterialTheme.typography.titleMedium,
          color = GoldCoin,
          fontWeight = FontWeight.ExtraBold,
        )
        Text(
          text = statusBanner,
          style = MaterialTheme.typography.bodySmall,
          color = TextPrimary,
        )
      }
      if (isPro && jokerRank != null) {
        val jLabel = when (jokerRank) {
          14 -> "A"
          13 -> "K"
          12 -> "Q"
          11 -> "J"
          else -> jokerRank.toString()
        }
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(GoldCoin.copy(alpha = 0.22f))
            .border(1.dp, GoldCoin, RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        ) {
          Text(
            text = "JOKER: $jLabel",
            style = MaterialTheme.typography.labelMedium,
            color = GoldCoin,
            fontWeight = FontWeight.ExtraBold,
          )
        }
      }
    }

    // Dealer Hand
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        text = if (dealerRevealed && dealerCards.size == 3) {
          "Dealer Hand • ${evaluateTeenPattiHand(dealerCards, jokerRank).label}"
        } else "Dealer Hand",
        style = MaterialTheme.typography.labelMedium,
        color = TextSecondary,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
      ) {
        if (dealerCards.isEmpty()) {
          repeat(3) { CardView(card = null, faceUp = false, isJoker = false) }
        } else {
          dealerCards.forEach { card ->
            CardView(card = card, faceUp = dealerRevealed, isJoker = jokerRank == card.rank)
          }
        }
      }
    }

    // Player Hand
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Text(
        text = if (playerSeen && playerCards.size == 3) {
          "Your Hand • ${evaluateTeenPattiHand(playerCards, jokerRank).label}"
        } else "Your Hand ${if (inRound) "(Tap See or Play Blind)" else ""}",
        style = MaterialTheme.typography.labelMedium,
        color = CyberCyan,
        fontWeight = FontWeight.Bold,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
      ) {
        if (playerCards.isEmpty()) {
          repeat(3) { CardView(card = null, faceUp = false, isJoker = false) }
        } else {
          playerCards.forEach { card ->
            CardView(card = card, faceUp = playerSeen, isJoker = jokerRank == card.rank)
          }
        }
      }
    }

    if (!inRound) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        anteOptions.forEach { opt ->
          val active = opt == ante
          Box(
            modifier = Modifier
              .weight(1f)
              .height(40.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(if (active) GoldCoin.copy(alpha = 0.25f) else ElevatedCardSurface)
              .border(1.dp, if (active) GoldCoin else GlassBorder.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
              .clickable { ante = opt },
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Ante $opt",
              style = MaterialTheme.typography.labelMedium,
              color = if (active) GoldCoin else TextSecondary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      Button(
        onClick = ::dealNewRound,
        colors = ButtonDefaults.buttonColors(
          containerColor = if (isPro) NeonPurple else ElectricPink
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(48.dp)
          .testTag("teen_patti_deal_btn"),
      ) {
        Text(
          text = "DEAL CARDS (🪙 $ante)",
          color = Color.White,
          fontWeight = FontWeight.ExtraBold,
        )
      }
    } else {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (!playerSeen) {
          Button(
            onClick = { playerSeen = true },
            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
            modifier = Modifier.weight(1f),
          ) {
            Text("SEE", color = VoidObsidian, fontWeight = FontWeight.Bold)
          }
        }
        Button(
          onClick = { chaal(1) },
          colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
          modifier = Modifier.weight(1f),
        ) {
          Text("CHAAL", color = Color.White, fontWeight = FontWeight.Bold)
        }
        Button(
          onClick = ::showdown,
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive),
          modifier = Modifier.weight(1f),
        ) {
          Text("SHOW", color = VoidObsidian, fontWeight = FontWeight.ExtraBold)
        }
        OutlinedButton(
          onClick = ::packHand,
          modifier = Modifier.weight(0.9f),
        ) {
          Text("PACK", color = LiveCrimson, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
private fun CardView(
  card: PlayingCard?,
  faceUp: Boolean,
  isJoker: Boolean,
) {
  Box(
    modifier = Modifier
      .size(width = 72.dp, height = 98.dp)
      .clip(RoundedCornerShape(12.dp))
      .background(
        when {
          !faceUp || card == null -> Brush.linearGradient(listOf(NeonPurple, Color(0xFF1E1B4B)))
          isJoker -> Brush.linearGradient(listOf(Color(0xFFFFFBEB), Color(0xFFFEF3C7)))
          else -> Brush.linearGradient(listOf(Color.White, Color(0xFFF1F5F9)))
        }
      )
      .border(
        width = if (isJoker && faceUp) 2.2.dp else 1.2.dp,
        color = if (isJoker && faceUp) GoldCoin else GlassBorder.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp),
      )
      .padding(6.dp),
    contentAlignment = Alignment.Center,
  ) {
    if (!faceUp || card == null) {
      Text(text = "🦁", fontSize = 26.sp)
    } else {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = card.rankLabel,
          style = MaterialTheme.typography.titleLarge,
          color = if (card.isRed) Color(0xFFDC2626) else Color(0xFF0F172A),
          fontWeight = FontWeight.ExtraBold,
        )
        Text(text = card.suit, fontSize = 22.sp)
        if (isJoker) {
          Text(
            text = "JOKER",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFB45309),
            fontWeight = FontWeight.ExtraBold,
            fontSize = 8.sp,
          )
        }
      }
    }
  }
}
