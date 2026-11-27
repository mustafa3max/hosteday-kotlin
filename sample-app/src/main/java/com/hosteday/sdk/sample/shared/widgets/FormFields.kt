package com.hosteday.sdk.sample.shared.widgets

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hosteday.sdk.sample.core.theme.LocalHostedayColors

@Composable
fun HostedayTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isPassword: Boolean = false,
    errorMessage: String? = null,
    leadingIcon: ImageVector? = null,
    singleLine: Boolean = true
) {
    val colors = LocalHostedayColors.current
    var passwordVisible by remember { mutableStateOf(false) }

    val hasError = !errorMessage.isNullOrBlank()
    val errorColor = Color(0xFFEF4444)

    val borderColor by animateColorAsState(
        targetValue = if (hasError) errorColor else colors.border,
        label = "FieldBorderColor"
    )

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(text = label, color = if (hasError) errorColor else colors.textMuted) },
            singleLine = singleLine,
            visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
            leadingIcon = if (leadingIcon != null) {
                { Icon(imageVector = leadingIcon, contentDescription = null, tint = colors.textMuted) }
            } else null,
            trailingIcon = {
                if (isPassword) {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Text(
                            text = if (passwordVisible) "👁️" else "🙈",
                            fontSize = 14.sp
                        )
                    }
                } else if (value.isNotBlank()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Clear", tint = colors.textMuted)
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.surfaceMuted,
                unfocusedContainerColor = colors.surfaceMuted,
                focusedBorderColor = if (hasError) errorColor else colors.accent,
                unfocusedBorderColor = borderColor,
                focusedLabelColor = if (hasError) errorColor else colors.accent,
                unfocusedLabelColor = colors.textMuted,
                focusedTextColor = colors.textMain,
                unfocusedTextColor = colors.textMain
            ),
            modifier = Modifier.fillMaxWidth()
        )

        if (hasError && errorMessage != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = errorMessage,
                color = errorColor,
                fontSize = 12.sp,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}
