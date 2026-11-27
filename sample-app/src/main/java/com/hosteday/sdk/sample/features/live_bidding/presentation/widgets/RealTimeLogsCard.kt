package com.hosteday.sdk.sample.features.live_bidding.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors
import com.hosteday.sdk.sample.features.live_bidding.models.BidEventModel
import java.util.Locale

@Composable
fun RealTimeLogsCard(
    events: List<BidEventModel>,
    modifier: Modifier = Modifier
) {
    val colors = LocalHostedayColors.current

    Card(
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "سجل المزايدات",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textMain
            )

            if (events.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لا توجد مزايدات حتى الآن",
                        fontSize = 13.sp,
                        color = colors.textMuted
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.height(200.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(events, key = { it.id }) { event ->
                        val formattedAmount = if (event.amount % 1.0 == 0.0) {
                            "$${event.amount.toLong()}"
                        } else {
                            "$${String.format(Locale.US, "%.2f", event.amount)}"
                        }
                        val displayTime = formatDisplayTime(event.timestamp)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceMuted)
                                .padding(HorizontalPadding),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = event.bidderName,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.textMain
                                )
                                Text(
                                    text = displayTime,
                                    fontSize = 11.sp,
                                    color = colors.textMuted
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = formattedAmount,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.accent
                                )
                                if (event.increment > 0) {
                                    Text(
                                        text = "+$${String.format(Locale.US, "%.0f", event.increment)}",
                                        fontSize = 11.sp,
                                        color = colors.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDisplayTime(rawTimestamp: String): String {
    val tIndex = rawTimestamp.indexOf('T')
    if (tIndex >= 0 && rawTimestamp.length >= tIndex + 9) {
        return rawTimestamp.substring(tIndex + 1, tIndex + 9)
    }
    val spaceIndex = rawTimestamp.indexOf(' ')
    if (spaceIndex >= 0 && rawTimestamp.length >= spaceIndex + 9) {
        return rawTimestamp.substring(spaceIndex + 1, spaceIndex + 9)
    }
    return rawTimestamp
}

private val HorizontalPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
