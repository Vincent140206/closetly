package vin.pam.closetly.feature.inspiration.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import vin.pam.closetly.feature.inspiration.ui.InspirationPalette

private val Tabs = listOf("Tersimpan", "Postinganku")
private val TabHeight = 40.dp

/** Segmented switch inside Inspirasiku: 0 = Tersimpan, 1 = Postinganku. The golden pill slides between tabs. */
@Composable
fun PostsTabRow(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(
        modifier.fillMaxWidth().clip(CircleShape).background(InspirationPalette.CardWhite)
            .border(1.dp, InspirationPalette.Border, CircleShape).padding(4.dp),
    ) {
        val tabWidth = maxWidth / Tabs.size
        val pillOffset by animateDpAsState(
            targetValue = tabWidth * selected,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            label = "tab-pill-offset",
        )
        // Sliding pill, drawn behind the labels.
        Box(
            Modifier.offset(x = pillOffset).width(tabWidth).height(TabHeight)
                .clip(CircleShape).background(InspirationPalette.Golden),
        )
        Row {
            Tabs.forEachIndexed { index, label ->
                val on = index == selected
                val textColor by animateColorAsState(
                    targetValue = if (on) InspirationPalette.Heading else InspirationPalette.Muted,
                    animationSpec = tween(durationMillis = 220),
                    label = "tab-text-color",
                )
                Box(
                    Modifier.width(tabWidth).height(TabHeight).clip(CircleShape).clickable { onSelect(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label, fontSize = 13.sp, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                        color = textColor,
                    )
                }
            }
        }
    }
}