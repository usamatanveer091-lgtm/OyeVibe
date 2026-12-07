package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.engine.MockVoiceRoomRepository
import com.example.data.engine.SimulatedVoiceAudioEngine
import com.example.data.engine.VoiceAudioEngine
import com.example.data.engine.VoiceRoomRepository
import com.example.data.model.ActiveGiftCelebration
import com.example.data.model.FloatingReaction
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
import com.example.data.model.VoiceRoom
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

enum class MainNavTab {
  HOME,
  EXPLORE,
  PROFILE,
}

data class OyeVibeUiState(
  val selectedTab: MainNavTab = MainNavTab.HOME,
  val selectedCategory: RoomCategory = RoomCategory.TRENDING,
  val searchQuery: String = "",
  val currentUser: UserProfile,
  val rooms: List<VoiceRoom> = emptyList(),
  val activeRoomId: String? = null,
  val isRoomMinimized: Boolean = false,
  val localMicMuted: Boolean = true,
  val floatingReactions: List<FloatingReaction> = emptyList(),
  val activeGiftCelebration: ActiveGiftCelebration? = null,
  val giftCatalog: List<VirtualGift> = emptyList(),
  val leaderboardTab: LeaderboardTab = LeaderboardTab.TOP_GIFTERS,
  val leaderboardPeriod: LeaderboardPeriod = LeaderboardPeriod.DAILY,
  val leaderboardEntries: List<LeaderboardEntry> = emptyList(),
  val showCreateRoomModal: Boolean = false,
  val showGiftDrawer: Boolean = false,
  val giftTargetUserId: String? = null,
  val passwordPromptRoom: VoiceRoom? = null,
  val passwordError: String? = null,
  val toastMessage: String? = null,
  val followedUserIds: Set<String> = setOf("u_aria", "u_kai"),
  val dailyBonusClaimed: Boolean = false,
) {
  val activeRoom: VoiceRoom?
    get() = rooms.firstOrNull { it.id == activeRoomId }

  val currentUserSeatNumber: Int?
    get() = activeRoom?.seats?.firstOrNull { it.occupant?.id == currentUser.id }?.seatNumber

  val isCurrentUserHost: Boolean
    get() = activeRoom?.host?.id == currentUser.id

  val filteredRooms: List<VoiceRoom>
    get() {
      val byCategory = if (selectedCategory == RoomCategory.TRENDING) {
        rooms
      } else {
        rooms.filter { it.category == selectedCategory }
      }
      val q = searchQuery.trim()
      return if (q.isEmpty()) {
        byCategory
      } else {
        byCategory.filter {
          it.title.contains(q, ignoreCase = true) ||
            it.host.name.contains(q, ignoreCase = true) ||
            it.roomCode.contains(q, ignoreCase = true)
        }
      }
    }
}

class OyeVibeViewModel(
  private val repository: VoiceRoomRepository = MockVoiceRoomRepository(),
  private val audioEngine: VoiceAudioEngine = SimulatedVoiceAudioEngine(),
) : ViewModel() {

  private val initialUser = repository.getInitialUser()
  private val initialRooms = repository.getInitialRooms()
  private val gifts = repository.getGiftCatalog()

  private val _uiState = MutableStateFlow(
    OyeVibeUiState(
      currentUser = initialUser,
      rooms = initialRooms,
      giftCatalog = gifts,
      leaderboardEntries = repository.getLeaderboard(LeaderboardTab.TOP_GIFTERS, LeaderboardPeriod.DAILY),
    )
  )
  val uiState: StateFlow<OyeVibeUiState> = _uiState.asStateFlow()

  private var roomSimulationJob: Job? = null
  private var celebrationJob: Job? = null

  init {
    startGlobalPulseSimulation()
  }

  fun selectTab(tab: MainNavTab) {
    _uiState.update { it.copy(selectedTab = tab) }
  }

  fun selectCategory(category: RoomCategory) {
    _uiState.update { it.copy(selectedCategory = category) }
  }

  fun updateSearchQuery(query: String) {
    _uiState.update { it.copy(searchQuery = query) }
  }

  fun openCreateRoomModal() {
    _uiState.update { it.copy(showCreateRoomModal = true) }
  }

  fun closeCreateRoomModal() {
    _uiState.update { it.copy(showCreateRoomModal = false) }
  }

  fun requestJoinRoom(room: VoiceRoom) {
    if (room.id == _uiState.value.activeRoomId) {
      _uiState.update { it.copy(isRoomMinimized = false) }
      return
    }
    if (room.isPrivate && room.host.id != _uiState.value.currentUser.id) {
      _uiState.update { it.copy(passwordPromptRoom = room, passwordError = null) }
    } else {
      enterRoom(room.id)
    }
  }

  fun dismissPasswordPrompt() {
    _uiState.update { it.copy(passwordPromptRoom = null, passwordError = null) }
  }

  fun submitRoomPassword(input: String) {
    val room = _uiState.value.passwordPromptRoom ?: return
    if (input.trim() == room.password) {
      _uiState.update { it.copy(passwordPromptRoom = null, passwordError = null) }
      enterRoom(room.id)
    } else {
      _uiState.update { it.copy(passwordError = "Incorrect PIN. Try 1234 for VIP Besties!") }
    }
  }

  private fun enterRoom(roomId: String) {
    val me = _uiState.value.currentUser
    val previousRoomId = _uiState.value.activeRoomId

    viewModelScope.launch {
      if (previousRoomId != null && previousRoomId != roomId) {
        removeUserFromRoom(previousRoomId, me.id)
      }
      audioEngine.joinChannel(roomId, seatIndex = null)

      _uiState.update { state ->
        val updatedRooms = state.rooms.map { room ->
          if (room.id != roomId) room
          else {
            val isHost = room.host.id == me.id
            val alreadyInAudience = room.audience.any { it.id == me.id }
            val alreadySeated = room.seats.any { it.occupant?.id == me.id }
            val newAudience = if (isHost || alreadyInAudience || alreadySeated) room.audience else listOf(me) + room.audience
            val joinMsg = RoomMessage(
              id = "sys_${UUID.randomUUID()}",
              senderName = "System",
              text = "${me.name} joined the room",
              type = MessageType.SYSTEM,
            )
            room.copy(
              listenerCount = if (isHost) room.listenerCount else room.listenerCount + 1,
              audience = newAudience,
              messages = (room.messages + joinMsg).takeLast(50),
            )
          }
        }
        val targetRoom = updatedRooms.firstOrNull { it.id == roomId }
        val seated = targetRoom?.seats?.any { it.occupant?.id == me.id } == true
        state.copy(
          rooms = updatedRooms,
          activeRoomId = roomId,
          isRoomMinimized = false,
          localMicMuted = !seated,
          floatingReactions = emptyList(),
        )
      }
      startRoomSimulation()
    }
  }

  fun minimizeActiveRoom() {
    _uiState.update { it.copy(isRoomMinimized = true, showGiftDrawer = false) }
  }

  fun expandActiveRoom() {
    if (_uiState.value.activeRoomId != null) {
      _uiState.update { it.copy(isRoomMinimized = false) }
    }
  }

  fun leaveActiveRoom() {
    val roomId = _uiState.value.activeRoomId ?: return
    val me = _uiState.value.currentUser
    roomSimulationJob?.cancel()
    viewModelScope.launch {
      audioEngine.leaveChannel()
      removeUserFromRoom(roomId, me.id)
      _uiState.update {
        it.copy(
          activeRoomId = null,
          isRoomMinimized = false,
          localMicMuted = true,
          showGiftDrawer = false,
          floatingReactions = emptyList(),
          activeGiftCelebration = null,
        )
      }
    }
  }

  private fun removeUserFromRoom(roomId: String, userId: String) {
    _uiState.update { state ->
      val updatedRooms = state.rooms.map { room ->
        if (room.id != roomId) room
        else {
          val updatedSeats = room.seats.map { seat ->
            if (seat.occupant?.id == userId && !seat.isHostSeat) {
              seat.copy(occupant = null, isMuted = false, isSpeaking = false, audioLevel = 0f)
            } else {
              seat
            }
          }
          room.copy(
            listenerCount = (room.listenerCount - 1).coerceAtLeast(1),
            seats = updatedSeats,
            audience = room.audience.filterNot { it.id == userId },
          )
        }
      }
      state.copy(rooms = updatedRooms)
    }
  }

  fun createRoom(
    title: String,
    category: RoomCategory,
    wallpaper: RoomWallpaper,
    isPrivate: Boolean,
    password: String,
  ) {
    val cleanTitle = title.trim().ifEmpty { "${_uiState.value.currentUser.name}'s Voice Party" }
    val me = _uiState.value.currentUser
    val newRoomId = "room_${UUID.randomUUID()}"
    val code = (100000..999999).random().toString()

    val seats = (0..8).map { index ->
      if (index == 0) {
        SpeakerSeat(
          seatNumber = 0,
          occupant = me,
          isMuted = false,
          isSpeaking = true,
          isLocked = false,
          audioLevel = 0.7f,
        )
      } else {
        SpeakerSeat(seatNumber = index)
      }
    }

    val newRoom = VoiceRoom(
      id = newRoomId,
      roomCode = code,
      title = cleanTitle,
      category = category,
      tag = RoomTag.LIVE,
      host = me,
      wallpaper = wallpaper,
      listenerCount = 1,
      isPrivate = isPrivate,
      password = if (isPrivate) password.trim().ifEmpty { "1234" } else null,
      seats = seats,
      audience = emptyList(),
      messages = listOf(
        RoomMessage(
          id = "sys_${UUID.randomUUID()}",
          senderName = "System",
          text = "Room created! Share ID #$code with friends.",
          type = MessageType.SYSTEM,
        )
      ),
      announcement = "You are live on Stage! Tap any seat to lock/unlock it.",
    )

    _uiState.update {
      it.copy(
        rooms = listOf(newRoom) + it.rooms,
        showCreateRoomModal = false,
      )
    }
    enterRoom(newRoomId)
    showToast("Room #$code is now LIVE!")
  }

  fun toggleLocalMic() {
    val state = _uiState.value
    val room = state.activeRoom ?: return
    val mySeat = state.currentUserSeatNumber
    if (mySeat == null) {
      showToast("Tap an empty seat to take the mic first!")
      return
    }
    val nextMuted = !state.localMicMuted
    viewModelScope.launch {
      audioEngine.setLocalMicMuted(nextMuted)
      _uiState.update { s ->
        val updatedRooms = s.rooms.map { r ->
          if (r.id != room.id) r
          else r.copy(
            seats = r.seats.map { seat ->
              if (seat.seatNumber == mySeat) {
                seat.copy(
                  isMuted = nextMuted,
                  isSpeaking = !nextMuted,
                  audioLevel = if (nextMuted) 0f else 0.75f,
                )
              } else seat
            }
          )
        }
        s.copy(rooms = updatedRooms, localMicMuted = nextMuted)
      }
    }
  }

  fun joinOrMoveToSeat(seatNumber: Int) {
    val state = _uiState.value
    val room = state.activeRoom ?: return
    val me = state.currentUser
    val targetSeat = room.seats.firstOrNull { it.seatNumber == seatNumber } ?: return

    if (targetSeat.isLocked) {
      showToast("Seat $seatNumber is locked by the host")
      return
    }
    if (targetSeat.isOccupied) {
      if (targetSeat.occupant?.id == me.id) {
        if (!targetSeat.isHostSeat) {
          stepDownToAudience()
        } else {
          toggleLocalMic()
        }
      } else {
        openGiftDrawer(targetSeat.occupant?.id)
      }
      return
    }

    if (state.isCurrentUserHost && seatNumber != 0) {
      showToast("You're already hosting from the Host Chair!")
      return
    }

    viewModelScope.launch {
      audioEngine.switchSeat(seatNumber)
      _uiState.update { s ->
        val updatedRooms = s.rooms.map { r ->
          if (r.id != room.id) r
          else {
            val updatedSeats = r.seats.map { seat ->
              when {
                seat.occupant?.id == me.id -> seat.copy(
                  occupant = null,
                  isMuted = false,
                  isSpeaking = false,
                  audioLevel = 0f,
                )
                seat.seatNumber == seatNumber -> seat.copy(
                  occupant = me,
                  isMuted = false,
                  isSpeaking = true,
                  audioLevel = 0.7f,
                )
                else -> seat
              }
            }
            val msg = RoomMessage(
              id = "sys_${UUID.randomUUID()}",
              senderName = "System",
              text = "${me.name} took Seat $seatNumber",
              type = MessageType.SYSTEM,
            )
            r.copy(
              seats = updatedSeats,
              audience = r.audience.filterNot { it.id == me.id },
              messages = (r.messages + msg).takeLast(50),
            )
          }
        }
        s.copy(rooms = updatedRooms, localMicMuted = false)
      }
    }
  }

  fun stepDownToAudience() {
    val state = _uiState.value
    val room = state.activeRoom ?: return
    val me = state.currentUser
    val mySeat = state.currentUserSeatNumber ?: return
    if (mySeat == 0) {
      showToast("Hosts remain on the main stage seat")
      return
    }

    viewModelScope.launch {
      audioEngine.switchSeat(null)
      _uiState.update { s ->
        val updatedRooms = s.rooms.map { r ->
          if (r.id != room.id) r
          else {
            val updatedSeats = r.seats.map { seat ->
              if (seat.seatNumber == mySeat) {
                seat.copy(occupant = null, isMuted = false, isSpeaking = false, audioLevel = 0f)
              } else seat
            }
            val msg = RoomMessage(
              id = "sys_${UUID.randomUUID()}",
              senderName = "System",
              text = "${me.name} moved to audience",
              type = MessageType.SYSTEM,
            )
            r.copy(
              seats = updatedSeats,
              audience = listOf(me) + r.audience.filterNot { it.id == me.id },
              messages = (r.messages + msg).takeLast(50),
            )
          }
        }
        s.copy(rooms = updatedRooms, localMicMuted = true)
      }
    }
  }

  fun toggleSeatLock(seatNumber: Int) {
    val state = _uiState.value
    val room = state.activeRoom ?: return
    if (!state.isCurrentUserHost || seatNumber == 0) return

    _uiState.update { s ->
      val updatedRooms = s.rooms.map { r ->
        if (r.id != room.id) r
        else {
          val updatedSeats = r.seats.map { seat ->
            if (seat.seatNumber == seatNumber) {
              val nextLocked = !seat.isLocked
              seat.copy(
                isLocked = nextLocked,
                occupant = if (nextLocked) null else seat.occupant,
                isSpeaking = false,
                audioLevel = 0f,
              )
            } else seat
          }
          r.copy(seats = updatedSeats)
        }
      }
      s.copy(rooms = updatedRooms)
    }
  }

  fun toggleSeatRemoteMute(seatNumber: Int) {
    val state = _uiState.value
    val room = state.activeRoom ?: return
    if (!state.isCurrentUserHost || seatNumber == 0) return

    _uiState.update { s ->
      val updatedRooms = s.rooms.map { r ->
        if (r.id != room.id) r
        else {
          r.copy(
            seats = r.seats.map { seat ->
              if (seat.seatNumber == seatNumber && seat.isOccupied) {
                val nextMuted = !seat.isMuted
                seat.copy(isMuted = nextMuted, isSpeaking = !nextMuted, audioLevel = if (nextMuted) 0f else 0.5f)
              } else seat
            }
          )
        }
      }
      s.copy(rooms = updatedRooms)
    }
  }

  fun sendChatMessage(text: String) {
    val clean = text.trim()
    if (clean.isEmpty()) return
    val roomId = _uiState.value.activeRoomId ?: return
    val me = _uiState.value.currentUser
    val message = RoomMessage(
      id = "msg_${UUID.randomUUID()}",
      senderName = me.name,
      senderLevel = me.level,
      text = clean,
      type = MessageType.CHAT,
    )
    _uiState.update { state ->
      state.copy(
        rooms = state.rooms.map { room ->
          if (room.id == roomId) room.copy(messages = (room.messages + message).takeLast(60))
          else room
        }
      )
    }
  }

  fun sendReaction(emoji: String) {
    val reaction = FloatingReaction(
      id = "react_${UUID.randomUUID()}",
      emoji = emoji,
      horizontalFraction = 0.15f + Random.nextFloat() * 0.7f,
    )
    _uiState.update { state ->
      state.copy(floatingReactions = (state.floatingReactions + reaction).takeLast(14))
    }
    viewModelScope.launch {
      delay(2400L)
      _uiState.update { state ->
        state.copy(floatingReactions = state.floatingReactions.filterNot { it.id == reaction.id })
      }
    }
  }

  fun openGiftDrawer(targetUserId: String? = null) {
    val room = _uiState.value.activeRoom
    val resolvedTarget = targetUserId ?: room?.host?.id
    _uiState.update {
      it.copy(
        showGiftDrawer = true,
        giftTargetUserId = resolvedTarget,
      )
    }
  }

  fun closeGiftDrawer() {
    _uiState.update { it.copy(showGiftDrawer = false) }
  }

  fun selectGiftTarget(userId: String) {
    _uiState.update { it.copy(giftTargetUserId = userId) }
  }

  fun sendGift(gift: VirtualGift) {
    val state = _uiState.value
    val room = state.activeRoom ?: return
    val me = state.currentUser

    if (me.coinsBalance < gift.costCoins) {
      showToast("Not enough coins! Claim free bonus in Profile wallet.")
      return
    }

    val recipient = room.seats.mapNotNull { it.occupant }
      .firstOrNull { it.id == state.giftTargetUserId }
      ?: room.host

    val giftMessage = RoomMessage(
      id = "gift_${UUID.randomUUID()}",
      senderName = me.name,
      senderLevel = me.level,
      text = "sent ${gift.name} to ${recipient.name}",
      type = MessageType.GIFT,
      giftEmoji = gift.emoji,
      giftName = gift.name,
    )

    val celebration = ActiveGiftCelebration(
      id = "cel_${UUID.randomUUID()}",
      gift = gift,
      senderName = me.name,
      recipientName = recipient.name,
    )

    _uiState.update { s ->
      s.copy(
        currentUser = s.currentUser.copy(
          coinsBalance = s.currentUser.coinsBalance - gift.costCoins,
          diamondsBalance = s.currentUser.diamondsBalance + (gift.costCoins / 4).coerceAtLeast(1),
        ),
        rooms = s.rooms.map { r ->
          if (r.id == room.id) r.copy(messages = (r.messages + giftMessage).takeLast(60))
          else r
        },
        showGiftDrawer = false,
        activeGiftCelebration = celebration,
      )
    }

    // Burst matching reactions
    repeat(3) {
      sendReaction(gift.emoji)
    }

    celebrationJob?.cancel()
    celebrationJob = viewModelScope.launch {
      delay(3100L)
      _uiState.update { s ->
        if (s.activeGiftCelebration?.id == celebration.id) {
          s.copy(activeGiftCelebration = null)
        } else s
      }
    }
  }

  fun dismissCelebration() {
    celebrationJob?.cancel()
    _uiState.update { it.copy(activeGiftCelebration = null) }
  }

  fun selectLeaderboardTab(tab: LeaderboardTab) {
    _uiState.update {
      it.copy(
        leaderboardTab = tab,
        leaderboardEntries = repository.getLeaderboard(tab, it.leaderboardPeriod),
      )
    }
  }

  fun selectLeaderboardPeriod(period: LeaderboardPeriod) {
    _uiState.update {
      it.copy(
        leaderboardPeriod = period,
        leaderboardEntries = repository.getLeaderboard(it.leaderboardTab, period),
      )
    }
  }

  fun updateProfile(name: String, bio: String, avatarEmoji: String) {
    val cleanName = name.trim().ifEmpty { _uiState.value.currentUser.name }
    val cleanBio = bio.trim().ifEmpty { _uiState.value.currentUser.bio }
    _uiState.update { state ->
      val updatedUser = state.currentUser.copy(
        name = cleanName,
        bio = cleanBio,
        avatarEmoji = avatarEmoji,
      )
      state.copy(
        currentUser = updatedUser,
        rooms = state.rooms.map { room ->
          room.copy(
            host = if (room.host.id == updatedUser.id) updatedUser else room.host,
            seats = room.seats.map { seat ->
              if (seat.occupant?.id == updatedUser.id) seat.copy(occupant = updatedUser) else seat
            },
          )
        },
      )
    }
    showToast("Profile updated!")
  }

  fun claimDailyCoinsBonus() {
    if (_uiState.value.dailyBonusClaimed) {
      showToast("Daily bonus already claimed! Added 500 recharge coins instead ✨")
      _uiState.update {
        it.copy(currentUser = it.currentUser.copy(coinsBalance = it.currentUser.coinsBalance + 500))
      }
      return
    }
    _uiState.update {
      it.copy(
        currentUser = it.currentUser.copy(coinsBalance = it.currentUser.coinsBalance + 1500),
        dailyBonusClaimed = true,
      )
    }
    showToast("+1,500 Coins added to your wallet!")
  }

  fun toggleFollowUser(userId: String) {
    _uiState.update { state ->
      val currentlyFollowing = userId in state.followedUserIds
      val nextSet = if (currentlyFollowing) state.followedUserIds - userId else state.followedUserIds + userId
      val delta = if (currentlyFollowing) -1 else 1
      state.copy(
        followedUserIds = nextSet,
        currentUser = state.currentUser.copy(
          followingCount = (state.currentUser.followingCount + delta).coerceAtLeast(0)
        ),
      )
    }
  }

  fun showToast(message: String) {
    _uiState.update { it.copy(toastMessage = message) }
  }

  fun clearToast() {
    _uiState.update { it.copy(toastMessage = null) }
  }

  private fun startGlobalPulseSimulation() {
    viewModelScope.launch {
      while (true) {
        delay(2200L)
        _uiState.update { state ->
          val updatedRooms = state.rooms.map { room ->
            val updatedSeats = room.seats.map { seat ->
              if (seat.occupant != null && !seat.isMuted) {
                val isMySeat = seat.occupant.id == state.currentUser.id
                val talking = if (isMySeat) !state.localMicMuted else Random.nextFloat() > 0.35f
                seat.copy(
                  isSpeaking = talking,
                  audioLevel = if (talking) 0.4f + Random.nextFloat() * 0.6f else 0.08f,
                )
              } else {
                seat.copy(isSpeaking = false, audioLevel = 0f)
              }
            }
            room.copy(seats = updatedSeats)
          }
          state.copy(rooms = updatedRooms)
        }
      }
    }
  }

  private fun startRoomSimulation() {
    roomSimulationJob?.cancel()
    val ambientSnippets = repository.getAmbientChatSnippets()
    val ambientEmojis = listOf("🔥", "💖", "👏", "✨", "🎵", "😍")
    roomSimulationJob = viewModelScope.launch {
      while (_uiState.value.activeRoomId != null) {
        delay(5500L)
        val currentRoomId = _uiState.value.activeRoomId ?: break
        if (Random.nextFloat() > 0.35f) {
          val (sender, text) = ambientSnippets.random()
          val msg = RoomMessage(
            id = "amb_${UUID.randomUUID()}",
            senderName = sender,
            senderLevel = Random.nextInt(6, 26),
            text = text,
            type = MessageType.CHAT,
          )
          _uiState.update { state ->
            state.copy(
              rooms = state.rooms.map { room ->
                if (room.id == currentRoomId) room.copy(messages = (room.messages + msg).takeLast(60))
                else room
              }
            )
          }
        }
        if (Random.nextFloat() > 0.45f) {
          sendReaction(ambientEmojis.random())
        }
      }
    }
  }
}
