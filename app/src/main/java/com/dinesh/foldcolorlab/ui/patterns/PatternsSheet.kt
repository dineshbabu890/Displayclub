package com.dinesh.foldcolorlab.ui.patterns

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.dinesh.foldcolorlab.ui.theme.AmoledColors

private val PATTERN_TITLES = listOf(
    "0–10% Near-Black Clipping (#000000)",
    "Neutral Grayscale Ramp",
    "Skin-Tone Patches",
    "RGB / CMY Saturation Gradients",
    "D65 Pure White & Compare"
)

/**
 * Full-screen swipeable calibration pattern sheet with press-and-hold Bypass to Stock.
 */
@Composable
fun PatternsFullScreenSheet(
    isHoldBypassActive: Boolean,
    onHoldBypassChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { PATTERN_TITLES.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AmoledColors.Black)
    ) {
        // Minimal top overlay bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = PATTERN_TITLES[pagerState.currentPage],
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Swipe patterns · Hold anywhere below to bypass to Stock",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = AmoledColors.TextPrimary)
            }
        }

        // Swipeable pattern surface with hold-to-bypass gesture
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            onHoldBypassChange(true)
                            try {
                                tryAwaitRelease()
                            } finally {
                                onHoldBypassChange(false)
                            }
                        }
                    )
                }
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                when (page) {
                    0 -> NearBlackClippingPattern()
                    1 -> GrayscaleRampPattern()
                    2 -> SkinTonePatchesPattern()
                    3 -> SaturationGradientsPattern()
                    4 -> D65WhiteComparePattern()
                }
            }

            if (isHoldBypassActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(AmoledColors.Black.copy(alpha = 0.85f))
                        .border(1.dp, AmoledColors.Caution, RoundedCornerShape(999.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "HOLDING · STOCK BYPASS (1015 i32 0)",
                        style = MaterialTheme.typography.labelMedium.copy(color = AmoledColors.Caution)
                    )
                }
            }
        }

        // Page dots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(PATTERN_TITLES.size) { index ->
                val selected = pagerState.currentPage == index
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (selected) 8.dp else 5.dp)
                        .clip(CircleShape)
                        .background(if (selected) AmoledColors.Accent else AmoledColors.HairlineStrong)
                )
            }
        }
    }
}

@Composable
private fun NearBlackClippingPattern() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        (0..10).forEach { pct ->
            val v = pct / 100f
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color(v, v, v)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (pct == 0) "0% · #000000 (Pixels Off)" else "$pct%",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (pct <= 2) Color(0xFF444444) else Color(0xFF9E9E9E)
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                Text(
                    text = "RGB ${(v * 255).toInt()}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (pct <= 2) Color(0xFF3A3A3A) else Color(0xFF888888)
                    ),
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun GrayscaleRampPattern() {
    val steps = 16
    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            repeat(steps) { i ->
                val v = i.toFloat() / (steps - 1)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(Color(v, v, v))
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(0.5f)
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(Color.Black, Color.White)))
        )
    }
}

@Composable
private fun SkinTonePatchesPattern() {
    val tones = listOf(
        Color(0xFFF6D5C0) to "Light Warm",
        Color(0xFFE0B497) to "Light Neutral",
        Color(0xFFC68F6B) to "Medium Olive",
        Color(0xFFA86F4D) to "Medium Tan",
        Color(0xFF845238) to "Deep Warm",
        Color(0xFF5A3727) to "Rich Deep"
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A1A))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        tones.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { (color, name) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(color),
                        contentAlignment = Alignment.BottomStart
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = Color.White,
                                background = Color.Black.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SaturationGradientsPattern() {
    val channels = listOf(
        "Red" to Color(0xFFFF0000),
        "Green" to Color(0xFF00FF00),
        "Blue" to Color(0xFF0000FF),
        "Cyan" to Color(0xFF00FFFF),
        "Magenta" to Color(0xFFFF00FF),
        "Yellow" to Color(0xFFFFFF00)
    )
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        channels.forEach { (label, color) ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF808080), color))),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = Color.White,
                        background = Color.Black.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun D65WhiteComparePattern() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black.copy(alpha = 0.72f))
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "D65 Reference White (#FFFFFF)",
                style = MaterialTheme.typography.titleMedium.copy(color = Color.White)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Press & hold anywhere to A/B compare with Stock Bypass",
                style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFFD0D0D0))
            )
        }
    }
}
