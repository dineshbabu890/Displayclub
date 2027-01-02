package com.dinesh.foldcolorlab.ui.onboarding

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.dinesh.foldcolorlab.data.ColorProfile
import com.dinesh.foldcolorlab.data.PanelTarget
import com.dinesh.foldcolorlab.data.StarterPresets
import com.dinesh.foldcolorlab.root.RootState
import com.dinesh.foldcolorlab.ui.FoldColorLabUiState
import com.dinesh.foldcolorlab.ui.components.HairlineCard
import com.dinesh.foldcolorlab.ui.components.HairlineChip
import com.dinesh.foldcolorlab.ui.theme.AmoledColors

/**
 * Calm, jargon-free 4-step onboarding for DisplayClub 3.0.
 * Never shows raw matrices, shell commands, or undocumented terms.
 */
@Composable
fun OnboardingScreen(
    state: FoldColorLabUiState,
    onRecheckRoot: () -> Unit,
    onSelectStartingLook: (ColorProfile, PanelTarget?) -> Unit,
    onComplete: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 4

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledColors.Black)
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DISPLAYCLUB",
                style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.Accent)
            )
            TextButton(onClick = onComplete) {
                Text("Skip", style = MaterialTheme.typography.labelMedium.copy(color = AmoledColors.TextSecondary))
            }
        }

        AnimatedContent(targetState = step, label = "onboarding_step") { current ->
            when (current) {
                0 -> HairlineCard {
                    Text("Welcome to DisplayClub 3.0", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "A calm, safe display control centre built for your Galaxy Z Fold 8. Choose ready-made looks in seconds or explore calibration tools in Lab.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(16.dp))
                    InfoBox(
                        title = "Detected Display",
                        body = "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE}\nActive panel: ${state.activePanel.panelType.label} (${state.activePanel.physicalWidth}×${state.activePanel.physicalHeight})"
                    )
                }
                1 -> HairlineCard {
                    Text("Optional Root Access", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "You can browse looks and test cards without root. Temporary root lets DisplayClub apply live colour adjustments safely through Android's compositor.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(16.dp))
                    val statusText = when (state.rootState) {
                        RootState.ACTIVE_BINDER -> "Connected — fast Binder service ready."
                        RootState.ACTIVE_SHELL_ONLY -> "Root shell available."
                        RootState.CHECKING -> "Checking access..."
                        RootState.INACTIVE -> "Not active right now. You can continue and enable it later."
                    }
                    InfoBox(title = "Current Status", body = statusText)
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = onRecheckRoot,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
                        modifier = Modifier.fillMaxWidth().height(42.dp)
                    ) {
                        Text("Check Root Again", style = MaterialTheme.typography.labelMedium)
                    }
                }
                2 -> HairlineCard {
                    Text("Your Original Settings Are Protected", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Before changing Samsung display settings, DisplayClub saves a snapshot of what it can read so you can restore them anytime from Home → Protection & Recovery.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(16.dp))
                    InfoBox(
                        title = "Saved Baseline",
                        body = if (state.prefs.samsungBaseline != null) {
                            "Captured safely on this device."
                        } else {
                            "Will be captured automatically before the first Samsung setting change."
                        }
                    )
                }
                else -> {
                    val featuredIds = setOf(
                        StarterPresets.ID_ULTRA_REALISTIC,
                        StarterPresets.ID_REAL_VIVID,
                        StarterPresets.ID_APPLE_NATURAL_PREMIUM,
                        StarterPresets.ID_NATURAL_VIVID
                    )
                    val featured = state.profiles.filter { it.id in featuredIds }.ifEmpty { state.profiles.take(4) }
                    HairlineCard {
                        Text("Pick a Starting Look", style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "These are tasteful starting appearances — not instrument-measured panel calibrations. You can change or reset them anytime.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(14.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            featured.forEach { profile ->
                                val selected = state.prefs.activeProfileId == profile.id
                                HairlineChip(
                                    text = profile.name,
                                    selected = selected,
                                    onClick = { onSelectStartingLook(profile, PanelTarget.BOTH) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(totalSteps) { i ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(if (i == step) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (i == step) AmoledColors.Accent else AmoledColors.HairlineStrong)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(0.75.dp, AmoledColors.HairlineStrong),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Text("Back", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Button(
                    onClick = {
                        if (step < totalSteps - 1) step += 1 else onComplete()
                    },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AmoledColors.Accent),
                    modifier = Modifier.weight(1.4f).height(46.dp)
                ) {
                    Text(
                        text = if (step < totalSteps - 1) "Continue" else "Enter DisplayClub",
                        style = MaterialTheme.typography.labelMedium.copy(color = AmoledColors.Black)
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoBox(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AmoledColors.SecondarySurface)
            .padding(14.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelSmall.copy(color = AmoledColors.Accent))
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodySmall.copy(color = AmoledColors.TextPrimary))
    }
}
