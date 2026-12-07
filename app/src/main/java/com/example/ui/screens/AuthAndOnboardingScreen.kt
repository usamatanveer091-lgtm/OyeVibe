package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.components.GlassSurfaceBox
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NeonPrimaryGradient
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isLoading by remember { mutableStateOf(false) }
  var isCheckingAutoSignIn by remember { mutableStateOf(true) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        isCheckingAutoSignIn = false
        onAuthSuccess()
      },
      onUnauthenticated = {
        isCheckingAutoSignIn = false
      },
      scope = scope,
    )
  }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xFF1A0E3D), VoidObsidian, Color(0xFF0A0818))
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
        .fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      Box(
        modifier = Modifier
          .size(96.dp)
          .clip(RoundedCornerShape(28.dp))
          .background(Brush.linearGradient(listOf(NeonPurple, ElectricPink, CyberCyan)))
          .border(2.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Filled.GraphicEq,
          contentDescription = "OyeVibe Logo",
          tint = Color.White,
          modifier = Modifier.size(52.dp),
        )
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Welcome to OyeVibe",
          style = MaterialTheme.typography.displaySmall,
          color = TextPrimary,
          textAlign = TextAlign.Center,
        )
        Text(
          text = "Create your own profile, host live voice rooms, chat in real time, and climb the leaderboards.",
          style = MaterialTheme.typography.bodyLarge,
          color = TextSecondary,
          textAlign = TextAlign.Center,
        )
      }

      GlassSurfaceBox(
        modifier = Modifier.fillMaxWidth(),
        borderBrush = Brush.linearGradient(listOf(CyberCyan.copy(alpha = 0.5f), ElectricPink.copy(alpha = 0.5f))),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          FeatureBulletRow("🎙️", "Host & join 9-seat live voice stages")
          FeatureBulletRow("👤", "Your own cloud account, wallet & profile")
          FeatureBulletRow("🎁", "Real-time room chat, gifts & leaderboards")
        }
      }

      if (errorMessage != null) {
        Text(
          text = errorMessage ?: "",
          style = MaterialTheme.typography.bodySmall,
          color = LiveCrimson,
          textAlign = TextAlign.Center,
        )
      }

      Button(
        onClick = {
          errorMessage = null
          isLoading = true
          onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
              isLoading = false
              onAuthSuccess()
            },
            onAuthError = { msg ->
              isLoading = false
              errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
              isLoading = false
              errorMessage = "Sign-in was cancelled. Tap below to choose your Google account."
            },
          )
        },
        enabled = !isLoading && !isCheckingAutoSignIn,
        colors = ButtonDefaults.buttonColors(
          containerColor = Color.White,
          contentColor = VoidObsidian,
        ),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("google_sign_in_button"),
      ) {
        if (isLoading || isCheckingAutoSignIn) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = NeonPurple,
            strokeWidth = 2.5.dp,
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = if (isCheckingAutoSignIn) "Checking session..." else "Signing in...",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        } else {
          Icon(
            imageVector = Icons.Filled.AccountCircle,
            contentDescription = null,
            tint = NeonPurple,
            modifier = Modifier.size(22.dp),
          )
          Spacer(modifier = Modifier.width(10.dp))
          Text(
            text = "Sign in with Google",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun FeatureBulletRow(emoji: String, text: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(text = emoji, fontSize = 18.sp)
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      color = TextPrimary,
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingProfileScreen(
  suggestedName: String,
  isSubmitting: Boolean,
  errorMessage: String?,
  onCreateAccount: (name: String, handle: String, bio: String, emoji: String, startHex: Long, endHex: Long) -> Unit,
  onSignOut: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cleanDefaultName = suggestedName.trim().take(24).ifEmpty { "Vibe Creator" }
  val defaultHandle = "@" + cleanDefaultName.lowercase().replace(Regex("[^a-z0-9]"), "").take(14).ifEmpty { "oyevibe" }

  var name by remember { mutableStateOf(cleanDefaultName) }
  var handle by remember { mutableStateOf(defaultHandle) }
  var bio by remember { mutableStateOf("Here for late-night music & voice parties ✨") }
  var selectedEmoji by remember { mutableStateOf("🎙️") }
  var selectedGradientIndex by remember { mutableStateOf(0) }

  val emojiChoices = listOf("🎙️", "😎", "🎧", "🔥", "🦋", "🌙", "⚡", "👑", "🚀", "💎")
  val gradientPairs = listOf(
    0xFF06B6D4L to 0xFFEC4899L,
    0xFFA855F7L to 0xFFF43F5EL,
    0xFF10B981L to 0xFF06B6D4L,
    0xFFFBBF24L to 0xFFEC4899L,
  )

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(Color(0xFF160E33), VoidObsidian)
        )
      )
      .statusBarsPadding()
      .imePadding()
      .navigationBarsPadding(),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier = Modifier
        .widthIn(max = 560.dp)
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Create Your Account",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Text(
            text = "Set up your OyeVibe stage identity • +1,000 Welcome Coins",
            style = MaterialTheme.typography.bodySmall,
            color = GoldCoin,
          )
        }
        IconButton(
          onClick = onSignOut,
          modifier = Modifier.size(48.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Logout,
            contentDescription = "Switch Google account",
            tint = TextSecondary,
          )
        }
      }

      // Live Avatar Preview
      val (startHex, endHex) = gradientPairs[selectedGradientIndex]
      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .size(86.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(Color(startHex), Color(endHex))))
            .border(2.5.dp, Color.White.copy(alpha = 0.6f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Text(text = selectedEmoji, fontSize = 38.sp)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          gradientPairs.forEachIndexed { idx, pair ->
            val selected = idx == selectedGradientIndex
            Box(
              modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(pair.first), Color(pair.second))))
                .border(
                  width = if (selected) 2.5.dp else 1.dp,
                  color = if (selected) Color.White else GlassBorder,
                  shape = CircleShape,
                )
                .clickable { selectedGradientIndex = idx },
            )
          }
        }
      }

      Text("Pick Avatar", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        emojiChoices.forEach { emoji ->
          val selected = emoji == selectedEmoji
          Box(
            modifier = Modifier
              .size(44.dp)
              .clip(CircleShape)
              .background(if (selected) NeonPurple.copy(alpha = 0.35f) else ElevatedCardSurface)
              .border(1.5.dp, if (selected) CyberCyan else Color.Transparent, CircleShape)
              .clickable { selectedEmoji = emoji },
            contentAlignment = Alignment.Center,
          ) {
            Text(text = emoji, fontSize = 22.sp)
          }
        }
      }

      OutlinedTextField(
        value = name,
        onValueChange = { if (it.length <= 30) name = it },
        label = { Text("Display Name") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = CyberCyan,
          unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary,
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("onboarding_name_input"),
      )

      OutlinedTextField(
        value = handle,
        onValueChange = { if (it.length <= 24) handle = it },
        label = { Text("Username Handle") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = CyberCyan,
          unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary,
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("onboarding_handle_input"),
      )

      OutlinedTextField(
        value = bio,
        onValueChange = { if (it.length <= 160) bio = it },
        label = { Text("Bio") },
        maxLines = 3,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = CyberCyan,
          unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary,
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("onboarding_bio_input"),
      )

      if (errorMessage != null) {
        Text(
          text = errorMessage,
          style = MaterialTheme.typography.bodySmall,
          color = LiveCrimson,
        )
      }

      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(NeonPrimaryGradient)
          .clickable(enabled = !isSubmitting && name.trim().length >= 2) {
            onCreateAccount(name, handle, bio, selectedEmoji, startHex, endHex)
          }
          .testTag("create_account_submit_button"),
        contentAlignment = Alignment.Center,
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = Color.White,
            strokeWidth = 2.5.dp,
          )
        } else {
          Text(
            text = "Create Account & Enter OyeVibe",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}
