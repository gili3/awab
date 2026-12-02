package com.blockpuzzle.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

val LocalCtrl = staticCompositionLocalOf<GameController> { error("GameController not provided") }

private val GoldText = Color(0xFFFFD84A)
private val InkShadow = Shadow(Color(0xCC0B1A5E), Offset(0f, 4f), 6f)
private val BackdropBrush = Brush.verticalGradient(listOf(Color(0xFF4A7BF2), Color(0xFF2C4FC9), Color(0xFF1A2B8E)))
private val TitleBrush = Brush.verticalGradient(listOf(Color.White, Color(0xFFBFE3FF)))

// ---------------------------------------------------------------- helpers

@Composable
fun T(
    text: String,
    size: Float,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    weight: FontWeight = FontWeight.Bold,
    brush: Brush? = null,
    shadow: Shadow? = null,
    align: TextAlign = TextAlign.Center
) {
    val style = if (brush != null) {
        TextStyle(brush = brush, fontSize = size.sp, fontWeight = weight, textAlign = align, shadow = shadow)
    } else {
        TextStyle(color = color, fontSize = size.sp, fontWeight = weight, textAlign = align, shadow = shadow)
    }
    BasicText(text, modifier, style)
}

enum class BtnKind(val top: Color, val bottom: Color, val edge: Color) {
    Green(Color(0xFF7BE95A), Color(0xFF2FB62B), Color(0xFF1B7F26)),
    Blue(Color(0xFF5CCBFF), Color(0xFF2283EE), Color(0xFF1250B0)),
    Purple(Color(0xFFBF8AFF), Color(0xFF7F48E4), Color(0xFF512BA3)),
    Orange(Color(0xFFFFBC48), Color(0xFFF2711C), Color(0xFFB04A0C))
}

/** Chunky glossy button with a pressed state (scale-down). */
@Composable
fun GameButton(
    text: String,
    kind: BtnKind = BtnKind.Blue,
    icon: AppIcon? = null,
    big: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val ctrl = LocalCtrl.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.94f else 1f, tween(70), label = "btn")
    val shape = RoundedCornerShape(if (big) 22.dp else 16.dp)
    Box(
        modifier
            .graphicsLayer {
                scaleX = sc
                scaleY = sc
            }
            .clip(shape)
            .background(kind.edge)
            .clickable(interactionSource = src, indication = null) {
                ctrl.click()
                onClick()
            }
            .padding(bottom = 5.dp)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(kind.top, kind.bottom)))
                .drawBehind {
                    drawRect(
                        Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0f)),
                            endY = size.height * 0.55f
                        ),
                        size = Size(size.width, size.height * 0.55f)
                    )
                }
                .padding(horizontal = if (big) 36.dp else 16.dp, vertical = if (big) 15.dp else 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                IconView(icon, if (big) 26.dp else 20.dp)
                Spacer(Modifier.width(8.dp))
            }
            T(text, if (big) 22f else 16f, weight = FontWeight.ExtraBold, shadow = Shadow(Color(0x66000000), Offset(0f, 3f), 3f))
        }
    }
}

@Composable
fun IconBtn(icon: AppIcon, size: Dp = 44.dp, onClick: () -> Unit) {
    val ctrl = LocalCtrl.current
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.92f else 1f, tween(70), label = "ibtn")
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .size(size)
            .graphicsLayer {
                scaleX = sc
                scaleY = sc
            }
            .clip(shape)
            .background(Color(0xFF123A9E))
            .clickable(interactionSource = src, indication = null) {
                ctrl.click()
                onClick()
            }
            .padding(bottom = 3.dp)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Color(0xFF69A9FF), Color(0xFF2F63DB)))),
            contentAlignment = Alignment.Center
        ) { IconView(icon, size * 0.52f) }
    }
}

@Composable
fun ToggleSwitch(on: Boolean, onToggle: () -> Unit) {
    val p by animateFloatAsState(if (on) 1f else 0f, tween(160), label = "sw")
    Box(
        Modifier
            .width(58.dp)
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(lerp(Color(0xFF5A6BA8), Color(0xFF39C95A), p))
            .clickable { onToggle() }
            .padding(3.dp)
    ) {
        Box(
            Modifier
                .size(26.dp)
                .graphicsLayer { translationX = p * 26.dp.toPx() }
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}

@Composable
fun Panel(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .fillMaxWidth(0.86f)
            .widthIn(max = 340.dp)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF3358CF), Color(0xFF1B2C8C))))
            .border(2.dp, Color(0xFF7E9CFF), shape)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content
    )
}

/** Full-screen layer that fades in/out (used for splash and home). */
@Composable
fun ScreenLayer(visible: Boolean, content: @Composable BoxScope.() -> Unit) {
    val a by animateFloatAsState(if (visible) 1f else 0f, tween(320), label = "screen")
    if (visible || a > 0.01f) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = a }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            content = content
        )
    }
}

/** Dim backdrop + panel that fades and scales in/out (settings, game over). */
@Composable
fun DialogLayer(visible: Boolean, content: @Composable BoxScope.() -> Unit) {
    val a by animateFloatAsState(if (visible) 1f else 0f, tween(240), label = "dialog")
    if (visible || a > 0.01f) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = a }
                .background(Color(0xB3081545))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.graphicsLayer {
                    val s = 0.88f + 0.12f * a
                    scaleX = s
                    scaleY = s
                },
                content = content
            )
        }
    }
}

@Composable
fun BlueBackdrop() {
    Canvas(Modifier.fillMaxSize()) {
        drawRect(BackdropBrush)
        val c = Offset(size.width * 0.5f, size.height * 0.1f)
        drawCircle(
            Brush.radialGradient(listOf(Color(0x55FFFFFF), Color(0x00FFFFFF)), center = c, radius = size.width),
            radius = size.width, center = c
        )
    }
}

// ---------------------------------------------------------------- root

@Composable
fun GameApp(ctrl: GameController) {
    CompositionLocalProvider(
        LocalCtrl provides ctrl,
        LocalLayoutDirection provides LayoutDirection.Ltr
    ) {
        LaunchedEffect(ctrl.hasFx) {
            while (ctrl.hasFx) {
                androidx.compose.runtime.withFrameNanos {
                    ctrl.tick(System.nanoTime() / 1_000_000L)
                }
            }
        }
        BackHandler(enabled = ctrl.screen == Screen.Playing || ctrl.showSettings) {
            if (ctrl.showSettings) ctrl.showSettings = false else ctrl.goHome()
        }
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        if (!ctrl.inputEnabled) return@awaitEachGesture
                        val slot = ctrl.slotAt(down.position)
                        if (slot < 0) return@awaitEachGesture
                        if (!ctrl.startDrag(slot, down.position)) return@awaitEachGesture
                        down.consume()
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) {
                                ctrl.endDrag()
                                break
                            }
                            ctrl.moveDrag(ch.position)
                            ch.consume()
                        }
                        ctrl.cancelDrag()
                    }
                }
        ) {
            BlueBackdrop()
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 6.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TopBar(ctrl)
                ScoreRow(ctrl)
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val gap = 12.dp
                    // tray height is 0.30 * board side, so board + tray = 1.30 * side
                    val side = minOf(maxWidth - 20.dp, (maxHeight - gap - 4.dp) / 1.30f, 520.dp)
                        .coerceAtLeast(200.dp)
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BoardView(ctrl, side)
                        Spacer(Modifier.height(gap))
                        TrayView(ctrl, side)
                    }
                }
            }
            if (!ctrl.seenHint && ctrl.screen == Screen.Playing) {
                Box(
                    Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(bottom = 4.dp, start = 16.dp, end = 16.dp)
                ) {
                    T(
                        "Drag blocks onto the board. Complete rows or columns to clear them.",
                        12f, color = Color.White.copy(alpha = 0.75f), weight = FontWeight.Normal
                    )
                }
            }
            GhostLayer(ctrl)
            StartScreen(ctrl)
            SettingsDialog(ctrl)
            GameOverDialog(ctrl)
            SplashScreen(ctrl)
        }
    }
}

// ---------------------------------------------------------------- header

@Composable
fun TopBar(ctrl: GameController) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(46.dp)) {
        Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
            IconView(AppIcon.Crown, 30.dp)
            Spacer(Modifier.width(7.dp))
            T(ctrl.best.toString(), 24f, color = GoldText, weight = FontWeight.Black, shadow = InkShadow)
        }
        Box(Modifier.align(Alignment.CenterEnd)) { IconBtn(AppIcon.Gear) { ctrl.openSettings() } }
    }
}

@Composable
fun ScoreRow(ctrl: GameController) {
    val shown by animateIntAsState(ctrl.score, tween(350), label = "score")
    val bump = remember { Animatable(1f) }
    LaunchedEffect(ctrl.score) {
        if (ctrl.score > 0) {
            bump.animateTo(1.22f, tween(80))
            bump.animateTo(1f, tween(180))
        }
    }
    Box(Modifier.fillMaxWidth().height(62.dp)) {
        T(
            shown.toString(), 52f,
            Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    scaleX = bump.value
                    scaleY = bump.value
                },
            weight = FontWeight.Black,
            shadow = Shadow(Color(0xCC0B1A5E), Offset(0f, 6f), 10f)
        )
        if (ctrl.combo > 1 && ctrl.alive) {
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 14.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFFFBC48), Color(0xFFF2711C))))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                T("COMBO ×${ctrl.combo}", 14f, weight = FontWeight.ExtraBold)
            }
        }
    }
}

// ---------------------------------------------------------------- board

@Composable
fun BoardView(ctrl: GameController, side: Dp) {
    val density = LocalDensity.current
    val sidePx = with(density) { side.toPx() }
    ctrl.setGeometry(sidePx)
    BlockSprites.setSize((ctrl.cell * 1.25f).roundToInt())
    val dimAlpha by animateFloatAsState(if (ctrl.dimBoard) 0.4f else 1f, tween(400), label = "dim")
    val amb by rememberInfiniteTransition(label = "amb").animateFloat(
        0f, 1f, infiniteRepeatable(tween(26000, easing = LinearEasing)), label = "ambv"
    )
    Box(
        Modifier
            .size(side)
            .onGloballyPositioned { ctrl.boardOrigin = it.positionInRoot() }
            .graphicsLayer {
                translationX = ctrl.shakeX()
                translationY = ctrl.shakeY()
                alpha = dimAlpha
            }
    ) {
        Canvas(Modifier.fillMaxSize()) { drawBoard(ctrl, amb) }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            for (f in ctrl.floats) {
                androidx.compose.runtime.key(f.born, f.text) { FloatLabel(ctrl, f, sidePx) }
            }
        }
    }
}

@Composable
fun FloatLabel(ctrl: GameController, f: FloatText, sidePx: Float) {
    BasicText(
        f.text,
        modifier = Modifier.graphicsLayer {
            val p = ((ctrl.now - f.born) / 1000f).coerceIn(0f, 1f)
            alpha = if (p < 0.6f) 1f else 1f - (p - 0.6f) / 0.4f
            val sc = if (p < 0.15f) 0.6f + 0.55f * (p / 0.15f) else 1.15f - 0.15f * ((p - 0.15f) / 0.85f)
            scaleX = sc
            scaleY = sc
            translationY = f.yFrac * sidePx - 70f * ctrl.cell / 50f * p
        },
        style = TextStyle(
            color = f.color,
            fontSize = f.size.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            shadow = Shadow(Color(0xFF0B1A5E), Offset(0f, 4f), 12f)
        ),
        softWrap = false
    )
}

fun DrawScope.drawBoard(ctrl: GameController, amb: Float) {
    val t = ctrl.now
    val pad = ctrl.pad
    val cell = ctrl.cell
    val sc = cell / 50f
    val corner = CornerRadius(size.width * 0.04f)

    // one connected deep-blue surface: no grid lines for empty cells
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF1E3190), Color(0xFF0F1B55))), cornerRadius = corner)
    drawRoundRect(Color(0xFF5C7DEB), cornerRadius = corner, style = Stroke(width = size.width * 0.009f))
    drawRoundRect(
        Brush.verticalGradient(
            listOf(Color(0x24FFFFFF), Color(0x00FFFFFF)), endY = size.height * 0.45f
        ),
        cornerRadius = corner
    )

    // ambient light motes drifting upwards inside the board
    for (i in 0 until 9) {
        val ph = (amb * (0.6f + 0.15f * (i % 3)) + i / 9f) % 1f
        val x = size.width * (0.08f + 0.84f * (((i * 37) % 100) / 100f)) +
            sin(2f * PI.toFloat() * (amb + i / 9f)) * size.width * 0.02f
        val y = size.height * (1.02f - 1.04f * ph)
        val fade = sin(PI.toFloat() * ph)
        val r = size.width * (0.006f + 0.004f * (i % 3))
        drawCircle(Color.White.copy(alpha = 0.10f * fade), r * 3.2f, Offset(x, y))
        drawCircle(Color(0xFFBFD4FF).copy(alpha = 0.40f * fade), r, Offset(x, y))
    }

    val b = ctrl.board
    for (i in 0 until N * N) {
        val v = b[i]
        if (v == 0) continue
        val x = pad + (i % N) * cell
        val y = pad + (i / N) * cell
        var scale = 1f
        var flash = 0f
        val cs = ctrl.clearing[i]
        if (cs != null) {
            val tt = (t - cs) / 420f
            if (tt >= 1f) continue
            if (tt >= 0f) {
                if (tt < 0.35f) {
                    scale = 1f + 0.28f * (tt / 0.35f)
                    flash = tt / 0.35f
                } else {
                    scale = 1.28f * (1f - (tt - 0.35f) / 0.65f)
                }
            }
        }
        var shine = 0f
        val ps = ctrl.pop[i]
        if (ps != null) {
            // "stamp" settle: lands slightly large, dips under, then rests at 1
            val tt = (t - ps) / 260f
            if (tt in 0f..1f) {
                val u = 1f - tt
                scale = 1f + 0.22f * u * u - 0.06f * sin(PI.toFloat() * tt)
                shine = 0.4f * u
            }
        }
        if (scale <= 0.01f) continue
        val s = cell * scale
        val ox = x + (cell - s) / 2f
        val oy = y + (cell - s) / 2f
        drawBlock(ox, oy, s, v)
        val glow = max2(flash * 0.75f, shine)
        if (glow > 0f) {
            drawRoundRect(
                Color.White.copy(alpha = glow), Offset(ox + s * 0.03f, oy + s * 0.03f),
                Size(s * 0.94f, s * 0.94f), CornerRadius(s * 0.18f)
            )
        }
    }

    // line-clear preview highlight
    for (i in ctrl.previewLines) {
        drawRoundRect(
            Color(0x44FFFFFF), Offset(pad + (i % N) * cell + cell * 0.03f, pad + (i / N) * cell + cell * 0.03f),
            Size(cell * 0.94f, cell * 0.94f), CornerRadius(cell * 0.18f)
        )
    }

    // translucent placement preview
    val ds = ctrl.dragSlot
    if (ds >= 0 && ctrl.dragNear) {
        val p = ctrl.pieces[ds]
        if (p != null) {
            for (cl in p.shape.cells) {
                val rr = ctrl.dragR + cl.y
                val cc = ctrl.dragC + cl.x
                if (rr < 0 || cc < 0 || rr >= N || cc >= N) continue
                val x = pad + cc * cell
                val y = pad + rr * cell
                if (ctrl.dragOk) {
                    drawRoundRect(
                        Color(0x26FFFFFF), Offset(x + cell * 0.03f, y + cell * 0.03f),
                        Size(cell * 0.94f, cell * 0.94f), CornerRadius(cell * 0.18f)
                    )
                    drawBlock(x, y, cell, p.color, 0.55f)
                } else {
                    drawRoundRect(
                        Color(0x77FF3B3B), Offset(x + cell * 0.04f, y + cell * 0.04f),
                        Size(cell * 0.92f, cell * 0.92f), CornerRadius(cell * 0.18f)
                    )
                }
            }
        }
    }

    // particles
    for (p in ctrl.particles) {
        val dt = (t - p.born).toFloat()
        if (dt < 0f || dt > p.life) continue
        val f = dt / p.life
        val px = p.x + p.vx * dt
        val py = p.y + p.vy * dt + 0.5f * 0.0002f * sc * dt * dt
        val s = p.size * (1f - f)
        if (s <= 0.5f) continue
        val col = p.color.copy(alpha = 1f - f)
        when (p.kind) {
            0 -> drawCircle(col, s / 2f, Offset(px, py))
            1 -> rotate(p.rot + p.vrot * dt, Offset(px, py)) {
                drawRoundRect(col, Offset(px - s / 2f, py - s / 2f), Size(s, s), CornerRadius(s * 0.2f))
            }
            else -> {
                drawCircle(col.copy(alpha = (1f - f) * 0.35f), s * 1.1f, Offset(px, py))
                drawCircle(Color.White.copy(alpha = 1f - f), s * 0.35f, Offset(px, py))
            }
        }
    }

    // combo rings + glow (stronger with bigger combos)
    for (r in ctrl.rings) {
        val f = ((t - r.born) / 650f).coerceIn(0f, 1f)
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            Brush.radialGradient(
                listOf(r.color.copy(alpha = 0.35f * (1f - f)), r.color.copy(alpha = 0f)),
                center = c, radius = size.width * 0.8f
            ),
            radius = size.width * 0.8f, center = c
        )
        drawCircle(
            r.color.copy(alpha = 0.9f * (1f - f)),
            radius = size.width * 0.75f * f,
            center = c,
            style = Stroke(width = 4f * sc * (1f - f) + 1f)
        )
    }

    // big-clear flash
    val fa = ctrl.flashAlpha()
    if (fa > 0f) drawRoundRect(Color.White.copy(alpha = fa), cornerRadius = corner)
}

private fun max2(a: Float, b: Float): Float = if (a > b) a else b

// ---------------------------------------------------------------- tray & ghost

@Composable
fun TrayView(ctrl: GameController, side: Dp) {
    Row(Modifier.width(side).height(side * 0.30f)) {
        for (i in 0 until 3) SlotView(ctrl, i, Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
fun SlotView(ctrl: GameController, i: Int, modifier: Modifier) {
    val piece = ctrl.pieces[i]
    val board = ctrl.board
    val dim = remember(board, piece) { piece != null && !Engine.canAny(board, piece.shape) }
    Box(modifier.onGloballyPositioned { ctrl.slotRects[i] = it.boundsInRoot() }) {
        Canvas(Modifier.fillMaxSize()) {
            if (piece == null) return@Canvas
            val hidden = ctrl.dragSlot == i || ctrl.ret?.slot == i
            if (hidden) return@Canvas
            val tc = ctrl.trayCellFor(piece, size.width, size.height)
            if (tc <= 0f) return@Canvas
            val center = Offset(size.width / 2f, size.height / 2f)
            // disabled state: no legal spot -> desaturated and faded
            drawPieceCentered(piece, center, tc, alpha = if (dim) 0.4f else 1f, gray = dim)
        }
    }
}

@Composable
fun GhostLayer(ctrl: GameController) {
    Canvas(Modifier.fillMaxSize()) {
        val t = ctrl.now
        val cell = ctrl.cell
        val ds = ctrl.dragSlot
        if (ds >= 0) {
            val p = ctrl.pieces[ds]
            if (p != null) drawPieceCentered(p, ctrl.dragCenter, cell * ctrl.dragScale(), shadow = true)
        }
        val r = ctrl.ret
        if (r != null) {
            val f = ((t - r.born) / 180f).coerceIn(0f, 1f)
            val e = 1f - (1f - f) * (1f - f)
            val c = Offset(r.fromC.x + (r.toC.x - r.fromC.x) * e, r.fromC.y + (r.toC.y - r.fromC.y) * e)
            val k = r.fromK + (r.toK - r.fromK) * e
            drawPieceCentered(r.piece, c, cell * k)
        }
    }
}

// ---------------------------------------------------------------- brand, splash, home

@Composable
fun LogoBlocks() {
    val bob by rememberInfiniteTransition(label = "logo").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "logov"
    )
    Canvas(Modifier.size(128.dp)) {
        val s = size.width / 2.1f
        val dy = sin(2f * PI.toFloat() * bob) * s * 0.04f
        rotate(-6f) {
            drawBlock(0f, dy, s, 1)
            drawBlock(s * 1.05f, -dy, s, 2)
            drawBlock(0f, s * 1.05f - dy, s, 5)
            drawBlock(s * 1.05f, s * 1.05f + dy, s, 4)
        }
    }
}

@Composable
fun Logo(reveal: Float) {
    Column(
        Modifier.graphicsLayer {
            alpha = reveal
            val s = 0.8f + 0.2f * reveal
            scaleX = s
            scaleY = s
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        LogoBlocks()
        Spacer(Modifier.height(6.dp))
        T("BLOCK", 54f, weight = FontWeight.Black, brush = TitleBrush, shadow = Shadow(Color(0xFF0B1A6E), Offset(0f, 8f), 0f))
        T("PUZZLE", 54f, weight = FontWeight.Black, brush = TitleBrush, shadow = Shadow(Color(0xFF0B1A6E), Offset(0f, 8f), 0f))
    }
}

@Composable
fun FallingBlocks() {
    val anim by rememberInfiniteTransition(label = "fall").animateFloat(
        0f, 1f, infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "fallv"
    )
    Canvas(Modifier.fillMaxSize()) {
        for (i in 0 until 10) {
            val s = (26 + (i * 13) % 30) * density
            val x = ((i * 37) % 90) / 100f * size.width
            val ph = ((anim + i / 10f) % 1f)
            val y = size.height * (1.05f - ph * 1.2f)
            rotate(ph * 180f, Offset(x + s / 2f, y + s / 2f)) {
                drawBlock(x, y, s, (i % 8) + 1, alpha = 0.4f)
            }
        }
    }
}

@Composable
fun SplashScreen(ctrl: GameController) {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        reveal.animateTo(1f, tween(1000))
        delay(700)
        if (ctrl.screen == Screen.Splash) ctrl.screen = Screen.Start
    }
    ScreenLayer(ctrl.screen == Screen.Splash) {
        BlueBackdrop()
        FallingBlocks()
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) { Logo(reveal.value) }
    }
}

@Composable
fun StartScreen(ctrl: GameController) {
    ScreenLayer(ctrl.screen == Screen.Start) {
        BlueBackdrop()
        FallingBlocks()
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Logo(1f)
            Spacer(Modifier.height(10.dp))
            T("Fill. Clear. Keep Going.", 15f, color = Color.White.copy(alpha = 0.9f), weight = FontWeight.Medium, shadow = InkShadow)
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconView(AppIcon.Crown, 26.dp)
                Spacer(Modifier.width(6.dp))
                T(ctrl.best.toString(), 22f, color = GoldText, weight = FontWeight.Black, shadow = InkShadow)
            }
            Spacer(Modifier.height(22.dp))
            GameButton(
                if (ctrl.alive) "CONTINUE" else "PLAY", BtnKind.Green, AppIcon.Play, big = true,
                modifier = Modifier.width(250.dp)
            ) { if (ctrl.alive) ctrl.resume() else ctrl.startGame() }
            if (ctrl.alive) {
                Spacer(Modifier.height(12.dp))
                GameButton("NEW GAME", BtnKind.Orange, AppIcon.Restart, modifier = Modifier.width(250.dp)) { ctrl.startGame() }
            }
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconBtn(AppIcon.Gear) { ctrl.openSettings() }
                IconBtn(if (ctrl.soundOn) AppIcon.Sound else AppIcon.Mute) { ctrl.toggleSound() }
            }
        }
    }
}

// ---------------------------------------------------------------- dialogs

@Composable
fun SoundRow(ctrl: GameController) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x33000A40))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconView(if (ctrl.soundOn) AppIcon.Sound else AppIcon.Mute, 28.dp)
        Spacer(Modifier.width(10.dp))
        T("Sound", 18f, Modifier.weight(1f), align = TextAlign.Start)
        ToggleSwitch(ctrl.soundOn) {
            ctrl.toggleSound()
            ctrl.click()
        }
    }
}

@Composable
fun SettingsDialog(ctrl: GameController) {
    DialogLayer(ctrl.showSettings) {
        Panel {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconView(AppIcon.Gear, 26.dp)
                Spacer(Modifier.width(8.dp))
                T("SETTINGS", 26f, weight = FontWeight.Black, shadow = InkShadow)
            }
            SoundRow(ctrl)
            if (ctrl.settingsInGame) {
                GameButton("RESUME", BtnKind.Green, AppIcon.Play, big = true, modifier = Modifier.fillMaxWidth()) {
                    ctrl.showSettings = false
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GameButton("RESTART", BtnKind.Orange, AppIcon.Restart, modifier = Modifier.weight(1f)) { ctrl.startGame() }
                    GameButton("HOME", BtnKind.Purple, AppIcon.Home, modifier = Modifier.weight(1f)) { ctrl.goHome() }
                }
            } else {
                GameButton("CLOSE", BtnKind.Blue, null, big = true, modifier = Modifier.fillMaxWidth()) {
                    ctrl.showSettings = false
                }
            }
            T("Block Puzzle © 2026 · No data collected", 11f, color = Color.White.copy(alpha = 0.7f), weight = FontWeight.Normal)
        }
    }
}

@Composable
fun GameOverDialog(ctrl: GameController) {
    DialogLayer(ctrl.screen == Screen.Playing && ctrl.gameOver) {
        Panel {
            T("GAME OVER", 32f, weight = FontWeight.Black, shadow = InkShadow)
            if (ctrl.newBest) T("NEW BEST!", 18f, color = GoldText, weight = FontWeight.ExtraBold)
            T(ctrl.score.toString(), 56f, weight = FontWeight.Black, brush = TitleBrush, shadow = InkShadow)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconView(AppIcon.Crown, 24.dp)
                Spacer(Modifier.width(6.dp))
                T(ctrl.best.toString(), 20f, color = GoldText, weight = FontWeight.Black)
            }
            T(
                "Lines ${ctrl.totalLines} · Max combo ${ctrl.maxCombo}", 14f,
                color = Color.White.copy(alpha = 0.85f), weight = FontWeight.Medium
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton("PLAY AGAIN", BtnKind.Green, AppIcon.Restart, modifier = Modifier.weight(1f)) { ctrl.startGame() }
                GameButton("HOME", BtnKind.Purple, AppIcon.Home, modifier = Modifier.weight(1f)) { ctrl.goHome() }
            }
        }
    }
}
