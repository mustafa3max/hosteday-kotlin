package com.hosteday.sdk.sample.features.live_bidding.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hosteday.sdk.core.Hosteday
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors
import com.hosteday.sdk.sample.features.live_bidding.presentation.widgets.ActiveBiddersBar
import com.hosteday.sdk.sample.features.live_bidding.presentation.widgets.BiddingControls
import com.hosteday.sdk.sample.features.live_bidding.presentation.widgets.RealTimeLogsCard
import com.hosteday.sdk.sample.features.live_bidding.viewmodels.LiveBiddingViewModel
import com.hosteday.sdk.sample.shared.widgets.ErrorBox
import com.hosteday.sdk.sample.shared.widgets.SuccessBox
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveBiddingScreen(
    viewModel: LiveBiddingViewModel = viewModel()
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current

    val auctions by viewModel.auctions.collectAsState()
    val activeAuction by viewModel.activeAuction.collectAsState()
    val currentHighBid by viewModel.currentHighBid.collectAsState()
    val remainingSeconds by viewModel.remainingSeconds.collectAsState()
    val bidders by viewModel.bidders.collectAsState()
    val bidEvents by viewModel.bidEvents.collectAsState()
    val isConnected by viewModel.isConnected.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val errorMessage by viewModel.errorMessage.collectAsState()
    val successMessage by viewModel.successMessage.collectAsState()
    val currentUser by Hosteday.auth.userChanges.collectAsState()

    var auctionDropdownExpanded by remember { mutableStateOf(false) }

    val topEvent = bidEvents.firstOrNull()
    val leaderName = topEvent?.bidderName ?: activeAuction?.winnerName
    val leaderId = topEvent?.bidderId?.takeIf { it.isNotBlank() } ?: activeAuction?.winnerId
    val leaderBannerText = if (!leaderName.isNullOrBlank()) {
        "المتصدر الحالي: $leaderName"
    } else {
        "كن أول من يقدم عرضاً في المزاد"
    }

    val formattedCountdown = String.format(
        Locale.US,
        "%02d:%02d",
        remainingSeconds / 60,
        remainingSeconds % 60
    )

    val formattedPrice = if (currentHighBid % 1.0 == 0.0) {
        "$${currentHighBid.toLong()}"
    } else {
        "$${String.format(Locale.US, "%.2f", currentHighBid)}"
    }

    val userDisplayName = currentUser?.name?.takeIf { it.isNotBlank() }
        ?: currentUser?.email?.takeIf { it.isNotBlank() }
        ?: "زائر"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Header Card
        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981).copy(alpha = 0.2f))
                                .border(1.5.dp, Color(0xFF10B981), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🔨", fontSize = 20.sp)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "قاعة المزادات الحية",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textMain
                            )
                            Text(
                                text = "تابع العروض لحظة بلحظة ونافس للحصول على القطعة المميزة قبل انتهاء الوقت.",
                                fontSize = 12.sp,
                                color = colors.textMuted
                            )
                        }
                    }

                    // Compact Connection Status Badge Icon (no technical text)
                    ConnectionStatusBadgeIcon(isConnected = isConnected)
                }

                // Horizontal Info Chips Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Active Auction Chip
                    StatusChip(
                        text = "🔨 ${activeAuction?.title ?: strings.featuredItemTitle}",
                        accentColor = Color(0xFFF59E0B),
                        dotColor = null
                    )

                    // Current Participant Chip
                    StatusChip(
                        text = userDisplayName,
                        accentColor = Color(0xFF10B981),
                        dotColor = Color(0xFF10B981)
                    )
                }
            }
        }

        ErrorBox(message = errorMessage)
        SuccessBox(message = successMessage)

        // 2. Auction Participants Card
        ActiveBiddersBar(
            bidders = bidders,
            currentUserId = currentUser?.id,
            topBidderId = leaderId,
            topBidderName = leaderName
        )

        // 3. Active Bid & Auction Selector Card
        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surface),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFF10B981).copy(alpha = 0.35f), RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Auction Selector Dropdown (ExposedDropdownMenuBox)
                if (auctions.isNotEmpty()) {
                    val selectedLabel = activeAuction?.let { auction ->
                        val p = if (auction.currentPrice % 1.0 == 0.0) {
                            "$${auction.currentPrice.toLong()}"
                        } else {
                            "$${String.format(Locale.US, "%.2f", auction.currentPrice)}"
                        }
                        "🔨 ${auction.title} ($p)"
                    } ?: strings.featuredItemTitle

                    ExposedDropdownMenuBox(
                        expanded = auctionDropdownExpanded,
                        onExpandedChange = { auctionDropdownExpanded = !auctionDropdownExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = selectedLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("اختر المزاد", fontSize = 12.sp) },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = auctionDropdownExpanded)
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.textMain,
                                unfocusedTextColor = colors.textMain,
                                focusedBorderColor = Color(0xFF10B981),
                                unfocusedBorderColor = colors.border,
                                focusedContainerColor = colors.surfaceMuted,
                                unfocusedContainerColor = colors.surfaceMuted,
                                focusedLabelColor = Color(0xFF34D399),
                                unfocusedLabelColor = colors.textMuted
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                        )

                        ExposedDropdownMenu(
                            expanded = auctionDropdownExpanded,
                            onDismissRequest = { auctionDropdownExpanded = false },
                            modifier = Modifier.background(colors.surface)
                        ) {
                            auctions.forEach { auction ->
                                val itemPrice = if (auction.currentPrice % 1.0 == 0.0) {
                                    "$${auction.currentPrice.toLong()}"
                                } else {
                                    "$${String.format(Locale.US, "%.2f", auction.currentPrice)}"
                                }
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = auction.title,
                                                color = colors.textMain,
                                                fontSize = 13.sp,
                                                fontWeight = if (auction.id == activeAuction?.id) FontWeight.Bold else FontWeight.Medium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = itemPrice,
                                                color = Color(0xFF10B981),
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    },
                                    onClick = {
                                        auctionDropdownExpanded = false
                                        viewModel.selectAuction(auction)
                                    }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Live Auction Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFF10B981).copy(alpha = 0.16f))
                            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "مزايدة حية",
                            color = Color(0xFF34D399),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Golden Countdown Badge
                    val countdownColor = if (remainingSeconds <= 15L) Color(0xFFEF4444) else Color(0xFFF59E0B)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(countdownColor.copy(alpha = 0.16f))
                            .border(1.dp, countdownColor.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "⏱ ينتهي خلال: $formattedCountdown",
                            color = if (remainingSeconds <= 15L) Color(0xFFFCA5A5) else Color(0xFFFCD34D),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "أعلى عرض حالي",
                    fontSize = 13.sp,
                    color = colors.textMuted,
                    fontWeight = FontWeight.Medium
                )

                AnimatedContent(
                    targetState = formattedPrice,
                    label = "PriceCounterAnimation"
                ) { priceText ->
                    Text(
                        text = priceText,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF10B981)
                    )
                }

                // Bottom Dark Capsule for Leader
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(24.dp))
                        .background(colors.surfaceMuted)
                        .border(1.dp, colors.border, RoundedCornerShape(24.dp))
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = leaderBannerText,
                        fontSize = 12.sp,
                        color = colors.textMain,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // 4. Quick Bid Card
        BiddingControls(
            onPlaceBid = { increment -> viewModel.placeBid(increment, strings) },
            isLoading = isLoading
        )

        // 5. Live Bids Feed
        RealTimeLogsCard(events = bidEvents)
    }
}

@Composable
private fun ConnectionStatusBadgeIcon(isConnected: Boolean) {
    val badgeColor = if (isConnected) Color(0xFF10B981) else Color(0xFFEF4444)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(badgeColor.copy(alpha = 0.16f))
            .border(1.dp, badgeColor.copy(alpha = 0.5f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(badgeColor)
        )
        Icon(
            imageVector = if (isConnected) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
            contentDescription = null,
            tint = badgeColor,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun StatusChip(
    text: String,
    accentColor: Color,
    dotColor: Color?
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(accentColor.copy(alpha = 0.14f))
            .border(1.dp, accentColor.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = accentColor
        )
    }
}
