package com.example.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.engine.FirestoreVoiceRoomRepository
import com.example.data.engine.PublicCreatorMetrics
import com.example.data.engine.SimulatedVoiceAudioEngine
import com.example.data.engine.UserAccountLoadState
import com.example.data.engine.VoiceAudioEngine
import com.example.data.firebase.unwrapFirestoreMessage
import com.example.data.model.ActiveGiftCelebration
import com.example.data.model.CoinPackage
import com.example.data.model.DepositPaymentConfig
import com.example.data.model.DepositRequest
import com.example.data.model.FloatingReaction
import com.example.data.model.LeaderboardEntry
import com.example.data.model.LeaderboardPeriod
import com.example.data.model.LeaderboardTab
import com.example.data.model.PaymentMethod
import com.example.data.model.RoomCategory
import com.example.data.model.RoomMessage
import com.example.data.model.RoomWallpaper
import com.example.data.model.UserProfile
import com.example.data.model.VirtualGift
import com.example.data.model.VoiceRoom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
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
  val accountState: UserAccountLoadState = UserAccountLoadState.Loading,
  val isCreatingAccount: Boolean = false,
  val onboardingError: String? = null,
  val selectedTab: MainNavTab = MainNavTab.HOME,
  val selectedCategory: RoomCategory = RoomCategory.TRENDING,
  val searchQuery: String = "",
  val currentUser: UserProfile = UserProfile(
    id = "",
    name = "",
    handle = "",
    bio = "",
    level = 1,
    avatarEmoji = "😎",
    gradientStartHex = 0xFF06B6D4,
    gradientEndHex = 0xFFEC4899,
    followersCount = 0,
    followingCount = 0,
    coinsBalance = 0,
    diamondsBalance = 0,
    isHostVerified = false,
  ),
  val rooms: List<VoiceRoom> = emptyList(),
  val activeRoomId: String? = null,
  val activeRoomMessages: List<RoomMessage> = emptyList(),
  val isRoomMinimized: Boolean = false,
  val localMicMuted: Boolean = true,
  val floatingReactions: List<FloatingReaction> = emptyList(),
  val activeGiftCelebration: ActiveGiftCelebration? = null,
  val giftCatalog: List<VirtualGift> = emptyList(),
  val publicCreators: List<PublicCreatorMetrics> = emptyList(),
  val leaderboardTab: LeaderboardTab = LeaderboardTab.TOP_GIFTERS,
  val leaderboardPeriod: LeaderboardPeriod = LeaderboardPeriod.DAILY,
  val leaderboardEntries: List<LeaderboardEntry> = emptyList(),
  val showCreateRoomModal: Boolean = false,
  val showGiftDrawer: Boolean = false,
  val giftTargetUserId: String? = null,
  val passwordPromptRoom: VoiceRoom? = null,
  val passwordError: String? = null,
  val toastMessage: String? = null,
  val followedUserIds: Set<String> = emptySet(),
  val isAdmin: Boolean = false,
  val coinPackages: List<CoinPackage> = emptyList(),
  val depositConfig: DepositPaymentConfig = DepositPaymentConfig(),
  val myDepositRequests: List<DepositRequest> = emptyList(),
  val adminDepositRequests: List<DepositRequest> = emptyList(),
  val showBuyCoinsSheet: Boolean = false,
  val showAdminDeskSheet: Boolean = false,
  val isSubmittingDeposit: Boolean = false,
  val isSavingDepositConfig: Boolean = false,
  val reviewingDepositId: String? = null,
) {

  val activeRoom: VoiceRoom?
    get() = rooms.firstOrNull { it.id == activeRoomId }?.copy(messages = activeRoomMessages)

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
  private val repository: FirestoreVoiceRoomRepository,
  private val currentUserId: String,
  private val audioEngine: VoiceAudioEngine = SimulatedVoiceAudioEngine(),
) : ViewModel() {

  private val _uiState = MutableStateFlow(
    OyeVibeUiState(
      giftCatalog = repository.getGiftCatalog(),
      coinPackages = repository.getCoinPackages(),
      isAdmin = repository.isCurrentUserAdmin(),
    )
  )
  val uiState: StateFlow<OyeVibeUiState> = _uiState.asStateFlow()

  private var messagesListenerJob: Job? = null
  private var celebrationJob: Job? = null
  private var listenersStarted = false

  init {
    observeAccount()
  }

  private fun observeAccount() {
    viewModelScope.launch {
      repository.observeUserAccount(currentUserId).collect { accState ->
        _uiState.update { s ->
          when (accState) {
            is UserAccountLoadState.Ready -> s.copy(
              accountState = accState,
              currentUser = accState.profile,
              isAdmin = repository.isCurrentUserAdmin(),
            )
            else -> s.copy(accountState = accState)
          }
        }
        if (accState is UserAccountLoadState.Ready && !listenersStarted) {
          listenersStarted = true
          startFeatureListeners()
        }
      }
    }
  }

  private fun startFeatureListeners() {
    viewModelScope.launch {
      repository.observeRooms(currentUserId)
        .catch { error ->
          if (error is CancellationException) throw error
          showToast(unwrapFirestoreMessage(error, "Unable to sync live rooms"))
        }
        .collect { rooms ->
          _uiState.update { state ->
            val stillExists = state.activeRoomId == null || rooms.any { it.id == state.activeRoomId }
            state.copy(
              rooms = rooms,
              activeRoomId = if (stillExists) state.activeRoomId else null,
              isRoomMinimized = if (stillExists) state.isRoomMinimized else false,
            )
          }
        }
    }

    viewModelScope.launch {
      repository.observePublicCreators(currentUserId)
        .catch { error ->
          if (error is CancellationException) throw error
          showToast(unwrapFirestoreMessage(error, "Unable to load leaderboard"))
        }
        .collect { creators ->
          _uiState.update { state ->
            state.copy(
              publicCreators = creators,
              leaderboardEntries = repository.buildLeaderboard(
                creators = creators,
                tab = state.leaderboardTab,
                period = state.leaderboardPeriod,
              ),
            )
          }
        }
    }

    viewModelScope.launch {
      repository.observeFollowingIds(currentUserId)
        .catch { error ->
          if (error is CancellationException) throw error
        }
        .collect { followingSet ->
          _uiState.update { it.copy(followedUserIds = followingSet) }
        }
    }

    viewModelScope.launch {
      repository.observeDepositConfig(currentUserId)
        .catch { error ->
          if (error is CancellationException) throw error
        }
        .collect { config ->
          _uiState.update { it.copy(depositConfig = config) }
        }
    }

    viewModelScope.launch {
      repository.observeMyDepositRequests(currentUserId)
        .catch { error ->
          if (error is CancellationException) throw error
        }
        .collect { requests ->
          _uiState.update { it.copy(myDepositRequests = requests) }
        }
    }

    if (repository.isCurrentUserAdmin()) {
      viewModelScope.launch {
        repository.observeAllDepositRequestsForAdmin(currentUserId)
          .catch { error ->
            if (error is CancellationException) throw error
            showToast(unwrapFirestoreMessage(error, "Unable to load deposit queue"))
          }
          .collect { allRequests ->
            _uiState.update { it.copy(adminDepositRequests = allRequests) }
          }
      }
    }
  }

  fun createNewUserAccount(
    name: String,
    handle: String,
    bio: String,
    avatarEmoji: String,
    startHex: Long,
    endHex: Long,
  ) {
    viewModelScope.launch {
      _uiState.update { it.copy(isCreatingAccount = true, onboardingError = null) }
      val result = repository.createUserAccount(
        name = name,
        handle = handle,
        bio = bio,
        avatarEmoji = avatarEmoji,
        gradientStartHex = startHex,
        gradientEndHex = endHex,
      )
      _uiState.update { state ->
        state.copy(
          isCreatingAccount = false,
          onboardingError = result.exceptionOrNull()?.localizedMessage,
        )
      }
    }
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
      enterRoom(room)
    }
  }

  fun dismissPasswordPrompt() {
    _uiState.update { it.copy(passwordPromptRoom = null, passwordError = null) }
  }

  fun submitRoomPassword(input: String) {
    val room = _uiState.value.passwordPromptRoom ?: return
    if (input.trim() == room.password) {
      _uiState.update { it.copy(passwordPromptRoom = null, passwordError = null) }
      enterRoom(room)
    } else {
      _uiState.update { it.copy(passwordError = "Incorrect room passcode") }
    }
  }

  private fun enterRoom(room: VoiceRoom) {
    val me = _uiState.value.currentUser
    val previousRoom = _uiState.value.activeRoom

    viewModelScope.launch {
      if (previousRoom != null && previousRoom.id != room.id) {
        repository.leaveRoom(previousRoom, me.id)
      }
      audioEngine.joinChannel(room.id, seatIndex = null)
      val enterResult = repository.enterRoom(room, me)
      if (enterResult.isFailure) {
        showToast(enterResult.exceptionOrNull()?.localizedMessage ?: "Failed to join room")
        return@launch
      }

      val seated = room.seats.any { it.occupant?.id == me.id }
      _uiState.update {
        it.copy(
          activeRoomId = room.id,
          activeRoomMessages = emptyList(),
          isRoomMinimized = false,
          localMicMuted = !seated,
          floatingReactions = emptyList(),
        )
      }
      observeMessagesForRoom(room.id)
    }
  }

  private fun observeMessagesForRoom(roomId: String) {
    messagesListenerJob?.cancel()
    messagesListenerJob = viewModelScope.launch {
      repository.observeRoomMessages(roomId, currentUserId)
        .catch { error ->
          if (error is CancellationException) throw error
        }
        .collect { messages ->
          _uiState.update { state ->
            if (state.activeRoomId == roomId) {
              state.copy(activeRoomMessages = messages)
            } else state
          }
        }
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
    val room = _uiState.value.activeRoom ?: return
    val me = _uiState.value.currentUser
    messagesListenerJob?.cancel()
    viewModelScope.launch {
      audioEngine.leaveChannel()
      repository.leaveRoom(room, me.id)
      _uiState.update {
        it.copy(
          activeRoomId = null,
          activeRoomMessages = emptyList(),
          isRoomMinimized = false,
          localMicMuted = true,
          showGiftDrawer = false,
          floatingReactions = emptyList(),
          activeGiftCelebration = null,
        )
      }
    }
  }

  fun createRoom(
    title: String,
    category: RoomCategory,
    wallpaper: RoomWallpaper,
    isPrivate: Boolean,
    password: String,
  ) {
    val me = _uiState.value.currentUser
    viewModelScope.launch {
      val previousRoom = _uiState.value.activeRoom
      if (previousRoom != null) {
        repository.leaveRoom(previousRoom, me.id)
      }
      val result = repository.createRoom(
        host = me,
        title = title,
        category = category,
        wallpaper = wallpaper,
        isPrivate = isPrivate,
        password = password,
      )
      result.onSuccess { newRoomId ->
        audioEngine.joinChannel(newRoomId, seatIndex = 0)
        _uiState.update {
          it.copy(
            showCreateRoomModal = false,
            activeRoomId = newRoomId,
            activeRoomMessages = emptyList(),
            isRoomMinimized = false,
            localMicMuted = false,
          )
        }
        observeMessagesForRoom(newRoomId)
        showToast("Your voice room is now LIVE!")
      }.onFailure { err ->
        showToast(err.localizedMessage ?: "Failed to create room")
      }
    }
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
      val updatedSeats = room.seats.map { seat ->
        if (seat.seatNumber == mySeat) {
          seat.copy(
            isMuted = nextMuted,
            isSpeaking = !nextMuted,
            audioLevel = if (nextMuted) 0f else 0.75f,
          )
        } else seat
      }
      _uiState.update { it.copy(localMicMuted = nextMuted) }
      repository.updateRoomSeatsAndAudience(
        roomId = room.id,
        seats = updatedSeats,
        audience = room.audience,
        listenerCount = room.listenerCount,
      )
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
      val updatedSeats = room.seats.map { seat ->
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
      val updatedAudience = room.audience.filterNot { it.id == me.id }
      _uiState.update { it.copy(localMicMuted = false) }
      repository.updateRoomSeatsAndAudience(
        roomId = room.id,
        seats = updatedSeats,
        audience = updatedAudience,
        listenerCount = room.listenerCount,
        systemAnnouncement = me to "${me.name} took Seat $seatNumber",
      )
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
      val updatedSeats = room.seats.map { seat ->
        if (seat.seatNumber == mySeat) {
          seat.copy(occupant = null, isMuted = false, isSpeaking = false, audioLevel = 0f)
        } else seat
      }
      val updatedAudience = listOf(me) + room.audience.filterNot { it.id == me.id }
      _uiState.update { it.copy(localMicMuted = true) }
      repository.updateRoomSeatsAndAudience(
        roomId = room.id,
        seats = updatedSeats,
        audience = updatedAudience,
        listenerCount = room.listenerCount,
        systemAnnouncement = me to "${me.name} moved to audience",
      )
    }
  }

  fun toggleSeatLock(seatNumber: Int) {
    val state = _uiState.value
    val room = state.activeRoom ?: return
    if (!state.isCurrentUserHost || seatNumber == 0) return

    viewModelScope.launch {
      val updatedSeats = room.seats.map { seat ->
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
      repository.updateRoomSeatsAndAudience(
        roomId = room.id,
        seats = updatedSeats,
        audience = room.audience,
        listenerCount = room.listenerCount,
      )
    }
  }

  fun toggleSeatRemoteMute(seatNumber: Int) {
    val state = _uiState.value
    val room = state.activeRoom ?: return
    if (!state.isCurrentUserHost || seatNumber == 0) return

    viewModelScope.launch {
      val updatedSeats = room.seats.map { seat ->
        if (seat.seatNumber == seatNumber && seat.isOccupied) {
          val nextMuted = !seat.isMuted
          seat.copy(
            isMuted = nextMuted,
            isSpeaking = !nextMuted,
            audioLevel = if (nextMuted) 0f else 0.5f,
          )
        } else seat
      }
      repository.updateRoomSeatsAndAudience(
        roomId = room.id,
        seats = updatedSeats,
        audience = room.audience,
        listenerCount = room.listenerCount,
      )
    }
  }

  fun sendChatMessage(text: String) {
    val roomId = _uiState.value.activeRoomId ?: return
    val me = _uiState.value.currentUser
    viewModelScope.launch {
      val result = repository.sendChatMessage(roomId, me, text)
      if (result.isFailure) {
        showToast(result.exceptionOrNull()?.localizedMessage ?: "Message failed to send")
      }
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
      showToast("Not enough coins! Tap Buy Coins (JazzCash / EasyPaisa) in your Wallet.")
      return
    }

    val recipient = room.seats.mapNotNull { it.occupant }
      .firstOrNull { it.id == state.giftTargetUserId }
      ?: room.host

    viewModelScope.launch {
      val result = repository.sendGift(room.id, me, recipient, gift)
      if (result.isFailure) {
        showToast(result.exceptionOrNull()?.localizedMessage ?: "Failed to send gift")
        return@launch
      }

      val celebration = ActiveGiftCelebration(
        id = "cel_${UUID.randomUUID()}",
        gift = gift,
        senderName = me.name,
        recipientName = recipient.name,
      )
      _uiState.update {
        it.copy(
          showGiftDrawer = false,
          activeGiftCelebration = celebration,
        )
      }
      repeat(3) { sendReaction(gift.emoji) }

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
  }

  fun dismissCelebration() {
    celebrationJob?.cancel()
    _uiState.update { it.copy(activeGiftCelebration = null) }
  }

  fun selectLeaderboardTab(tab: LeaderboardTab) {
    _uiState.update { state ->
      state.copy(
        leaderboardTab = tab,
        leaderboardEntries = repository.buildLeaderboard(
          creators = state.publicCreators,
          tab = tab,
          period = state.leaderboardPeriod,
        ),
      )
    }
  }

  fun selectLeaderboardPeriod(period: LeaderboardPeriod) {
    _uiState.update { state ->
      state.copy(
        leaderboardPeriod = period,
        leaderboardEntries = repository.buildLeaderboard(
          creators = state.publicCreators,
          tab = state.leaderboardTab,
          period = period,
        ),
      )
    }
  }

  fun updateProfile(name: String, bio: String, avatarEmoji: String) {
    viewModelScope.launch {
      val result = repository.updateUserProfile(name, bio, avatarEmoji)
      if (result.isSuccess) {
        showToast("Profile saved to cloud!")
      } else {
        showToast(result.exceptionOrNull()?.localizedMessage ?: "Failed to update profile")
      }
    }
  }

  fun openBuyCoinsSheet() {
    _uiState.update { it.copy(showBuyCoinsSheet = true) }
  }

  fun closeBuyCoinsSheet() {
    _uiState.update { it.copy(showBuyCoinsSheet = false) }
  }

  fun openAdminDeskSheet() {
    if (!repository.isCurrentUserAdmin()) {
      showToast("Admin access only")
      return
    }
    _uiState.update { it.copy(showAdminDeskSheet = true) }
  }

  fun closeAdminDeskSheet() {
    _uiState.update { it.copy(showAdminDeskSheet = false) }
  }

  fun submitDepositRequest(
    coinPackage: CoinPackage,
    method: PaymentMethod,
    senderPhone: String,
    transactionId: String,
  ) {
    val me = _uiState.value.currentUser
    viewModelScope.launch {
      _uiState.update { it.copy(isSubmittingDeposit = true) }
      val result = repository.submitDepositRequest(
        user = me,
        coinPackage = coinPackage,
        method = method,
        senderPhone = senderPhone,
        transactionId = transactionId,
      )
      _uiState.update { it.copy(isSubmittingDeposit = false) }
      if (result.isSuccess) {
        showToast("${coinPackage.currency.label} deposit request submitted! Added once verified by admin.")
      } else {
        showToast(result.exceptionOrNull()?.localizedMessage ?: "Failed to submit deposit request")
      }
    }
  }

  fun saveDepositConfig(
    jazzcashTitle: String,
    jazzcashNumber: String,
    easypaisaTitle: String,
    easypaisaNumber: String,
    whatsappSupportNumber: String,
    instructions: String,
  ) {
    if (!repository.isCurrentUserAdmin()) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSavingDepositConfig = true) }
      val result = repository.saveDepositConfig(
        DepositPaymentConfig(
          jazzcashTitle = jazzcashTitle,
          jazzcashNumber = jazzcashNumber,
          easypaisaTitle = easypaisaTitle,
          easypaisaNumber = easypaisaNumber,
          whatsappSupportNumber = whatsappSupportNumber,
          instructions = instructions,
        )
      )
      _uiState.update { it.copy(isSavingDepositConfig = false) }
      if (result.isSuccess) {
        showToast("Payment & WhatsApp support numbers saved!")
      } else {
        showToast(result.exceptionOrNull()?.localizedMessage ?: "Failed to save payment settings")
      }
    }
  }

  fun reviewDepositRequest(
    request: DepositRequest,
    approve: Boolean,
    adminNote: String = "",
  ) {
    if (!repository.isCurrentUserAdmin()) return
    viewModelScope.launch {
      _uiState.update { it.copy(reviewingDepositId = request.id) }
      val result = repository.reviewDepositRequest(request, approve, adminNote)
      _uiState.update { it.copy(reviewingDepositId = null) }
      if (result.isSuccess) {
        if (approve) {
          showToast("+${request.coinsAmount} ${request.currency.label} sent to ${request.userName}!")
        } else {
          showToast("Deposit request rejected.")
        }
      } else {
        showToast(result.exceptionOrNull()?.localizedMessage ?: "Failed to review deposit request")
      }
    }
  }

  fun toggleFollowUser(targetUser: UserProfile) {
    val currentlyFollowing = targetUser.id in _uiState.value.followedUserIds
    viewModelScope.launch {
      val result = repository.toggleFollow(targetUser, currentlyFollowing)
      if (result.isFailure) {
        showToast(result.exceptionOrNull()?.localizedMessage ?: "Failed to update follow status")
      }
    }
  }

  fun showToast(message: String) {
    _uiState.update { it.copy(toastMessage = message) }
  }

  fun clearToast() {
    _uiState.update { it.copy(toastMessage = null) }
  }
}
