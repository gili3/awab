package com.blockpuzzle.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.lerp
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

val LocalCtrl = staticCompositionLocalOf<GameController> { error("GameController not provided") }

private val ScoreBrush = Brush.horizontalGradient(listOf(Color(0xFF22D3EE), Color(0xFFA78BFA), Color(0xFFF472B6)))
private val TitleBrush = Brush.horizontalGradient(listOf(Color(0xFF60A5FA), Color(0xFFC084FC), Color(0xFFFB7185)))

// ---------------------------------------------------------------- helpers

@Composable
fun T(
    text: String,
    size: Float,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    weight: FontWeight = FontWeight.Bold,
    brush: Brush? = null
) {
    val style = if (brush != null) {
        TextStyle(brush = brush, fontSize = size.sp, fontWeight = weight, textAlign = TextAlign.Center)
    } else {
        TextStyle(color = color, fontSize = size.sp, fontWeight = weight, textAlign = TextAlign.Center)
    }
    BasicText(text, modifier, style)
}

@Composable
fun GameButton(text: String, big: Boolean = false, onClick: () -> Unit) {
    val ctrl = LocalCtrl.current
    Box(
        Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF6366F1), Color(0xFF4F46E5))))
            .clickable {
                ctrl.click()
                onClick()
            }
            .padding(horizontal = if (big) 48.dp else 24.dp, vertical = if (big) 16.dp else 12.dp),
        contentAlignment = Alignment.Center
    ) { T(text, if (big) 22f else 16f) }
}

@Composable
fun IconBtn(text: String, onClick: () -> Unit) {
    val ctrl = LocalCtrl.current
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x1CFFFFFF))
            .clickable {
                ctrl.click()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) { T(text, 18f) }
}

fun DrawScope.drawBlock(x: Float, y: Float, s: Float, c: Color, a: Float = 1f) {
    val b = s * 0.14f
    drawRect(c.copy(alpha = a), Offset(x, y), Size(s, s))
    drawRect(Color.White.copy(alpha = 0.38f * a), Offset(x, y), Size(s, b))
    drawRect(Color.White.copy(alpha = 0.22f * a), Offset(x, y + b), Size(b, s - 2f * b))
    drawRect(Color.Black.copy(alpha = 0.28f * a), Offset(x, y + s - b), Size(s, b))
    drawRect(Color.Black.copy(alpha = 0.18f * a), Offset(x + s - b, y + b), Size(b, s - 2f * b))
    drawRect(Color.Black.copy(alpha = 0.35f * a), Offset(x, y), Size(s, s), style = Stroke(width = 1f))
}

fun DrawScope.drawPiece(
    p: Piece, topLeft: Offset, cell: Float,
    alpha: Float = 1f, gray: Boolean = false, shadow: Boolean = false
) {
    val base = if (gray) lerp(colorOf(p.color), Color(0xFF8A8FA8), 0.6f) else colorOf(p.color)
    if (shadow) {
        for (c in p.shape.cells) {
            drawRect(
                Color(0x59000000),
                Offset(topLeft.x + c.x * cell, topLeft.y + c.y * cell + cell * 0.18f),
                Size(cell, cell)
            )
        }
    }
    for (c in p.shape.cells) drawBlock(topLeft.x + c.x * cell, topLeft.y + c.y * cell, cell, base, alpha)
}

// ---------------------------------------------------------------- root

@Composable
fun GameApp(ctrl: GameController) {
    CompositionLocalProvider(LocalCtrl provides ctrl) {
        LaunchedEffect(ctrl.hasFx) {
            while (ctrl.hasFx) {
                androidx.compose.runtime.withFrameNanos {
                    ctrl.tick(System.nanoTime() / 1_000_000L)
                }
            }
        }
        BackHandler(enabled = ctrl.screen == Screen.Playing) {
            if (ctrl.gameOver) ctrl.goHome()
            else if (ctrl.showSettings) ctrl.showSettings = false
            else ctrl.goHome()
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF241A63), Color(0xFF0D1030), Color(0xFF070818))))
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
            Column(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 8.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HeaderBar(ctrl)
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val side = minOf(maxWidth * 0.94f, maxHeight - 150.dp, 480.dp).coerceAtLeast(220.dp)
                    Column(
                        Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        BoardView(ctrl, side)
                        Spacer(Modifier.height(18.dp))
                        TrayView(ctrl, side)
                        Box(Modifier.height(36.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                            if (!ctrl.seenHint && ctrl.screen == Screen.Playing) {
                                T(
                                    "Drag blocks onto the board. Complete rows or columns to clear them.",
                                    13f, color = Color.White.copy(alpha = 0.7f), weight = FontWeight.Normal
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
            GhostLayer(ctrl)
            if (ctrl.screen == Screen.Start) StartOverlay(ctrl)
            if (ctrl.screen == Screen.Playing && ctrl.showSettings) SettingsOverlay(ctrl)
            if (ctrl.screen == Screen.Playing && ctrl.gameOver) GameOverOverlay(ctrl)
        }
    }
}

// ---------------------------------------------------------------- header

@Composable
fun HeaderBar(ctrl: GameController) {
    val shown by animateIntAsState(ctrl.score, tween(350), label = "score")
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(64.dp)) {
        Row(Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
            T("👑", 15f)
            Spacer(Modifier.width(5.dp))
            T(ctrl.best.toString(), 15f, color = Color(0xFFFACC15), weight = FontWeight.ExtraBold)
        }
        T(shown.toString(), 56f, Modifier.align(Alignment.Center), weight = FontWeight.Black, brush = ScoreBrush)
        Row(Modifier.align(Alignment.CenterEnd), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconBtn("🏠") { ctrl.goHome() }
            IconBtn("⚙") { ctrl.showSettings = true }
        }
    }
}

// ---------------------------------------------------------------- board

@Composable
fun BoardView(ctrl: GameController, side: Dp) {
    val density = LocalDensity.current
    val sidePx = with(density) { side.toPx() }
    ctrl.setGeometry(sidePx)
    val dimAlpha by animateFloatAsState(if (ctrl.dimBoard) 0.4f else 1f, tween(400), label = "dim")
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
        Canvas(Modifier.fillMaxSize()) { drawBoard(ctrl) }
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
            shadow = Shadow(Color.Black, Offset(0f, 3f), 12f)
        )
    )
}

fun DrawScope.drawBoard(ctrl: GameController) {
    val t = ctrl.now
    val pad = ctrl.pad
    val cell = ctrl.cell
    val sc = cell / 50f
    val corner = CornerRadius(size.width * 0.035f)

    // one connected surface: no grid lines for empty cells
    drawRoundRect(Color(0xFF0E1233), cornerRadius = corner)
    drawRoundRect(Color(0x1FFFFFFF), cornerRadius = corner, style = Stroke(width = 3f))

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
        val ps = ctrl.pop[i]
        if (ps != null) {
            val tt = (t - ps) / 220f
            if (tt in 0f..1f) scale = 1f + 0.12f * sin(PI.toFloat() * tt)
        }
        if (scale <= 0.01f) continue
        val s = cell * scale
        val ox = x + (cell - s) / 2f
        val oy = y + (cell - s) / 2f
        drawBlock(ox, oy, s, colorOf(v))
        if (flash > 0f) drawRect(Color.White.copy(alpha = flash * 0.7f), Offset(ox, oy), Size(s, s))
    }

    // line-clear preview highlight
    for (i in ctrl.previewLines) {
        drawRect(Color(0x38FFFFFF), Offset(pad + (i % N) * cell, pad + (i / N) * cell), Size(cell, cell))
    }

    // placement preview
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
                if (ctrl.dragOk) drawBlock(x, y, cell, colorOf(p.color), 0.55f)
                else drawRect(Color(0x77EF4444), Offset(x, y), Size(cell, cell))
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
        if (p.square) drawRect(col, Offset(px - s / 2f, py - s / 2f), Size(s, s))
        else drawCircle(col, s / 2f, Offset(px, py))
    }

    // combo rings
    for (r in ctrl.rings) {
        val f = ((t - r.born) / 650f).coerceIn(0f, 1f)
        drawCircle(
            r.color.copy(alpha = 0.9f * (1f - f)),
            radius = size.width * 0.75f * f,
            center = Offset(size.width / 2f, size.height / 2f),
            style = Stroke(width = 4f * sc * (1f - f) + 1f)
        )
    }

    // big-clear flash
    val fa = ctrl.flashAlpha()
    if (fa > 0f) drawRoundRect(Color.White.copy(alpha = fa), cornerRadius = corner)
}

// ---------------------------------------------------------------- tray & ghost

@Composable
fun TrayView(ctrl: GameController, side: Dp) {
    val density = LocalDensity.current
    val slotWPx = with(density) { (side / 3).toPx() }
    val trayCell = min(ctrl.cell * 0.62f, slotWPx / 5.6f)
    val h = with(density) { (trayCell * 4f + 12.dp.toPx()).toDp() }
    Row(Modifier.width(side).height(h)) {
        for (i in 0 until 3) SlotView(ctrl, i, trayCell, Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
fun SlotView(ctrl: GameController, i: Int, tc: Float, modifier: Modifier) {
    val piece = ctrl.pieces[i]
    val board = ctrl.board
    val dim = remember(board, piece) { piece != null && !Engine.canAny(board, piece.shape) }
    Box(modifier.onGloballyPositioned { ctrl.slotRects[i] = it.boundsInRoot() }) {
        Canvas(Modifier.fillMaxSize()) {
            if (piece == null) return@Canvas
            val hidden = ctrl.dragSlot == i || ctrl.ret?.slot == i
            val a = if (hidden) 0.25f else if (dim) 0.32f else 1f
            val tl = Offset((size.width - piece.shape.w * tc) / 2f, (size.height - piece.shape.h * tc) / 2f)
            drawPiece(piece, tl, tc, alpha = a, gray = dim)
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
            if (p != null) drawPiece(p, ctrl.dragTopLeft, cell, shadow = true)
        }
        val r = ctrl.ret
        if (r != null) {
            val f = ((t - r.born) / 180f).coerceIn(0f, 1f)
            val e = 1f - (1f - f) * (1f - f)
            val pos = lerp(r.from, r.to, e)
            val scale = 1f - 0.4f * e
            val w = r.piece.shape.w * cell
            val h = r.piece.shape.h * cell
            val tl = Offset(pos.x + (w - w * scale) / 2f, pos.y + (h - h * scale) / 2f)
            drawPiece(r.piece, tl, cell * scale)
        }
    }
}

// ---------------------------------------------------------------- overlays

@Composable
fun Overlay(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xE6070818))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
fun StartOverlay(ctrl: GameController) {
    Overlay {
        FallingBlocks()
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            T("BLOCK", 52f, weight = FontWeight.Black, brush = TitleBrush)
            T("PUZZLE", 52f, weight = FontWeight.Black, brush = TitleBrush)
            T("Fill. Clear. Keep Going.", 15f, color = Color.White.copy(alpha = 0.8f), weight = FontWeight.Normal)
            T("BEST ${ctrl.best}", 16f, color = Color.White.copy(alpha = 0.8f))
            GameButton(if (ctrl.alive) "▶ CONTINUE" else "▶ PLAY", big = true) {
                if (ctrl.alive) ctrl.resume() else ctrl.startGame()
            }
            if (ctrl.alive) GameButton("New Game") { ctrl.startGame() }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                IconBtn(if (ctrl.soundOn) "🔊" else "🔇") { ctrl.toggleSound() }
                IconBtn(if (ctrl.hapticsOn) "📳" else "📴") { ctrl.toggleHaptics() }
            }
        }
    }
}

@Composable
fun FallingBlocks() {
    val anim by rememberInfiniteTransition(label = "fall").animateFloat(
        0f, 1f, infiniteRepeatable(tween(16000, easing = LinearEasing)), label = "fallv"
    )
    Canvas(Modifier.fillMaxSize()) {
        for (i in 0 until 10) {
            val s = (20 + (i * 13) % 24) * density
            val x = ((i * 37) % 90) / 100f * size.width
            val ph = ((anim + i / 10f) % 1f)
            val y = size.height * (1.05f - ph * 1.2f)
            rotate(ph * 180f, Offset(x + s / 2f, y + s / 2f)) {
                drawRoundRect(
                    PALETTE[i % 8].copy(alpha = 0.25f), Offset(x, y), Size(s, s),
                    cornerRadius = CornerRadius(s * 0.2f)
                )
            }
        }
    }
}

@Composable
fun SettingsOverlay(ctrl: GameController) {
    Overlay {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            T("Settings", 28f)
            GameButton("Sound: " + if (ctrl.soundOn) "ON" else "OFF") { ctrl.toggleSound() }
            GameButton("Haptics: " + if (ctrl.hapticsOn) "ON" else "OFF") { ctrl.toggleHaptics() }
            GameButton("Restart") { ctrl.startGame() }
            GameButton("Return") { ctrl.showSettings = false }
            T("Block Puzzle © 2026 · No data collected", 12f, color = Color.White.copy(alpha = 0.7f), weight = FontWeight.Normal)
        }
    }
}

@Composable
fun GameOverOverlay(ctrl: GameController) {
    Overlay {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
            T("GAME OVER", 34f, weight = FontWeight.Black)
            T("Score ${ctrl.score}", 20f)
            T("Best ${ctrl.best} · Lines ${ctrl.totalLines} · Max combo ${ctrl.maxCombo}", 15f, color = Color.White.copy(alpha = 0.85f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GameButton("Play Again") { ctrl.startGame() }
                GameButton("🏠 Home") { ctrl.goHome() }
            }
        }
    }
}
