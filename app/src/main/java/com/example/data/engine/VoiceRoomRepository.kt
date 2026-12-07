package com.example.data.engine

import com.example.data.model.LeaderboardEntry
import com.example.data.model.LeaderboardPeriod
import com.example.data.model.LeaderboardTab
import com.example.data.model.MessageType
import com.example.data.model.RoomCategory
import com.example.data.model.RoomMessage
import com.example.data.model.RoomTag
import com.example.data.model.RoomWallpaper
import com.example.data.model.SpeakerSeat
import com.example.data.model.UserProfile
import com.example.data.model.VirtualGift
import com.example.data.model.GiftTier
import com.example.data.model.VoiceRoom
import java.util.UUID

/**
 * Repository contract designed so Firebase Firestore / Realtime Database can replace [MockVoiceRoomRepository].
 */
interface VoiceRoomRepository {
  fun getInitialUser(): UserProfile
  fun getInitialRooms(): List<VoiceRoom>
  fun getGiftCatalog(): List<VirtualGift>
  fun getLeaderboard(tab: LeaderboardTab, period: LeaderboardPeriod): List<LeaderboardEntry>
  fun getAmbientChatSnippets(): List<Pair<String, String>>
}

class MockVoiceRoomRepository : VoiceRoomRepository {

  private val sampleUsers = listOf(
    UserProfile(
      id = "u_aria",
      name = "Aria Nova",
      handle = "@arianova",
      bio = "Late-night indie singer & acoustic host ✨",
      level = 28,
      avatarEmoji = "🎙️",
      gradientStartHex = 0xFFEC4899,
      gradientEndHex = 0xFFA855F7,
      followersCount = 14800,
      followingCount = 312,
      coinsBalance = 8400,
      diamondsBalance = 42500,
      isHostVerified = true,
    ),
    UserProfile(
      id = "u_kai",
      name = "DJ Kairos",
      handle = "@djkairos",
      bio = "Synthwave, lo-fi beats & live requests 🎧",
      level = 34,
      avatarEmoji = "🎧",
      gradientStartHex = 0xFF06B6D4,
      gradientEndHex = 0xFF7C3AED,
      followersCount = 29300,
      followingCount = 190,
      coinsBalance = 12000,
      diamondsBalance = 68200,
      isHostVerified = true,
    ),
    UserProfile(
      id = "u_zoya",
      name = "Zoya Verse",
      handle = "@zoyaverse",
      bio = "Spoken word, shayari & midnight chai ☕",
      level = 22,
      avatarEmoji = "🦋",
      gradientStartHex = 0xFFF43F5E,
      gradientEndHex = 0xFFF59E0B,
      followersCount = 9100,
      followingCount = 420,
      coinsBalance = 5200,
      diamondsBalance = 19400,
      isHostVerified = true,
    ),
    UserProfile(
      id = "u_rex",
      name = "RexClutch",
      handle = "@rexclutch",
      bio = "Valorant & BGMI squad finder | Rank push",
      level = 19,
      avatarEmoji = "⚡",
      gradientStartHex = 0xFF22D3EE,
      gradientEndHex = 0xFF3B82F6,
      followersCount = 6700,
      followingCount = 508,
      coinsBalance = 3900,
      diamondsBalance = 11200,
      isHostVerified = false,
    ),
    UserProfile(
      id = "u_mira",
      name = "MiraMoon",
      handle = "@miramoon",
      bio = "Guitar covers & chill conversations 🌙",
      level = 16,
      avatarEmoji = "🌙",
      gradientStartHex = 0xFFA855F7,
      gradientEndHex = 0xFFEC4899,
      followersCount = 4200,
      followingCount = 290,
      coinsBalance = 2750,
      diamondsBalance = 8900,
    ),
    UserProfile(
      id = "u_dev",
      name = "DevSpark",
      handle = "@devspark",
      bio = "Coffee, startups & late night banter",
      level = 14,
      avatarEmoji = "🚀",
      gradientStartHex = 0xFF10B981,
      gradientEndHex = 0xFF06B6D4,
      followersCount = 1850,
      followingCount = 640,
      coinsBalance = 1900,
      diamondsBalance = 3100,
    ),
    UserProfile(
      id = "u_sana",
      name = "SanaGlow",
      handle = "@sanaglow",
      bio = "Top supporter & vibe curator 👑",
      level = 31,
      avatarEmoji = "👑",
      gradientStartHex = 0xFFFBBF24,
      gradientEndHex = 0xFFEC4899,
      followersCount = 11200,
      followingCount = 215,
      coinsBalance = 28500,
      diamondsBalance = 34000,
      isHostVerified = true,
    ),
    UserProfile(
      id = "u_leo",
      name = "LeoVibe",
      handle = "@leovibe",
      bio = "Beatboxing & freestyle battles 🔥",
      level = 25,
      avatarEmoji = "🔥",
      gradientStartHex = 0xFFF97316,
      gradientEndHex = 0xFFEF4444,
      followersCount = 8400,
      followingCount = 330,
      coinsBalance = 6400,
      diamondsBalance = 21800,
      isHostVerified = true,
    ),
  )

  private val audiencePool = listOf(
    UserProfile("a_1", "Neha K", "@nehak", "Music lover", 9, "🌸", 0xFFEC4899, 0xFF8B5CF6, 310, 400, 900, 120),
    UserProfile("a_2", "RohanX", "@rohanx", "Gamer & night owl", 12, "🦊", 0xFF06B6D4, 0xFF3B82F6, 540, 210, 1200, 300),
    UserProfile("a_3", "TanyaM", "@tanyam", "Poetry fan", 15, "✨", 0xFFA855F7, 0xFFF43F5E, 880, 190, 2100, 450),
    UserProfile("a_4", "Kabir", "@kabir_s", "Always vibing", 7, "🎧", 0xFF10B981, 0xFF06B6D4, 150, 280, 600, 90),
    UserProfile("a_5", "ElenaV", "@elenav", "Dreamer", 18, "💎", 0xFF38BDF8, 0xFFA855F7, 1400, 320, 4500, 900),
    UserProfile("a_6", "SammyJ", "@sammyj", "Here for laughs", 11, "😎", 0xFFF59E0B, 0xFFEC4899, 430, 510, 1100, 220),
  )

  override fun getInitialUser(): UserProfile = UserProfile(
    id = "u_me",
    name = "Alex Mercer",
    handle = "@alexvibes",
    bio = "Music explorer, late-night chatter & generous gifter ✨",
    level = 18,
    avatarEmoji = "😎",
    gradientStartHex = 0xFF06B6D4,
    gradientEndHex = 0xFFEC4899,
    followersCount = 1248,
    followingCount = 342,
    coinsBalance = 3500,
    diamondsBalance = 1420,
    isHostVerified = true,
  )

  override fun getGiftCatalog(): List<VirtualGift> = listOf(
    VirtualGift(
      id = "g_rose",
      name = "Neon Rose",
      emoji = "🌹",
      costCoins = 10,
      tier = GiftTier.COMMON,
      accentColorHex = 0xFFEC4899,
      tagline = "Sweet opening vibe",
    ),
    VirtualGift(
      id = "g_mic",
      name = "Golden Mic",
      emoji = "🎤",
      costCoins = 50,
      tier = GiftTier.COMMON,
      accentColorHex = 0xFF06B6D4,
      tagline = "Boost the speaker",
    ),
    VirtualGift(
      id = "g_heart",
      name = "Cyber Heart",
      emoji = "💖",
      costCoins = 120,
      tier = GiftTier.RARE,
      accentColorHex = 0xFFF43F5E,
      tagline = "Pure room love",
    ),
    VirtualGift(
      id = "g_car",
      name = "Sports Car",
      emoji = "🏎️",
      costCoins = 500,
      tier = GiftTier.RARE,
      accentColorHex = 0xFF22D3EE,
      tagline = "Grand stage entrance!",
    ),
    VirtualGift(
      id = "g_crown",
      name = "Royal Crown",
      emoji = "👑",
      costCoins = 1000,
      tier = GiftTier.LEGENDARY,
      accentColorHex = 0xFFFBBF24,
      tagline = "Rule the room tonight",
    ),
    VirtualGift(
      id = "g_rocket",
      name = "Cosmic Jet",
      emoji = "🚀",
      costCoins = 2500,
      tier = GiftTier.LEGENDARY,
      accentColorHex = 0xFFA855F7,
      tagline = "Supernova full-stage blast!",
    ),
  )

  override fun getInitialRooms(): List<VoiceRoom> {
    val aria = sampleUsers[0]
    val kai = sampleUsers[1]
    val zoya = sampleUsers[2]
    val rex = sampleUsers[3]
    val mira = sampleUsers[4]
    val dev = sampleUsers[5]
    val sana = sampleUsers[6]
    val leo = sampleUsers[7]

    return listOf(
      VoiceRoom(
        id = "room_1",
        roomCode = "849201",
        title = "Midnight Neon Karaoke & Chill",
        category = RoomCategory.MUSIC,
        tag = RoomTag.LIVE,
        host = aria,
        wallpaper = RoomWallpaper.NEON_LOUNGE,
        listenerCount = 348,
        seats = buildSeats(
          host = aria,
          speakers = mapOf(
            1 to mira,
            2 to leo,
            3 to sana,
            5 to dev,
          ),
          mutedSeats = setOf(5),
          lockedSeats = setOf(8),
        ),
        audience = audiencePool,
        messages = listOf(
          RoomMessage("m1", "System", 0, "Aria Nova started Midnight Neon Karaoke & Chill", MessageType.SYSTEM),
          RoomMessage("m2", "SanaGlow", 31, "That acoustic riff was unreal!! 🔥", MessageType.CHAT),
          RoomMessage("m3", "LeoVibe", 25, "Drop your song requests in chat!", MessageType.CHAT),
          RoomMessage("m4", "TanyaM", 15, "sent Royal Crown", MessageType.GIFT, giftEmoji = "👑", giftName = "Royal Crown"),
          RoomMessage("m5", "MiraMoon", 16, "Who wants Seat 4 next? Hop on mic!", MessageType.CHAT),
        ),
        announcement = "Sing a verse or request a track — Seats 4, 6 & 7 are open!",
      ),
      VoiceRoom(
        id = "room_2",
        roomCode = "520194",
        title = "DJ Kairos Synthwave PK Party",
        category = RoomCategory.TRENDING,
        tag = RoomTag.PK,
        host = kai,
        wallpaper = RoomWallpaper.GAMING_ARENA,
        listenerCount = 612,
        seats = buildSeats(
          host = kai,
          speakers = mapOf(
            1 to leo,
            2 to sana,
            4 to rex,
            6 to aria,
          ),
          mutedSeats = setOf(4),
          lockedSeats = setOf(7, 8),
        ),
        audience = audiencePool.reversed(),
        messages = listOf(
          RoomMessage("m10", "System", 0, "PK Battle Round 2 is LIVE!", MessageType.SYSTEM),
          RoomMessage("m11", "RohanX", 12, "Team Kairos all the way ⚡⚡", MessageType.CHAT),
          RoomMessage("m12", "SanaGlow", 31, "sent Sports Car", MessageType.GIFT, giftEmoji = "🏎️", giftName = "Sports Car"),
          RoomMessage("m13", "DJ Kairos", 34, "Massive shoutout Sana! Turning up the bass!", MessageType.CHAT),
        ),
        announcement = "PK Showdown! Send gifts to boost your favorite team.",
      ),
      VoiceRoom(
        id = "room_3",
        roomCode = "319044",
        title = "Rooftop Lo-Fi & Late Night Talks",
        category = RoomCategory.CHILL,
        tag = RoomTag.CHILL,
        host = mira,
        wallpaper = RoomWallpaper.LOFI_CHILL,
        listenerCount = 184,
        seats = buildSeats(
          host = mira,
          speakers = mapOf(
            1 to dev,
            3 to zoya,
          ),
          mutedSeats = emptySet(),
          lockedSeats = emptySet(),
        ),
        audience = audiencePool.take(4),
        messages = listOf(
          RoomMessage("m20", "System", 0, "Welcome to Rooftop Lo-Fi", MessageType.SYSTEM),
          RoomMessage("m21", "DevSpark", 14, "Best room to unwind after coding all day ☕", MessageType.CHAT),
          RoomMessage("m22", "Neha K", 9, "So peaceful here 🌙", MessageType.CHAT),
        ),
        announcement = "Grab a warm drink and share your story on stage.",
      ),
      VoiceRoom(
        id = "room_4",
        roomCode = "774120",
        title = "Starlight Poetry & Shayari Open Mic",
        category = RoomCategory.POETRY,
        tag = RoomTag.PARTY,
        host = zoya,
        wallpaper = RoomWallpaper.POETRY_STARLIGHT,
        listenerCount = 245,
        seats = buildSeats(
          host = zoya,
          speakers = mapOf(
            1 to aria,
            2 to mira,
            4 to sana,
          ),
          mutedSeats = setOf(2),
          lockedSeats = setOf(8),
        ),
        audience = audiencePool.drop(1),
        messages = listOf(
          RoomMessage("m30", "System", 0, "Zoya Verse opened Starlight Poetry", MessageType.SYSTEM),
          RoomMessage("m31", "TanyaM", 15, "That last couplet gave me chills ✨", MessageType.CHAT),
          RoomMessage("m32", "Aria Nova", 28, "Take the mic if you wrote something tonight!", MessageType.CHAT),
        ),
        announcement = "2 minutes per poet • Keep the snaps & roses flowing 🌹",
      ),
      VoiceRoom(
        id = "room_5",
        roomCode = "990312",
        title = "BGMI & Valorant Squad Comms",
        category = RoomCategory.GAMING,
        tag = RoomTag.LIVE,
        host = rex,
        wallpaper = RoomWallpaper.GAMING_ARENA,
        listenerCount = 129,
        seats = buildSeats(
          host = rex,
          speakers = mapOf(
            1 to leo,
            2 to dev,
          ),
          mutedSeats = emptySet(),
          lockedSeats = setOf(5, 6, 7, 8),
        ),
        audience = audiencePool.take(3),
        messages = listOf(
          RoomMessage("m40", "RexClutch", 19, "Need 2 more for Diamond lobby!", MessageType.CHAT),
          RoomMessage("m41", "RohanX", 12, "Joining Seat 3 right now!", MessageType.CHAT),
        ),
        announcement = "Drop your rank & hop into Seats 3-4 for comms!",
      ),
      VoiceRoom(
        id = "room_6",
        roomCode = "405811",
        title = "VIP Besties Lounge (Pass: 1234)",
        category = RoomCategory.FRIENDS,
        tag = RoomTag.PARTY,
        host = sana,
        wallpaper = RoomWallpaper.NEON_LOUNGE,
        listenerCount = 74,
        isPrivate = true,
        password = "1234",
        seats = buildSeats(
          host = sana,
          speakers = mapOf(
            1 to aria,
            2 to zoya,
          ),
          mutedSeats = emptySet(),
          lockedSeats = emptySet(),
        ),
        audience = audiencePool.takeLast(3),
        messages = listOf(
          RoomMessage("m50", "SanaGlow", 31, "Secret hangout! Hint for friends: 1234 😉", MessageType.CHAT),
        ),
        announcement = "Private friends hangout • Pin is 1234",
      ),
    )
  }

  private fun buildSeats(
    host: UserProfile,
    speakers: Map<Int, UserProfile>,
    mutedSeats: Set<Int>,
    lockedSeats: Set<Int>,
  ): List<SpeakerSeat> {
    return (0..8).map { index ->
      if (index == 0) {
        SpeakerSeat(
          seatNumber = 0,
          occupant = host,
          isMuted = false,
          isSpeaking = true,
          isLocked = false,
          audioLevel = 0.8f,
        )
      } else {
        val occupant = speakers[index]
        SpeakerSeat(
          seatNumber = index,
          occupant = occupant,
          isMuted = index in mutedSeats,
          isSpeaking = occupant != null && index !in mutedSeats,
          isLocked = index in lockedSeats,
          audioLevel = if (occupant != null && index !in mutedSeats) 0.45f else 0f,
        )
      }
    }
  }

  override fun getLeaderboard(tab: LeaderboardTab, period: LeaderboardPeriod): List<LeaderboardEntry> {
    val multiplier = if (period == LeaderboardPeriod.WEEKLY) 6 else 1
    return when (tab) {
      LeaderboardTab.TOP_GIFTERS -> {
        val ordered = listOf(
          sampleUsers[6] to 18400, // SanaGlow
          sampleUsers[1] to 14250, // DJ Kairos
          sampleUsers[0] to 11800, // Aria Nova
          sampleUsers[7] to 8900,  // LeoVibe
          sampleUsers[2] to 6450,  // Zoya Verse
          sampleUsers[3] to 4800,  // RexClutch
          sampleUsers[4] to 3250,  // MiraMoon
          sampleUsers[5] to 2100,  // DevSpark
        )
        ordered.mapIndexed { idx, (user, base) ->
          LeaderboardEntry(
            rank = idx + 1,
            user = user,
            score = base * multiplier,
            metricLabel = "Coins Sent",
          )
        }
      }
      LeaderboardTab.TOP_HOSTS -> {
        val ordered = listOf(
          sampleUsers[1] to 64200, // DJ Kairos
          sampleUsers[0] to 58900, // Aria Nova
          sampleUsers[6] to 41200, // SanaGlow
          sampleUsers[7] to 29800, // LeoVibe
          sampleUsers[2] to 24500, // Zoya Verse
          sampleUsers[4] to 16400, // MiraMoon
          sampleUsers[3] to 12900, // RexClutch
          sampleUsers[5] to 8700,  // DevSpark
        )
        ordered.mapIndexed { idx, (user, base) ->
          LeaderboardEntry(
            rank = idx + 1,
            user = user,
            score = base * multiplier,
            metricLabel = "Diamonds",
          )
        }
      }
    }
  }

  override fun getAmbientChatSnippets(): List<Pair<String, String>> = listOf(
    "Neha K" to "Vibes in this room are unmatched 🔥",
    "RohanX" to "Who else is listening with headphones? 🎧",
    "TanyaM" to "Sending good energy to everyone on stage ✨",
    "ElenaV" to "Love the host's voice!! 💖",
    "SammyJ" to "Can someone pass the mic after this track?",
    "Kabir" to "Just joined, hello everyone 👋",
  )

  fun newMessageId(): String = "msg_${UUID.randomUUID()}"
}
