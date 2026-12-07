package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RoomCategory
import com.example.data.model.VoiceRoom
import com.example.ui.components.AnimatedEqualizerBars
import com.example.ui.components.CurrencyPill
import com.example.ui.components.GlassSurfaceBox
import com.example.ui.components.RoomTagBadge
import com.example.ui.components.UserAvatarCircle
import com.example.ui.components.formatCompactCount
import com.example.ui.state.OyeVibeUiState
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NeonPrimaryGradient
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian

@Composable
fun HomeScreen(
  state: OyeVibeUiState,
  onSelectCategory: (RoomCategory) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onJoinRoom: (VoiceRoom) -> Unit,
  onOpenWallet: () -> Unit,
  onOpenCreateRoom: () -> Unit,
  onOpenGamesHub: () -> Unit,
  onOpenFriendsChat: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val rooms = state.filteredRooms
  val spotlightRoom = state.rooms.maxByOrNull { it.listenerCount }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      HomeTopBar(
        coinsBalance = state.currentUser.coinsBalance,
        onOpenWallet = onOpenWallet,
      )
    }

    item {
      SearchRoomsBar(
        query = state.searchQuery,
        onQueryChange = onSearchQueryChange,
      )
    }

    item {
      CategoryFilterRow(
        selectedCategory = state.selectedCategory,
        onSelectCategory = onSelectCategory,
      )
    }

    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(
              Brush.horizontalGradient(
                listOf(GoldCoin.copy(alpha = 0.22f), ElectricPink.copy(alpha = 0.22f))
              )
            )
            .border(1.dp, GoldCoin.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenGamesHub)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("home_arcade_games_btn"),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "🎮 6 Games Arcade",
              style = MaterialTheme.typography.labelLarge,
              color = GoldCoin,
              fontWeight = FontWeight.ExtraBold,
            )
            Text(
              text = "Greedy Lion, Teen Patti, Rocket...",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Box(
          modifier = Modifier
            .weight(0.92f)
            .clip(RoundedCornerShape(16.dp))
            .background(
              Brush.horizontalGradient(
                listOf(CyberCyan.copy(alpha = 0.20f), NeonPurple.copy(alpha = 0.22f))
              )
            )
            .border(1.dp, CyberCyan.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenFriendsChat)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("home_friends_chat_btn"),
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = "💬 Friends Chat",
              style = MaterialTheme.typography.labelLarge,
              color = CyberCyan,
              fontWeight = FontWeight.ExtraBold,
            )
            Text(
              text = "1-on-1 messages",
              style = MaterialTheme.typography.labelSmall,
              color = TextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }

    if (spotlightRoom != null && state.searchQuery.isBlank() && state.selectedCategory == RoomCategory.TRENDING) {
      item {
        SpotlightRoomHero(
          room = spotlightRoom,
          onClick = { onJoinRoom(spotlightRoom) },
        )
      }
    }

    item {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (state.selectedCategory == RoomCategory.TRENDING) "Live Voice Rooms" else "${state.selectedCategory.displayName} Rooms",
          style = MaterialTheme.typography.titleLarge,
          color = TextPrimary,
        )
        Text(
          text = "${rooms.size} active",
          style = MaterialTheme.typography.labelMedium,
          color = CyberCyan,
        )
      }
    }

    if (rooms.isEmpty()) {
      item {
        GlassSurfaceBox(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(text = "🎙️", fontSize = 36.sp)
            Text(
              text = if (state.rooms.isEmpty()) "No live voice rooms yet" else "No matching rooms right now",
              style = MaterialTheme.typography.titleMedium,
              color = TextPrimary,
            )
            Text(
              text = if (state.rooms.isEmpty()) {
                "Be the first host on OyeVibe! Start a live voice stage and invite friends."
              } else {
                "Try another category or launch your own live room!"
              },
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(NeonPrimaryGradient)
                .clickable(onClick = onOpenCreateRoom)
                .padding(horizontal = 22.dp, vertical = 12.dp)
                .testTag("empty_state_go_live_button"),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "🎙️ Go Live Now",
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }
    } else {
      items(rooms, key = { it.id }) { room ->
        VoiceRoomFeedCard(
          room = room,
          isActiveRoom = room.id == state.activeRoomId,
          onClick = { onJoinRoom(room) },
          modifier = Modifier.padding(horizontal = 16.dp),
        )
      }
    }
  }
}

@Composable
private fun HomeTopBar(
  coinsBalance: Int,
  onOpenWallet: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(12.dp))
          .background(Brush.linearGradient(listOf(NeonPurple, ElectricPink, CyberCyan))),
        contentAlignment = Alignment.Center,
      ) {
        Text(text = "🎙️", fontSize = 18.sp)
      }
      Column {
        Text(
          text = "OyeVibe",
          style = MaterialTheme.typography.headlineMedium,
          color = TextPrimary,
        )
        Text(
          text = "Live Audio Parties",
          style = MaterialTheme.typography.labelSmall,
          color = CyberCyan,
        )
      }
    }

    CurrencyPill(
      emoji = "🪙",
      amount = coinsBalance,
      accentColor = GoldCoin,
      modifier = Modifier
        .clickable(onClick = onOpenWallet)
        .testTag("home_wallet_pill"),
    )
  }
}

@Composable
private fun SearchRoomsBar(
  query: String,
  onQueryChange: (String) -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp)
      .height(48.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(DeepSpaceSurface.copy(alpha = 0.9f))
      .border(1.dp, GlassBorder.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
      .padding(horizontal = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = Icons.Filled.Search,
      contentDescription = "Search rooms",
      tint = TextMuted,
      modifier = Modifier.size(20.dp),
    )
    Spacer(modifier = Modifier.width(10.dp))
    Box(modifier = Modifier.weight(1f)) {
      if (query.isEmpty()) {
        Text(
          text = "Search rooms, hosts, or Room ID...",
          style = MaterialTheme.typography.bodyMedium,
          color = TextMuted,
        )
      }
      BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
        cursorBrush = SolidColor(CyberCyan),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("home_search_input"),
      )
    }
    if (query.isNotEmpty()) {
      IconButton(
        onClick = { onQueryChange("") },
        modifier = Modifier.size(32.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Close,
          contentDescription = "Clear search",
          tint = TextSecondary,
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun CategoryFilterRow(
  selectedCategory: RoomCategory,
  onSelectCategory: (RoomCategory) -> Unit,
) {
  LazyRow(
    contentPadding = PaddingValues(horizontal = 16.dp),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    items(RoomCategory.entries) { category ->
      val selected = category == selectedCategory
      Row(
        modifier = Modifier
          .height(40.dp)
          .clip(RoundedCornerShape(50))
          .background(
            if (selected) NeonPrimaryGradient
            else Brush.horizontalGradient(listOf(GlassSurface, GlassSurface))
          )
          .border(
            width = 1.dp,
            color = if (selected) Color.Transparent else GlassBorder.copy(alpha = 0.4f),
            shape = RoundedCornerShape(50),
          )
          .clickable { onSelectCategory(category) }
          .padding(horizontal = 14.dp)
          .testTag("category_pill_${category.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(text = category.emoji, fontSize = 14.sp)
        Text(
          text = category.displayName,
          style = MaterialTheme.typography.labelLarge,
          color = if (selected) Color.White else TextSecondary,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
      }
    }
  }
}

@Composable
private fun SpotlightRoomHero(
  room: VoiceRoom,
  onClick: () -> Unit,
) {
  Box(
    modifier = Modifier
      .fillMaxWidth()
      .padding(horizontal = 16.dp)
      .height(176.dp)
      .clip(RoundedCornerShape(24.dp))
      .border(
        width = 1.2.dp,
        brush = Brush.linearGradient(listOf(CyberCyan, ElectricPink, NeonPurple)),
        shape = RoundedCornerShape(24.dp),
      )
      .clickable(onClick = onClick)
      .testTag("spotlight_room_card"),
  ) {
    Image(
      painter = painterResource(id = room.wallpaper.drawableRes),
      contentDescription = room.title,
      contentScale = ContentScale.Crop,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              VoidObsidian.copy(alpha = 0.25f),
              VoidObsidian.copy(alpha = 0.88f),
            )
          )
        ),
    )

    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      RoomTagBadge(tag = room.tag)
      Row(
        modifier = Modifier
          .clip(RoundedCornerShape(50))
          .background(VoidObsidian.copy(alpha = 0.65f))
          .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
      ) {
        AnimatedEqualizerBars(isPlaying = true, barColor = CyberCyan, barHeight = 11.dp)
        Text(
          text = "${formatCompactCount(room.listenerCount)} listening",
          style = MaterialTheme.typography.labelMedium,
          color = TextPrimary,
        )
      }
    }

    Column(
      modifier = Modifier
        .align(Alignment.BottomStart)
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = "FEATURED STAGE",
        style = MaterialTheme.typography.labelSmall,
        color = CyberCyan,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = room.title,
        style = MaterialTheme.typography.titleLarge,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        UserAvatarCircle(user = room.host, size = 28.dp, emojiSize = 14.sp, isSpeaking = true)
        Text(
          text = "Host: ${room.host.name}",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
        Spacer(modifier = Modifier.weight(1f))
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(NeonPrimaryGradient)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
          Text(
            text = "Join Stage",
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
private fun VoiceRoomFeedCard(
  room: VoiceRoom,
  isActiveRoom: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val activeSpeakers = room.seats.mapNotNull { it.occupant }

  GlassSurfaceBox(
    modifier = modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .testTag("room_card_${room.id}"),
    borderBrush = if (isActiveRoom) {
      Brush.horizontalGradient(listOf(CyberCyan, ElectricPink))
    } else {
      Brush.linearGradient(listOf(GlassBorder.copy(alpha = 0.55f), Color(0x26A855F7)))
    },
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(96.dp)
          .clip(RoundedCornerShape(16.dp)),
      ) {
        Image(
          painter = painterResource(id = room.wallpaper.drawableRes),
          contentDescription = room.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(
              Brush.verticalGradient(
                listOf(Color.Transparent, VoidObsidian.copy(alpha = 0.75f))
              )
            ),
        )
        RoomTagBadge(
          tag = room.tag,
          modifier = Modifier
            .align(Alignment.TopStart)
            .padding(6.dp),
        )
        if (room.isPrivate) {
          Box(
            modifier = Modifier
              .align(Alignment.BottomEnd)
              .padding(6.dp)
              .size(24.dp)
              .clip(CircleShape)
              .background(VoidObsidian.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Filled.Lock,
              contentDescription = "Password protected",
              tint = GoldCoin,
              modifier = Modifier.size(13.dp),
            )
          }
        }
      }

      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "${room.category.emoji} ${room.category.displayName}",
            style = MaterialTheme.typography.labelSmall,
            color = CyberCyan,
            fontWeight = FontWeight.SemiBold,
          )
          if (isActiveRoom) {
            Text(
              text = "• YOU'RE IN",
              style = MaterialTheme.typography.labelSmall,
              color = ElectricPink,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Text(
          text = room.title,
          style = MaterialTheme.typography.titleMedium,
          color = TextPrimary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(NeonPurple.copy(alpha = 0.22f))
              .border(0.8.dp, NeonPurple.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
              .padding(horizontal = 6.dp, vertical = 2.dp),
          ) {
            Text(
              text = "HOST",
              style = MaterialTheme.typography.labelSmall,
              color = NeonPurple,
              fontWeight = FontWeight.Bold,
            )
          }
          Text(
            text = room.host.name,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Overlapping active speaker avatars
          Box(modifier = Modifier.height(26.dp)) {
            activeSpeakers.take(4).forEachIndexed { index, speaker ->
              UserAvatarCircle(
                user = speaker,
                size = 24.dp,
                emojiSize = 11.sp,
                modifier = Modifier.offset(x = (index * 16).dp),
              )
            }
          }

          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier
              .clip(RoundedCornerShape(50))
              .background(Color.White.copy(alpha = 0.08f))
              .padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Headphones,
              contentDescription = "Listeners",
              tint = CyberCyan,
              modifier = Modifier.size(13.dp),
            )
            Text(
              text = formatCompactCount(room.listenerCount),
              style = MaterialTheme.typography.labelMedium,
              color = TextPrimary,
            )
          }
        }
      }
    }
  }
}
