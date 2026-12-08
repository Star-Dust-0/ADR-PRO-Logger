package com.example.ui.oneui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object OneUiDims {
    val Page = 16.dp
    val CardRadius = 26.dp
    val BarHeight = 56.dp
    val BigTitleHeight = 124.dp
    // Row leading slot: 18dp row padding + 40dp badge + 14dp gap. Dividers start here so they
    // line up under the row titles on every card.
    val DividerIndent = 72.dp
}

/** One UI page: a large title that collapses into the top bar as the page scrolls. */
@Composable
fun OneUiScreen(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val scroll = rememberScrollState()
    val collapsePx = with(LocalDensity.current) { (OneUiDims.BigTitleHeight - 40.dp).toPx() }
    val frac = (scroll.value / collapsePx).coerceIn(0f, 1f)
    Box(modifier.fillMaxSize().background(cs.background)) {
        Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
            Spacer(Modifier.statusBarsPadding().height(OneUiDims.BarHeight))
            Column(
                Modifier.fillMaxWidth().height(OneUiDims.BigTitleHeight).padding(horizontal = 24.dp).alpha(1f - frac),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(title, color = cs.onBackground, fontSize = 36.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(subtitle, color = cs.onSurfaceVariant, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(18.dp))
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = OneUiDims.Page)) {
                content()
                Spacer(Modifier.navigationBarsPadding().height(28.dp))
            }
        }
        Row(
            Modifier.fillMaxWidth().background(cs.background.copy(alpha = frac)).statusBarsPadding().height(OneUiDims.BarHeight).padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = cs.onBackground) }
            } else Spacer(Modifier.width(16.dp))
            Text(
                title, color = cs.onBackground, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).alpha(frac),
            )
            actions()
        }
    }
}

@Composable
fun OneUiSectionLabel(text: String) {
    Text(
        text, color = MaterialTheme.colorScheme.primary, fontSize = 14.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 12.dp, top = 18.dp, bottom = 8.dp),
    )
}

@Composable
fun OneUiCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(OneUiDims.CardRadius)).background(MaterialTheme.colorScheme.surface),
        content = content,
    )
}

@Composable
fun OneUiDivider(startIndent: Dp = OneUiDims.DividerIndent) {
    HorizontalDivider(
        Modifier.padding(start = startIndent, end = 20.dp), thickness = 0.5.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
    )
}

@Composable
fun OneUiIconBadge(icon: ImageVector) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
    }
}

/** The quiet chevron that marks a row as tappable. */
@Composable
fun OneUiChevron() {
    Icon(
        Icons.AutoMirrored.Filled.KeyboardArrowRight, null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f), modifier = Modifier.size(22.dp),
    )
}

@Composable
fun OneUiRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 14.dp).heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading()
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title, color = cs.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Medium,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            if (summary != null) {
                Text(summary, color = cs.onSurfaceVariant, fontSize = 14.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

@Composable
fun OneUiButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(50)
    val bg = if (filled) cs.primary else cs.primaryContainer
    val fg = if (filled) cs.onPrimary else cs.primary
    Row(
        modifier.heightIn(min = 46.dp).clip(shape).background(bg.copy(alpha = if (enabled) 1f else 0.35f))
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg.copy(alpha = if (enabled) 1f else 0.6f), modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text, color = fg.copy(alpha = if (enabled) 1f else 0.6f), fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Small outlined pill in the accent colour, used for a row's action. */
@Composable
fun OneUiPill(label: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.clip(RoundedCornerShape(50)).border(1.dp, cs.primary, RoundedCornerShape(50))
            .clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = cs.primary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun OneUiSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(checked = checked, onCheckedChange = onChange)
}

/** A One UI style confirmation drawn over the page: scrim, rounded card, two actions. */
@Composable
fun OneUiConfirmOverlay(
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(28.dp).clip(RoundedCornerShape(OneUiDims.CardRadius)).background(cs.surface)
                .clickable(remember { MutableInteractionSource() }, null) {}
                .padding(24.dp),
        ) {
            Text(title, color = cs.onSurface, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            Text(body, color = cs.onSurfaceVariant, fontSize = 15.sp, lineHeight = 21.sp)
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OneUiButton(dismissLabel, onDismiss, Modifier.weight(1f), filled = false)
                OneUiButton(confirmLabel, onConfirm, Modifier.weight(1f), filled = true)
            }
        }
    }
}
