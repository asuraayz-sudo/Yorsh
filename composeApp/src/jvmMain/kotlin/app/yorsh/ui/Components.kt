package app.yorsh.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import app.yorsh.DiscType
import app.yorsh.decodeImageData
import kotlin.math.abs

@Composable
fun Modifier.reveal(index: Int = 0, fromY: Dp = 22.dp): Modifier {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(index.coerceAtLeast(0) * 45L)
        visible = true
    }
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(460, easing = FastOutSlowInEasing),
        label = "reveal"
    )
    return this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * fromY.toPx()
        scaleX = 0.972f + 0.028f * progress
        scaleY = 0.972f + 0.028f * progress
    }
}

@Composable
fun Modifier.pressable(enabled: Boolean = true, onClick: () -> Unit): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "press"
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(
            interactionSource = interaction,
            indication = LocalIndication.current,
            enabled = enabled,
            onClick = onClick
        )
}

@Composable
fun DottedBackground(modifier: Modifier = Modifier, alpha: Float = 1f) {
    Canvas(modifier.fillMaxSize()) {
        val step = 34.dp.toPx()
        val radius = 0.9.dp.toPx()
        var y = 18.dp.toPx()
        while (y < size.height) {
            var x = 16.dp.toPx()
            while (x < size.width) {
                drawCircle(YorshColors.TextPrimary.copy(alpha = 0.05f * alpha), radius, Offset(x, y))
                x += step
            }
            y += step
        }
    }
}

@Composable
fun LineTexture(modifier: Modifier = Modifier, alpha: Float = 0.035f) {
    Canvas(modifier.fillMaxSize()) {
        val step = 34.dp.toPx()
        val color = YorshColors.TextPrimary.copy(alpha = alpha)
        var x = -size.height
        while (x < size.width + size.height) {
            drawLine(color, Offset(x, 0f), Offset(x + size.height, size.height), 1f)
            x += step
        }
    }
}

@Composable
fun YorshMark(size: Dp = 44.dp, color: Color = YorshColors.TextPrimary) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension / 108f
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        val stroke = 9.6f * s
        drawLine(color, p(44.5f, 24.5f), p(64.5f, 52f), stroke, StrokeCap.Round)
        drawLine(color, p(64.5f, 52f), p(84.5f, 64.2f), stroke, StrokeCap.Round)
        drawLine(color, p(23f, 73.5f), p(40f, 59.5f), stroke, StrokeCap.Round)
        drawLine(color, p(40f, 59.5f), p(54.5f, 57.5f), stroke, StrokeCap.Round)
        drawCircle(color, stroke / 2f, p(64.5f, 52f))
        drawCircle(color, stroke / 2f, p(40f, 59.5f))
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(28.dp),
    color: Color = YorshColors.Surface,
    padding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier
            .clip(shape)
            .background(color)
            .border(1.dp, YorshColors.Stroke, shape)
            .padding(padding),
        content = content
    )
}

@Composable
fun MonoLabel(text: String, modifier: Modifier = Modifier, color: Color = YorshColors.TextTertiary) {
    Text(
        text = text.uppercase(),
        modifier = modifier,
        color = color,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        letterSpacing = 2.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = YorshColors.TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        trailing?.invoke(this@Row)
    }
}

@Composable
fun YorshTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardType: androidx.compose.ui.text.input.KeyboardType = androidx.compose.ui.text.input.KeyboardType.Text
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        textStyle = TextStyle(
            color = YorshColors.TextPrimary,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp
        ),
        cursorBrush = SolidColor(YorshColors.TextPrimary),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier,
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(YorshColors.TextPrimary.copy(alpha = 0.055f))
                    .border(1.dp, YorshColors.Stroke, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 15.dp)
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, color = YorshColors.TextTertiary, fontSize = 15.sp)
                }
                inner()
            }
        }
    )
}

@Composable
fun YorshButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val bg = if (filled) YorshColors.TextPrimary else Color.Transparent
    val fg = if (filled) YorshColors.Bg else YorshColors.TextPrimary
    Box(
        modifier
            .clip(CircleShape)
            .background(bg)
            .then(if (filled) Modifier else Modifier.border(1.dp, YorshColors.StrokeStrong, CircleShape))
            .pressable(enabled && !loading, onClick)
            .padding(horizontal = 22.dp, vertical = 14.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f },
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            androidx.compose.material3.CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = fg,
                strokeWidth = 2.dp
            )
        } else {
            Text(text, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun CircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    filled: Boolean = false,
    tint: Color = YorshColors.TextPrimary,
    contentDescription: String? = null
) {
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(if (filled) YorshColors.TextPrimary.copy(alpha = 0.10f) else Color.Transparent)
            .pressable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(size * 0.48f))
    }
}

@Composable
fun DataImage(
    dataUrl: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val bitmap = remember(dataUrl) { decodeImageData(dataUrl) }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = modifier, contentScale = contentScale)
    } else {
        Box(
            modifier.background(
                Brush.linearGradient(
                    listOf(YorshColors.SurfaceSoft, YorshColors.Surface)
                )
            )
        )
    }
}

@Composable
fun Avatar(dataUrl: String?, name: String, size: Dp = 44.dp, modifier: Modifier = Modifier) {
    val shape = CircleShape
    Box(
        modifier
            .size(size)
            .clip(shape)
            .background(YorshColors.SurfaceSoft)
            .border(1.dp, YorshColors.StrokeStrong, shape),
        contentAlignment = Alignment.Center
    ) {
        if (dataUrl.isNullOrBlank()) {
            Text(
                text = name.trim().take(1).uppercase().ifBlank { "Y" },
                color = YorshColors.TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).sp
            )
        } else {
            DataImage(dataUrl, Modifier.fillMaxSize())
        }
    }
}

@Composable
fun TypeBadge(type: DiscType, modifier: Modifier = Modifier) {
    Text(
        text = type.name,
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(YorshColors.TextPrimary.copy(alpha = 0.10f))
            .border(1.dp, YorshColors.Stroke, RoundedCornerShape(7.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        color = YorshColors.TextPrimary,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 9.sp,
        letterSpacing = 1.2.sp
    )
}

@Composable
fun EmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier.fillMaxWidth().padding(vertical = 34.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(YorshColors.Surface)
                .border(1.dp, YorshColors.Stroke, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            YorshMark(24.dp, YorshColors.TextTertiary)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, color = YorshColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            color = YorshColors.TextTertiary,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 28.dp)
        )
        if (action != null) {
            Spacer(Modifier.height(18.dp))
            action()
        }
    }
}

@Composable
fun YorshDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .widthIn(min = 300.dp, max = 430.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(30.dp))
                .background(Color(0xFF141416))
                .border(1.dp, YorshColors.StrokeStrong, RoundedCornerShape(30.dp))
                .padding(22.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = YorshColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Box(Modifier.graphicsLayer { rotationZ = 45f }) {
                    CircleButton(Icons.Rounded.Add, onClick = onDismiss, size = 30.dp, tint = YorshColors.TextTertiary, contentDescription = "Fechar")
                }
            }
            Spacer(Modifier.height(18.dp))
            content()
        }
    }
}

@Composable
fun YorshSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = YorshColors.Bg,
            checkedTrackColor = YorshColors.TextPrimary,
            checkedBorderColor = Color.Transparent,
            uncheckedThumbColor = YorshColors.TextPrimary,
            uncheckedTrackColor = YorshColors.TextPrimary.copy(alpha = 0.10f),
            uncheckedBorderColor = YorshColors.StrokeStrong
        )
    )
}

@Composable
fun SwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = YorshColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = YorshColors.TextTertiary, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
        Spacer(Modifier.width(12.dp))
        YorshSwitch(checked, onCheckedChange)
    }
}

@Composable
fun SettingsRow(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressable(onClick = onClick) else Modifier)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = YorshColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(subtitle, color = YorshColors.TextTertiary, fontSize = 12.sp, lineHeight = 16.sp)
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(10.dp))
            trailing()
        }
    }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0) return "--:--"
    val total = ms / 1000
    val m = total / 60
    val s = total % 60
    return "%d:%02d".format(m, s)
}

fun formatTime(ms: Long): String {
    if (ms <= 0) return "0:00"
    val total = ms / 1000
    val m = total / 60
    val s = total % 60
    return "%d:%02d".format(m, s)
}

fun formatBytes(bytes: Long): String {
    val abs = abs(bytes)
    return when {
        abs >= 1_000_000_000L -> "%.1f GB".format(bytes / 1_000_000_000.0)
        abs >= 1_000_000L -> "%.1f MB".format(bytes / 1_000_000.0)
        abs >= 1_000L -> "%.1f KB".format(bytes / 1_000.0)
        else -> "$bytes B"
    }
}
