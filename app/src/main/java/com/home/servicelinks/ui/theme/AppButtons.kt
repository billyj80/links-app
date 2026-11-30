package com.home.servicelinks.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Button styles used across HomeBills.
 *
 * Rules (apply to every filled button):
 *  - Pill shape: RoundedCornerShape(50).
 *  - Every button has a 1dp border. Filled buttons use a border in their OWN background colour,
 *    so filled and outlined buttons end up exactly the same size.
 *  - Disabled filled buttons: container onSurface @12%, text onSurface @38%, border follows container.
 *  - No ripple (handled globally in AppTheme).
 *  - Label weight: SemiBold for Save/Delete/Clear, Medium for Cancel.
 *
 *   Role      Container            Text / icon            Border
 *   Confirm   secondaryContainer   onSecondaryContainer   = container
 *   Primary   primary              onPrimary              = container
 *   Danger    accent (#C2185B)     white                  = container
 *   Cancel    transparent          onSurfaceVariant       onSurfaceVariant @70%
 *   Outlined  transparent          primary                outline
 */
private val PillShape = RoundedCornerShape(50)

@Composable
private fun PillButton(
    onClick: () -> Unit,
    modifier: Modifier,
    enabled: Boolean,
    container: Color,
    contentColor: Color,
    disabledContainer: Color,
    disabledContent: Color,
    border: Color?,
    contentPadding: PaddingValues,
    content: @Composable RowScope.() -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = PillShape,
        border = BorderStroke(1.dp, border ?: if (enabled) container else disabledContainer),
        colors = ButtonDefaults.textButtonColors(
            containerColor = container,
            contentColor = contentColor,
            disabledContainerColor = disabledContainer,
            disabledContentColor = disabledContent
        ),
        contentPadding = contentPadding,
        content = content
    )
}

/** Save / Add / OK. Soft tonal fill (secondaryContainer). */
@Composable
fun AppConfirmButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val c = MaterialTheme.colorScheme
    PillButton(
        onClick, modifier, enabled,
        container = c.secondaryContainer,
        contentColor = MaterialTheme.appColors.actionText,
        disabledContainer = c.onSurface.copy(alpha = 0.12f),
        disabledContent = c.onSurface.copy(alpha = 0.38f),
        border = null,
        contentPadding = contentPadding,
        content = content
    )
}

/** Strong primary action: solid accent blue with onPrimary text. */
@Composable
fun AppPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val c = MaterialTheme.colorScheme
    PillButton(
        onClick, modifier, enabled,
        container = c.primary,
        contentColor = c.onPrimary,
        disabledContainer = c.onSurface.copy(alpha = 0.12f),
        disabledContent = c.onSurface.copy(alpha = 0.38f),
        border = null,
        contentPadding = contentPadding,
        content = content
    )
}

/** Clear / Clear all data / Delete. Fixed accent fill (same colour as the year pill) with white text. */
@Composable
fun AppDangerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val c = MaterialTheme.colorScheme
    PillButton(
        onClick, modifier, enabled,
        container = AppPalette.accent,
        contentColor = AppPalette.onAccent,
        disabledContainer = c.onSurface.copy(alpha = 0.12f),
        disabledContent = c.onSurface.copy(alpha = 0.38f),
        border = null,
        contentPadding = contentPadding,
        content = content
    )
}

/** Cancel / Close / Back. Transparent with a muted outline. */
@Composable
fun AppCancelButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    PillButton(
        onClick, modifier, enabled,
        container = Color.Transparent,
        contentColor = muted,
        disabledContainer = Color.Transparent,
        disabledContent = muted.copy(alpha = 0.38f),
        border = muted.copy(alpha = 0.7f),
        contentPadding = contentPadding,
        content = content
    )
}

/** Secondary action (e.g. "WebDAV settings"): transparent, accent text, standard outline. */
@Composable
fun AppOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = PillShape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.appColors.actionBlue),
        content = content
    )
}
