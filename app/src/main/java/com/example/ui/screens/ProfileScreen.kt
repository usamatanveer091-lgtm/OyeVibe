package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DepositStatus
import com.example.data.model.UserProfile
import com.example.data.model.WithdrawStatus
import com.example.security.AppLockConfig
import com.example.ui.components.GlassSurfaceBox
import com.example.ui.components.LevelBadge
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.formatCompactCount
import com.example.ui.state.OyeVibeUiState
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.DiamondBlue
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.GoldGradient
import com.example.ui.theme.NeonPrimaryGradient
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
  state: OyeVibeUiState,
  appLockConfig: AppLockConfig,
  onUpdateProfile: (name: String, bio: String, avatarEmoji: String) -> Unit,
  onOpenBuyCoins: () -> Unit,
  onOpenWithdraw: () -> Unit,
  onOpenAdminDesk: () -> Unit,
  onOpenAppLockSettings: () -> Unit,
  onLockAppNow: () -> Unit,
  onOpenCreateRoom: () -> Unit,
  onShowToast: (String) -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val user = state.currentUser
  var showEditDialog by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "My Profile",
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(ElevatedCardSurface)
              .border(1.dp, GlassBorder.copy(alpha = 0.4f), RoundedCornerShape(50))
              .clickable { showEditDialog = true }
              .padding(horizontal = 12.dp, vertical = 8.dp)
              .testTag("edit_profile_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = "Edit Profile",
              tint = CyberCyan,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Edit",
              style = MaterialTheme.typography.labelLarge,
              color = TextPrimary,
            )
          }
          Row(
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(ElevatedCardSurface)
              .border(1.dp, GlassBorder.copy(alpha = 0.4f), RoundedCornerShape(50))
              .clickable(onClick = onSignOut)
              .padding(horizontal = 12.dp, vertical = 8.dp)
              .testTag("sign_out_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Logout,
              contentDescription = "Sign Out",
              tint = ElectricPink,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "Sign Out",
              style = MaterialTheme.typography.labelLarge,
              color = TextPrimary,
            )
          }
        }
      }
    }

    // Profile Hero Card
    item {
      GlassSurfaceBox(
        modifier = Modifier.fillMaxWidth(),
        borderBrush = Brush.linearGradient(listOf(NeonPurple, ElectricPink, CyberCyan)),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          UserAvatarCircle(
            user = user,
            size = 88.dp,
            emojiSize = 40.sp,
            isSpeaking = true,
            ringColor = CyberCyan,
            showVerifiedBadge = true,
          )

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = user.name,
              style = MaterialTheme.typography.headlineSmall,
              color = TextPrimary,
            )
            LevelBadge(level = user.level)
          }

          Text(
            text = user.handle,
            style = MaterialTheme.typography.labelMedium,
            color = CyberCyan,
          )

          Text(
            text = user.bio,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(4.dp))

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
          ) {
            ProfileStatColumn(label = "Followers", value = formatCompactCount(user.followersCount))
            ProfileStatColumn(label = "Following", value = formatCompactCount(user.followingCount))
            ProfileStatColumn(label = "Stage Level", value = "VIP ${user.level}")
          }
        }
      }
    }

    // Wallet Card (Coins & Diamonds)
    item {
      GlassSurfaceBox(
        modifier = Modifier.fillMaxWidth(),
        borderBrush = Brush.horizontalGradient(listOf(GoldCoin.copy(alpha = 0.7f), DiamondBlue.copy(alpha = 0.7f))),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = "Virtual Wallet",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Text(
              text = "Cloud Wallet • Firebase",
              style = MaterialTheme.typography.labelSmall,
              color = CyberCyan,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            WalletBalanceTile(
              emoji = "🪙",
              label = "Coins Balance",
              amount = user.coinsBalance,
              accent = GoldCoin,
              modifier = Modifier.weight(1f),
            )
            WalletBalanceTile(
              emoji = "💎",
              label = "Diamonds Earned",
              amount = user.diamondsBalance,
              accent = DiamondBlue,
              modifier = Modifier.weight(1f),
            )
          }

          val myPendingDeposits = state.myDepositRequests.count { it.status == DepositStatus.PENDING }
          val myPendingWithdraws = state.myWithdrawRequests.count { it.status == WithdrawStatus.PENDING }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(GoldGradient)
                .clickable(onClick = onOpenBuyCoins)
                .testTag("buy_coins_button"),
              contentAlignment = Alignment.Center,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.AccountBalanceWallet,
                  contentDescription = null,
                  tint = Color.Black,
                  modifier = Modifier.size(17.dp),
                )
                Text(
                  text = if (myPendingDeposits > 0) "Deposit ($myPendingDeposits)" else "Deposit (Buy)",
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.Black,
                  fontWeight = FontWeight.Bold,
                )
              }
            }

            Box(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.horizontalGradient(listOf(EmeraldLive, CyberCyan)))
                .clickable(onClick = onOpenWithdraw)
                .testTag("withdraw_cash_button"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (myPendingWithdraws > 0) "💸 Withdraw ($myPendingWithdraws)" else "💸 Withdraw Cash",
                style = MaterialTheme.typography.labelLarge,
                color = Color.Black,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          Text(
            text = "JazzCash & EasyPaisa supported for both Deposit & Withdraw",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }
      }
    }

    if (state.isAdmin) {
      val adminPending = state.adminDepositRequests.count { it.status == DepositStatus.PENDING } +
        state.adminWithdrawRequests.count { it.status == WithdrawStatus.PENDING }
      item {
        GlassSurfaceBox(
          modifier = Modifier.fillMaxWidth(),
          borderBrush = Brush.horizontalGradient(listOf(GoldCoin, EmeraldLive)),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.AdminPanelSettings,
                  contentDescription = null,
                  tint = GoldCoin,
                  modifier = Modifier.size(22.dp),
                )
                Column {
                  Text(
                    text = "Owner Coin Desk",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "Manage JazzCash/EasyPaisa deposits & withdraw payouts",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                  )
                }
              }
              if (adminPending > 0) {
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(AmberWarm.copy(alpha = 0.2f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                  Text(
                    text = "$adminPending New",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberWarm,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            Box(
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(NeonPrimaryGradient)
                .clickable(onClick = onOpenAdminDesk)
                .testTag("open_admin_desk_button"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Open Admin Coin Desk",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    }

    // Security & App Lock (Password + Fingerprint + Forgot/Recover)
    item {
      GlassSurfaceBox(
        modifier = Modifier.fillMaxWidth(),
        borderBrush = Brush.horizontalGradient(
          listOf(
            if (appLockConfig.isEnabled) EmeraldLive.copy(alpha = 0.7f) else NeonPurple.copy(alpha = 0.6f),
            CyberCyan.copy(alpha = 0.5f),
          )
        ),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = if (appLockConfig.fingerprintEnabled) Icons.Filled.Fingerprint else Icons.Filled.Lock,
                contentDescription = "App Security & Lock",
                tint = if (appLockConfig.isEnabled) EmeraldLive else CyberCyan,
                modifier = Modifier.size(24.dp),
              )
              Column {
                Text(
                  text = "App Password & Fingerprint",
                  style = MaterialTheme.typography.titleMedium,
                  color = TextPrimary,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = when {
                    appLockConfig.isEnabled && appLockConfig.fingerprintEnabled ->
                      "Password + Fingerprint Lock ON • Recovery Ready"
                    appLockConfig.isEnabled ->
                      "Password Lock ON • Tap to enable Fingerprint"
                    else ->
                      "Set Password, Fingerprint & Forgot Recovery"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = if (appLockConfig.isEnabled) EmeraldLive else TextSecondary,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(CyberCyan.copy(alpha = 0.16f))
                .border(1.dp, CyberCyan.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenAppLockSettings)
                .testTag("profile_app_lock_settings_button"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (appLockConfig.isEnabled) "Manage Lock & Password" else "Set Password / Fingerprint",
                style = MaterialTheme.typography.labelLarge,
                color = CyberCyan,
                fontWeight = FontWeight.Bold,
              )
            }

            if (appLockConfig.isEnabled) {
              Box(
                modifier = Modifier
                  .height(48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(NeonPurple.copy(alpha = 0.25f))
                  .border(1.dp, NeonPurple.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                  .clickable(onClick = onLockAppNow)
                  .padding(horizontal = 14.dp)
                  .testTag("profile_lock_now_button"),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "🔒 Lock",
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }

    // Badges & Host Perks
    item {
      GlassSurfaceBox(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text = "Achievements & Perks",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            BadgeChip(emoji = "🎙️", title = "Rising Host", modifier = Modifier.weight(1f))
            BadgeChip(emoji = "👑", title = "Top Supporter", modifier = Modifier.weight(1f))
            BadgeChip(emoji = "🔥", title = "7-Day Streak", modifier = Modifier.weight(1f))
          }
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(46.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(CyberCyan.copy(alpha = 0.16f))
              .border(1.dp, CyberCyan.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
              .clickable(onClick = onOpenCreateRoom)
              .testTag("profile_host_room_button"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "+ Start Hosting Your Own Room",
              style = MaterialTheme.typography.labelLarge,
              color = CyberCyan,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    // WhatsApp Customer Support Card
    item {
      val supportPhone = state.depositConfig.whatsappSupportNumber
      GlassSurfaceBox(
        modifier = Modifier.fillMaxWidth(),
        borderBrush = Brush.horizontalGradient(listOf(EmeraldLive.copy(alpha = 0.7f), CyberCyan.copy(alpha = 0.5f))),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.SupportAgent,
              contentDescription = "WhatsApp Customer Support",
              tint = EmeraldLive,
              modifier = Modifier.size(24.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Customer Support",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = if (supportPhone.isNotBlank()) {
                  "24/7 WhatsApp help for Coins, Diamonds & Rooms"
                } else {
                  "Owner can set WhatsApp number inside Admin Coin Desk"
                },
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
              )
            }
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(EmeraldLive)
              .clickable {
                if (supportPhone.isBlank()) {
                  onShowToast("WhatsApp support number is not configured yet.")
                } else {
                  val msg = "Assalam-o-Alaikum OyeVibe Support! My account is ${user.name} (${user.handle}). I need help."
                  openWhatsAppSupport(
                    context = context,
                    rawPhone = supportPhone,
                    message = msg,
                    onUnavailable = onShowToast,
                  )
                }
              }
              .testTag("profile_whatsapp_support_button"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "💬 Chat on WhatsApp Support",
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }

  if (showEditDialog) {
    EditProfileDialog(
      user = user,
      onSave = { name, bio, emoji ->
        onUpdateProfile(name, bio, emoji)
        showEditDialog = false
      },
      onDismiss = { showEditDialog = false },
    )
  }
}

@Composable
private fun ProfileStatColumn(label: String, value: String) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge,
      color = TextPrimary,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = TextSecondary,
    )
  }
}

@Composable
private fun WalletBalanceTile(
  emoji: String,
  label: String,
  amount: Int,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .background(ElevatedCardSurface)
      .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
      .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(text = emoji, fontSize = 18.sp)
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
    }
    Text(
      text = formatCompactCount(amount),
      style = MaterialTheme.typography.headlineSmall,
      color = accent,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun BadgeChip(
  emoji: String,
  title: String,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(14.dp))
      .background(ElevatedCardSurface)
      .border(1.dp, GlassBorder.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
      .padding(vertical = 12.dp, horizontal = 6.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Text(text = emoji, fontSize = 24.sp)
    Text(
      text = title,
      style = MaterialTheme.typography.labelSmall,
      color = TextPrimary,
      textAlign = TextAlign.Center,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditProfileDialog(
  user: UserProfile,
  onSave: (String, String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf(user.name) }
  var bio by remember { mutableStateOf(user.bio) }
  var selectedEmoji by remember { mutableStateOf(user.avatarEmoji) }
  val emojiChoices = listOf("😎", "🎙️", "🎧", "🔥", "🦋", "🌙", "⚡", "👑", "🚀", "💎")

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DeepSpaceSurface,
    titleContentColor = TextPrimary,
    title = {
      Text("Edit Profile", style = MaterialTheme.typography.titleLarge)
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Choose Avatar", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          emojiChoices.forEach { emoji ->
            val selected = emoji == selectedEmoji
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (selected) NeonPurple.copy(alpha = 0.35f) else ElevatedCardSurface)
                .border(1.2.dp, if (selected) CyberCyan else Color.Transparent, CircleShape)
                .clickable { selectedEmoji = emoji },
              contentAlignment = Alignment.Center,
            ) {
              Text(text = emoji, fontSize = 20.sp)
            }
          }
        }
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Display Name") },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyberCyan,
            unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_profile_name_input"),
        )
        OutlinedTextField(
          value = bio,
          onValueChange = { bio = it },
          label = { Text("Bio") },
          maxLines = 3,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyberCyan,
            unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_profile_bio_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, bio, selectedEmoji) },
        colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
        modifier = Modifier.testTag("save_profile_button"),
      ) {
        Text("Save", color = Color.White)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = TextSecondary)
      }
    },
  )
}
