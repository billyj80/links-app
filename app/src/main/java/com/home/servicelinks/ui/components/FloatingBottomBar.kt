package com.home.servicelinks.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.home.servicelinks.ui.theme.appColors

@Composable
fun FloatingBottomBar(
    currentTab: Int,
    onTabSelected: (Int) -> Unit,
    isDark: Boolean,
    labelLinks: String,
    labelApps: String,
    labelSettings: String,
    bottomPadding: androidx.compose.ui.unit.Dp = 31.dp,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        Triple(0, Icons.Default.Dns, labelLinks),
        Triple(1, Icons.Default.Apps, labelApps),
        Triple(2, Icons.Default.Settings, labelSettings)
    )
    val colors = MaterialTheme.appColors

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = bottomPadding),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.97f),
        shadowElevation = 14.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEach { (index, icon, label) ->
                val selected = currentTab == index
                val tint by animateColorAsState(
                    targetValue = if (selected) colors.topCardContent else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "floating-nav-tint-$index"
                )
                Surface(
                    modifier = Modifier
                        .weight(if (selected) 1.6f else 0.8f)
                        .height(50.6.dp)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { onTabSelected(index) }
                        )
                        .animateContentSize(
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                        ),
                    shape = CircleShape,
                    color = if (selected) colors.topCardContainer else androidx.compose.ui.graphics.Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = if (selected) 8.dp else 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier.size(26.dp)
                        )
                        AnimatedVisibility(
                            visible = selected,
                            enter = fadeIn() + expandHorizontally(),
                            exit = fadeOut() + shrinkHorizontally()
                        ) {
                            androidx.compose.material3.Text(
                                text = label,
                                color = tint,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
