package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DirectChatThread
import com.example.data.model.DirectMessage
import com.example.data.model.UserProfile
import com.example.ui.components.GlassSurfaceBox
import com.example.ui.components.UserAvatarCircle
import com.example.ui.state.OyeVibeUiState
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NeonPrimaryGradient
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FriendsChatScreen(
  state: OyeVibeUiState,
  onOpenChat: (UserProfile) -> Unit,
  onCloseChat: () -> Unit,
  onSendMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeFriend = state.activeChatFriend
  if (activeFriend != null) {
    DirectChatConversationView(
      currentUserId = state.currentUser.id,
      friend = activeFriend,
      messages = state.activeDirectMessages,
      onBack = onCloseChat,
      onSendMessage = onSendMessage,
      modifier = modifier,
    )
    return
  }

  var searchQuery by remember { mutableStateOf("") }
  val allOtherCreators = remember(state.publicCreators, state.currentUser.id, state.followedUserIds, searchQuery) {
    val q = searchQuery.trim()
    state.publicCreators
      .map { it.profile }
      .filter { it.id != state.currentUser.id }
      .filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) || it.handle.contains(q, ignoreCase = true) }
      .sortedByDescending { it.id in state.followedUserIds }
  }

  val filteredThreads = remember(state.directChats, searchQuery) {
    val q = searchQuery.trim()
    if (q.isEmpty()) state.directChats
    else state.directChats.filter {
      it.friendName.contains(q, ignoreCase = true) || it.lastMessage.contains(q, ignoreCase = true)
    }
  }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .testTag("friends_chat_list_screen"),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "Friends & Chat",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
          )
          Text(
            text = "Message friends 1-on-1 & invite them to rooms",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
          )
        }
        Icon(
          imageVector = Icons.Filled.Chat,
          contentDescription = "Friends Chat",
          tint = CyberCyan,
          modifier = Modifier.size(28.dp),
        )
      }
    }

    item {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        leadingIcon = {
          Icon(Icons.Filled.Search, contentDescription = "Search friends", tint = TextSecondary)
        },
        placeholder = { Text("Search friends by name or @handle...") },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = DeepSpaceSurface,
          unfocusedContainerColor = DeepSpaceSurface,
          focusedBorderColor = CyberCyan,
          unfocusedBorderColor = GlassBorder.copy(alpha = 0.3f),
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary,
        ),
        modifier = Modifier.fillMaxWidth(),
      )
    }

    if (allOtherCreators.isNotEmpty()) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "Friends & Community (${allOtherCreators.size})",
            style = MaterialTheme.typography.titleSmall,
            color = CyberCyan,
            fontWeight = FontWeight.Bold,
          )
          LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(allOtherCreators, key = { it.id }) { friend ->
              val isFollowed = friend.id in state.followedUserIds
              Column(
                modifier = Modifier
                  .widthIn(min = 76.dp, max = 88.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .background(ElevatedCardSurface)
                  .border(
                    1.dp,
                    if (isFollowed) CyberCyan.copy(alpha = 0.55f) else GlassBorder.copy(alpha = 0.3f),
                    RoundedCornerShape(16.dp),
                  )
                  .clickable { onOpenChat(friend) }
                  .padding(horizontal = 8.dp, vertical = 10.dp)
                  .testTag("friend_quick_chat_${friend.id}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                UserAvatarCircle(user = friend, size = 44.dp, emojiSize = 20.sp)
                Text(
                  text = friend.name,
                  style = MaterialTheme.typography.labelMedium,
                  color = TextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = if (isFollowed) "Friend" else "Chat",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isFollowed) GoldCoin else CyberCyan,
                  fontSize = 10.sp,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }

    item {
      Text(
        text = "Recent Chats",
        style = MaterialTheme.typography.titleSmall,
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
      )
    }

    if (filteredThreads.isEmpty()) {
      item {
        GlassSurfaceBox(modifier = Modifier.fillMaxWidth()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(text = "💬", fontSize = 34.sp)
            Text(
              text = "No conversations yet",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Text(
              text = if (allOtherCreators.isEmpty()) {
                "Invite friends to join OyeVibe — once they sign in, you can message them directly here!"
              } else {
                "Tap any friend above to start a private 1-on-1 chat."
              },
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          }
        }
      }
    } else {
      items(filteredThreads, key = { it.chatId }) { thread ->
        DirectThreadRow(
          thread = thread,
          currentUserId = state.currentUser.id,
          onClick = {
            val matchedProfile = state.publicCreators
              .firstOrNull { it.profile.id == thread.friendId }?.profile
              ?: UserProfile(
                id = thread.friendId,
                name = thread.friendName,
                handle = "@friend",
                bio = "",
                level = 1,
                avatarEmoji = thread.friendEmoji,
                gradientStartHex = 0xFF06B6D4,
                gradientEndHex = 0xFFEC4899,
                followersCount = 0,
                followingCount = 0,
                coinsBalance = 0,
                diamondsBalance = 0,
              )
            onOpenChat(matchedProfile)
          },
        )
      }
    }
  }
}

@Composable
private fun DirectThreadRow(
  thread: DirectChatThread,
  currentUserId: String,
  onClick: () -> Unit,
) {
  val timeStr = remember(thread.updatedAtMs) {
    SimpleDateFormat("h:mm a", Locale.US).format(Date(thread.updatedAtMs))
  }
  val friendProfile = remember(thread) {
    UserProfile(
      id = thread.friendId,
      name = thread.friendName,
      handle = "",
      bio = "",
      level = 1,
      avatarEmoji = thread.friendEmoji,
      gradientStartHex = 0xFFA855F7,
      gradientEndHex = 0xFF06B6D4,
      followersCount = 0,
      followingCount = 0,
      coinsBalance = 0,
      diamondsBalance = 0,
    )
  }

  GlassSurfaceBox(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("chat_thread_${thread.chatId}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      UserAvatarCircle(user = friendProfile, size = 48.dp, emojiSize = 22.sp)
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = thread.friendName,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = timeStr,
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
          )
        }
        val prefix = if (thread.lastSenderId == currentUserId) "You: " else ""
        Text(
          text = "$prefix${thread.lastMessage}",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun DirectChatConversationView(
  currentUserId: String,
  friend: UserProfile,
  messages: List<DirectMessage>,
  onBack: () -> Unit,
  onSendMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }

  var draft by remember { mutableStateOf("") }
  val listState = rememberLazyListState()

  LaunchedEffect(messages.size) {
    if (messages.isNotEmpty()) {
      listState.animateScrollToItem(messages.lastIndex)
    }
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .imePadding()
      .padding(bottom = 86.dp)
      .testTag("direct_chat_conversation"),
  ) {
    // Conversation Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .background(DeepSpaceSurface.copy(alpha = 0.94f))
        .border(0.8.dp, GlassBorder.copy(alpha = 0.25f))
        .padding(horizontal = 10.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier
          .size(44.dp)
          .testTag("direct_chat_back_btn"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back to Friends",
          tint = Color.White,
        )
      }
      UserAvatarCircle(user = friend, size = 40.dp, emojiSize = 18.sp)
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = friend.name,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "● Direct Friends Chat",
          style = MaterialTheme.typography.labelSmall,
          color = EmeraldLive,
        )
      }
    }

    // Messages List
    LazyColumn(
      state = listState,
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
    ) {
      if (messages.isEmpty()) {
        item {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 36.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Say salam to ${friend.name}! 👋",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
          }
        }
      } else {
        items(messages, key = { it.id }) { msg ->
          val isMine = msg.senderId == currentUserId
          val timeText = remember(msg.timestampMs) {
            SimpleDateFormat("h:mm a", Locale.US).format(Date(msg.timestampMs))
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
          ) {
            Column(
              modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(
                  RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (isMine) 18.dp else 4.dp,
                    bottomEnd = if (isMine) 4.dp else 18.dp,
                  )
                )
                .background(
                  if (isMine) NeonPrimaryGradient
                  else Brush.horizontalGradient(listOf(ElevatedCardSurface, DeepSpaceSurface))
                )
                .border(
                  0.8.dp,
                  if (isMine) Color.Transparent else GlassBorder.copy(alpha = 0.3f),
                  RoundedCornerShape(18.dp),
                )
                .padding(horizontal = 14.dp, vertical = 9.dp),
            ) {
              Text(
                text = msg.text,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = timeText,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 10.sp,
                modifier = Modifier.align(Alignment.End),
              )
            }
          }
        }
      }
    }

    // Quick Friend Replies
    val quickReplies = listOf("Salam! 👋", "Join my room 🎙️", "Watch YouTube? 🎬", "Play Greedy Lion 🦁")
    LazyRow(
      contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(quickReplies) { quick ->
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(ElevatedCardSurface)
            .border(1.dp, CyberCyan.copy(alpha = 0.4f), RoundedCornerShape(50))
            .clickable { onSendMessage(quick) }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Text(
            text = quick,
            style = MaterialTheme.typography.labelSmall,
            color = CyberCyan,
            fontWeight = FontWeight.Medium,
          )
        }
      }
    }

    // Composer Bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp)
        .clip(RoundedCornerShape(50))
        .background(DeepSpaceSurface)
        .border(1.dp, GlassBorder.copy(alpha = 0.4f), RoundedCornerShape(50))
        .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(modifier = Modifier.weight(1f)) {
        if (draft.isEmpty()) {
          Text(
            text = "Message ${friend.name}...",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
          )
        }
        BasicTextField(
          value = draft,
          onValueChange = { draft = it },
          singleLine = true,
          textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
          cursorBrush = SolidColor(CyberCyan),
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
          keyboardActions = KeyboardActions(
            onSend = {
              if (draft.isNotBlank()) {
                onSendMessage(draft)
                draft = ""
              }
            }
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("direct_chat_input"),
        )
      }
      IconButton(
        onClick = {
          if (draft.isNotBlank()) {
            onSendMessage(draft)
            draft = ""
          }
        },
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .background(if (draft.isNotBlank()) CyberCyan else Color.White.copy(alpha = 0.1f))
          .testTag("direct_chat_send_btn"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Send,
          contentDescription = "Send direct message",
          tint = if (draft.isNotBlank()) VoidObsidian else TextMuted,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
