package com.example

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.engine.FirestoreVoiceRoomRepository
import com.example.data.engine.UserAccountLoadState
import com.example.data.engine.WebRtcVoiceAudioEngine
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOut
import com.example.data.model.VoiceRoom
import com.example.security.AppLockConfig
import com.example.security.AppLockManager
import com.example.ui.components.FloatingMiniPlayer
import com.example.ui.components.GlassSurfaceBox
import com.example.ui.screens.AdminCoinDeskSheet
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.AppLockSettingsSheet
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BuyCoinsSheet
import com.example.ui.screens.CreateRoomSheet
import com.example.ui.screens.ExploreLeaderboardScreen
import com.example.ui.screens.FriendsChatScreen
import com.example.ui.screens.GamesArcadeDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LiveRoomScreen
import com.example.ui.screens.OnboardingProfileScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.state.MainNavTab
import com.example.ui.state.OyeVibeViewModel
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.OyeVibeTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : FragmentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      OyeVibeTheme {
        OyeVibeRoot()
      }
    }
  }
}

@Composable
fun OyeVibeRoot() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val firebaseUser by Firebase.auth.authStateFlow()
    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

  val user = firebaseUser
  if (user == null) {
    AuthScreen(
      onAuthSuccess = { /* AuthStateListener updates firebaseUser automatically */ },
    )
    return
  }

  key(user.uid) {
    val viewModel: OyeVibeViewModel = viewModel(
      key = user.uid,
      factory = viewModelFactory {
        initializer {
          val app = checkNotNull(this[APPLICATION_KEY])
          val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
          OyeVibeViewModel(
            repository = FirestoreVoiceRoomRepository(db),
            currentUserId = user.uid,
            audioEngine = WebRtcVoiceAudioEngine(
              context = app.applicationContext,
              db = db,
              currentUserId = user.uid,
            ),
          )
        }
      },
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val appLockManager = remember(context) { AppLockManager(context) }
    var appLockConfig by remember(user.uid) { mutableStateOf(appLockManager.getConfig(user.uid)) }
    var isAppUnlocked by remember(user.uid) { mutableStateOf(!appLockConfig.isEnabled) }
    var showAppLockSettingsSheet by remember(user.uid) { mutableStateOf(false) }

    val performSignOut: () -> Unit = {
      signOut(
        credentialManager = credentialManager,
        scope = scope,
      )
    }

    if (!isAppUnlocked && appLockConfig.isEnabled) {
      AppLockScreen(
        userId = user.uid,
        userEmail = user.email,
        userDisplayName = user.displayName,
        appLockManager = appLockManager,
        onUnlocked = {
          appLockConfig = appLockManager.getConfig(user.uid)
          isAppUnlocked = true
        },
        onSignOut = performSignOut,
      )
    } else {
      when (val accState = state.accountState) {
        UserAccountLoadState.Loading -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(
                Brush.verticalGradient(
                  colors = listOf(Color(0xFF130D2B), VoidObsidian, Color(0xFF0B0819))
                )
              ),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              CircularProgressIndicator(color = CyberCyan)
              Text(
                text = "Syncing your OyeVibe account...",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
              )
            }
          }
        }

        UserAccountLoadState.NeedsOnboarding -> {
          OnboardingProfileScreen(
            suggestedName = user.displayName ?: "",
            isSubmitting = state.isCreatingAccount,
            errorMessage = state.onboardingError,
            onCreateAccount = viewModel::createNewUserAccount,
            onSignOut = performSignOut,
          )
        }

        is UserAccountLoadState.Error -> {
          Box(
            modifier = Modifier
              .fillMaxSize()
              .background(VoidObsidian)
              .padding(24.dp),
            contentAlignment = Alignment.Center,
          ) {
            GlassSurfaceBox(modifier = Modifier.widthIn(max = 420.dp)) {
              Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Text(
                  text = "Could not load account",
                  style = MaterialTheme.typography.titleLarge,
                  color = TextPrimary,
                )
                Text(
                  text = accState.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = TextSecondary,
                  textAlign = TextAlign.Center,
                )
                Button(
                  onClick = performSignOut,
                  colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                ) {
                  Text("Switch Account", color = Color.White)
                }
              }
            }
          }
        }

        is UserAccountLoadState.Ready -> {
          OyeVibeAppContent(
            viewModel = viewModel,
            appLockConfig = appLockConfig,
            onOpenAppLockSettings = { showAppLockSettingsSheet = true },
            onLockAppNow = {
              appLockConfig = appLockManager.getConfig(user.uid)
              if (appLockConfig.isEnabled) {
                isAppUnlocked = false
              }
            },
            onSignOut = performSignOut,
          )
        }
      }

      if (showAppLockSettingsSheet) {
        AppLockSettingsSheet(
          userId = user.uid,
          userEmail = user.email,
          appLockManager = appLockManager,
          onLockUpdated = {
            appLockConfig = appLockManager.getConfig(user.uid)
          },
          onLockNow = {
            appLockConfig = appLockManager.getConfig(user.uid)
            if (appLockConfig.isEnabled) {
              isAppUnlocked = false
            }
          },
          onShowToast = viewModel::showToast,
          onDismiss = { showAppLockSettingsSheet = false },
        )
      }
    }
  }
}

@Composable
fun OyeVibeAppContent(
  viewModel: OyeVibeViewModel,
  appLockConfig: AppLockConfig,
  onOpenAppLockSettings: () -> Unit,
  onLockAppNow: () -> Unit,
  onSignOut: () -> Unit,
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(state.toastMessage) {
    val msg = state.toastMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearToast()
    }
  }

  val activeRoom = state.activeRoom
  val showFullScreenRoom = activeRoom != null && !state.isRoomMinimized

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(
            Color(0xFF130D2B),
            VoidObsidian,
            Color(0xFF0B0819),
          )
        )
      ),
  ) {
    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = {
        SnackbarHost(hostState = snackbarHostState)
      },
      bottomBar = {
        Box(
          modifier = Modifier.fillMaxWidth(),
          contentAlignment = Alignment.BottomCenter,
        ) {
          Column(
            modifier = Modifier
              .widthIn(max = 720.dp)
              .fillMaxWidth(),
          ) {
            AnimatedVisibility(
              visible = activeRoom != null && state.isRoomMinimized,
              enter = fadeIn() + slideInVertically { it },
              exit = fadeOut() + slideOutVertically { it },
            ) {
              if (activeRoom != null) {
                FloatingMiniPlayer(
                  room = activeRoom,
                  isMicMuted = state.localMicMuted,
                  isSeated = state.currentUserSeatNumber != null,
                  onExpand = viewModel::expandActiveRoom,
                  onToggleMic = viewModel::toggleLocalMic,
                  onLeave = viewModel::leaveActiveRoom,
                )
              }
            }

            OyeVibeBottomNavBar(
              selectedTab = state.selectedTab,
              onSelectTab = viewModel::selectTab,
              onCreateRoomClick = viewModel::openCreateRoomModal,
            )
          }
        }
      },
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .statusBarsPadding()
          .padding(bottom = innerPadding.calculateBottomPadding())
          .consumeWindowInsets(innerPadding),
        contentAlignment = Alignment.TopCenter,
      ) {
        AnimatedContent(
          targetState = state.selectedTab,
          label = "main_tab_transition",
          modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        ) { tab ->
          when (tab) {
            MainNavTab.HOME -> HomeScreen(
              state = state,
              onSelectCategory = viewModel::selectCategory,
              onSearchQueryChange = viewModel::updateSearchQuery,
              onJoinRoom = viewModel::requestJoinRoom,
              onOpenWallet = viewModel::openBuyCoinsSheet,
              onOpenCreateRoom = viewModel::openCreateRoomModal,
              onOpenGamesHub = { viewModel.openGamesHub() },
              onOpenFriendsChat = { viewModel.selectTab(MainNavTab.CHAT) },
            )
            MainNavTab.EXPLORE -> ExploreLeaderboardScreen(
              state = state,
              onSelectTab = viewModel::selectLeaderboardTab,
              onSelectPeriod = viewModel::selectLeaderboardPeriod,
              onToggleFollow = viewModel::toggleFollowUser,
              onChatWithUser = viewModel::openDirectChat,
              onJoinRoom = viewModel::requestJoinRoom,
            )
            MainNavTab.CHAT -> FriendsChatScreen(
              state = state,
              onOpenChat = viewModel::openDirectChat,
              onCloseChat = viewModel::closeDirectChat,
              onSendMessage = viewModel::sendDirectMessage,
            )
            MainNavTab.PROFILE -> ProfileScreen(
              state = state,
              appLockConfig = appLockConfig,
              onUpdateProfile = viewModel::updateProfile,
              onOpenBuyCoins = { viewModel.openBuyCoinsSheet() },
              onOpenWithdraw = viewModel::openWithdrawSheet,
              onOpenAdminDesk = viewModel::openAdminDeskSheet,
              onOpenAppLockSettings = onOpenAppLockSettings,
              onLockAppNow = onLockAppNow,
              onOpenCreateRoom = viewModel::openCreateRoomModal,
              onShowToast = viewModel::showToast,
              onSignOut = onSignOut,
            )
          }
        }
      }
    }

    // Full-Screen Live Voice Room Overlay
    AnimatedVisibility(
      visible = showFullScreenRoom,
      enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
      exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
    ) {
      if (activeRoom != null) {
        LiveRoomScreen(
          room = activeRoom,
          state = state,
          onMinimize = viewModel::minimizeActiveRoom,
          onExit = viewModel::leaveActiveRoom,
          onToggleMic = viewModel::toggleLocalMic,
          onSeatClick = viewModel::joinOrMoveToSeat,
          onStepDownToAudience = viewModel::stepDownToAudience,
          onToggleSeatLock = viewModel::toggleSeatLock,
          onToggleRemoteMute = viewModel::toggleSeatRemoteMute,
          onSendMessage = viewModel::sendChatMessage,
          onSendReaction = viewModel::sendReaction,
          onOpenGiftDrawer = viewModel::openGiftDrawer,
          onCloseGiftDrawer = viewModel::closeGiftDrawer,
          onSelectGiftTarget = viewModel::selectGiftTarget,
          onSendGift = viewModel::sendGift,
          onOpenBuyCoins = viewModel::openBuyCoinsSheet,
          onDismissCelebration = viewModel::dismissCelebration,
          onOpenWatchParty = viewModel::openWatchPartySheet,
          onCloseWatchPartySheet = viewModel::closeWatchPartySheet,
          onStartWatchParty = viewModel::startWatchParty,
          onStopWatchParty = viewModel::stopWatchParty,
          onOpenGamesHub = { viewModel.openGamesHub() },
          onOpenDirectChat = viewModel::openDirectChat,
          onMicPermissionResult = { granted, unmuteIfSeated ->
            viewModel.onMicPermissionResult(granted, unmuteIfSeated)
          },
          onToggleSpeakerphone = viewModel::toggleSpeakerphone,
        )
      }
    }

    // Create Room Modal
    if (state.showCreateRoomModal) {
      CreateRoomSheet(
        onCreateRoom = viewModel::createRoom,
        onDismiss = viewModel::closeCreateRoomModal,
      )
    }

    // Password Prompt Dialog for Private Rooms
    val lockedRoom = state.passwordPromptRoom
    if (lockedRoom != null) {
      RoomPasswordDialog(
        room = lockedRoom,
        error = state.passwordError,
        onSubmit = viewModel::submitRoomPassword,
        onDismiss = viewModel::dismissPasswordPrompt,
      )
    }

    // Buy Coins & Withdraw Cash via JazzCash / EasyPaisa
    if (state.showBuyCoinsSheet) {
      BuyCoinsSheet(
        state = state,
        onSelectWalletTab = viewModel::selectWalletSheetTab,
        onSubmitDeposit = viewModel::submitDepositRequest,
        onSubmitWithdraw = viewModel::submitWithdrawRequest,
        onDismiss = viewModel::closeBuyCoinsSheet,
      )
    }

    // Owner Admin Coin Desk
    if (state.isAdmin && state.showAdminDeskSheet) {
      AdminCoinDeskSheet(
        state = state,
        onSaveDepositConfig = viewModel::saveDepositConfig,
        onReviewDeposit = viewModel::reviewDepositRequest,
        onReviewWithdraw = viewModel::reviewWithdrawRequest,
        onDismiss = viewModel::closeAdminDeskSheet,
      )
    }

    // 6 Mini-Games Arcade (Greedy Lion, Teen Patti, Teen Patti Pro, Fishing Hunt, Rocket, Chicken Run)
    if (state.showGamesHub) {
      GamesArcadeDialog(
        activeGame = state.activeMiniGame,
        gameChips = state.gameChips,
        coinsBalance = state.currentUser.coinsBalance,
        onSelectGame = viewModel::selectMiniGame,
        onDeltaChips = viewModel::adjustGameChips,
        onRefillFreeChips = viewModel::refillFreeGameChips,
        onBuyChipsWithCoins = { viewModel.buyGameChipsWithCoins() },
        onMessage = viewModel::showToast,
        onDismiss = viewModel::closeGamesHub,
      )
    }
  }
}

@Composable
private fun OyeVibeBottomNavBar(
  selectedTab: MainNavTab,
  onSelectTab: (MainNavTab) -> Unit,
  onCreateRoomClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
      .background(
        Brush.verticalGradient(
          colors = listOf(
            VoidObsidian.copy(alpha = 0.85f),
            DeepSpaceSurface.copy(alpha = 0.98f),
          )
        )
      )
      .border(
        width = 0.8.dp,
        color = GlassBorder.copy(alpha = 0.22f),
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
      )
      .navigationBarsPadding()
      .padding(horizontal = 12.dp, vertical = 8.dp),
    horizontalArrangement = Arrangement.SpaceAround,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    BottomNavTabItem(
      label = "Rooms",
      selected = selectedTab == MainNavTab.HOME,
      selectedIcon = Icons.Filled.Home,
      unselectedIcon = Icons.Outlined.Home,
      testTag = "nav_home",
      onClick = { onSelectTab(MainNavTab.HOME) },
    )

    BottomNavTabItem(
      label = "Explore",
      selected = selectedTab == MainNavTab.EXPLORE,
      selectedIcon = Icons.Filled.Explore,
      unselectedIcon = Icons.Outlined.Explore,
      testTag = "nav_explore",
      onClick = { onSelectTab(MainNavTab.EXPLORE) },
    )

    // Create Room (+) Glowing Pill Button
    Box(
      modifier = Modifier
        .height(48.dp)
        .clip(RoundedCornerShape(50))
        .background(
          Brush.horizontalGradient(listOf(NeonPurple, ElectricPink, CyberCyan))
        )
        .clickable(onClick = onCreateRoomClick)
        .padding(horizontal = 14.dp)
        .testTag("nav_create_room"),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Add,
          contentDescription = "Create Room",
          tint = Color.White,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = "Go Live",
          style = MaterialTheme.typography.labelMedium,
          color = Color.White,
          fontWeight = FontWeight.Bold,
        )
      }
    }

    BottomNavTabItem(
      label = "Friends",
      selected = selectedTab == MainNavTab.CHAT,
      selectedIcon = Icons.Filled.Chat,
      unselectedIcon = Icons.Outlined.Chat,
      testTag = "nav_chat",
      onClick = { onSelectTab(MainNavTab.CHAT) },
    )

    BottomNavTabItem(
      label = "Profile",
      selected = selectedTab == MainNavTab.PROFILE,
      selectedIcon = Icons.Filled.Person,
      unselectedIcon = Icons.Outlined.Person,
      testTag = "nav_profile",
      onClick = { onSelectTab(MainNavTab.PROFILE) },
    )
  }
}

@Composable
private fun BottomNavTabItem(
  label: String,
  selected: Boolean,
  selectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
  unselectedIcon: androidx.compose.ui.graphics.vector.ImageVector,
  testTag: String,
  onClick: () -> Unit,
) {
  Column(
    modifier = Modifier
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 6.dp)
      .testTag(testTag),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Icon(
      imageVector = if (selected) selectedIcon else unselectedIcon,
      contentDescription = label,
      tint = if (selected) CyberCyan else TextMuted,
      modifier = Modifier.size(23.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = if (selected) TextPrimary else TextMuted,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
    )
  }
}

@Composable
private fun RoomPasswordDialog(
  room: VoiceRoom,
  error: String?,
  onSubmit: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var pin by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DeepSpaceSurface,
    titleContentColor = TextPrimary,
    title = {
      Text("Private Voice Room", style = MaterialTheme.typography.titleLarge)
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Enter passcode to join \"${room.title}\"",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
        )
        OutlinedTextField(
          value = pin,
          onValueChange = { pin = it },
          label = { Text("Room Passcode") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GoldCoin,
            unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("room_password_input"),
        )
        if (error != null) {
          Text(
            text = error,
            style = MaterialTheme.typography.bodySmall,
            color = LiveCrimson,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSubmit(pin) },
        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
        modifier = Modifier.testTag("room_password_submit"),
      ) {
        Text("Unlock & Join", color = Color.White)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = TextSecondary)
      }
    },
  )
}
