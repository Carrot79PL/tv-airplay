package io.github.jqssun.airplay.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.jqssun.airplay.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// The look of the tv-home launcher: glass panels, white cursor with dark ink, Inter.

val Ink = Color(0xFF1C1C1E)
val Soft = Color(0xB3FFFFFF)
val MacGreen = Color(0xFF30D158)
val PanelFill = Color(0xF0242429)
/** Over a moving picture nothing can be blurred, so the panel is only dark and see-through. */
val OverVideo = Color(0xC71E1E22)

@OptIn(ExperimentalTextApi::class)
private fun inter(w: Int) = Font(R.font.inter, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
val Inter = FontFamily(inter(300), inter(400), inter(500), inter(600))

const val WALLS = 5

class Wall(val image: ImageBitmap, val glass: ImageBitmap)

/** Small, blurred and darkened copy; stretched over the screen it serves as the inside of the glass. */
fun glassOf(src: Bitmap, dim: Int = 0x7318181C): ImageBitmap {
    val w = 96
    val h = (96f * src.height / src.width).toInt().coerceIn(1, 96)
    val small = Bitmap.createScaledBitmap(src, w, h, true).copy(Bitmap.Config.ARGB_8888, true)
    val px = IntArray(w * h)
    small.getPixels(px, 0, w, 0, 0, w, h)
    repeat(3) { box(px, w, h, 1, w); box(px, h, w, w, 1) }
    small.setPixels(px, 0, w, 0, 0, w, h)
    Canvas(small).drawColor(dim)
    return small.asImageBitmap()
}

private fun box(px: IntArray, len: Int, lines: Int, step: Int, next: Int, r: Int = 4) {
    val out = IntArray(len)
    for (l in 0 until lines) {
        val o = l * next
        for (i in 0 until len) {
            var a = 0; var b = 0; var c = 0
            for (k in -r..r) {
                val p = px[o + (i + k).coerceIn(0, len - 1) * step]
                a += p shr 16 and 255; b += p shr 8 and 255; c += p and 255
            }
            val n = 2 * r + 1
            out[i] = 255 shl 24 or (a / n shl 16) or (b / n shl 8) or c / n
        }
        for (i in 0 until len) px[o + i * step] = out[i]
    }
}

@Composable
fun rememberWall(index: Int): Wall? {
    val ctx: Context = LocalContext.current.applicationContext
    val wall by produceState<Wall?>(null, index) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bm = ctx.assets.open("wallpapers/${index.mod(WALLS) + 1}.jpg").use { BitmapFactory.decodeStream(it) }
                Wall(bm.asImageBitmap(), glassOf(bm))
            }.getOrNull()
        }
    }
    return wall
}

/** Glass: the blurred wallpaper seen through, a faint sheen from the top and a thin bright edge. */
fun Modifier.glass(glass: ImageBitmap?, radius: Dp = 24.dp, fill: Color = PanelFill, lift: Dp = 18.dp): Modifier = composed {
    var pos by remember { mutableStateOf(Offset.Zero) }
    var root by remember { mutableStateOf(IntSize.Zero) }
    val shape = RoundedCornerShape(radius)
    this
        .onGloballyPositioned { pos = it.positionInRoot(); root = it.findRootCoordinates().size }
        .then(if (lift > 0.dp) Modifier.shadow(lift, shape) else Modifier)
        .clip(shape)
        .drawBehind {
            if (glass != null && root.width > 0) {
                drawImage(
                    glass, IntOffset.Zero, IntSize(glass.width, glass.height),
                    IntOffset(-pos.x.toInt(), -pos.y.toInt()), root, filterQuality = FilterQuality.Low
                )
            } else drawRect(fill)
            drawRect(Brush.verticalGradient(listOf(Color(0x14FFFFFF), Color.Transparent), 0f, 140.dp.toPx()))
        }
        .border(1.dp, Color(0x2EFFFFFF), shape)
}

/** Focusable surface with the launcher's cursor: white fill, dark ink. */
@Composable
fun Pressable(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(14.dp),
    rest: Color = Color.Transparent,
    grow: Float = 1f,
    content: @Composable BoxScope.(ink: Color) -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val t by animateFloatAsState(if (focused) 1f else 0f, label = "cursor")
    Box(
        modifier = modifier
            .scale(1f + (grow - 1f) * t)
            .onFocusChanged { focused = it.isFocused }
            .clip(shape)
            .background(androidx.compose.ui.graphics.lerp(rest, Color(0xFAFFFFFF), t))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) { content(if (focused) Ink else Color.White) }
}

@Composable
fun MacButton(label: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Pressable(onClick, modifier, CircleShape, Color(0x24FFFFFF), 1.05f) { ink ->
        Row(Modifier.padding(horizontal = 20.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = ink, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(9.dp))
            Text(label, color = ink, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}

@Composable
fun MacRound(icon: ImageVector, label: String, size: Dp, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Pressable(onClick, modifier.size(size), CircleShape, Color(0x24FFFFFF), 1.08f) { ink ->
        Icon(icon, label, tint = ink, modifier = Modifier.align(Alignment.Center).size(size * 0.52f))
    }
}

/** One row of a panel: name on the left, value or a switch on the right. */
@Composable
fun MacRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    on: Boolean? = null,
    note: String? = null
) {
    Pressable(onClick, modifier.fillMaxWidth().heightIn(min = 46.dp)) { ink ->
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = ink, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (note != null) Text(note, color = ink.copy(alpha = 0.62f), fontSize = 11.5.sp, lineHeight = 15.sp)
            }
            if (value != null) {
                Spacer(Modifier.width(12.dp))
                Text(value, color = ink.copy(alpha = 0.62f), fontSize = 14.sp, maxLines = 1)
            }
            if (on != null) {
                Spacer(Modifier.width(12.dp))
                MacSwitch(on, ink)
            }
        }
    }
}

@Composable
private fun MacSwitch(on: Boolean, ink: Color) {
    val t by animateFloatAsState(if (on) 1f else 0f, label = "switch")
    Box(
        Modifier.size(40.dp, 24.dp).clip(CircleShape)
            .background(androidx.compose.ui.graphics.lerp(ink.copy(alpha = 0.22f), MacGreen, t))
    ) {
        Box(Modifier.padding(2.dp).offset(x = 16.dp * t).size(20.dp).shadow(2.dp, CircleShape).background(Color.White, CircleShape))
    }
}

/** The mark on a blue tile, as on the app icon. */
@Composable
fun AirTile(size: Dp) {
    Icon(
        androidx.compose.ui.res.painterResource(R.drawable.airplay_mark), null, tint = Color.White,
        modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.225f))
            .background(Brush.verticalGradient(listOf(Color(0xFF4FB4FF), Color(0xFF0A62F0))))
            .padding(size * 0.2f)
    )
}
