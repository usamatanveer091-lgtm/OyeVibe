package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FloatingReaction
import com.example.data.model.MessageType
import com.example.data.model.RoomMessage
import com.example.data.model.SpeakerSeat
import com.example.data.model.UserProfile
import com.example.data.model.VoiceRoom
import com.example.data.model.WatchPlatform
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.GlassSurfaceBox
import com.example.ui.components.LevelBadge
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.formatCompactCount
import com.example.ui.state.OyeVibeUiState
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NeonPrimaryGradient
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian

@Composable
fun LiveRoomScreen(
  room: VoiceRoom,
  state: OyeVibeUiState,
  onMinimize: () -> Unit,
  onExit: () -> Unit,
  onToggleMic: () -> Unit,
  onSeatClick: (Int) -> Unit,
  onStepDownToAudience: () -> Unit,
  onToggleSeatLock: (Int) -> Unit,
  onToggleRemoteMute: (Int) -> Unit,
  onSendMessage: (String) -> Unit,
  onSendReaction: (String) -> Unit,
  onOpenGiftDrawer: (String?) -> Unit,
  onCloseGiftDrawer: () -> Unit,
  onSelectGiftTarget: (String) -> Unit,
  onSendGift: (com.example.data.model.VirtualGift) -> Unit,
  onOpenBuyCoins: () -> Unit,
  onDismissCelebration: () -> Unit,
  onOpenWatchParty: () -> Unit,
  onCloseWatchPartySheet: () -> Unit,
  onStartWatchParty: (WatchPlatform, String, String) -> Unit,
  onStopWatchParty: () -> Unit,
  onOpenGamesHub: () -> Unit,
  onOpenDirectChat: (UserProfile) -> Unit,
  onMicPermissionResult: (Boolean) -> Unit,
  onToggleSpeakerphone: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onMinimize() }

  val context = LocalContext.current
  val micPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
    onResult = onMicPermissionResult,
  )

  val requestMicPermissionIfNeeded: () -> Unit = {
    val granted = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED
    if (granted) {
      onMicPermissionResult(true)
    } else {
      micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }

  // Sync permission state when entering room
  LaunchedEffect(room.id) {
    val granted = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.RECORD_AUDIO,
    ) == PackageManager.PERMISSION_GRANTED
    onMicPermissionResult(granted)
    if (!granted && state.currentUserSeatNumber != null) {
      micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }
  }
  var chatDraft by remember { mutableStateOf("") }
  var showEmojiPicker by remember { mutableStateOf(false) }
  var hostControlSeat by remember { mutableStateOf<SpeakerSeat?>(null) }
  val chatListState = rememberLazyListState()

  LaunchedEffect(room.messages.size) {
    if (room.messages.isNotEmpty()) {
      chatListState.animateScrollToItem(room.messages.lastIndex)
    }
  }

  val seatedUserIds = remember(room.seats) {
    room.seats.mapNotNull { it.occupant }
  }
  val isUserSeated = state.currentUserSeatNumber != null

  Box(modifier = modifier.fillMaxSize()) {
    // Wallpaper Background
    Image(
      painter = painterResource(id = room.wallpaper.drawableRes),
      contentDescription = room.wallpaper.label,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    // Atmospheric Dark Scrim
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              VoidObsidian.copy(alpha = 0.72f),
              VoidObsidian.copy(alpha = 0.84f),
              VoidObsidian.copy(alpha = 0.94f),
            )
          )
        ),
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .statusBarsPadding()
        .imePadding()
        .navigationBarsPadding(),
    ) {
      // Header Bar
      RoomHeaderBar(
        room = room,
        onShare = {
          val sendIntent = Intent(Intent.ACTION_SEND).apply {
            putExtra(
              Intent.EXTRA_TEXT,
              "Join me live in \"${room.title}\" on OyeVibe! Room ID: #${room.roomCode}",
            )
            type = "text/plain"
          }
          context.startActivity(Intent.createChooser(sendIntent, "Share Room"))
        },
        onMinimize = onMinimize,
        onExit = onExit,
      )

      // Room Announcement Pill
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 4.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(Color.White.copy(alpha = 0.08f))
          .border(0.8.dp, GlassBorder.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
          .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.VolumeUp,
          contentDescription = "Announcement",
          tint = CyberCyan,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = room.announcement,
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      // Synced YouTube / TikTok Watch Party Theater (visible to everyone in the room)
      RoomWatchPartyTheater(
        room = room,
        onChangeVideo = onOpenWatchParty,
        onStopWatchParty = onStopWatchParty,
      )

      // Live Voice Status & Speakerphone Toggle Bar
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(50))
            .background(
              if (!state.hasMicPermission) GoldCoin.copy(alpha = 0.16f)
              else EmeraldLive.copy(alpha = 0.14f)
            )
            .border(
              width = 0.9.dp,
              color = if (!state.hasMicPermission) GoldCoin.copy(alpha = 0.6f) else EmeraldLive.copy(alpha = 0.45f),
              shape = RoundedCornerShape(50),
            )
            .clickable(enabled = !state.hasMicPermission) { requestMicPermissionIfNeeded() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag("room_voice_status_pill"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier = Modifier
              .size(8.dp)
              .clip(CircleShape)
              .background(if (!state.hasMicPermission) GoldCoin else EmeraldLive),
          )
          Text(
            text = if (!state.hasMicPermission) "Tap to Allow Mic 🎙️" else state.voiceStatusMessage,
            style = MaterialTheme.typography.labelSmall,
            color = if (!state.hasMicPermission) GoldCoin else Color.White,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
              if (state.isSpeakerphoneOn) CyberCyan.copy(alpha = 0.18f)
              else Color.White.copy(alpha = 0.10f)
            )
            .border(
              width = 0.9.dp,
              color = if (state.isSpeakerphoneOn) CyberCyan.copy(alpha = 0.6f) else GlassBorder.copy(alpha = 0.3f),
              shape = RoundedCornerShape(50),
            )
            .clickable(onClick = onToggleSpeakerphone)
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .testTag("room_speaker_toggle_button"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = if (state.isSpeakerphoneOn) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
            contentDescription = if (state.isSpeakerphoneOn) "Speakerphone On" else "Earpiece Mode",
            tint = if (state.isSpeakerphoneOn) CyberCyan else TextSecondary,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = if (state.isSpeakerphoneOn) "Speaker" else "Earpiece",
            style = MaterialTheme.typography.labelSmall,
            color = if (state.isSpeakerphoneOn) CyberCyan else TextSecondary,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      // Speaker Stage (Host + 8 seats = 9 seats)
      SpeakerSeatsStage(
        seats = room.seats,
        currentUserId = state.currentUser.id,
        isCurrentUserHost = state.isCurrentUserHost,
        localAudioLevel = state.localAudioLevel,
        onSeatClick = { seat ->
          if (state.isCurrentUserHost && !seat.isHostSeat) {
            hostControlSeat = seat
          } else {
            if (!state.hasMicPermission && !seat.isOccupied && !seat.isLocked) {
              requestMicPermissionIfNeeded()
            }
            onSeatClick(seat.seatNumber)
          }
        },
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 12.dp, vertical = 6.dp),
      )

      // Audience Section
      AudienceStrip(
        room = room,
        isUserSeated = isUserSeated,
        isHost = state.isCurrentUserHost,
        onStepDown = onStepDownToAudience,
        onQuickTakeSeat = {
          val openSeat = room.seats.firstOrNull { !it.isHostSeat && !it.isOccupied && !it.isLocked }
          if (openSeat != null) {
            if (!state.hasMicPermission) {
              requestMicPermissionIfNeeded()
            }
            onSeatClick(openSeat.seatNumber)
          }
        },
      )

      // Room Activities Bar: YouTube / TikTok Watch Party + 6 Mini-Games Arcade
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(50))
            .background(
              Brush.horizontalGradient(
                listOf(LiveCrimson.copy(alpha = 0.25f), ElectricPink.copy(alpha = 0.22f))
              )
            )
            .border(1.dp, ElectricPink.copy(alpha = 0.55f), RoundedCornerShape(50))
            .clickable(onClick = onOpenWatchParty)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("room_watch_party_button"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.PlayCircle,
            contentDescription = "Watch YouTube or TikTok together",
            tint = Color.White,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (room.watchPlatform == WatchPlatform.NONE) "YouTube / TikTok" else "Switch Video",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(50))
            .background(
              Brush.horizontalGradient(
                listOf(NeonPurple.copy(alpha = 0.30f), CyberCyan.copy(alpha = 0.22f))
              )
            )
            .border(1.dp, CyberCyan.copy(alpha = 0.55f), RoundedCornerShape(50))
            .clickable(onClick = onOpenGamesHub)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag("room_games_arcade_button"),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.SportsEsports,
            contentDescription = "Open 6 Mini-Games Arcade",
            tint = GoldCoin,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = "6 Games Arcade",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      // Live Chat Overlay
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(horizontal = 14.dp),
      ) {
        LazyColumn(
          state = chatListState,
          contentPadding = PaddingValues(vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(room.messages, key = { it.id }) { msg ->
            LiveChatBubble(message = msg)
          }
        }

        // Floating Animated Emoji Reactions Layer
        FloatingReactionsLayer(
          reactions = state.floatingReactions,
          modifier = Modifier.fillMaxSize(),
        )
      }

      // Emoji Reaction Bar
      AnimatedVisibility(
        visible = showEmojiPicker,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
      ) {
        EmojiReactionStrip(
          onSelectEmoji = { emoji ->
            onSendReaction(emoji)
          },
        )
      }

      // Bottom Control Bar
      RoomBottomControlBar(
        chatDraft = chatDraft,
        onChatDraftChange = { chatDraft = it },
        onSendChat = {
          if (chatDraft.isNotBlank()) {
            onSendMessage(chatDraft)
            chatDraft = ""
          }
        },
        isUserSeated = isUserSeated,
        isMicMuted = state.localMicMuted,
        onToggleMic = {
          if (!state.hasMicPermission) {
            requestMicPermissionIfNeeded()
          }
          if (isUserSeated) {
            if (state.hasMicPermission) {
              onToggleMic()
            }
          } else {
            val openSeat = room.seats.firstOrNull { !it.isHostSeat && !it.isOccupied && !it.isLocked }
            if (openSeat != null) {
              onSeatClick(openSeat.seatNumber)
            }
          }
        },
        onToggleEmojiPicker = { showEmojiPicker = !showEmojiPicker },
        onOpenGiftDrawer = { onOpenGiftDrawer(room.host.id) },
      )
    }

    // Gift Drawer Sheet
    if (state.showGiftDrawer) {
      GiftDrawerSheet(
        gifts = state.giftCatalog,
        speakers = seatedUserIds,
        selectedTargetId = state.giftTargetUserId,
        coinsBalance = state.currentUser.coinsBalance,
        onSelectTarget = onSelectGiftTarget,
        onSendGift = onSendGift,
        onOpenBuyCoins = {
          onCloseGiftDrawer()
          onOpenBuyCoins()
        },
        onDismiss = onCloseGiftDrawer,
      )
    }

    // Full-screen Gift Celebration Overlay
    GiftCelebrationOverlay(
      celebration = state.activeGiftCelebration,
      onDismiss = onDismissCelebration,
    )

    // Watch Party Setup Sheet (YouTube & TikTok)
    if (state.showWatchPartySheet) {
      WatchPartySetupSheet(
        onStartWatchParty = onStartWatchParty,
        onDismiss = onCloseWatchPartySheet,
      )
    }

    // Host Seat Management Dialog
    val seatForHost = hostControlSeat
    if (seatForHost != null) {
      val occupant = seatForHost.occupant
      HostSeatControlDialog(
        seat = seatForHost,
        onToggleLock = {
          onToggleSeatLock(seatForHost.seatNumber)
          hostControlSeat = null
        },
        onToggleRemoteMute = {
          onToggleRemoteMute(seatForHost.seatNumber)
          hostControlSeat = null
        },
        onSendGift = {
          hostControlSeat = null
          onOpenGiftDrawer(occupant?.id)
        },
        onMessageFriend = occupant?.takeIf { it.id != state.currentUser.id }?.let { friend ->
          {
            hostControlSeat = null
            onOpenDirectChat(friend)
          }
        },
        onDismiss = { hostControlSeat = null },
      )
    }
  }
}

@Composable
private fun RoomHeaderBar(
  room: VoiceRoom,
  onShare: () -> Unit,
  onMinimize: () -> Unit,
  onExit: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier
        .weight(1f)
        .clip(RoundedCornerShape(50))
        .background(Color.White.copy(alpha = 0.1f))
        .border(1.dp, GlassBorder.copy(alpha = 0.3f), RoundedCornerShape(50))
        .padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      UserAvatarCircle(user = room.host, size = 34.dp, emojiSize = 16.sp, isSpeaking = true)
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = room.title,
          style = MaterialTheme.typography.titleSmall,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "ID #${room.roomCode}",
            style = MaterialTheme.typography.labelSmall,
            color = CyberCyan,
          )
          Text(
            text = "• ${formatCompactCount(room.listenerCount)} online",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }
      }
      AnimatedEqualizerBars(isPlaying = true, barColor = CyberCyan, barHeight = 14.dp)
      Spacer(modifier = Modifier.width(4.dp))
    }

    HeaderCircleAction(
      icon = Icons.Filled.Share,
      contentDescription = "Share room",
      testTag = "room_share_button",
      onClick = onShare,
    )
    HeaderCircleAction(
      icon = Icons.Filled.KeyboardArrowDown,
      contentDescription = "Minimize room",
      testTag = "room_minimize_button",
      onClick = onMinimize,
    )
    HeaderCircleAction(
      icon = Icons.Filled.Close,
      contentDescription = "Exit room",
      tint = LiveCrimson,
      testTag = "room_exit_button",
      onClick = onExit,
    )
  }
}

@Composable
private fun HeaderCircleAction(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  contentDescription: String,
  testTag: String,
  tint: Color = Color.White,
  onClick: () -> Unit,
) {
  IconButton(
    onClick = onClick,
    modifier = Modifier
      .size(48.dp)
      .testTag(testTag),
  ) {
    Box(
      modifier = Modifier
        .size(36.dp)
        .clip(CircleShape)
        .background(Color.White.copy(alpha = 0.12f))
        .border(1.dp, GlassBorder.copy(alpha = 0.28f), CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
private fun SpeakerSeatsStage(
  seats: List<SpeakerSeat>,
  currentUserId: String,
  isCurrentUserHost: Boolean,
  localAudioLevel: Float,
  onSeatClick: (SpeakerSeat) -> Unit,
  modifier: Modifier = Modifier,
) {
  val hostSeat = seats.firstOrNull { it.isHostSeat }
  val guestSeats = seats.filterNot { it.isHostSeat }

  Column(
    modifier = modifier.widthIn(max = 560.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (hostSeat != null) {
      val hostIsSelf = hostSeat.occupant?.id == currentUserId
      SeatCell(
        seat = hostSeat,
        isSelf = hostIsSelf,
        isHostView = isCurrentUserHost,
        isHostCell = true,
        isActivelySpeaking = if (hostIsSelf) !hostSeat.isMuted && localAudioLevel > 0.04f else hostSeat.isSpeaking && !hostSeat.isMuted,
        onClick = { onSeatClick(hostSeat) },
      )
    }

    guestSeats.chunked(4).forEach { rowSeats ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
      ) {
        rowSeats.forEach { seat ->
          val isSelf = seat.occupant?.id == currentUserId
          SeatCell(
            seat = seat,
            isSelf = isSelf,
            isHostView = isCurrentUserHost,
            isHostCell = false,
            isActivelySpeaking = if (isSelf) !seat.isMuted && localAudioLevel > 0.04f else seat.isSpeaking && !seat.isMuted,
            onClick = { onSeatClick(seat) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun SeatCell(
  seat: SpeakerSeat,
  isSelf: Boolean,
  isHostView: Boolean,
  isHostCell: Boolean,
  isActivelySpeaking: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val avatarSize = if (isHostCell) 68.dp else 56.dp
  val occupant = seat.occupant

  Column(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .clickable(onClick = onClick)
      .padding(vertical = 4.dp, horizontal = 2.dp)
      .testTag("speaker_seat_${seat.seatNumber}"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Box(contentAlignment = Alignment.Center) {
      if (occupant != null) {
        UserAvatarCircle(
          user = occupant,
          size = avatarSize,
          emojiSize = if (isHostCell) 28.sp else 23.sp,
          isSpeaking = isActivelySpeaking,
          ringColor = if (isHostCell) GoldCoin else CyberCyan,
        )

        // Mic badge
        Box(
          modifier = Modifier
            .align(Alignment.BottomEnd)
            .size(20.dp)
            .clip(CircleShape)
            .background(if (seat.isMuted) LiveCrimson else EmeraldLive)
            .border(1.5.dp, VoidObsidian, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (seat.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
            contentDescription = if (seat.isMuted) "Muted" else "Unmuted",
            tint = Color.White,
            modifier = Modifier.size(11.dp),
          )
        }
      } else {
        Box(
          modifier = Modifier
            .size(avatarSize)
            .clip(CircleShape)
            .background(
              if (seat.isLocked) Color.Black.copy(alpha = 0.45f)
              else Color.White.copy(alpha = 0.08f)
            )
            .border(
              width = 1.2.dp,
              color = if (seat.isLocked) GoldCoin.copy(alpha = 0.4f) else GlassBorder.copy(alpha = 0.45f),
              shape = CircleShape,
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (seat.isLocked) Icons.Filled.Lock else Icons.Filled.Add,
            contentDescription = if (seat.isLocked) "Seat locked" else "Join seat ${seat.seatNumber}",
            tint = if (seat.isLocked) GoldCoin else TextSecondary,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }

    if (isHostCell) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.horizontalGradient(listOf(GoldCoin, ElectricPink)))
            .padding(horizontal = 6.dp, vertical = 1.dp),
        ) {
          Text(
            text = "HOST",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
        }
        Text(
          text = occupant?.name ?: "Host",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    } else {
      val label = when {
        occupant != null && isSelf -> "You (Tap)"
        occupant != null -> occupant.name
        seat.isLocked -> "Locked"
        isHostView -> "Seat ${seat.seatNumber}"
        else -> "Seat ${seat.seatNumber}"
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = when {
          isSelf -> CyberCyan
          occupant != null -> TextPrimary
          seat.isLocked -> GoldCoin.copy(alpha = 0.8f)
          else -> TextMuted
        },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun AudienceStrip(
  room: VoiceRoom,
  isUserSeated: Boolean,
  isHost: Boolean,
  onStepDown: () -> Unit,
  onQuickTakeSeat: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = "Audience (${formatCompactCount(room.listenerCount)})",
      style = MaterialTheme.typography.labelMedium,
      color = TextSecondary,
    )

    LazyRow(
      modifier = Modifier.weight(1f),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      items(room.audience, key = { it.id }) { listener ->
        UserAvatarCircle(
          user = listener,
          size = 28.dp,
          emojiSize = 13.sp,
        )
      }
    }

    if (isUserSeated && !isHost) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(50))
          .background(Color.White.copy(alpha = 0.12f))
          .clickable(onClick = onStepDown)
          .padding(horizontal = 10.dp, vertical = 5.dp)
          .testTag("step_down_button"),
      ) {
        Text(
          text = "Leave Mic",
          style = MaterialTheme.typography.labelSmall,
          color = TextPrimary,
        )
      }
    } else if (!isUserSeated) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(50))
          .background(NeonPurple.copy(alpha = 0.32f))
          .border(1.dp, CyberCyan.copy(alpha = 0.6f), RoundedCornerShape(50))
          .clickable(onClick = onQuickTakeSeat)
          .padding(horizontal = 10.dp, vertical = 5.dp)
          .testTag("join_mic_chip"),
      ) {
        Text(
          text = "Join Mic",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun LiveChatBubble(message: RoomMessage) {
  when (message.type) {
    MessageType.SYSTEM -> {
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(12.dp))
          .background(Color.White.copy(alpha = 0.08f))
          .padding(horizontal = 10.dp, vertical = 5.dp),
      ) {
        Text(
          text = message.text,
          style = MaterialTheme.typography.bodySmall,
          color = CyberCyan,
        )
      }
    }
    MessageType.GIFT -> {
      val isLionOrRoyal = (message.giftName?.contains("Lion", ignoreCase = true) == true) ||
        (message.giftName?.contains("Palace", ignoreCase = true) == true) ||
        (message.giftName?.contains("Yacht", ignoreCase = true) == true) ||
        (message.giftName?.contains("Dragon", ignoreCase = true) == true)
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(14.dp))
          .background(
            Brush.horizontalGradient(
              if (isLionOrRoyal) {
                listOf(GoldCoin.copy(alpha = 0.34f), ElectricPink.copy(alpha = 0.28f), NeonPurple.copy(alpha = 0.24f))
              } else {
                listOf(ElectricPink.copy(alpha = 0.28f), NeonPurple.copy(alpha = 0.24f))
              }
            )
          )
          .border(
            width = if (isLionOrRoyal) 1.2.dp else 0.8.dp,
            color = GoldCoin.copy(alpha = if (isLionOrRoyal) 0.9f else 0.55f),
            shape = RoundedCornerShape(14.dp),
          )
          .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(text = message.giftEmoji ?: "🎁", fontSize = 16.sp)
        if (isLionOrRoyal) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(GoldCoin.copy(alpha = 0.28f))
              .padding(horizontal = 6.dp, vertical = 2.dp),
          ) {
            Text(
              text = "VIP",
              style = MaterialTheme.typography.labelSmall,
              color = GoldCoin,
              fontWeight = FontWeight.ExtraBold,
              fontSize = 9.sp,
            )
          }
        }
        Text(
          text = "${message.senderName} ${message.text}",
          style = MaterialTheme.typography.bodySmall,
          color = if (isLionOrRoyal) Color.White else GoldCoin,
          fontWeight = FontWeight.Bold,
        )
      }
    }
    MessageType.CHAT -> {
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(14.dp))
          .background(VoidObsidian.copy(alpha = 0.55f))
          .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (message.senderLevel > 0) {
          LevelBadge(level = message.senderLevel)
        }
        Text(
          text = "${message.senderName}: ",
          style = MaterialTheme.typography.labelMedium,
          color = CyberCyan,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = message.text,
          style = MaterialTheme.typography.bodySmall,
          color = Color.White,
        )
      }
    }
  }
}

@Composable
private fun FloatingReactionsLayer(
  reactions: List<FloatingReaction>,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(modifier = modifier) {
    val boxWidth = maxWidth
    val boxHeight = maxHeight
    reactions.forEach { reaction ->
      val progress = remember(reaction.id) { Animatable(0f) }
      LaunchedEffect(reaction.id) {
        progress.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 2200, easing = LinearEasing),
        )
      }
      val yOffset = boxHeight * (0.85f - 0.78f * progress.value)
      val xOffset = boxWidth * reaction.horizontalFraction
      val alpha = if (progress.value > 0.7f) (1f - progress.value) / 0.3f else 1f

      Text(
        text = reaction.emoji,
        fontSize = 28.sp,
        modifier = Modifier
          .offset(x = xOffset, y = yOffset)
          .alpha(alpha.coerceIn(0f, 1f)),
      )
    }
  }
}

@Composable
private fun EmojiReactionStrip(onSelectEmoji: (String) -> Unit) {
  val emojis = listOf("🔥", "💖", "👏", "😂", "😍", "🎙️", "🎉", "🚀")
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 14.dp, vertical = 4.dp)
      .clip(RoundedCornerShape(18.dp))
      .background(DeepSpaceSurface.copy(alpha = 0.92f))
      .border(1.dp, GlassBorder.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
      .padding(horizontal = 8.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.SpaceEvenly,
  ) {
    emojis.forEach { emoji ->
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(CircleShape)
          .clickable { onSelectEmoji(emoji) }
          .testTag("reaction_emoji_$emoji"),
        contentAlignment = Alignment.Center,
      ) {
        Text(text = emoji, fontSize = 20.sp)
      }
    }
  }
}

@Composable
private fun RoomBottomControlBar(
  chatDraft: String,
  onChatDraftChange: (String) -> Unit,
  onSendChat: () -> Unit,
  isUserSeated: Boolean,
  isMicMuted: Boolean,
  onToggleMic: () -> Unit,
  onToggleEmojiPicker: () -> Unit,
  onOpenGiftDrawer: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Chat Input Field
    Row(
      modifier = Modifier
        .weight(1f)
        .height(46.dp)
        .clip(RoundedCornerShape(50))
        .background(Color.White.copy(alpha = 0.12f))
        .border(1.dp, GlassBorder.copy(alpha = 0.3f), RoundedCornerShape(50))
        .padding(start = 14.dp, end = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.weight(1f)) {
        if (chatDraft.isEmpty()) {
          Text(
            text = "Say something nice...",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }
        BasicTextField(
          value = chatDraft,
          onValueChange = onChatDraftChange,
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
          cursorBrush = SolidColor(CyberCyan),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
          keyboardActions = KeyboardActions(onSend = { onSendChat() }),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("room_chat_input"),
        )
      }
      IconButton(
        onClick = onSendChat,
        modifier = Modifier
          .size(40.dp)
          .testTag("room_send_chat_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Send,
          contentDescription = "Send chat message",
          tint = if (chatDraft.isNotBlank()) CyberCyan else TextMuted,
          modifier = Modifier.size(19.dp),
        )
      }
    }

    // Mic Toggle
    IconButton(
      onClick = onToggleMic,
      modifier = Modifier
        .size(48.dp)
        .testTag("room_mic_toggle_button"),
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(CircleShape)
          .background(
            when {
              !isUserSeated -> Color.White.copy(alpha = 0.12f)
              isMicMuted -> LiveCrimson.copy(alpha = 0.25f)
              else -> EmeraldLive.copy(alpha = 0.28f)
            }
          )
          .border(
            1.dp,
            when {
              !isUserSeated -> GlassBorder.copy(alpha = 0.3f)
              isMicMuted -> LiveCrimson
              else -> EmeraldLive
            },
            CircleShape,
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (!isUserSeated || isMicMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
          contentDescription = "Toggle microphone",
          tint = when {
            !isUserSeated -> TextSecondary
            isMicMuted -> LiveCrimson
            else -> EmeraldLive
          },
          modifier = Modifier.size(20.dp),
        )
      }
    }

    // Emoji Reaction Picker Toggle
    IconButton(
      onClick = onToggleEmojiPicker,
      modifier = Modifier
        .size(48.dp)
        .testTag("room_emoji_picker_button"),
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(CircleShape)
          .background(Color.White.copy(alpha = 0.12f))
          .border(1.dp, GlassBorder.copy(alpha = 0.3f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.EmojiEmotions,
          contentDescription = "Reactions",
          tint = GoldCoin,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    // Virtual Gift Box
    IconButton(
      onClick = onOpenGiftDrawer,
      modifier = Modifier
        .size(48.dp)
        .testTag("room_gift_box_button"),
    ) {
      Box(
        modifier = Modifier
          .size(42.dp)
          .clip(CircleShape)
          .background(NeonPrimaryGradient),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.CardGiftcard,
          contentDescription = "Open gift drawer",
          tint = Color.White,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun HostSeatControlDialog(
  seat: SpeakerSeat,
  onToggleLock: () -> Unit,
  onToggleRemoteMute: () -> Unit,
  onSendGift: () -> Unit,
  onMessageFriend: (() -> Unit)? = null,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DeepSpaceSurface,
    titleContentColor = TextPrimary,
    textContentColor = TextSecondary,
    title = {
      Text(
        text = seat.occupant?.name ?: "Seat ${seat.seatNumber}",
        style = MaterialTheme.typography.titleLarge,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (seat.isOccupied) "Manage speaker seat #${seat.seatNumber}" else "Manage empty seat #${seat.seatNumber}",
          style = MaterialTheme.typography.bodyMedium,
        )
        if (seat.isOccupied) {
          Button(
            onClick = onToggleRemoteMute,
            colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(
              imageVector = if (seat.isMuted) Icons.Filled.Mic else Icons.Filled.MicOff,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (seat.isMuted) "Unmute Speaker" else "Mute Speaker")
          }
          Button(
            onClick = onSendGift,
            colors = ButtonDefaults.buttonColors(containerColor = ElectricPink),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Filled.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Send Gift")
          }
          if (onMessageFriend != null) {
            Button(
              onClick = onMessageFriend,
              colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Filled.Chat, contentDescription = null, tint = VoidObsidian, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Message Friend", color = VoidObsidian, fontWeight = FontWeight.Bold)
            }
          }
        }
        OutlinedButton(
          onClick = onToggleLock,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(
            imageVector = if (seat.isLocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
            contentDescription = null,
            tint = GoldCoin,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (seat.isLocked) "Unlock Seat" else "Lock Seat",
            color = GoldCoin,
          )
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Done", color = CyberCyan)
      }
    },
  )
}
