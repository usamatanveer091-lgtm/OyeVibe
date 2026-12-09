package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.security.AppLockConfig
import com.example.security.AppLockManager
import com.example.security.BiometricAvailability
import com.example.ui.components.GlassSurfaceBox
import com.example.ui.theme.AmberWarm
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.ElevatedCardSurface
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
import kotlinx.coroutines.launch

@Composable
fun AppLockScreen(
  userId: String,
  userEmail: String?,
  userDisplayName: String?,
  appLockManager: AppLockManager,
  onUnlocked: () -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val activity = context as? FragmentActivity
  var config by remember(userId) { mutableStateOf(appLockManager.getConfig(userId)) }
  val biometricStatus = remember(context) { appLockManager.canUseBiometric(context) }

  var password by remember { mutableStateOf("") }
  var showPassword by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }
  var showForgotDialog by remember { mutableStateOf(false) }
  var autoPromptedFingerprint by remember(userId) { mutableStateOf(false) }

  fun triggerFingerprint() {
    if (activity == null) {
      errorText = "Fingerprint prompt requires an active window."
      return
    }
    if (biometricStatus != BiometricAvailability.READY) {
      errorText = when (biometricStatus) {
        BiometricAvailability.NOT_ENROLLED -> "No fingerprint enrolled in phone settings yet."
        else -> "Fingerprint hardware is unavailable on this device."
      }
      return
    }
    errorText = null
    appLockManager.launchBiometricPrompt(
      activity = activity,
      title = "Unlock OyeVibe",
      subtitle = "Use your fingerprint to open OyeVibe",
      negativeButtonText = "Use App Password",
      onSuccess = onUnlocked,
      onError = { msg -> errorText = msg },
    )
  }

  LaunchedEffect(userId, config.fingerprintEnabled, biometricStatus) {
    if (!autoPromptedFingerprint &&
      config.fingerprintEnabled &&
      biometricStatus == BiometricAvailability.READY &&
      activity != null
    ) {
      autoPromptedFingerprint = true
      triggerFingerprint()
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xFF1B103F), VoidObsidian, Color(0xFF0A0716))
        )
      )
      .statusBarsPadding()
      .navigationBarsPadding()
      .padding(24.dp),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 460.dp)
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .imePadding(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      Box(
        modifier = Modifier
          .size(88.dp)
          .clip(CircleShape)
          .background(Brush.linearGradient(listOf(NeonPurple, ElectricPink, CyberCyan)))
          .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.Lock,
          contentDescription = "App Locked",
          tint = Color.White,
          modifier = Modifier.size(44.dp),
        )
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = "OyeVibe Locked",
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
        )
        val greetingName = userDisplayName?.takeIf { it.isNotBlank() } ?: userEmail ?: "Account"
        Text(
          text = "Enter app password or use fingerprint for $greetingName",
          style = MaterialTheme.typography.bodyMedium,
          color = TextSecondary,
          textAlign = TextAlign.Center,
        )
      }

      GlassSurfaceBox(
        modifier = Modifier.fillMaxWidth(),
        borderBrush = Brush.linearGradient(listOf(CyberCyan.copy(alpha = 0.6f), NeonPurple.copy(alpha = 0.6f))),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          OutlinedTextField(
            value = password,
            onValueChange = {
              if (it.length <= 24) {
                password = it
                errorText = null
              }
            },
            label = { Text("App Password") },
            placeholder = { Text("Enter your password") },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showPassword = !showPassword }) {
                Icon(
                  imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = if (showPassword) "Hide password" else "Show password",
                  tint = CyberCyan,
                )
              }
            },
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyberCyan,
              unfocusedBorderColor = GlassBorder.copy(alpha = 0.45f),
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
              focusedLabelColor = CyberCyan,
              unfocusedLabelColor = TextSecondary,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("app_lock_password_input"),
          )

          if (errorText != null) {
            Text(
              text = errorText ?: "",
              style = MaterialTheme.typography.bodySmall,
              color = LiveCrimson,
              fontWeight = FontWeight.SemiBold,
            )
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(NeonPrimaryGradient)
              .clickable {
                if (appLockManager.verifyPassword(userId, password)) {
                  password = ""
                  errorText = null
                  onUnlocked()
                } else {
                  errorText = "Wrong password! Try again, use Fingerprint, or tap Forgot Password."
                }
              }
              .testTag("app_lock_unlock_button"),
            contentAlignment = Alignment.Center,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.LockOpen,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = "Unlock App",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          if (config.fingerprintEnabled) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(EmeraldLive.copy(alpha = 0.16f))
                .border(1.2.dp, EmeraldLive.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                .clickable { triggerFingerprint() }
                .testTag("app_lock_fingerprint_button"),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Filled.Fingerprint,
                contentDescription = "Unlock with Fingerprint",
                tint = EmeraldLive,
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = "Unlock with Fingerprint",
                style = MaterialTheme.typography.labelLarge,
                color = EmeraldLive,
                fontWeight = FontWeight.Bold,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TextButton(
              onClick = { showForgotDialog = true },
              modifier = Modifier.testTag("app_lock_forgot_password_button"),
            ) {
              Icon(
                imageVector = Icons.Filled.Key,
                contentDescription = null,
                tint = GoldCoin,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(5.dp))
              Text(
                text = "Forgot Password?",
                color = GoldCoin,
                fontWeight = FontWeight.Bold,
              )
            }

            TextButton(
              onClick = onSignOut,
              modifier = Modifier.testTag("app_lock_sign_out_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Filled.Logout,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(text = "Sign Out", color = TextSecondary)
            }
          }
        }
      }
    }
  }

  if (showForgotDialog) {
    ForgotPasswordRecoverDialog(
      userId = userId,
      userEmail = userEmail,
      config = config,
      appLockManager = appLockManager,
      onRecovered = { updatedConfig, unlockImmediately ->
        config = updatedConfig
        showForgotDialog = false
        password = ""
        errorText = null
        if (unlockImmediately) {
          onUnlocked()
        }
      },
      onDismiss = { showForgotDialog = false },
    )
  }
}

private enum class RecoveryStep {
  CHOOSE_OR_VERIFY,
  SET_NEW_PASSWORD,
}

@Composable
fun ForgotPasswordRecoverDialog(
  userId: String,
  userEmail: String?,
  config: AppLockConfig,
  appLockManager: AppLockManager,
  onRecovered: (updatedConfig: AppLockConfig, unlockImmediately: Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  var step by remember { mutableStateOf(RecoveryStep.CHOOSE_OR_VERIFY) }
  var securityAnswer by remember { mutableStateOf("") }
  var newPassword by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var showNewPassword by remember { mutableStateOf(false) }
  var isVerifyingGoogle by remember { mutableStateOf(false) }
  var statusError by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = DeepSpaceSurface,
    titleContentColor = TextPrimary,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(Icons.Filled.Key, contentDescription = null, tint = GoldCoin)
        Text(
          text = if (step == RecoveryStep.CHOOSE_OR_VERIFY) {
            "Recover App Password"
          } else {
            "Set New Password"
          },
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        if (step == RecoveryStep.CHOOSE_OR_VERIFY) {
          Text(
            text = "Verify your identity using your Google account or your secret recovery answer to reset your forgotten password.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )

          // Option 1: Security Question (if configured)
          if (config.hasRecoveryQuestion) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ElevatedCardSurface)
                .border(1.dp, CyberCyan.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Option 1: Secret Recovery Question",
                style = MaterialTheme.typography.labelLarge,
                color = CyberCyan,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = config.securityQuestion,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
              )
              OutlinedTextField(
                value = securityAnswer,
                onValueChange = {
                  securityAnswer = it
                  statusError = null
                },
                label = { Text("Your Answer") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                  focusedBorderColor = CyberCyan,
                  unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
                  focusedTextColor = TextPrimary,
                  unfocusedTextColor = TextPrimary,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("recover_security_answer_input"),
              )
              Button(
                onClick = {
                  if (appLockManager.verifyRecoveryAnswer(userId, securityAnswer)) {
                    statusError = null
                    step = RecoveryStep.SET_NEW_PASSWORD
                  } else {
                    statusError = "Secret answer does not match. Try Google Verification below."
                  }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan),
                modifier = Modifier
                  .fillMaxWidth()
                  .height(44.dp)
                  .testTag("recover_verify_answer_button"),
              ) {
                Text("Verify Answer", color = Color.Black, fontWeight = FontWeight.Bold)
              }
            }
          }

          // Option 2: Verify with Signed-in Google Account
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(ElevatedCardSurface)
              .border(1.dp, GoldCoin.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
              .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = if (config.hasRecoveryQuestion) "Option 2: Verify with Google Account" else "Verify with Google Account",
              style = MaterialTheme.typography.labelLarge,
              color = GoldCoin,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = if (!userEmail.isNullOrBlank()) {
                "Confirm ownership of $userEmail to reset your password."
              } else {
                "Confirm your signed-in Google account to reset your password."
              },
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
            Button(
              onClick = {
                statusError = null
                isVerifyingGoogle = true
                scope.launch {
                  val res = appLockManager.verifySignedInGoogleAccount(
                    context = context,
                    expectedEmail = userEmail,
                  )
                  isVerifyingGoogle = false
                  if (res.isSuccess) {
                    step = RecoveryStep.SET_NEW_PASSWORD
                  } else {
                    statusError = res.exceptionOrNull()?.localizedMessage ?: "Google verification failed."
                  }
                }
              },
              enabled = !isVerifyingGoogle,
              colors = ButtonDefaults.buttonColors(containerColor = GoldCoin),
              modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .testTag("recover_verify_google_button"),
            ) {
              if (isVerifyingGoogle) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
              } else {
                Text("Verify Google Account", color = Color.Black, fontWeight = FontWeight.Bold)
              }
            }
          }
        } else {
          Text(
            text = "Identity verified! Create a new password or turn off App Lock.",
            style = MaterialTheme.typography.bodySmall,
            color = EmeraldLive,
            fontWeight = FontWeight.SemiBold,
          )

          OutlinedTextField(
            value = newPassword,
            onValueChange = {
              if (it.length <= 24) {
                newPassword = it
                statusError = null
              }
            },
            label = { Text("New Password (min 4 chars)") },
            singleLine = true,
            visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showNewPassword = !showNewPassword }) {
                Icon(
                  imageVector = if (showNewPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = "Toggle password visibility",
                  tint = CyberCyan,
                )
              }
            },
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyberCyan,
              unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("recover_new_password_input"),
          )

          OutlinedTextField(
            value = confirmPassword,
            onValueChange = {
              if (it.length <= 24) {
                confirmPassword = it
                statusError = null
              }
            },
            label = { Text("Confirm New Password") },
            singleLine = true,
            visualTransformation = if (showNewPassword) VisualTransformation.None else PasswordVisualTransformation(),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = CyberCyan,
              unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("recover_confirm_password_input"),
          )

          Button(
            onClick = {
              if (newPassword.length < 4) {
                statusError = "Password must be at least 4 characters."
                return@Button
              }
              if (newPassword != confirmPassword) {
                statusError = "Passwords do not match."
                return@Button
              }
              appLockManager.savePasswordAndRecovery(
                uid = userId,
                password = newPassword,
                enableFingerprint = config.fingerprintEnabled,
                securityQuestion = config.securityQuestion,
                securityAnswer = "",
              )
              onRecovered(appLockManager.getConfig(userId), true)
            },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive),
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .testTag("recover_save_new_password_button"),
          ) {
            Text("Save New Password & Unlock", color = Color.White, fontWeight = FontWeight.Bold)
          }

          OutlinedButton(
            onClick = {
              appLockManager.disableAppLock(userId)
              onRecovered(appLockManager.getConfig(userId), true)
            },
            modifier = Modifier
              .fillMaxWidth()
              .height(44.dp)
              .testTag("recover_remove_lock_button"),
          ) {
            Text("Remove App Lock Completely", color = AmberWarm)
          }
        }

        if (statusError != null) {
          Text(
            text = statusError ?: "",
            style = MaterialTheme.typography.bodySmall,
            color = LiveCrimson,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = TextSecondary)
      }
    },
  )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppLockSettingsSheet(
  userId: String,
  userEmail: String?,
  appLockManager: AppLockManager,
  onLockUpdated: () -> Unit,
  onLockNow: () -> Unit,
  onShowToast: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val context = LocalContext.current
  val activity = context as? FragmentActivity
  val biometricStatus = remember(context) { appLockManager.canUseBiometric(context) }

  var config by remember(userId) { mutableStateOf(appLockManager.getConfig(userId)) }
  var currentPassword by remember { mutableStateOf("") }
  var newPassword by remember { mutableStateOf("") }
  var confirmPassword by remember { mutableStateOf("") }
  var showPasswords by remember { mutableStateOf(false) }

  var selectedQuestion by remember(config.securityQuestion) {
    mutableStateOf(
      config.securityQuestion.ifBlank { AppLockManager.PRESET_RECOVERY_QUESTIONS.first() }
    )
  }
  var securityAnswer by remember { mutableStateOf("") }
  var enableFingerprint by remember(config.fingerprintEnabled) { mutableStateOf(config.fingerprintEnabled) }
  var formError by remember { mutableStateOf<String?>(null) }
  var showForgotDialog by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = DeepSpaceSurface,
    contentColor = TextPrimary,
    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .imePadding()
        .navigationBarsPadding()
        .padding(horizontal = 18.dp)
        .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "App Password & Fingerprint",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
          )
          Text(
            text = if (config.isEnabled) "App Lock is ACTIVE 🔒" else "Protect OyeVibe with Password & Fingerprint",
            style = MaterialTheme.typography.bodySmall,
            color = if (config.isEnabled) EmeraldLive else CyberCyan,
          )
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
        }
      }

      // Quick Fingerprint Toggle Card (when lock already enabled)
      if (config.isEnabled) {
        GlassSurfaceBox(
          modifier = Modifier.fillMaxWidth(),
          borderBrush = Brush.horizontalGradient(listOf(EmeraldLive.copy(alpha = 0.6f), CyberCyan.copy(alpha = 0.5f))),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                  imageVector = Icons.Filled.Fingerprint,
                  contentDescription = "Fingerprint Unlock",
                  tint = EmeraldLive,
                  modifier = Modifier.size(28.dp),
                )
                Column {
                  Text(
                    text = "Unlock with Fingerprint",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = when (biometricStatus) {
                      BiometricAvailability.READY -> "Touch sensor ready on this phone"
                      BiometricAvailability.NOT_ENROLLED -> "Add a fingerprint in Phone Settings first"
                      BiometricAvailability.UNAVAILABLE -> "Biometric hardware unavailable"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                  )
                }
              }

              Switch(
                checked = config.fingerprintEnabled,
                enabled = biometricStatus == BiometricAvailability.READY || config.fingerprintEnabled,
                onCheckedChange = { wantEnable ->
                  if (wantEnable) {
                    if (activity != null && biometricStatus == BiometricAvailability.READY) {
                      appLockManager.launchBiometricPrompt(
                        activity = activity,
                        title = "Enable Fingerprint Unlock",
                        subtitle = "Scan your fingerprint to confirm",
                        negativeButtonText = "Cancel",
                        onSuccess = {
                          appLockManager.setFingerprintEnabled(userId, true)
                          enableFingerprint = true
                          config = appLockManager.getConfig(userId)
                          onLockUpdated()
                          onShowToast("Fingerprint unlock enabled!")
                        },
                        onError = { msg -> onShowToast(msg) },
                      )
                    } else {
                      onShowToast("No fingerprint enrolled on this device.")
                    }
                  } else {
                    appLockManager.setFingerprintEnabled(userId, false)
                    enableFingerprint = false
                    config = appLockManager.getConfig(userId)
                    onLockUpdated()
                    onShowToast("Fingerprint unlock turned off.")
                  }
                },
                colors = SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = EmeraldLive,
                ),
                modifier = Modifier.testTag("settings_fingerprint_switch"),
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = {
                  onDismiss()
                  onLockNow()
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(46.dp)
                  .testTag("settings_lock_now_button"),
              ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Lock App Now", color = Color.White, fontWeight = FontWeight.Bold)
              }

              OutlinedButton(
                onClick = {
                  if (appLockManager.verifyPassword(userId, currentPassword)) {
                    appLockManager.disableAppLock(userId)
                    config = appLockManager.getConfig(userId)
                    currentPassword = ""
                    onLockUpdated()
                    onShowToast("App Lock removed.")
                    onDismiss()
                  } else {
                    formError = "Enter your Current Password below to turn off App Lock, or tap Forgot Password."
                  }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .weight(1f)
                  .height(46.dp)
                  .testTag("settings_disable_lock_button"),
              ) {
                Text("Turn Off Lock", color = LiveCrimson, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      // Set / Change Password + Recovery Question Form
      GlassSurfaceBox(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = if (config.isEnabled) "Change App Password & Recovery" else "Set App Password",
            style = MaterialTheme.typography.titleSmall,
            color = GoldCoin,
            fontWeight = FontWeight.Bold,
          )

          if (config.isEnabled) {
            OutlinedTextField(
              value = currentPassword,
              onValueChange = {
                if (it.length <= 24) {
                  currentPassword = it
                  formError = null
                }
              },
              label = { Text("Current Password") },
              singleLine = true,
              visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
              colors = settingsFieldColors(AmberWarm),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_current_password_input"),
            )
          }

          OutlinedTextField(
            value = newPassword,
            onValueChange = {
              if (it.length <= 24) {
                newPassword = it
                formError = null
              }
            },
            label = { Text(if (config.isEnabled) "New Password (min 4 chars)" else "Create Password (min 4 chars)") },
            placeholder = { Text("e.g., 1234 or secret") },
            singleLine = true,
            visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showPasswords = !showPasswords }) {
                Icon(
                  imageVector = if (showPasswords) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                  contentDescription = "Toggle password visibility",
                  tint = CyberCyan,
                )
              }
            },
            colors = settingsFieldColors(CyberCyan),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("settings_new_password_input"),
          )

          OutlinedTextField(
            value = confirmPassword,
            onValueChange = {
              if (it.length <= 24) {
                confirmPassword = it
                formError = null
              }
            },
            label = { Text("Confirm Password") },
            singleLine = true,
            visualTransformation = if (showPasswords) VisualTransformation.None else PasswordVisualTransformation(),
            colors = settingsFieldColors(CyberCyan),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("settings_confirm_password_input"),
          )

          if (!config.isEnabled) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Also Unlock with Fingerprint 👆",
                  style = MaterialTheme.typography.labelLarge,
                  color = TextPrimary,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = if (biometricStatus == BiometricAvailability.READY) {
                    "Quick fingerprint scan on app open"
                  } else {
                    "Enroll fingerprint in Phone Settings to use"
                  },
                  style = MaterialTheme.typography.labelSmall,
                  color = TextSecondary,
                )
              }
              Switch(
                checked = enableFingerprint && biometricStatus == BiometricAvailability.READY,
                enabled = biometricStatus == BiometricAvailability.READY,
                onCheckedChange = { enableFingerprint = it },
                colors = SwitchDefaults.colors(
                  checkedThumbColor = Color.White,
                  checkedTrackColor = EmeraldLive,
                ),
              )
            }
          }

          Text(
            text = "Recovery Security Question (Used if you forget password)",
            style = MaterialTheme.typography.labelMedium,
            color = GoldCoin,
            fontWeight = FontWeight.Bold,
          )

          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppLockManager.PRESET_RECOVERY_QUESTIONS.forEach { q ->
              val selected = selectedQuestion == q
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(if (selected) CyberCyan.copy(alpha = 0.16f) else ElevatedCardSurface)
                  .border(
                    1.dp,
                    if (selected) CyberCyan else GlassBorder.copy(alpha = 0.25f),
                    RoundedCornerShape(10.dp),
                  )
                  .clickable { selectedQuestion = q }
                  .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = if (selected) "● $q" else "○ $q",
                  style = MaterialTheme.typography.bodySmall,
                  color = if (selected) CyberCyan else TextSecondary,
                  fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                )
              }
            }
          }

          OutlinedTextField(
            value = securityAnswer,
            onValueChange = {
              if (it.length <= 60) {
                securityAnswer = it
                formError = null
              }
            },
            label = {
              Text(
                if (config.hasRecoveryQuestion) {
                  "New Recovery Answer (optional to keep existing)"
                } else {
                  "Your Secret Answer (Recommended)"
                }
              )
            },
            placeholder = { Text("e.g., Lahore") },
            singleLine = true,
            colors = settingsFieldColors(GoldCoin),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("settings_recovery_answer_input"),
          )

          if (formError != null) {
            Text(
              text = formError ?: "",
              style = MaterialTheme.typography.bodySmall,
              color = LiveCrimson,
              fontWeight = FontWeight.SemiBold,
            )
          }

          Button(
            onClick = {
              if (config.isEnabled && !appLockManager.verifyPassword(userId, currentPassword)) {
                formError = "Current password is incorrect."
                return@Button
              }
              if (newPassword.length < 4) {
                formError = "Password must be at least 4 characters."
                return@Button
              }
              if (newPassword != confirmPassword) {
                formError = "Passwords do not match."
                return@Button
              }
              if (!config.isEnabled && !config.hasRecoveryQuestion && securityAnswer.trim().length < 2) {
                formError = "Please enter a secret recovery answer (at least 2 characters)."
                return@Button
              }
              val finalFp = if (biometricStatus == BiometricAvailability.READY) enableFingerprint else false
              appLockManager.savePasswordAndRecovery(
                uid = userId,
                password = newPassword,
                enableFingerprint = finalFp,
                securityQuestion = selectedQuestion,
                securityAnswer = securityAnswer,
              )
              config = appLockManager.getConfig(userId)
              currentPassword = ""
              newPassword = ""
              confirmPassword = ""
              securityAnswer = ""
              formError = null
              onLockUpdated()
              onShowToast(
                if (finalFp) "App Password & Fingerprint Lock saved!" else "App Password Lock saved!"
              )
            },
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(50.dp)
              .testTag("settings_save_lock_button"),
          ) {
            Text(
              text = if (config.isEnabled) "Update App Password" else "Enable Password Lock",
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
          }

          if (config.isEnabled) {
            TextButton(
              onClick = { showForgotDialog = true },
              modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
              Text(
                text = "Forgot current password? Recover with Google / Question",
                color = GoldCoin,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }
    }
  }

  if (showForgotDialog) {
    ForgotPasswordRecoverDialog(
      userId = userId,
      userEmail = userEmail,
      config = config,
      appLockManager = appLockManager,
      onRecovered = { updated, _ ->
        config = updated
        showForgotDialog = false
        currentPassword = ""
        formError = null
        onLockUpdated()
        onShowToast("App Lock password updated!")
      },
      onDismiss = { showForgotDialog = false },
    )
  }
}

@Composable
private fun settingsFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
  focusedBorderColor = accent,
  unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
  focusedTextColor = TextPrimary,
  unfocusedTextColor = TextPrimary,
  focusedLabelColor = accent,
  unfocusedLabelColor = TextSecondary,
)
