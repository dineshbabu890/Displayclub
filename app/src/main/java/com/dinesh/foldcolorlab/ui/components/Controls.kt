package com.dinesh.foldcolorlab.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinesh.foldcolorlab.root.RootState
import com.dinesh.foldcolorlab.ui.RevertDialogState
import com.dinesh.foldcolorlab.ui.theme.AmoledColors
import java.util.Locale

@Composable
fun HairlineCard(
    modifier: Modifier = Modifier,
    borderColor: Color = AmoledColors.Hairline,
    backgroundColor: Color = AmoledColors.CardBg,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(backgroundColor)
            .border(0.75.dp, borderColor, RoundedCornerShape(22.dp))
            .padding(16.dp),
        content = content
    )
}

@Composable
fun SectionHeader(
    title: String,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title.uppercase(Locale.US),
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 0.9.sp,
                color = AmoledColors.TextSecondary,
                fontWeight = FontWeight.SemiBold
            )
        )
        trailing?.invoke()
    }
}

@Composable
fun PrecisionSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    formattedValue: String,
    onValueChange: (Float) -> Unit,
    accentColor: Color = AmoledColors.Accent,
    defaultValue: Float? = null,
    helperText: String? = null,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formattedValue,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = accentColor,
                        fontFamily = FontFamily.Monospace
                    )
                )
                if (defaultValue != null && kotlin.math.abs(value - defaultValue) > 0.001f) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Reset",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = AmoledColors.TextSecondary
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .border(0.5.dp, AmoledColors.HairlineStrong, RoundedCornerShape(4.dp))
                            .clickable { onValueChange(defaultValue) }
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
        }
        if (!helperText.isNullOrBlank()) {
            Text(
                text = helperText,
                style = MaterialTheme.typography.bodySmall.copy(color = AmoledColors.TextMuted),
                modifier = Modifier.padding(top = 1.dp)
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = accentColor,
                activeTrackColor = accentColor,
                inactiveTrackColor = AmoledColors.HairlineStrong
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
        )
    }
}

@Composable
fun TempRootBanner(
    rootState: RootState,
    onRecheck: () -> Unit
) {
    AnimatedVisibility(
        visible = rootState == RootState.INACTIVE,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        HairlineCard(
            borderColor = AmoledColors.Caution.copy(alpha = 0.6f),
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = AmoledColors.Caution,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Root access is off right now. Re-run 1Root-v2.0 to apply live display changes — your saved profiles are safe.",
                    style = MaterialTheme.typography.bodySmall.copy(color = AmoledColors.TextPrimary),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onRecheck,
                    border = BorderStroke(0.75.dp, AmoledColors.Caution),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(
                        text = "Retry",
                        style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.Caution)
                    )
                }
            }
        }
    }
}

@Composable
fun RootStatusChip(
    rootState: RootState,
    onClick: () -> Unit
) {
    val (color, label) = when (rootState) {
        RootState.ACTIVE_BINDER -> AmoledColors.Success to "Live"
        RootState.ACTIVE_SHELL_ONLY -> AmoledColors.Caution to "Shell"
        RootState.CHECKING -> AmoledColors.TextSecondary to "Checking"
        RootState.INACTIVE -> AmoledColors.Danger to "No Root"
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .border(0.75.dp, AmoledColors.Hairline, RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.TextPrimary)
        )
    }
}

@Composable
fun HairlineChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    accent: Color = AmoledColors.Accent,
    modifier: Modifier = Modifier
) {
    val border = if (selected) accent.copy(alpha = 0.7f) else AmoledColors.Hairline
    val bg = if (selected) accent.copy(alpha = 0.14f) else AmoledColors.SecondarySurface
    val txt = if (selected) accent else AmoledColors.TextPrimary
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(0.75.dp, border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(color = txt)
        )
    }
}

@Composable
fun RevertCountdownDialog(
    state: RevertDialogState,
    onKeep: () -> Unit,
    onRevert: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onRevert,
        containerColor = AmoledColors.CardBg,
        titleContentColor = AmoledColors.Caution,
        textContentColor = AmoledColors.TextPrimary,
        title = {
            Text("Confirm Extreme Matrix (${state.secondsRemaining}s)")
        },
        text = {
            Text(
                "${state.reason}\n\nAuto-reverting to Stock Bypass (SurfaceFlinger 1015 i32 0) in ${state.secondsRemaining} seconds if not confirmed."
            )
        },
        confirmButton = {
            Button(
                onClick = onKeep,
                colors = ButtonDefaults.buttonColors(containerColor = AmoledColors.Accent)
            ) {
                Text("Keep", color = AmoledColors.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onRevert) {
                Text("Revert Now", color = AmoledColors.Danger)
            }
        }
    )
}
