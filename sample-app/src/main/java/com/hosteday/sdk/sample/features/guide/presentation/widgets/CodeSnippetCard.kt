package com.hosteday.sdk.sample.features.guide.presentation.widgets

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.sample.core.localization.LocalStrings
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors
import com.hosteday.sdk.sample.features.guide.data.GuideSnippet

@Composable
fun CodeSnippetCard(
    snippet: GuideSnippet,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val colors = LocalHostedayColors.current
    val context = LocalContext.current

    var isCopied by remember { mutableStateOf(false) }

    val titleText = when (snippet.titleKey) {
        "sectionInit" -> strings.sectionInit
        "sectionAuth" -> strings.sectionAuth
        "sectionHttp" -> strings.sectionHttp
        "sectionRealtime" -> strings.sectionRealtime
        "sectionNotifications" -> strings.sectionNotifications
        "sectionJobs" -> strings.sectionJobs
        else -> snippet.titleKey
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = colors.surface),
        modifier = modifier.fillMaxWidth()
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
                Text(
                    text = titleText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textMain
                )

                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Kotlin Snippet", snippet.code)
                        clipboard.setPrimaryClip(clip)
                        isCopied = true
                    },
                    modifier = Modifier.height(32.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.accent)
                ) {
                    Text(
                        text = if (isCopied) strings.codeCopied else strings.copyCode,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Always LTR direction for code snippet box so programming code aligns naturally
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(colors.primary)
                        .border(1.dp, colors.border, RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = snippet.code,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        color = colors.accent,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}
