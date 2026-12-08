package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AvatarTone
import com.example.ui.theme.LocalVibeColors
import com.example.ui.theme.VibeDestination
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MeshBackground(destination: VibeDestination, modifier: Modifier = Modifier) {
    val tints = destination.meshTints
    val transition = rememberInfiniteTransition(label = "mesh_drift")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "mesh_phase"
    )
    val bgColor = MaterialTheme.colorScheme.background

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = bgColor)
        val w = size.width
        val h = size.height
        val positions = listOf(
            Offset(w * 0.14f + cos(phase) * 28f, h * 0.08f + sin(phase) * 24f),
            Offset(w * 0.88f - sin(phase) * 32f, h * 0.24f + cos(phase) * 26f),
            Offset(w * 0.18f + sin(phase * 0.8f) * 26f, h * 0.78f - cos(phase) * 28f),
            Offset(w * 0.82f - cos(phase * 0.9f) * 28f, h * 0.85f - sin(phase) * 22f),
        )
        val radii = listOf(w * 0.65f, w * 0.58f, w * 0.60f, w * 0.55f)
        tints.forEachIndexed { idx, color ->
            val center = positions[idx % positions.size]
            val radius = radii[idx % radii.size]
            val peakAlpha = if (idx == 0) 0.26f else 0.18f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color.copy(alpha = peakAlpha), color.copy(alpha = 0.08f), Color.Transparent),
                    center = center,
                    radius = radius
                ),
                center = center,
                radius = radius
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(28.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val vibeColors = LocalVibeColors.current
    val baseModifier = modifier
        .clip(shape)
        .background(vibeColors.glassFill)
        .border(1.dp, vibeColors.glassBorder, shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Column(
        modifier = baseModifier.padding(contentPadding),
        content = content
    )
}

@Composable
fun VibeMark(size: Dp = 36.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.img_vibe_mark),
        contentDescription = "Vibe logo mark",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    )
}

@Composable
fun Wordmark(compact: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        VibeMark(size = if (compact) 34.dp else 42.dp)
        Text(
            text = "vibe",
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = if (compact) 19.sp else 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun VibeAvatar(
    initials: String,
    size: Dp = 44.dp,
    masked: Boolean = false,
    online: Boolean = false,
    toneKey: String = AvatarTone.DEEP.key,
    modifier: Modifier = Modifier,
) {
    val vibeColors = LocalVibeColors.current
    val scheme = MaterialTheme.colorScheme
    val (bgColor, textColor) = when (AvatarTone.fromKey(toneKey)) {
        AvatarTone.VIOLET -> scheme.primary to scheme.onPrimary
        AvatarTone.SLATE -> scheme.surfaceContainerHighest to scheme.onSurface
        AvatarTone.DEEP -> scheme.primaryContainer to scheme.onPrimaryContainer
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(bgColor)
                .border(1.dp, vibeColors.glassBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (masked) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(scheme.primary.copy(alpha = 0.88f), scheme.tertiary.copy(alpha = 0.55f))
                        )
                    )
                    drawCircle(
                        color = scheme.onSurface.copy(alpha = 0.45f),
                        radius = this.size.minDimension * 0.43f,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    val w = this.size.width
                    val h = this.size.height
                    val smile1 = Path().apply {
                        moveTo(w * 0.30f, h * 0.52f)
                        quadraticTo(w * 0.50f, h * 0.34f, w * 0.70f, h * 0.52f)
                    }
                    val smile2 = Path().apply {
                        moveTo(w * 0.37f, h * 0.65f)
                        quadraticTo(w * 0.50f, h * 0.58f, w * 0.63f, h * 0.65f)
                    }
                    drawPath(smile1, color = scheme.onPrimary.copy(alpha = 0.75f), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(smile2, color = scheme.onPrimary.copy(alpha = 0.75f), style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                }
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Masked student avatar",
                    tint = scheme.onPrimaryContainer,
                    modifier = Modifier.size(size * 0.34f)
                )
            } else {
                Text(
                    text = initials.take(2).uppercase(),
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = (size.value * 0.34f).sp),
                    color = textColor
                )
            }
        }
        if (online) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(scheme.primary)
                    .border(2.dp, scheme.surface, CircleShape)
            )
        }
    }
}

enum class VibeButtonVariant { Primary, Tonal, Outline, Error }

@Composable
fun VibeButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: VibeButtonVariant = VibeButtonVariant.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val vibeColors = LocalVibeColors.current
    val shape = RoundedCornerShape(999.dp)

    if (variant == VibeButtonVariant.Outline) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            border = BorderStroke(1.dp, scheme.outline),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = vibeColors.glassFill,
                contentColor = scheme.onSurface
            ),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = modifier.height(48.dp)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    } else {
        val (container, content) = when (variant) {
            VibeButtonVariant.Primary -> scheme.primary to scheme.onPrimary
            VibeButtonVariant.Tonal -> scheme.primaryContainer to scheme.onPrimaryContainer
            VibeButtonVariant.Error -> scheme.surfaceContainerHigh to scheme.error
            VibeButtonVariant.Outline -> vibeColors.glassFill to scheme.onSurface
        }
        Button(
            onClick = onClick,
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = container,
                contentColor = content,
                disabledContainerColor = container.copy(alpha = 0.4f),
                disabledContentColor = content.copy(alpha = 0.5f)
            ),
            border = if (variant == VibeButtonVariant.Error) BorderStroke(1.dp, scheme.error) else null,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            modifier = modifier.height(48.dp)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text = label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun VibeChip(
    label: String,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(999.dp)
    val bg = if (selected) scheme.primary else scheme.surfaceContainerLow
    val fg = if (selected) scheme.onPrimary else scheme.onSurfaceVariant
    val border = if (selected) scheme.primary else scheme.outline

    Surface(
        shape = shape,
        color = bg,
        border = BorderStroke(1.dp, border),
        modifier = modifier
            .height(40.dp)
            .let { if (onClick != null) it.clip(shape).clickable(onClick = onClick) else it }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selected) {
                Icon(imageVector = Icons.Rounded.Check, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
            } else if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
            }
            Text(
                text = label,
                style = if (selected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun VibeIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    accent: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val vibeColors = LocalVibeColors.current
    IconButton(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(44.dp)
            .clip(CircleShape)
            .background(if (accent) scheme.primaryContainer else vibeColors.glassFill)
            .border(1.dp, scheme.outlineVariant, CircleShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (accent) scheme.primary else scheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
    )
}

@Composable
fun SectionHeading(
    title: String,
    detail: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!detail.isNullOrBlank()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) trailing()
    }
}

@Composable
fun ScreenHeader(
    title: String,
    subtitle: String? = null,
    eyebrow: String? = null,
    onAbout: () -> Unit,
    action: (@Composable () -> Unit)? = null,
    compact: Boolean = false,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Wordmark(compact = true)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (action != null) action()
                VibeIconButton(
                    icon = Icons.Outlined.Info,
                    contentDescription = "About this prototype",
                    onClick = onAbout,
                    modifier = Modifier.testTag("about_button")
                )
            }
        }
        if (!compact) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!eyebrow.isNullOrBlank()) {
                    Eyebrow(eyebrow)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun PrototypeBanner(
    onAbout: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Science,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = stringResource(R.string.prototype_banner_text),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            VibeIconButton(
                icon = Icons.Outlined.Info,
                contentDescription = "About the prototype",
                onClick = onAbout,
                modifier = Modifier.testTag("banner_about_button")
            )
            VibeIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = "Dismiss prototype reminder",
                onClick = onDismiss,
                modifier = Modifier.testTag("banner_dismiss_button")
            )
        }
    }
}

enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    Pulse("Pulse", Icons.Rounded.GraphicEq, Icons.Rounded.GraphicEq),
    Hubs("Hubs", Icons.Rounded.Group, Icons.Outlined.Group),
    Discover("Discover", Icons.Rounded.Explore, Icons.Outlined.Explore),
    Inbox("Inbox", Icons.Rounded.ChatBubble, Icons.Outlined.ChatBubbleOutline),
    Me("Me", Icons.Rounded.Person, Icons.Outlined.PersonOutline),
}

@Composable
fun FloatingBottomNavigation(
    activeTab: MainTab,
    requestCount: Int,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = MainTab.entries
    val activeIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val scheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(999.dp),
            contentPadding = PaddingValues(8.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
            ) {
                val cellWidth = maxWidth / tabs.size
                val markerOffset by animateDpAsState(
                    targetValue = cellWidth * activeIndex,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    label = "nav_pill_offset"
                )
                Box(
                    modifier = Modifier
                        .offset(x = markerOffset)
                        .width(cellWidth)
                        .height(58.dp)
                        .align(Alignment.CenterStart)
                        .clip(RoundedCornerShape(999.dp))
                        .background(scheme.primaryContainer)
                )
                Row(modifier = Modifier.fillMaxSize()) {
                    tabs.forEach { tab ->
                        val selected = tab == activeTab
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onSelect(tab) }
                                .testTag("nav_tab_${tab.label.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(contentAlignment = Alignment.TopEnd) {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        tint = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    if (tab == MainTab.Inbox && requestCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .offset(x = 4.dp, y = (-2).dp)
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(scheme.error)
                                                .border(1.dp, scheme.surfaceContainer, CircleShape)
                                        )
                                    }
                                }
                                Text(
                                    text = tab.label,
                                    style = if (selected) MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp) else MaterialTheme.typography.labelMedium.copy(fontSize = 11.sp),
                                    color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
