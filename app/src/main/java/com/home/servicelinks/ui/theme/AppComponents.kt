package com.home.servicelinks.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

// ───────────────────────────── Shared dimensions ─────────────────────────────

val AppEntryFieldHeight = 56.dp          // minimum height of every entry field / selector
val AppNotesFieldMinHeight = 85.dp       // notes / description fields
val AppFieldShape = RoundedCornerShape(28.dp)
val AppCardShape = RoundedCornerShape(28.dp)     // list cards, dialogs, menus
val AppTopCardShape = RoundedCornerShape(24.dp)  // hero info cards
val AppPanelShape = RoundedCornerShape(16.dp)    // small stat panels

// ───────────────────────────── Text fields ─────────────────────────────

/** Outlined text field colours: item-card fill, grey outline, accent-blue focus, red error. */
@Composable
fun appFieldColors(): TextFieldColors {
    val c = MaterialTheme.colorScheme
    val a = MaterialTheme.appColors
    val error = AppPalette.accent
    val fill = c.surfaceContainer
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = a.mainText, unfocusedTextColor = a.mainText,
        disabledTextColor = a.mainText, errorTextColor = a.mainText,
        focusedContainerColor = fill, unfocusedContainerColor = fill,
        disabledContainerColor = fill, errorContainerColor = fill,
        focusedBorderColor = a.actionBlue, unfocusedBorderColor = c.outline,
        disabledBorderColor = c.outline, errorBorderColor = error,
        focusedLabelColor = a.actionBlue, unfocusedLabelColor = a.secondaryText,
        disabledLabelColor = a.secondaryText, errorLabelColor = error,
        focusedPlaceholderColor = a.secondaryText, unfocusedPlaceholderColor = a.secondaryText,
        errorPlaceholderColor = error.copy(alpha = 0.6f),
        cursorColor = a.actionBlue, errorCursorColor = error
    )
}

/** Dropdown trigger that looks like an entry field (56dp, 28dp shape, item fill, outline). */
@Composable
fun AppSelectorField(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = AppEntryFieldHeight),
        shape = AppFieldShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            content = content
        )
    }
}

// ───────────────────────────── Switch & chips ─────────────────────────────

@Composable
fun appSwitchColors(): SwitchColors {
    val c = MaterialTheme.colorScheme
    return SwitchDefaults.colors(
        checkedThumbColor = c.onPrimary,
        checkedTrackColor = c.primary,
        checkedIconColor = c.primary,
        uncheckedThumbColor = c.outline,
        uncheckedTrackColor = c.surfaceContainerHigh,
        uncheckedBorderColor = c.outline
    )
}

/** Sliding chip lists: no border (pass `border = null`, `shape = CircleShape` to FilterChip);
 *  unselected = surfaceContainerHighest, selected = accent with white text. */
@Composable
fun appFilterChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    labelColor = MaterialTheme.colorScheme.onSurface,
    selectedContainerColor = AppPalette.accent,
    selectedLabelColor = Color.White,
    iconColor = MaterialTheme.colorScheme.onSurface,
    selectedLeadingIconColor = Color.White,
    selectedTrailingIconColor = Color.White
)

// ───────────────────────────── Cards ─────────────────────────────

/** Hero info card: accent blue + white text in light theme, secondaryContainer in dark. */
@Composable
fun AppTopCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier,
        shape = AppTopCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.appColors.topCardContainer),
        content = content
    )
}

/** Regular list / settings card (borderless, item fill). */
@Composable
fun AppListCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = modifier,
        shape = AppCardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.appColors.itemContainer),
        content = content
    )
}

/** Coloured total row for the bottom of a list card (same colours as the top card). */
@Composable
fun AppTotalRow(label: String, value: String, modifier: Modifier = Modifier, verticalPadding: androidx.compose.ui.unit.Dp = 14.dp) {
    val a = MaterialTheme.appColors
    Row(
        modifier.fillMaxWidth().background(a.topCardContainer).padding(horizontal = 18.dp, vertical = verticalPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, Modifier.weight(1f), fontWeight = FontWeight.Bold, color = a.topCardContent)
        Text(value, fontWeight = FontWeight.Bold, color = a.topCardContent)
    }
}

/** Small inner pill placed ON a top card (inverted colours so it stays visible). */
@Composable
fun AppInnerPill(text: String, modifier: Modifier = Modifier) {
    val a = MaterialTheme.appColors
    Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = a.topPillContainer) {
        Text(
            text,
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = a.topPillContent
        )
    }
}

// ───────────────────────────── Year pill ─────────────────────────────

/**
 * Year selector pill: [<]  2026 v  [>]. Fixed accent colour, white content, 155.4 x 40dp.
 * The year text sits 5dp left of the pill centre (left spacer 10dp vs 20dp chevron).
 * Add 8dp end padding at the call site (already included here) to keep it off the screen edge.
 */
@Composable
fun AppYearPill(
    selectedYear: Int,
    years: List<Int>,
    expanded: Boolean,
    onToggle: () -> Unit,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
    onAddNew: () -> Unit,
    selectLabel: String = "Select",
    addNewLabel: String = "Add new",
    previousLabel: String = "Previous year",
    nextLabel: String = "Next year"
) {
    val color = AppPalette.accent
    val previousYear = years.filter { it < selectedYear }.maxOrNull()
    val nextYear = years.filter { it > selectedYear }.minOrNull()
    val arrowColors = IconButtonDefaults.iconButtonColors(
        contentColor = Color.White,
        disabledContentColor = Color.White.copy(alpha = 0.35f)
    )
    Box(Modifier.padding(end = 8.dp)) {
        Box(Modifier.width(155.4.dp).height(40.dp).zIndex(1000f)) {
            Surface(shape = CircleShape, color = color, modifier = Modifier.fillMaxSize().zIndex(1001f)) {
                Row(Modifier.fillMaxSize().padding(horizontal = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { previousYear?.let(onSelect) },
                        enabled = previousYear != null,
                        modifier = Modifier.size(36.dp),
                        colors = arrowColors
                    ) { Icon(Icons.Rounded.ChevronLeft, contentDescription = previousLabel) }
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(CircleShape).clickable(onClick = onToggle),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                            Spacer(Modifier.size(10.dp))
                            Text(
                                if (expanded) selectLabel else selectedYear.toString(),
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Icon(
                                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                null, tint = Color.White, modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { nextYear?.let(onSelect) },
                        enabled = nextYear != null,
                        modifier = Modifier.size(36.dp),
                        colors = arrowColors
                    ) { Icon(Icons.Rounded.ChevronRight, contentDescription = nextLabel) }
                }
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = onDismiss,
                modifier = Modifier.width(155.4.dp).heightIn(max = 290.dp),
                offset = DpOffset(0.dp, 4.dp),
                shape = AppCardShape,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 0.dp,
                shadowElevation = 14.dp
            ) {
                DropdownMenuItem(
                    text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(addNewLabel, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) } },
                    onClick = onAddNew,
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                )
                years.forEach { y ->
                    val isCurrent = y == selectedYear
                    DropdownMenuItem(
                        text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Text(y.toString(), color = if (isCurrent) Color.White else MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) } },
                        onClick = { onSelect(y) },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 1.dp).clip(CircleShape).background(if (isCurrent) color else Color.Transparent),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
