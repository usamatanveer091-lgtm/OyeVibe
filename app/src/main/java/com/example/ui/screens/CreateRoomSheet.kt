package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.RoomCategory
import com.example.data.model.RoomWallpaper
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.DeepSpaceSurface
import com.example.ui.theme.ElectricPink
import com.example.ui.theme.ElevatedCardSurface
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.NeonPrimaryGradient
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidObsidian

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateRoomSheet(
  onCreateRoom: (title: String, category: RoomCategory, wallpaper: RoomWallpaper, isPrivate: Boolean, password: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var title by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf(RoomCategory.MUSIC) }
  var selectedWallpaper by remember { mutableStateOf(RoomWallpaper.NEON_LOUNGE) }
  var isPrivate by remember { mutableStateOf(false) }
  var password by remember { mutableStateOf("1234") }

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
        .navigationBarsPadding()
        .padding(horizontal = 18.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Launch Voice Room",
          style = MaterialTheme.typography.headlineSmall,
          color = TextPrimary,
        )
        Text(
          text = "Customize your live stage & invite friends",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
      }

      // Room Title Input
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Room Title") },
        placeholder = { Text("e.g., Late Night Acoustic Vibes 🎸") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = CyberCyan,
          unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
          focusedTextColor = TextPrimary,
          unfocusedTextColor = TextPrimary,
          focusedLabelColor = CyberCyan,
          unfocusedLabelColor = TextSecondary,
          cursorColor = CyberCyan,
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("create_room_title_input"),
      )

      // Category Selector
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Category",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          RoomCategory.entries.forEach { category ->
            val selected = category == selectedCategory
            Row(
              modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(
                  if (selected) NeonPrimaryGradient
                  else Brush.horizontalGradient(listOf(ElevatedCardSurface, ElevatedCardSurface))
                )
                .border(
                  1.dp,
                  if (selected) Color.Transparent else GlassBorder.copy(alpha = 0.35f),
                  RoundedCornerShape(50),
                )
                .clickable { selectedCategory = category }
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("create_category_${category.name.lowercase()}"),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Text(text = category.emoji, fontSize = 13.sp)
              Text(
                text = category.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else TextSecondary,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
        }
      }

      // Background Wallpaper Theme Selector
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Stage Theme & Wallpaper",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
        )
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          contentPadding = PaddingValues(vertical = 2.dp),
        ) {
          items(RoomWallpaper.entries) { wp ->
            val selected = wp == selectedWallpaper
            Box(
              modifier = Modifier
                .width(126.dp)
                .height(82.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(
                  width = if (selected) 2.dp else 1.dp,
                  color = if (selected) CyberCyan else GlassBorder.copy(alpha = 0.35f),
                  shape = RoundedCornerShape(16.dp),
                )
                .clickable { selectedWallpaper = wp }
                .testTag("create_wallpaper_${wp.id}"),
            ) {
              Image(
                painter = painterResource(id = wp.drawableRes),
                contentDescription = wp.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
              )
              Box(
                modifier = Modifier
                  .fillMaxSize()
                  .background(
                    Brush.verticalGradient(
                      listOf(Color.Transparent, VoidObsidian.copy(alpha = 0.85f))
                    )
                  ),
              )
              if (selected) {
                Icon(
                  imageVector = Icons.Filled.CheckCircle,
                  contentDescription = "Selected wallpaper",
                  tint = CyberCyan,
                  modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(20.dp),
                )
              }
              Text(
                text = wp.label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                  .align(Alignment.BottomStart)
                  .padding(8.dp),
              )
            }
          }
        }
      }

      // Privacy Selector
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Room Privacy",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PrivacyOptionCard(
            title = "Public",
            subtitle = "Anyone can join",
            icon = Icons.Filled.Public,
            selected = !isPrivate,
            accent = CyberCyan,
            onClick = { isPrivate = false },
            modifier = Modifier
              .weight(1f)
              .testTag("privacy_public"),
          )
          PrivacyOptionCard(
            title = "Locked PIN",
            subtitle = "Password entry",
            icon = Icons.Filled.Lock,
            selected = isPrivate,
            accent = GoldCoin,
            onClick = { isPrivate = true },
            modifier = Modifier
              .weight(1f)
              .testTag("privacy_private"),
          )
        }

        if (isPrivate) {
          OutlinedTextField(
            value = password,
            onValueChange = { if (it.length <= 8) password = it },
            label = { Text("Room Passcode (PIN)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = GoldCoin,
              unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
              focusedTextColor = TextPrimary,
              unfocusedTextColor = TextPrimary,
              focusedLabelColor = GoldCoin,
              unfocusedLabelColor = TextSecondary,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("create_room_pin_input"),
          )
        }
      }

      // Launch CTA
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .clip(RoundedCornerShape(18.dp))
          .background(Brush.horizontalGradient(listOf(NeonPurple, ElectricPink, CyberCyan)))
          .clickable {
            onCreateRoom(title, selectedCategory, selectedWallpaper, isPrivate, password)
          }
          .testTag("launch_room_cta_button"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "🎙️  Go Live Now",
          style = MaterialTheme.typography.titleMedium,
          color = Color.White,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun PrivacyOptionCard(
  title: String,
  subtitle: String,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  selected: Boolean,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .background(if (selected) accent.copy(alpha = 0.16f) else ElevatedCardSurface)
      .border(
        1.2.dp,
        if (selected) accent else GlassBorder.copy(alpha = 0.3f),
        RoundedCornerShape(16.dp),
      )
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = title,
      tint = if (selected) accent else TextMuted,
      modifier = Modifier.size(20.dp),
    )
    Column {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = TextPrimary,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = TextSecondary,
      )
    }
  }
}
