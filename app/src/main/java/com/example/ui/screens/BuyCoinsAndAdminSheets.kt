package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SupportAgent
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
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CoinPackage
import com.example.data.model.DepositCurrency
import com.example.data.model.DepositRequest
import com.example.data.model.DepositStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.WalletSheetTab
import com.example.data.model.WithdrawPreset
import com.example.data.model.WithdrawRequest
import com.example.data.model.WithdrawStatus
import com.example.data.model.calculateWithdrawPkr
import com.example.ui.components.CurrencyPill
import com.example.ui.components.GlassSurfaceBox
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
import com.example.ui.theme.LiveCrimson
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyCoinsSheet(
  state: OyeVibeUiState,
  onSelectWalletTab: (WalletSheetTab) -> Unit,
  onSubmitDeposit: (CoinPackage, PaymentMethod, String, String) -> Unit,
  onSubmitWithdraw: (DepositCurrency, Int, PaymentMethod, String, String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val context = LocalContext.current
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current
  var supportError by remember { mutableStateOf<String?>(null) }

  var selectedCurrency by remember { mutableStateOf(DepositCurrency.COINS) }
  val filteredPackages = remember(state.coinPackages, selectedCurrency) {
    state.coinPackages.filter { it.currency == selectedCurrency }
  }
  var selectedPackage by remember(filteredPackages) { mutableStateOf(filteredPackages.firstOrNull()) }
  var selectedMethod by remember { mutableStateOf(PaymentMethod.JAZZCASH) }
  var senderPhone by remember { mutableStateOf("") }
  var transactionId by remember { mutableStateOf("") }
  var copiedNotice by remember { mutableStateOf<String?>(null) }
  var lastHistoryCount by remember { mutableStateOf(state.myDepositRequests.size) }

  // Withdraw tab form state
  var withdrawCurrency by remember { mutableStateOf(DepositCurrency.DIAMONDS) }
  var withdrawAmountText by remember { mutableStateOf("250") }
  var withdrawMethod by remember { mutableStateOf(PaymentMethod.JAZZCASH) }
  var withdrawAccountTitle by remember { mutableStateOf(state.currentUser.name) }
  var withdrawAccountNumber by remember { mutableStateOf("") }
  var lastWithdrawCount by remember { mutableStateOf(state.myWithdrawRequests.size) }

  LaunchedEffect(state.myDepositRequests.size) {
    if (state.myDepositRequests.size > lastHistoryCount) {
      senderPhone = ""
      transactionId = ""
    }
    lastHistoryCount = state.myDepositRequests.size
  }

  LaunchedEffect(state.myWithdrawRequests.size) {
    if (state.myWithdrawRequests.size > lastWithdrawCount) {
      withdrawAccountNumber = ""
    }
    lastWithdrawCount = state.myWithdrawRequests.size
  }

  val config = state.depositConfig
  val accountTitle = when (selectedMethod) {
    PaymentMethod.JAZZCASH -> config.jazzcashTitle
    PaymentMethod.EASYPAISA -> config.easypaisaTitle
  }
  val accountNumber = when (selectedMethod) {
    PaymentMethod.JAZZCASH -> config.jazzcashNumber
    PaymentMethod.EASYPAISA -> config.easypaisaNumber
  }
  val hasValidSellerAccount = accountNumber.trim().isNotEmpty()
  val canSubmit = selectedPackage != null &&
    hasValidSellerAccount &&
    senderPhone.trim().length >= 7 &&
    transactionId.trim().length >= 4 &&
    !state.isSubmittingDeposit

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
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (state.walletSheetTab == WalletSheetTab.DEPOSIT) {
              "Buy Coins & Diamonds"
            } else {
              "Withdraw Cash (PKR)"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary,
          )
          Text(
            text = if (state.walletSheetTab == WalletSheetTab.DEPOSIT) {
              "Deposit via JazzCash or EasyPaisa"
            } else {
              "Cash out Diamonds or Coins to JazzCash / EasyPaisa"
            },
            style = MaterialTheme.typography.bodySmall,
            color = CyberCyan,
          )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          CurrencyPill(emoji = "🪙", amount = state.currentUser.coinsBalance, accentColor = GoldCoin)
          CurrencyPill(emoji = "💎", amount = state.currentUser.diamondsBalance, accentColor = DiamondBlue)
        }
      }

      // Top Wallet Tab Switcher: Deposit vs Withdraw
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        WalletSheetTab.entries.forEach { tab ->
          val isSelected = state.walletSheetTab == tab
          val accent = if (tab == WalletSheetTab.WITHDRAW) EmeraldLive else GoldCoin
          Box(
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(if (isSelected) accent.copy(alpha = 0.22f) else ElevatedCardSurface)
              .border(
                width = if (isSelected) 1.6.dp else 1.dp,
                color = if (isSelected) accent else GlassBorder.copy(alpha = 0.3f),
                shape = RoundedCornerShape(14.dp),
              )
              .clickable { onSelectWalletTab(tab) }
              .testTag("wallet_tab_${tab.name.lowercase()}"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = tab.label,
              style = MaterialTheme.typography.labelLarge,
              color = if (isSelected) accent else TextSecondary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      if (state.walletSheetTab == WalletSheetTab.DEPOSIT) {
      // Step 1: Choose Currency (Coins vs Diamonds) & Package
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "1. Select Coins or Diamonds",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          DepositCurrency.entries.forEach { currency ->
            val selected = selectedCurrency == currency
            val accent = if (currency == DepositCurrency.DIAMONDS) DiamondBlue else GoldCoin
            Row(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) accent.copy(alpha = 0.2f) else ElevatedCardSurface)
                .border(
                  width = if (selected) 1.5.dp else 1.dp,
                  color = if (selected) accent else GlassBorder.copy(alpha = 0.3f),
                  shape = RoundedCornerShape(14.dp),
                )
                .clickable { selectedCurrency = currency }
                .testTag("deposit_currency_${currency.name.lowercase()}"),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(text = currency.badgeEmoji, fontSize = 16.sp)
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = currency.label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accent else TextSecondary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
        filteredPackages.chunked(2).forEach { rowPackages ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            rowPackages.forEach { pkg ->
              val isSelected = selectedPackage?.id == pkg.id
              CoinPackageCard(
                pkg = pkg,
                selected = isSelected,
                onClick = { selectedPackage = pkg },
                modifier = Modifier
                  .weight(1f)
                  .testTag("coin_pkg_${pkg.id}"),
              )
            }
            if (rowPackages.size == 1) {
              Spacer(modifier = Modifier.weight(1f))
            }
          }
        }
      }

      // Step 2: Choose Payment Method & Copy Seller Account
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "2. Send Payment to Owner Account",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          PaymentMethod.entries.forEach { method ->
            val selected = selectedMethod == method
            val accent = if (method == PaymentMethod.JAZZCASH) AmberWarm else EmeraldLive
            Row(
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) accent.copy(alpha = 0.2f) else ElevatedCardSurface)
                .border(
                  width = if (selected) 1.5.dp else 1.dp,
                  color = if (selected) accent else GlassBorder.copy(alpha = 0.3f),
                  shape = RoundedCornerShape(14.dp),
                )
                .clickable {
                  selectedMethod = method
                  copiedNotice = null
                }
                .testTag("payment_method_${method.name.lowercase()}"),
              horizontalArrangement = Arrangement.Center,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(text = method.badgeEmoji, fontSize = 16.sp)
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = method.displayName,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }

        val methodAccent = if (selectedMethod == PaymentMethod.JAZZCASH) AmberWarm else EmeraldLive
        GlassSurfaceBox(
          modifier = Modifier.fillMaxWidth(),
          borderBrush = Brush.horizontalGradient(listOf(methodAccent.copy(alpha = 0.7f), CyberCyan.copy(alpha = 0.5f))),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (hasValidSellerAccount) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${selectedMethod.displayName} Account",
                    style = MaterialTheme.typography.labelSmall,
                    color = methodAccent,
                    fontWeight = FontWeight.Bold,
                  )
                  if (accountTitle.isNotBlank()) {
                    Text(
                      text = accountTitle,
                      style = MaterialTheme.typography.titleSmall,
                      color = TextPrimary,
                    )
                  }
                  Text(
                    text = accountNumber,
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldCoin,
                    fontWeight = FontWeight.Bold,
                  )
                }

                Box(
                  modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(methodAccent.copy(alpha = 0.2f))
                    .border(1.dp, methodAccent.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .clickable {
                      clipboardManager.setText(AnnotatedString(accountNumber))
                      copiedNotice = "${selectedMethod.displayName} number copied!"
                    }
                    .padding(horizontal = 12.dp)
                    .testTag("copy_seller_number_button"),
                  contentAlignment = Alignment.Center,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.ContentCopy,
                      contentDescription = "Copy account number",
                      tint = methodAccent,
                      modifier = Modifier.size(16.dp),
                    )
                    Text(
                      text = "Copy",
                      style = MaterialTheme.typography.labelMedium,
                      color = TextPrimary,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }

              if (copiedNotice != null) {
                Text(
                  text = copiedNotice ?: "",
                  style = MaterialTheme.typography.labelSmall,
                  color = EmeraldLive,
                  fontWeight = FontWeight.SemiBold,
                )
              }

              selectedPackage?.let { pkg ->
                Text(
                  text = "Send Rs. ${formatInteger(pkg.pricePkr)} for ${formatInteger(pkg.coins)} ${pkg.currency.label}",
                  style = MaterialTheme.typography.labelMedium,
                  color = CyberCyan,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            } else {
              Text(
                text = "Owner has not added a ${selectedMethod.displayName} number yet. Try the other method or check back soon.",
                style = MaterialTheme.typography.bodySmall,
                color = AmberWarm,
              )
            }

            Text(
              text = config.instructions,
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
            )
          }
        }
      }

      // Step 3: Submit Deposit Proof
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "3. Enter Payment Proof",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
        )

        OutlinedTextField(
          value = senderPhone,
          onValueChange = { if (it.length <= 20) senderPhone = it },
          label = { Text("Your ${selectedMethod.displayName} Number") },
          placeholder = { Text("e.g., 03001234567") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CyberCyan,
            unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            focusedLabelColor = CyberCyan,
            unfocusedLabelColor = TextSecondary,
          ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("deposit_sender_phone_input"),
        )

        OutlinedTextField(
          value = transactionId,
          onValueChange = { if (it.length <= 40) transactionId = it },
          label = { Text("Transaction ID (TID)") },
          placeholder = { Text("e.g., 82910475612") },
          singleLine = true,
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
            .testTag("deposit_tid_input"),
        )

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
              if (canSubmit) GoldGradient
              else Brush.horizontalGradient(listOf(ElevatedCardSurface, ElevatedCardSurface))
            )
            .border(
              1.dp,
              if (canSubmit) Color.Transparent else GlassBorder.copy(alpha = 0.3f),
              RoundedCornerShape(16.dp),
            )
            .clickable(enabled = canSubmit) {
              selectedPackage?.let { pkg ->
                onSubmitDeposit(pkg, selectedMethod, senderPhone, transactionId)
              }
            }
            .testTag("submit_deposit_button"),
          contentAlignment = Alignment.Center,
        ) {
          if (state.isSubmittingDeposit) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = Color.Black,
              strokeWidth = 2.5.dp,
            )
          } else {
            Text(
              text = "Submit Deposit Request",
              style = MaterialTheme.typography.titleMedium,
              color = if (canSubmit) Color.Black else TextMuted,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      // Step 4: Buyer Deposit History
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "My Deposit Requests (${state.myDepositRequests.size})",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
        )
        if (state.myDepositRequests.isEmpty()) {
          GlassSurfaceBox(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = "No deposit requests yet. Submit your JazzCash / EasyPaisa TID above after sending payment.",
              style = MaterialTheme.typography.bodySmall,
              color = TextSecondary,
              modifier = Modifier.padding(14.dp),
            )
          }
        } else {
          state.myDepositRequests.forEach { req ->
            MyDepositHistoryCard(req)
          }
        }
      }
      } else {
        WithdrawCashSection(
          state = state,
          withdrawCurrency = withdrawCurrency,
          onSelectCurrency = { newCurr ->
            withdrawCurrency = newCurr
            withdrawAmountText = if (newCurr == DepositCurrency.DIAMONDS) "250" else "500"
          },
          withdrawAmountText = withdrawAmountText,
          onAmountChange = { withdrawAmountText = it },
          withdrawMethod = withdrawMethod,
          onSelectMethod = { withdrawMethod = it },
          accountTitle = withdrawAccountTitle,
          onAccountTitleChange = { withdrawAccountTitle = it },
          accountNumber = withdrawAccountNumber,
          onAccountNumberChange = { withdrawAccountNumber = it },
          onSubmitWithdraw = onSubmitWithdraw,
        )
      }

      // WhatsApp Customer Support Card
      GlassSurfaceBox(
        modifier = Modifier.fillMaxWidth(),
        borderBrush = Brush.horizontalGradient(listOf(EmeraldLive.copy(alpha = 0.7f), CyberCyan.copy(alpha = 0.4f))),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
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
                text = "WhatsApp Customer Support",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = if (config.whatsappSupportNumber.isNotBlank()) {
                  "Need help with Coins or Diamonds deposit? Chat on WhatsApp"
                } else {
                  "Owner will configure WhatsApp support number soon"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            }
          }

          if (supportError != null) {
            Text(
              text = supportError ?: "",
              style = MaterialTheme.typography.labelSmall,
              color = AmberWarm,
            )
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(
                if (config.whatsappSupportNumber.isNotBlank()) EmeraldLive
                else ElevatedCardSurface
              )
              .clickable(enabled = config.whatsappSupportNumber.isNotBlank()) {
                supportError = null
                val prefilled = "Assalam-o-Alaikum OyeVibe Support! My account is ${state.currentUser.name} (${state.currentUser.handle}). I need help with my Coins/Diamonds deposit."
                openWhatsAppSupport(
                  context = context,
                  rawPhone = config.whatsappSupportNumber,
                  message = prefilled,
                  onUnavailable = { err -> supportError = err },
                )
              }
              .testTag("buy_sheet_whatsapp_support_button"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = if (config.whatsappSupportNumber.isNotBlank()) {
                "💬 Contact WhatsApp Support"
              } else {
                "WhatsApp Support Unavailable"
              },
              style = MaterialTheme.typography.labelLarge,
              color = if (config.whatsappSupportNumber.isNotBlank()) Color.White else TextMuted,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CoinPackageCard(
  pkg: CoinPackage,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accent = if (pkg.currency == DepositCurrency.DIAMONDS) DiamondBlue else GoldCoin
  Column(
    modifier = modifier
      .clip(RoundedCornerShape(16.dp))
      .background(
        if (selected) accent.copy(alpha = 0.16f) else ElevatedCardSurface
      )
      .border(
        width = if (selected) 1.8.dp else 1.dp,
        color = if (selected) accent else GlassBorder.copy(alpha = 0.3f),
        shape = RoundedCornerShape(16.dp),
      )
      .clickable(onClick = onClick)
      .padding(12.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(text = pkg.currency.badgeEmoji, fontSize = 18.sp)
      if (!pkg.bonusLabel.isNullOrBlank()) {
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(ElectricPink.copy(alpha = 0.24f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        ) {
          Text(
            text = pkg.bonusLabel,
            style = MaterialTheme.typography.labelSmall,
            color = ElectricPink,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
    Text(
      text = "${formatInteger(pkg.coins)} ${pkg.currency.label}",
      style = MaterialTheme.typography.titleMedium,
      color = TextPrimary,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = "Rs. ${formatInteger(pkg.pricePkr)}",
      style = MaterialTheme.typography.labelLarge,
      color = accent,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun MyDepositHistoryCard(req: DepositRequest) {
  val statusColor = when (req.status) {
    DepositStatus.PENDING -> AmberWarm
    DepositStatus.APPROVED -> EmeraldLive
    DepositStatus.REJECTED -> LiveCrimson
  }

  GlassSurfaceBox(
    modifier = Modifier.fillMaxWidth(),
    borderBrush = Brush.horizontalGradient(listOf(statusColor.copy(alpha = 0.55f), GlassBorder)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${req.currency.badgeEmoji} ${formatInteger(req.coinsAmount)} ${req.currency.label} • Rs. ${formatInteger(req.pkrAmount)}",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(statusColor.copy(alpha = 0.18f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
          Text(
            text = req.status.label,
            style = MaterialTheme.typography.labelSmall,
            color = statusColor,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Text(
        text = "${req.method.badgeEmoji} ${req.method.displayName} • Sender: ${req.senderPhone} • TID: ${req.transactionId}",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
      )

      if (!req.adminNote.isNullOrBlank()) {
        Text(
          text = "Note: ${req.adminNote}",
          style = MaterialTheme.typography.labelSmall,
          color = statusColor,
        )
      }
    }
  }
}

private enum class AdminDeskTab {
  DEPOSITS,
  WITHDRAWS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCoinDeskSheet(
  state: OyeVibeUiState,
  onSaveDepositConfig: (
    jazzcashTitle: String,
    jazzcashNumber: String,
    easypaisaTitle: String,
    easypaisaNumber: String,
    whatsappSupportNumber: String,
    instructions: String,
  ) -> Unit,
  onReviewDeposit: (request: DepositRequest, approve: Boolean, adminNote: String) -> Unit,
  onReviewWithdraw: (request: WithdrawRequest, approve: Boolean, adminNote: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var activeAdminTab by remember { mutableStateOf(AdminDeskTab.DEPOSITS) }
  var showConfigEditor by remember {
    mutableStateOf(
      state.depositConfig.jazzcashNumber.isBlank() &&
        state.depositConfig.easypaisaNumber.isBlank() &&
        state.depositConfig.whatsappSupportNumber.isBlank()
    )
  }
  var jazzcashTitle by remember(state.depositConfig) { mutableStateOf(state.depositConfig.jazzcashTitle) }
  var jazzcashNumber by remember(state.depositConfig) { mutableStateOf(state.depositConfig.jazzcashNumber) }
  var easypaisaTitle by remember(state.depositConfig) { mutableStateOf(state.depositConfig.easypaisaTitle) }
  var easypaisaNumber by remember(state.depositConfig) { mutableStateOf(state.depositConfig.easypaisaNumber) }
  var whatsappSupportNumber by remember(state.depositConfig) { mutableStateOf(state.depositConfig.whatsappSupportNumber) }
  var instructions by remember(state.depositConfig) { mutableStateOf(state.depositConfig.instructions) }
  var showPendingOnly by remember { mutableStateOf(true) }

  val pendingCount = state.adminDepositRequests.count { it.status == DepositStatus.PENDING }
  val pendingWithdrawCount = state.adminWithdrawRequests.count { it.status == WithdrawStatus.PENDING }
  val visibleRequests = if (showPendingOnly) {
    state.adminDepositRequests.filter { it.status == DepositStatus.PENDING }
  } else {
    state.adminDepositRequests
  }
  val visibleWithdraws = if (showPendingOnly) {
    state.adminWithdrawRequests.filter { it.status == WithdrawStatus.PENDING }
  } else {
    state.adminWithdrawRequests
  }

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
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.AdminPanelSettings,
            contentDescription = "Admin Coin Desk",
            tint = GoldCoin,
            modifier = Modifier.size(28.dp),
          )
          Column {
            Text(
              text = "Admin Coin Desk",
              style = MaterialTheme.typography.headlineSmall,
              color = TextPrimary,
            )
            Text(
              text = "$pendingCount deposit${if (pendingCount == 1) "" else "s"} • $pendingWithdrawCount withdraw${if (pendingWithdrawCount == 1) "" else "s"} pending",
              style = MaterialTheme.typography.bodySmall,
              color = if (pendingCount + pendingWithdrawCount > 0) AmberWarm else EmeraldLive,
            )
          }
        }
        IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
          Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextSecondary)
        }
      }

      // Section A: Seller JazzCash / EasyPaisa Account Settings
      GlassSurfaceBox(
        modifier = Modifier.fillMaxWidth(),
        borderBrush = Brush.horizontalGradient(listOf(GoldCoin.copy(alpha = 0.6f), CyberCyan.copy(alpha = 0.4f))),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { showConfigEditor = !showConfigEditor },
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Your JazzCash & EasyPaisa Numbers",
                style = MaterialTheme.typography.titleSmall,
                color = GoldCoin,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = if (showConfigEditor) "Buyers will pay to these numbers" else "Tap to edit receiving accounts",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
              )
            }
            Icon(
              imageVector = if (showConfigEditor) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
              contentDescription = "Toggle account editor",
              tint = CyberCyan,
            )
          }

          if (showConfigEditor) {
            OutlinedTextField(
              value = jazzcashTitle,
              onValueChange = { if (it.length <= 60) jazzcashTitle = it },
              label = { Text("JazzCash Account Name") },
              singleLine = true,
              colors = adminTextFieldColors(AmberWarm),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_jazzcash_title_input"),
            )
            OutlinedTextField(
              value = jazzcashNumber,
              onValueChange = { if (it.length <= 24) jazzcashNumber = it },
              label = { Text("JazzCash Number") },
              placeholder = { Text("03XX-XXXXXXX") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              colors = adminTextFieldColors(AmberWarm),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_jazzcash_number_input"),
            )
            OutlinedTextField(
              value = easypaisaTitle,
              onValueChange = { if (it.length <= 60) easypaisaTitle = it },
              label = { Text("EasyPaisa Account Name") },
              singleLine = true,
              colors = adminTextFieldColors(EmeraldLive),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_easypaisa_title_input"),
            )
            OutlinedTextField(
              value = easypaisaNumber,
              onValueChange = { if (it.length <= 24) easypaisaNumber = it },
              label = { Text("EasyPaisa Number") },
              placeholder = { Text("03XX-XXXXXXX") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              colors = adminTextFieldColors(EmeraldLive),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_easypaisa_number_input"),
            )
            OutlinedTextField(
              value = whatsappSupportNumber,
              onValueChange = { if (it.length <= 24) whatsappSupportNumber = it },
              label = { Text("WhatsApp Support Number") },
              placeholder = { Text("03XX-XXXXXXX or +923XX...") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              colors = adminTextFieldColors(EmeraldLive),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_whatsapp_support_input"),
            )
            OutlinedTextField(
              value = instructions,
              onValueChange = { if (it.length <= 300) instructions = it },
              label = { Text("Instructions for Buyers") },
              maxLines = 3,
              colors = adminTextFieldColors(CyberCyan),
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_instructions_input"),
            )

            Button(
              onClick = {
                onSaveDepositConfig(
                  jazzcashTitle,
                  jazzcashNumber,
                  easypaisaTitle,
                  easypaisaNumber,
                  whatsappSupportNumber,
                  instructions,
                )
              },
              enabled = !state.isSavingDepositConfig,
              colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_save_config_button"),
            ) {
              if (state.isSavingDepositConfig) {
                CircularProgressIndicator(
                  modifier = Modifier.size(20.dp),
                  color = Color.White,
                  strokeWidth = 2.dp,
                )
              } else {
                Text("Save Payment Numbers", color = Color.White, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      // Section B: Deposits vs Withdraws Queue Switcher
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        FilterChipButton(
          label = "📥 Deposits ($pendingCount)",
          selected = activeAdminTab == AdminDeskTab.DEPOSITS,
          accent = GoldCoin,
          onClick = { activeAdminTab = AdminDeskTab.DEPOSITS },
          modifier = Modifier.weight(1f),
        )
        FilterChipButton(
          label = "💸 Withdraws ($pendingWithdrawCount)",
          selected = activeAdminTab == AdminDeskTab.WITHDRAWS,
          accent = EmeraldLive,
          onClick = { activeAdminTab = AdminDeskTab.WITHDRAWS },
          modifier = Modifier.weight(1f),
        )
      }

      // Queue Pending vs All History Filter
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val currentPending = if (activeAdminTab == AdminDeskTab.DEPOSITS) pendingCount else pendingWithdrawCount
        val currentTotal = if (activeAdminTab == AdminDeskTab.DEPOSITS) {
          state.adminDepositRequests.size
        } else {
          state.adminWithdrawRequests.size
        }
        FilterChipButton(
          label = "Pending ($currentPending)",
          selected = showPendingOnly,
          accent = AmberWarm,
          onClick = { showPendingOnly = true },
          modifier = Modifier.weight(1f),
        )
        FilterChipButton(
          label = "All History ($currentTotal)",
          selected = !showPendingOnly,
          accent = CyberCyan,
          onClick = { showPendingOnly = false },
          modifier = Modifier.weight(1f),
        )
      }

      if (activeAdminTab == AdminDeskTab.DEPOSITS) {
        if (visibleRequests.isEmpty()) {
          GlassSurfaceBox(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = if (showPendingOnly) "No pending deposit requests right now." else "No deposit requests recorded yet.",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
              modifier = Modifier.padding(16.dp),
            )
          }
        } else {
          visibleRequests.forEach { req ->
            AdminDepositReviewCard(
              req = req,
              isReviewing = state.reviewingDepositId == req.id,
              onApprove = { note -> onReviewDeposit(req, true, note) },
              onReject = { note -> onReviewDeposit(req, false, note) },
            )
          }
        }
      } else {
        if (visibleWithdraws.isEmpty()) {
          GlassSurfaceBox(modifier = Modifier.fillMaxWidth()) {
            Text(
              text = if (showPendingOnly) "No pending withdraw requests right now." else "No withdraw requests recorded yet.",
              style = MaterialTheme.typography.bodyMedium,
              color = TextSecondary,
              modifier = Modifier.padding(16.dp),
            )
          }
        } else {
          visibleWithdraws.forEach { wd ->
            AdminWithdrawReviewCard(
              req = wd,
              isReviewing = state.reviewingWithdrawId == wd.id,
              onApprovePaid = { note -> onReviewWithdraw(wd, true, note) },
              onRejectRefund = { note -> onReviewWithdraw(wd, false, note) },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FilterChipButton(
  label: String,
  selected: Boolean,
  accent: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .height(48.dp)
      .clip(RoundedCornerShape(14.dp))
      .background(if (selected) accent.copy(alpha = 0.22f) else ElevatedCardSurface)
      .border(
        1.dp,
        if (selected) accent else GlassBorder.copy(alpha = 0.3f),
        RoundedCornerShape(14.dp),
      )
      .clickable(onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      color = if (selected) accent else TextSecondary,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun AdminDepositReviewCard(
  req: DepositRequest,
  isReviewing: Boolean,
  onApprove: (String) -> Unit,
  onReject: (String) -> Unit,
) {
  var note by remember(req.id) { mutableStateOf("") }
  val statusColor = when (req.status) {
    DepositStatus.PENDING -> AmberWarm
    DepositStatus.APPROVED -> EmeraldLive
    DepositStatus.REJECTED -> LiveCrimson
  }

  GlassSurfaceBox(
    modifier = Modifier.fillMaxWidth(),
    borderBrush = Brush.horizontalGradient(listOf(statusColor.copy(alpha = 0.65f), GlassBorder)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${req.userName} (${req.userHandle})",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          val currencyAccent = if (req.currency == DepositCurrency.DIAMONDS) DiamondBlue else GoldCoin
          Text(
            text = "${req.currency.badgeEmoji} ${formatInteger(req.coinsAmount)} ${req.currency.label} • Rs. ${formatInteger(req.pkrAmount)}",
            style = MaterialTheme.typography.titleMedium,
            color = currencyAccent,
            fontWeight = FontWeight.Bold,
          )
        }
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(statusColor.copy(alpha = 0.18f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        ) {
          Text(
            text = req.status.label,
            style = MaterialTheme.typography.labelSmall,
            color = statusColor,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Text(
        text = "${req.method.badgeEmoji} ${req.method.displayName}  •  Sender: ${req.senderPhone}",
        style = MaterialTheme.typography.bodySmall,
        color = TextPrimary,
      )
      Text(
        text = "TID: ${req.transactionId}",
        style = MaterialTheme.typography.labelLarge,
        color = CyberCyan,
        fontWeight = FontWeight.Bold,
      )

      if (req.status == DepositStatus.PENDING) {
        OutlinedTextField(
          value = note,
          onValueChange = { if (it.length <= 120) note = it },
          label = { Text("Admin Note (Optional)") },
          singleLine = true,
          colors = adminTextFieldColors(CyberCyan),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { onReject(note) },
            enabled = !isReviewing,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("admin_reject_${req.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.Close,
              contentDescription = "Reject deposit",
              tint = LiveCrimson,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reject", color = LiveCrimson, fontWeight = FontWeight.Bold)
          }

          Button(
            onClick = { onApprove(note) },
            enabled = !isReviewing,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1.6f)
              .height(48.dp)
              .testTag("admin_approve_${req.id}"),
          ) {
            if (isReviewing) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color.White,
                strokeWidth = 2.dp,
              )
            } else {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = "Approve & send ${req.currency.label}",
                tint = Color.White,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Approve & Send ${req.currency.label}", color = Color.White, fontWeight = FontWeight.Bold)
            }
          }
        }
      } else if (!req.adminNote.isNullOrBlank()) {
        Text(
          text = "Note: ${req.adminNote}",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
      }
    }
  }
}

@Composable
private fun adminTextFieldColors(accent: Color) = OutlinedTextFieldDefaults.colors(
  focusedBorderColor = accent,
  unfocusedBorderColor = GlassBorder.copy(alpha = 0.4f),
  focusedTextColor = TextPrimary,
  unfocusedTextColor = TextPrimary,
  focusedLabelColor = accent,
  unfocusedLabelColor = TextSecondary,
)

private fun formatInteger(value: Int): String {
  return NumberFormat.getIntegerInstance(Locale.US).format(value)
}

fun openWhatsAppSupport(
  context: Context,
  rawPhone: String,
  message: String,
  onUnavailable: (String) -> Unit,
) {
  val digitsOnly = rawPhone.filter { it.isDigit() }
  val international = when {
    digitsOnly.startsWith("03") && digitsOnly.length == 11 -> "92" + digitsOnly.drop(1)
    digitsOnly.startsWith("00") && digitsOnly.length > 4 -> digitsOnly.drop(2)
    else -> digitsOnly
  }
  if (international.length < 10) {
    onUnavailable("Invalid WhatsApp support number configured.")
    return
  }
  val url = "https://wa.me/$international?text=${Uri.encode(message)}"
  try {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
  } catch (_: Exception) {
    onUnavailable("Unable to open WhatsApp. Support number: $rawPhone")
  }
}

@Composable
private fun WithdrawCashSection(
  state: OyeVibeUiState,
  withdrawCurrency: DepositCurrency,
  onSelectCurrency: (DepositCurrency) -> Unit,
  withdrawAmountText: String,
  onAmountChange: (String) -> Unit,
  withdrawMethod: PaymentMethod,
  onSelectMethod: (PaymentMethod) -> Unit,
  accountTitle: String,
  onAccountTitleChange: (String) -> Unit,
  accountNumber: String,
  onAccountNumberChange: (String) -> Unit,
  onSubmitWithdraw: (DepositCurrency, Int, PaymentMethod, String, String) -> Unit,
) {
  val availableBalance = if (withdrawCurrency == DepositCurrency.DIAMONDS) {
    state.currentUser.diamondsBalance
  } else {
    state.currentUser.coinsBalance
  }
  val minAmount = if (withdrawCurrency == DepositCurrency.DIAMONDS) 250 else 500
  val parsedAmount = withdrawAmountText.trim().toIntOrNull() ?: 0
  val pkrPayout = calculateWithdrawPkr(parsedAmount, withdrawCurrency)
  val presets = remember(state.withdrawPresets, withdrawCurrency) {
    state.withdrawPresets.filter { it.currency == withdrawCurrency }
  }
  val hasEnoughBalance = parsedAmount in minAmount..availableBalance
  val canSubmitWithdraw = hasEnoughBalance &&
    pkrPayout >= 50 &&
    accountTitle.trim().length >= 2 &&
    accountNumber.trim().length >= 7 &&
    !state.isSubmittingWithdraw

  // 1. Select Currency & Withdraw Amount
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(
      text = "1. Select Currency & Withdraw Amount",
      style = MaterialTheme.typography.titleSmall,
      color = TextPrimary,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      listOf(DepositCurrency.DIAMONDS, DepositCurrency.COINS).forEach { currency ->
        val selected = withdrawCurrency == currency
        val accent = if (currency == DepositCurrency.DIAMONDS) DiamondBlue else GoldCoin
        val bal = if (currency == DepositCurrency.DIAMONDS) {
          state.currentUser.diamondsBalance
        } else {
          state.currentUser.coinsBalance
        }
        Column(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else ElevatedCardSurface)
            .border(
              width = if (selected) 1.5.dp else 1.dp,
              color = if (selected) accent else GlassBorder.copy(alpha = 0.3f),
              shape = RoundedCornerShape(14.dp),
            )
            .clickable { onSelectCurrency(currency) }
            .padding(10.dp)
            .testTag("withdraw_currency_${currency.name.lowercase()}"),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Text(
            text = "${currency.badgeEmoji} ${currency.label}",
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) accent else TextSecondary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Avail: ${formatInteger(bal)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextPrimary,
          )
        }
      }
    }

    presets.chunked(2).forEach { rowPresets ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        rowPresets.forEach { preset ->
          val selected = parsedAmount == preset.amount
          val accent = if (preset.currency == DepositCurrency.DIAMONDS) DiamondBlue else GoldCoin
          Column(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(14.dp))
              .background(if (selected) accent.copy(alpha = 0.18f) else ElevatedCardSurface)
              .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = if (selected) accent else GlassBorder.copy(alpha = 0.3f),
                shape = RoundedCornerShape(14.dp),
              )
              .clickable { onAmountChange(preset.amount.toString()) }
              .padding(11.dp)
              .testTag("withdraw_preset_${preset.id}"),
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            Text(
              text = "${preset.currency.badgeEmoji} ${formatInteger(preset.amount)}",
              style = MaterialTheme.typography.titleSmall,
              color = TextPrimary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Get Rs. ${formatInteger(preset.pkrAmount)}",
              style = MaterialTheme.typography.labelMedium,
              color = EmeraldLive,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        if (rowPresets.size == 1) {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }

    OutlinedTextField(
      value = withdrawAmountText,
      onValueChange = { raw ->
        val digits = raw.filter { it.isDigit() }.take(7)
        onAmountChange(digits)
      },
      label = { Text("${withdrawCurrency.label} to Withdraw (Min $minAmount)") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      colors = adminTextFieldColors(if (withdrawCurrency == DepositCurrency.DIAMONDS) DiamondBlue else GoldCoin),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("withdraw_amount_input"),
    )

    GlassSurfaceBox(
      modifier = Modifier.fillMaxWidth(),
      borderBrush = Brush.horizontalGradient(listOf(EmeraldLive.copy(alpha = 0.65f), CyberCyan.copy(alpha = 0.45f))),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = if (parsedAmount < minAmount) {
            "Minimum withdraw: $minAmount ${withdrawCurrency.label}"
          } else if (parsedAmount > availableBalance) {
            "Not enough ${withdrawCurrency.label} (${formatInteger(availableBalance)} left)"
          } else {
            "You will receive"
          },
          style = MaterialTheme.typography.labelMedium,
          color = if (!hasEnoughBalance && parsedAmount > 0) LiveCrimson else TextSecondary,
        )
        Text(
          text = "Rs. ${formatInteger(pkrPayout)}",
          style = MaterialTheme.typography.titleLarge,
          color = EmeraldLive,
          fontWeight = FontWeight.ExtraBold,
        )
      }
    }
  }

  // 2. Choose JazzCash or EasyPaisa Payout Account
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(
      text = "2. Enter Your JazzCash / EasyPaisa Account",
      style = MaterialTheme.typography.titleSmall,
      color = TextPrimary,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      PaymentMethod.entries.forEach { method ->
        val selected = withdrawMethod == method
        val accent = if (method == PaymentMethod.JAZZCASH) AmberWarm else EmeraldLive
        Row(
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) accent.copy(alpha = 0.2f) else ElevatedCardSurface)
            .border(
              width = if (selected) 1.5.dp else 1.dp,
              color = if (selected) accent else GlassBorder.copy(alpha = 0.3f),
              shape = RoundedCornerShape(14.dp),
            )
            .clickable { onSelectMethod(method) }
            .testTag("withdraw_method_${method.name.lowercase()}"),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(text = method.badgeEmoji, fontSize = 16.sp)
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = method.displayName,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) TextPrimary else TextSecondary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    OutlinedTextField(
      value = accountTitle,
      onValueChange = { if (it.length <= 60) onAccountTitleChange(it) },
      label = { Text("${withdrawMethod.displayName} Account Name") },
      placeholder = { Text("e.g., Muhammad Ali") },
      singleLine = true,
      colors = adminTextFieldColors(CyberCyan),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("withdraw_account_title_input"),
    )

    OutlinedTextField(
      value = accountNumber,
      onValueChange = { if (it.length <= 24) onAccountNumberChange(it) },
      label = { Text("Your ${withdrawMethod.displayName} Mobile Number") },
      placeholder = { Text("e.g., 03001234567") },
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
      colors = adminTextFieldColors(EmeraldLive),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier
        .fillMaxWidth()
        .testTag("withdraw_account_number_input"),
    )

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(52.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(
          if (canSubmitWithdraw) Brush.horizontalGradient(listOf(EmeraldLive, CyberCyan))
          else Brush.horizontalGradient(listOf(ElevatedCardSurface, ElevatedCardSurface))
        )
        .border(
          1.dp,
          if (canSubmitWithdraw) Color.Transparent else GlassBorder.copy(alpha = 0.3f),
          RoundedCornerShape(16.dp),
        )
        .clickable(enabled = canSubmitWithdraw) {
          onSubmitWithdraw(
            withdrawCurrency,
            parsedAmount,
            withdrawMethod,
            accountTitle,
            accountNumber,
          )
        }
        .testTag("submit_withdraw_button"),
      contentAlignment = Alignment.Center,
    ) {
      if (state.isSubmittingWithdraw) {
        CircularProgressIndicator(
          modifier = Modifier.size(22.dp),
          color = Color.Black,
          strokeWidth = 2.5.dp,
        )
      } else {
        Text(
          text = if (pkrPayout >= 50) {
            "Withdraw Rs. ${formatInteger(pkrPayout)} via ${withdrawMethod.displayName}"
          } else {
            "Submit Withdraw Request"
          },
          style = MaterialTheme.typography.titleMedium,
          color = if (canSubmitWithdraw) Color.Black else TextMuted,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }

  // 3. My Withdraw Requests History
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(
      text = "My Withdraw Requests (${state.myWithdrawRequests.size})",
      style = MaterialTheme.typography.titleSmall,
      color = TextPrimary,
    )
    if (state.myWithdrawRequests.isEmpty()) {
      GlassSurfaceBox(modifier = Modifier.fillMaxWidth()) {
        Text(
          text = "No withdraw requests yet. Cash out your Diamonds or Coins directly to JazzCash / EasyPaisa above.",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
          modifier = Modifier.padding(14.dp),
        )
      }
    } else {
      state.myWithdrawRequests.forEach { req ->
        MyWithdrawHistoryCard(req)
      }
    }
  }
}

@Composable
private fun MyWithdrawHistoryCard(req: WithdrawRequest) {
  val statusColor = when (req.status) {
    WithdrawStatus.PENDING -> AmberWarm
    WithdrawStatus.APPROVED -> EmeraldLive
    WithdrawStatus.REJECTED -> LiveCrimson
  }

  GlassSurfaceBox(
    modifier = Modifier.fillMaxWidth(),
    borderBrush = Brush.horizontalGradient(listOf(statusColor.copy(alpha = 0.55f), GlassBorder)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${req.currency.badgeEmoji} ${formatInteger(req.amount)} ${req.currency.label} ➜ Rs. ${formatInteger(req.pkrAmount)}",
          style = MaterialTheme.typography.titleSmall,
          color = TextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(statusColor.copy(alpha = 0.18f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        ) {
          Text(
            text = req.status.label,
            style = MaterialTheme.typography.labelSmall,
            color = statusColor,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Text(
        text = "${req.method.badgeEmoji} ${req.method.displayName} • ${req.accountTitle} (${req.accountNumber})",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
      )

      if (!req.adminNote.isNullOrBlank()) {
        Text(
          text = "Note: ${req.adminNote}",
          style = MaterialTheme.typography.labelSmall,
          color = statusColor,
        )
      }
    }
  }
}

@Composable
private fun AdminWithdrawReviewCard(
  req: WithdrawRequest,
  isReviewing: Boolean,
  onApprovePaid: (String) -> Unit,
  onRejectRefund: (String) -> Unit,
) {
  @Suppress("DEPRECATION")
  val clipboardManager = LocalClipboardManager.current
  var note by remember(req.id) { mutableStateOf("") }
  var copied by remember(req.id) { mutableStateOf(false) }
  val statusColor = when (req.status) {
    WithdrawStatus.PENDING -> AmberWarm
    WithdrawStatus.APPROVED -> EmeraldLive
    WithdrawStatus.REJECTED -> LiveCrimson
  }

  GlassSurfaceBox(
    modifier = Modifier.fillMaxWidth(),
    borderBrush = Brush.horizontalGradient(listOf(statusColor.copy(alpha = 0.65f), GlassBorder)),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${req.userName} (${req.userHandle})",
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "Pay Rs. ${formatInteger(req.pkrAmount)} (${req.currency.badgeEmoji} ${formatInteger(req.amount)} ${req.currency.label})",
            style = MaterialTheme.typography.titleMedium,
            color = EmeraldLive,
            fontWeight = FontWeight.Bold,
          )
        }
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(statusColor.copy(alpha = 0.18f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        ) {
          Text(
            text = req.status.label,
            style = MaterialTheme.typography.labelSmall,
            color = statusColor,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "${req.method.badgeEmoji} ${req.method.displayName} • ${req.accountTitle}",
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = req.accountNumber,
            style = MaterialTheme.typography.titleMedium,
            color = CyberCyan,
            fontWeight = FontWeight.Bold,
          )
        }
        OutlinedButton(
          onClick = {
            clipboardManager.setText(AnnotatedString(req.accountNumber))
            copied = true
          },
          shape = RoundedCornerShape(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = "Copy receiver number",
            tint = CyberCyan,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (copied) "Copied" else "Copy",
            color = CyberCyan,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      if (req.status == WithdrawStatus.PENDING) {
        OutlinedTextField(
          value = note,
          onValueChange = { if (it.length <= 120) note = it },
          label = { Text("Payout TID / Admin Note (Optional)") },
          singleLine = true,
          colors = adminTextFieldColors(CyberCyan),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        )

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { onRejectRefund(note) },
            enabled = !isReviewing,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("admin_reject_wd_${req.id}"),
          ) {
            Text("Reject & Refund", color = LiveCrimson, fontWeight = FontWeight.Bold)
          }

          Button(
            onClick = { onApprovePaid(note) },
            enabled = !isReviewing,
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldLive),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
              .weight(1.25f)
              .height(48.dp)
              .testTag("admin_approve_wd_${req.id}"),
          ) {
            if (isReviewing) {
              CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = Color.White,
                strokeWidth = 2.dp,
              )
            } else {
              Text("Mark Paid", color = Color.White, fontWeight = FontWeight.Bold)
            }
          }
        }
      } else if (!req.adminNote.isNullOrBlank()) {
        Text(
          text = "Note: ${req.adminNote}",
          style = MaterialTheme.typography.bodySmall,
          color = TextSecondary,
        )
      }
    }
  }
}
