package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.VoiceRoom
import com.example.data.model.WatchPlatform
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian

private data class WatchPreset(
  val title: String,
  val url: String,
  val badge: String,
)

private val youtubePresets = listOf(
  WatchPreset("Lofi Hip Hop 24/7", "https://www.youtube.com/watch?v=jfKfPfyJRdk", "🎧"),
  WatchPreset("Browse YouTube", "https://m.youtube.com/", "▶️"),
  WatchPreset("Coke Studio Search", "https://m.youtube.com/results?search_query=coke+studio+pakistan", "🎶"),
  WatchPreset("Lion 4K Documentary", "https://m.youtube.com/results?search_query=lion+4k+wildlife", "🦁"),
)

private val tiktokPresets = listOf(
  WatchPreset("TikTok Explore", "https://www.tiktok.com/explore", "🔥"),
  WatchPreset("Music & Dance", "https://www.tiktok.com/tag/music", "🎵"),
  WatchPreset("Comedy Clips", "https://www.tiktok.com/tag/comedy", "😂"),
  WatchPreset("Lion Edits", "https://www.tiktok.com/tag/lion", "🦁"),
)

private fun extractYouTubeVideoId(rawUrl: String): String? {
  val trimmed = rawUrl.trim()
  if (trimmed.matches(Regex("^[a-zA-Z0-9_-]{11}$"))) return trimmed
  val patterns = listOf(
    Regex("youtu\\.be/([a-zA-Z0-9_-]{11})"),
    Regex("[?&]v=([a-zA-Z0-9_-]{11})"),
    Regex("/shorts/([a-zA-Z0-9_-]{11})"),
    Regex("/live/([a-zA-Z0-9_-]{11})"),
    Regex("/embed/([a-zA-Z0-9_-]{11})"),
  )
  for (regex in patterns) {
    val match = regex.find(trimmed)
    if (match != null) return match.groupValues[1]
  }
  return null
}

private fun extractTikTokVideoId(rawUrl: String): String? {
  val match = Regex("/video/(\\d+)").find(rawUrl.trim())
  return match?.groupValues?.getOrNull(1)
}

private fun resolveTargetWebUrl(
  platform: WatchPlatform,
  rawUrl: String,
  useMobileWebMode: Boolean,
): String {
  val trimmed = rawUrl.trim()
  return when (platform) {
    WatchPlatform.YOUTUBE -> {
      val videoId = extractYouTubeVideoId(trimmed)
      if (videoId != null) {
        if (useMobileWebMode) {
          "https://m.youtube.com/watch?v=$videoId"
        } else {
          "https://www.youtube.com/embed/$videoId?autoplay=1&playsinline=1&rel=0"
        }
      } else {
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
          trimmed.replace("https://www.youtube.com", "https://m.youtube.com")
        } else {
          "https://m.youtube.com/results?search_query=${Uri.encode(trimmed)}"
        }
      }
    }
    WatchPlatform.TIKTOK -> {
      val videoId = extractTikTokVideoId(trimmed)
      if (videoId != null && !useMobileWebMode) {
        "https://www.tiktok.com/embed/v2/$videoId"
      } else if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
      } else {
        "https://www.tiktok.com/search?q=${Uri.encode(trimmed)}"
      }
    }
    WatchPlatform.NONE -> "about:blank"
  }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RoomWatchPartyTheater(
  room: VoiceRoom,
  onChangeVideo: () -> Unit,
  onStopWatchParty: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (room.watchPlatform == WatchPlatform.NONE || room.watchUrl.isBlank()) return

  val context = LocalContext.current
  var isExpanded by remember(room.id) { mutableStateOf(true) }
  var useMobileWebMode by remember(room.watchUrl, room.watchUpdatedAtMs) { mutableStateOf(false) }
  var reloadTrigger by remember { mutableIntStateOf(0) }
  var webViewRef by remember { mutableStateOf<WebView?>(null) }

  val targetUrl = remember(room.watchPlatform, room.watchUrl, useMobileWebMode) {
    resolveTargetWebUrl(room.watchPlatform, room.watchUrl, useMobileWebMode)
  }

  DisposableEffect(room.id, room.watchPlatform) {
    onDispose {
      webViewRef?.stopLoading()
      webViewRef?.destroy()
      webViewRef = null
    }
  }

  val borderColor = if (room.watchPlatform == WatchPlatform.YOUTUBE) LiveCrimson else ElectricPink

  Column(
    modifier = modifier
      .fillMaxWidth()
      .padding(horizontal = 12.dp, vertical = 4.dp)
      .clip(RoundedCornerShape(18.dp))
      .background(VoidObsidian.copy(alpha = 0.92f))
      .border(1.2.dp, borderColor.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
      .testTag("room_watch_party_theater"),
  ) {
    // Watch Party Header Strip
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.horizontalGradient(
            listOf(borderColor.copy(alpha = 0.24f), NeonPurple.copy(alpha = 0.20f))
          )
        )
        .padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(50))
          .background(borderColor)
          .padding(horizontal = 8.dp, vertical = 3.dp),
      ) {
        Text(
          text = "${room.watchPlatform.badgeEmoji} ${room.watchPlatform.label}",
          style = MaterialTheme.typography.labelSmall,
          color = Color.White,
          fontWeight = FontWeight.Bold,
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = room.watchTitle.ifBlank { "${room.watchPlatform.label} Live" },
          style = MaterialTheme.typography.labelMedium,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (room.watchStartedBy.isNotBlank()) {
          Text(
            text = "Shared by ${room.watchStartedBy}",
            style = MaterialTheme.typography.labelSmall,
            color = CyberCyan,
            fontSize = 10.sp,
            maxLines = 1,
          )
        }
      }

      IconButton(
        onClick = { useMobileWebMode = !useMobileWebMode },
        modifier = Modifier.size(32.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.SwapHoriz,
          contentDescription = "Switch player mode",
          tint = CyberCyan,
          modifier = Modifier.size(16.dp),
        )
      }

      IconButton(
        onClick = { reloadTrigger++ },
        modifier = Modifier.size(32.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Refresh,
          contentDescription = "Sync video",
          tint = TextPrimary,
          modifier = Modifier.size(16.dp),
        )
      }

      IconButton(
        onClick = {
          runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(room.watchUrl))
            context.startActivity(intent)
          }
        },
        modifier = Modifier.size(32.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.OpenInNew,
          contentDescription = "Open external link",
          tint = GoldCoin,
          modifier = Modifier.size(15.dp),
        )
      }

      IconButton(
        onClick = { isExpanded = !isExpanded },
        modifier = Modifier.size(32.dp),
      ) {
        Icon(
          imageVector = if (isExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
          contentDescription = if (isExpanded) "Collapse player" else "Expand player",
          tint = TextPrimary,
          modifier = Modifier.size(18.dp),
        )
      }

      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(50))
          .background(Color.White.copy(alpha = 0.12f))
          .clickable(onClick = onChangeVideo)
          .padding(horizontal = 8.dp, vertical = 4.dp),
      ) {
        Text(
          text = "Change",
          style = MaterialTheme.typography.labelSmall,
          color = CyberCyan,
          fontWeight = FontWeight.Bold,
        )
      }

      IconButton(
        onClick = onStopWatchParty,
        modifier = Modifier
          .size(32.dp)
          .testTag("stop_watch_party_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.Close,
          contentDescription = "Stop watch party",
          tint = LiveCrimson,
          modifier = Modifier.size(16.dp),
        )
      }
    }

    AnimatedVisibility(visible = isExpanded) {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(200.dp)
          .background(Color.Black),
      ) {
        AndroidView(
          factory = { ctx ->
            WebView(ctx).apply {
              layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
              )
              setBackgroundColor(android.graphics.Color.BLACK)
              settings.javaScriptEnabled = true
              settings.domStorageEnabled = true
              settings.mediaPlaybackRequiresUserGesture = false
              settings.useWideViewPort = true
              settings.loadWithOverviewMode = true
              settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
              settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
              webChromeClient = WebChromeClient()
              webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                  view: WebView?,
                  request: WebResourceRequest?,
                ): Boolean {
                  val url = request?.url?.toString().orEmpty()
                  return !(url.startsWith("http://") || url.startsWith("https://"))
                }
              }
              webViewRef = this
            }
          },
          update = { webView ->
            val tagKey = "$targetUrl|$reloadTrigger|${room.watchUpdatedAtMs}"
            if (webView.tag != tagKey) {
              webView.tag = tagKey
              webView.loadUrl(targetUrl)
            }
          },
          modifier = Modifier.fillMaxSize(),
        )
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchPartySetupSheet(
  onStartWatchParty: (WatchPlatform, String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedPlatform by remember { mutableStateOf(WatchPlatform.YOUTUBE) }
  var videoUrl by remember { mutableStateOf("") }
  var videoTitle by remember { mutableStateOf("") }

  val presets = if (selectedPlatform == WatchPlatform.YOUTUBE) youtubePresets else tiktokPresets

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
        .navigationBarsPadding()
        .padding(horizontal = 16.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Column {
        Text(
          text = "Watch Together in Room",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
        )
        Text(
          text = "Everyone in this room watches the same YouTube or TikTok live!",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
      }

      // Platform Toggle: YouTube / TikTok
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(16.dp))
          .background(ElevatedCardSurface)
          .border(1.dp, GlassBorder.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        listOf(WatchPlatform.YOUTUBE, WatchPlatform.TIKTOK).forEach { platform ->
          val active = platform == selectedPlatform
          val color = if (platform == WatchPlatform.YOUTUBE) LiveCrimson else ElectricPink
          Box(
            modifier = Modifier
              .weight(1f)
              .height(44.dp)
              .clip(RoundedCornerShape(12.dp))
              .background(if (active) color.copy(alpha = 0.85f) else Color.Transparent)
              .clickable { selectedPlatform = platform }
              .testTag("watch_platform_${platform.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "${platform.badgeEmoji} ${platform.label}",
              style = MaterialTheme.typography.labelLarge,
              color = if (active) Color.White else TextSecondary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      Text(
        text = "Quick Start (${selectedPlatform.label}):",
        style = MaterialTheme.typography.labelMedium,
        color = CyberCyan,
        fontWeight = FontWeight.Bold,
      )

      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
      ) {
        items(presets, key = { it.url }) { preset ->
          Column(
            modifier = Modifier
              .clip(RoundedCornerShape(16.dp))
              .background(ElevatedCardSurface)
              .border(1.dp, GlassBorder.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
              .clickable {
                onStartWatchParty(selectedPlatform, preset.url, preset.title)
              }
              .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(text = preset.badge, fontSize = 22.sp)
            Text(
              text = preset.title,
              style = MaterialTheme.typography.labelMedium,
              color = TextPrimary,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      }

      OutlinedTextField(
        value = videoUrl,
        onValueChange = { videoUrl = it },
        label = { Text("Paste ${selectedPlatform.label} Link or Search Query") },
        placeholder = {
          Text(
            if (selectedPlatform == WatchPlatform.YOUTUBE) "https://youtu.be/... or song name"
            else "https://www.tiktok.com/@.../video/... or topic"
          )
        },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = CyberCyan,
          unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("watch_party_url_input"),
      )

      OutlinedTextField(
        value = videoTitle,
        onValueChange = { videoTitle = it },
        label = { Text("Room Watch Title (Optional)") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = GoldCoin,
          unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary,
        ),
        modifier = Modifier.fillMaxWidth(),
      )

      Button(
        onClick = {
          onStartWatchParty(
            selectedPlatform,
            videoUrl,
            videoTitle.ifBlank { "${selectedPlatform.label} Watch Party" },
          )
        },
        colors = ButtonDefaults.buttonColors(
          containerColor = if (selectedPlatform == WatchPlatform.YOUTUBE) LiveCrimson else ElectricPink
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("start_watch_party_button"),
      ) {
        Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White)
        Spacer(modifier = Modifier.size(6.dp))
        Text(
          text = "Play Together in Room",
          style = MaterialTheme.typography.titleSmall,
          color = Color.White,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}
