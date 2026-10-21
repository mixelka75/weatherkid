package com.weatherkid.app.ui.components

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LocalLaundryService
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material.icons.rounded.Umbrella
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import coil3.compose.AsyncImage
import com.weatherkid.app.domain.model.ChildProfile
import com.weatherkid.app.domain.model.ClothingCategory
import com.weatherkid.app.domain.model.ItemStatus
import com.weatherkid.app.domain.model.ReasonKind
import com.weatherkid.app.ui.art.ClothingArt
import com.weatherkid.app.ui.theme.Unbounded
import com.weatherkid.app.ui.theme.Wk
import java.io.File

/** Нажатие с лёгким «продавливанием» — тактильность без вибрации. */
@Composable
fun Modifier.press(onClick: () -> Unit, enabled: Boolean = true, role: Role = Role.Button): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(stiffness = 600f), label = "press")
    return this
        .scale(scale)
        .clickable(interactionSource = source, indication = androidx.compose.material3.ripple(), enabled = enabled, role = role, onClick = onClick)
}

@Composable
fun WkCard(
    modifier: Modifier = Modifier,
    color: Color = Wk.colors.card,
    shape: Shape = RoundedCornerShape(28.dp),
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.press(onClick) else Modifier)
            .background(color, shape)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    container: Color = MaterialTheme.colorScheme.primary,
    content: Color = MaterialTheme.colorScheme.onPrimary,
    trailingIcon: ImageVector? = null,
) {
    val bg by animateColorAsState(if (enabled) container else Wk.colors.mutedStrong, label = "btn")
    val fg = if (enabled) content else Wk.colors.inkFaint
    Row(
        modifier
            .height(60.dp)
            .clip(RoundedCornerShape(22.dp))
            .press(onClick, enabled)
            .background(bg)
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1)
        if (trailingIcon != null) {
            Spacer(Modifier.width(10.dp))
            Icon(trailingIcon, null, tint = fg, modifier = Modifier.size(22.dp))
        }
    }
}

@Composable
fun SoftButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    container: Color = Wk.colors.muted,
    content: Color = Wk.colors.ink,
    height: Dp = 60.dp,
) {
    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(22.dp))
            .press(onClick)
            .background(container)
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = content, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = content, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun WkChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val bg by animateColorAsState(if (selected) MaterialTheme.colorScheme.primary else Wk.colors.card, label = "chip")
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else Wk.colors.ink
    Row(
        modifier
            .height(42.dp)
            .clip(CircleShape)
            .press(onClick)
            .background(bg)
            .then(if (selected) Modifier else Modifier.border(1.dp, Wk.colors.hairline, CircleShape))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) {
            leading(); Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold), color = fg, maxLines = 1)
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, subtitle: String? = null, action: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Wk.colors.ink)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Wk.colors.inkSoft, modifier = Modifier.padding(top = 2.dp))
        }
        if (action != null && onAction != null) {
            Text(
                action,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Wk.colors.frost,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun tileColor(color: Color): Color {
    val c = Wk.colors
    return color.copy(alpha = if (c.isDark) 0.24f else 0.15f).compositeOver(c.card)
}

/** Плитка вещи: фото или иллюстрация на фоне цвета самой вещи. */
@Composable
fun ItemTile(
    category: ClothingCategory,
    color: Color,
    modifier: Modifier = Modifier,
    photoPath: String? = null,
    dimmed: Boolean = false,
    corner: Dp = 22.dp,
    artPadding: Dp = 12.dp,
    overlay: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(tileColor(if (dimmed) Wk.colors.inkFaint else color)),
    ) {
        if (photoPath != null) {
            AsyncImage(
                model = File(photoPath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = if (dimmed) 0.45f else 1f,
            )
        } else {
            ClothingArt(
                category.shape,
                if (dimmed) Wk.colors.inkFaint else color,
                Modifier
                    .fillMaxSize()
                    .padding(artPadding),
            )
        }
        overlay()
    }
}

@Composable
fun Avatar(child: ChildProfile?, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val color = Color(child?.avatarColor ?: 0xFF6C8CFF)
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            child?.initial ?: "?",
            fontFamily = Unbounded,
            fontWeight = FontWeight.SemiBold,
            fontSize = (size.value * 0.42f).sp,
            color = Color.White,
        )
    }
}

@Composable
fun statusColor(status: ItemStatus): Color = when (status) {
    ItemStatus.AVAILABLE -> Wk.colors.mint
    ItemStatus.LAUNDRY -> Wk.colors.frost
    ItemStatus.AT_SCHOOL -> Wk.colors.sun
    ItemStatus.STORED -> Wk.colors.inkFaint
}

fun statusIcon(status: ItemStatus): ImageVector = when (status) {
    ItemStatus.AVAILABLE -> Icons.Rounded.Checkroom
    ItemStatus.LAUNDRY -> Icons.Rounded.LocalLaundryService
    ItemStatus.AT_SCHOOL -> Icons.Rounded.School
    ItemStatus.STORED -> Icons.Rounded.Inventory2
}

@Composable
fun StatusTag(status: ItemStatus, modifier: Modifier = Modifier) {
    val c = statusColor(status)
    Row(
        modifier
            .clip(CircleShape)
            .background(Wk.colors.card.copy(alpha = 0.92f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(statusIcon(status), null, tint = c, modifier = Modifier.size(13.dp))
        Spacer(Modifier.width(4.dp))
        Text(status.short, style = MaterialTheme.typography.labelSmall, color = Wk.colors.ink)
    }
}

fun reasonIcon(kind: ReasonKind): ImageVector = when (kind) {
    ReasonKind.TEMPERATURE -> Icons.Rounded.Thermostat
    ReasonKind.WIND -> Icons.Rounded.Air
    ReasonKind.PRECIPITATION -> Icons.Rounded.Umbrella
    ReasonKind.PUDDLES -> Icons.Rounded.WaterDrop
    ReasonKind.SPREAD -> Icons.Rounded.Layers
    ReasonKind.SUN -> Icons.Rounded.WbSunny
    ReasonKind.PERSONAL -> Icons.Rounded.Face
    ReasonKind.COMBO -> Icons.Rounded.SwapHoriz
}

@Composable
fun reasonColor(kind: ReasonKind): Color = when (kind) {
    ReasonKind.TEMPERATURE -> Wk.colors.frost
    ReasonKind.WIND -> Color(0xFF3BA7B8)
    ReasonKind.PRECIPITATION, ReasonKind.PUDDLES -> Color(0xFF4F86F7)
    ReasonKind.SPREAD -> Wk.colors.sun
    ReasonKind.SUN -> Wk.colors.sun
    ReasonKind.PERSONAL -> Wk.colors.accent
    ReasonKind.COMBO -> Wk.colors.mint
}

@Composable
fun SegmentedControl(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Wk.colors.muted)
            .padding(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val active = i == selected
            val bg by animateColorAsState(if (active) Wk.colors.card else Color.Transparent, label = "seg")
            Box(
                Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(bg)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium),
                    color = if (active) Wk.colors.ink else Wk.colors.inkSoft,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            IconBadge(icon, Wk.colors.ink, Wk.colors.muted)
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Wk.colors.ink)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Wk.colors.inkSoft)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                uncheckedTrackColor = Wk.colors.muted,
                uncheckedBorderColor = Wk.colors.hairline,
                uncheckedThumbColor = Wk.colors.inkFaint,
            ),
        )
    }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color, background: Color, size: Dp = 40.dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.36f))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun CircleIconButton(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    container: Color = Wk.colors.card,
    tint: Color = Wk.colors.ink,
    size: Dp = 46.dp,
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .press(onClick)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.48f))
    }
}

/** Шапка вложенного экрана: круглая кнопка «назад», заголовок, действия справа. */
@Composable
fun TopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIconButton(Icons.AutoMirrored.Rounded.ArrowBack, onBack, contentDescription = "Назад")
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineSmall, color = Wk.colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Wk.colors.inkSoft, maxLines = 1)
        }
        actions()
    }
}

@Composable
fun WkTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
) {
    val c = Wk.colors
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = c.ink),
        cursorBrush = SolidColor(c.ink),
        keyboardOptions = keyboardOptions,
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(c.card)
                    .border(1.dp, c.hairline, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, null, tint = c.inkSoft, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                }
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = c.inkFaint, maxLines = 1)
                    inner()
                }
                if (trailing != null) {
                    Spacer(Modifier.width(8.dp)); trailing()
                }
            }
        },
    )
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Wk.colors.hairline),
    )
}

/** Подложка под строкой состояния: появляется, когда контент уезжает под неё при прокрутке. */
@Composable
fun BoxScope.StatusBarScrim(visible: Boolean, color: Color = Wk.colors.paper) {
    val alpha by animateFloatAsState(if (visible) 1f else 0f, label = "scrim")
    Box(
        Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .graphicsLayer { this.alpha = alpha }
            .background(color.copy(alpha = 0.96f)),
    )
}

/** Цвет иконок статус-бара: тёмные на светлой шапке, светлые на ночной. */
@Composable
fun StatusBarIcons(dark: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(dark) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previous = controller?.isAppearanceLightStatusBars
        controller?.isAppearanceLightStatusBars = dark
        onDispose { if (previous != null) controller.isAppearanceLightStatusBars = previous }
    }
}
