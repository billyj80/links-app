package com.home.servicelinks.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FloatingBottomBar(
    currentTab: Int,
    onTabSelected: (Int) -> Unit,
    isDark: Boolean,
    labelLinks: String,
    labelApps: String,
    labelSettings: String,
    modifier: Modifier = Modifier
) {
    val items = listOf(
        Triple(0, Icons.Default.Dns, labelLinks),
        Triple(1, Icons.Default.Apps, labelApps),
        Triple(2, Icons.Default.Settings, labelSettings)
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 13.dp, end = 13.dp, top = 4.dp, bottom = 0.dp),
        contentAlignment = Alignment.Center
    ) {
        val dockMaxWidth = minOf(maxWidth - 6.dp, 406.dp)
        val horizontalPadding = 6.dp
        val verticalPadding = 6.dp
        val innerWidth = dockMaxWidth - (horizontalPadding * 2)
        val evenWidth = innerWidth / items.size
        // Active tab grows wider; the other tabs shrink to make room.
        val activeWidth = evenWidth + 44.dp
        val inactiveWidth = (innerWidth - activeWidth) / (items.size - 1)
        val widthSpec = spring<androidx.compose.ui.unit.Dp>(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMediumLow
        )

        val animatedIndicatorOffset by animateDpAsState(
            targetValue = inactiveWidth * currentTab,
            animationSpec = widthSpec,
            label = "floatingBarTabSlide"
        )

        Surface(
            modifier = Modifier.width(dockMaxWidth),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.97f),
            shadowElevation = 14.dp,
            tonalElevation = 0.dp
        ) {
            Box(
                modifier = Modifier
                    .padding(horizontal = horizontalPadding, vertical = verticalPadding)
                    .height(54.dp)
            ) {
                // Sliding active tab capsule
                Box(
                    modifier = Modifier
                        .offset(x = animatedIndicatorOffset)
                        .width(activeWidth)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { (index, icon, label) ->
                        val selected = currentTab == index
                        val contentColor = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                                           else MaterialTheme.colorScheme.onSurfaceVariant

                        val tabW by animateDpAsState(
                            targetValue = if (selected) activeWidth else inactiveWidth,
                            animationSpec = widthSpec,
                            label = "tabWidth"
                        )

                        Box(
                            modifier = Modifier
                                .width(tabW)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onTabSelected(index) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = contentColor,
                                    modifier = Modifier.size(24.dp)
                                )
                                AnimatedVisibility(
                                    visible = selected,
                                    enter = fadeIn(animationSpec = tween(180)) + expandHorizontally(
                                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                                    ),
                                    exit = fadeOut(animationSpec = tween(100)) + shrinkHorizontally(
                                        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                                    )
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = label,
                                            color = contentColor,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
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
}
