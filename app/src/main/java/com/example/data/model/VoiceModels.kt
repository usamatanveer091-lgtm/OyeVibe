package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

enum class RoomCategory(val displayName: String, val emoji: String) {
  TRENDING("Trending", "🔥"),
  MUSIC("Music", "🎵"),
  CHILL("Chill", "🌙"),
  GAMING("Gaming", "🎮"),
  POETRY("Poetry", "✨"),
  FRIENDS("Friends", "💬"),
}

enum class RoomTag(val label: String) {
  LIVE("LIVE"),
  PK("PK BATTLE"),
  PARTY("PARTY"),
  CHILL("CHILL"),
}

enum class RoomWallpaper(
  val id: String,
  val label: String,
  @DrawableRes val drawableRes: Int,
  val accentColorHex: Long,
) {
  NEON_LOUNGE("neon_lounge", "Neon Club", R.drawable.img_room_neon_lounge, 0xFFEC4899),
  LOFI_CHILL("lofi_chill", "Midnight Rooftop", R.drawable.img_room_lofi_chill, 0xFF8B5CF6),
  GAMING_ARENA("gaming_arena", "Cyber Arena", R.drawable.img_room_gaming_arena, 0xFF06B6D4),
  POETRY_STARLIGHT("poetry_starlight", "Starlight Stage", R.drawable.img_room_poetry_starlight, 0xFFF43F5E),
}

data class UserProfile(
  val id: String,
  val name: String,
  val handle: String,
  val bio: String,
  val level: Int,
  val avatarEmoji: String,
  val gradientStartHex: Long,
  val gradientEndHex: Long,
  val followersCount: Int,
  val followingCount: Int,
  val coinsBalance: Int,
  val diamondsBalance: Int,
  val isHostVerified: Boolean = false,
)

data class SpeakerSeat(
  val seatNumber: Int, // 0 = Host seat, 1..8 = Guest speaker seats
  val occupant: UserProfile? = null,
  val isMuted: Boolean = false,
  val isSpeaking: Boolean = false,
  val isLocked: Boolean = false,
  val audioLevel: Float = 0f,
) {
  val isHostSeat: Boolean get() = seatNumber == 0
  val isOccupied: Boolean get() = occupant != null
}

enum class MessageType {
  CHAT,
  SYSTEM,
  GIFT,
}

data class RoomMessage(
  val id: String,
  val senderName: String,
  val senderLevel: Int = 1,
  val text: String,
  val type: MessageType = MessageType.CHAT,
  val giftEmoji: String? = null,
  val giftName: String? = null,
  val timestampMs: Long = System.currentTimeMillis(),
)

data class FloatingReaction(
  val id: String,
  val emoji: String,
  val horizontalFraction: Float,
  val createdAtMs: Long = System.currentTimeMillis(),
)

enum class GiftTier {
  COMMON,
  RARE,
  LEGENDARY,
  MYTHIC,
}

data class VirtualGift(
  val id: String,
  val name: String,
  val emoji: String,
  val costCoins: Int,
  val tier: GiftTier,
  val accentColorHex: Long,
  val tagline: String,
  @DrawableRes val artworkRes: Int? = null,
  val isLionGift: Boolean = false,
)

data class ActiveGiftCelebration(
  val id: String,
  val gift: VirtualGift,
  val senderName: String,
  val recipientName: String,
  val createdAtMs: Long = System.currentTimeMillis(),
)

enum class WatchPlatform(val label: String, val badgeEmoji: String) {
  NONE("Off", ""),
  YOUTUBE("YouTube", "▶️"),
  TIKTOK("TikTok", "🎵"),
}

data class VoiceRoom(
  val id: String,
  val roomCode: String,
  val title: String,
  val category: RoomCategory,
  val tag: RoomTag,
  val host: UserProfile,
  val wallpaper: RoomWallpaper,
  val listenerCount: Int,
  val isPrivate: Boolean = false,
  val password: String? = null,
  val seats: List<SpeakerSeat>,
  val audience: List<UserProfile>,
  val messages: List<RoomMessage>,
  val announcement: String = "Welcome! Be kind, drop a vibe & tap an empty seat to join the mic.",
  val watchPlatform: WatchPlatform = WatchPlatform.NONE,
  val watchUrl: String = "",
  val watchTitle: String = "",
  val watchStartedBy: String = "",
  val watchUpdatedAtMs: Long = 0L,
)

enum class LeaderboardPeriod(val label: String) {
  DAILY("Daily"),
  WEEKLY("Weekly"),
}

enum class LeaderboardTab(val label: String) {
  TOP_GIFTERS("Top Gifters"),
  TOP_HOSTS("Top Hosts"),
}

data class LeaderboardEntry(
  val rank: Int,
  val user: UserProfile,
  val score: Int,
  val metricLabel: String,
)

enum class PaymentMethod(val displayName: String, val badgeEmoji: String) {
  JAZZCASH("JazzCash", "📱"),
  EASYPAISA("EasyPaisa", "💚"),
}

enum class DepositCurrency(val label: String, val badgeEmoji: String) {
  COINS("Coins", "🪙"),
  DIAMONDS("Diamonds", "💎"),
}

enum class DepositStatus(val label: String) {
  PENDING("Pending Approval"),
  APPROVED("Approved"),
  REJECTED("Rejected"),
}

data class CoinPackage(
  val id: String,
  val coins: Int,
  val pricePkr: Int,
  val currency: DepositCurrency = DepositCurrency.COINS,
  val bonusLabel: String? = null,
)

data class DepositPaymentConfig(
  val jazzcashTitle: String = "",
  val jazzcashNumber: String = "",
  val easypaisaTitle: String = "",
  val easypaisaNumber: String = "",
  val whatsappSupportNumber: String = "",
  val instructions: String = "Send exact PKR amount to JazzCash or EasyPaisa above, then enter your sender number & Transaction ID (TID).",
)

data class DepositRequest(
  val id: String,
  val userId: String,
  val userName: String,
  val userHandle: String,
  val method: PaymentMethod,
  val currency: DepositCurrency = DepositCurrency.COINS,
  val coinsAmount: Int,
  val pkrAmount: Int,
  val senderPhone: String,
  val transactionId: String,
  val status: DepositStatus,
  val adminNote: String? = null,
  val createdAtMs: Long = System.currentTimeMillis(),
)

enum class WalletSheetTab(val label: String) {
  DEPOSIT("💳 Deposit (Buy)"),
  WITHDRAW("💸 Withdraw Cash"),
}

enum class WithdrawStatus(val label: String) {
  PENDING("Pending Payout"),
  APPROVED("Paid"),
  REJECTED("Rejected & Refunded"),
}

data class WithdrawPreset(
  val id: String,
  val amount: Int,
  val pkrAmount: Int,
  val currency: DepositCurrency,
)

data class WithdrawRequest(
  val id: String,
  val userId: String,
  val userName: String,
  val userHandle: String,
  val method: PaymentMethod,
  val currency: DepositCurrency = DepositCurrency.DIAMONDS,
  val amount: Int,
  val pkrAmount: Int,
  val accountTitle: String,
  val accountNumber: String,
  val status: WithdrawStatus,
  val adminNote: String? = null,
  val createdAtMs: Long = System.currentTimeMillis(),
)

fun calculateWithdrawPkr(amount: Int, currency: DepositCurrency): Int {
  if (amount <= 0) return 0
  return when (currency) {
    DepositCurrency.DIAMONDS -> (amount * 72) / 100
    DepositCurrency.COINS -> (amount * 15) / 100
  }
}

data class DirectChatThread(
  val chatId: String,
  val friendId: String,
  val friendName: String,
  val friendEmoji: String,
  val lastMessage: String,
  val lastSenderId: String,
  val updatedAtMs: Long = System.currentTimeMillis(),
)

data class DirectMessage(
  val id: String,
  val chatId: String,
  val senderId: String,
  val senderName: String,
  val text: String,
  val timestampMs: Long = System.currentTimeMillis(),
)

enum class MiniGameType(
  val title: String,
  val emoji: String,
  val subtitle: String,
  val accentColorHex: Long,
) {
  GREEDY_LION("Greedy Lion", "🦁", "8-Slot Wheel x45 Jackpot", 0xFFF59E0B),
  TEEN_PATTI("Teen Patti", "🃏", "Classic 3-Card Flash", 0xFFEC4899),
  TEEN_PATTI_PRO("Teen Patti Pro", "👑", "Joker Wild VIP Table", 0xFFA855F7),
  FISHING_HUNT("Fishing Hunt", "🐟", "Neon Ocean Cannon", 0xFF06B6D4),
  ROCKET("Rocket", "🚀", "Sky Multiplier Crash", 0xFFF43F5E),
  CHICKEN_RUN("Chicken Run", "🐔", "Lucky Lane Dash x12", 0xFF10B981),
}
