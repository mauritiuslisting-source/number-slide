package com.eb.numberslide

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs

private val Bg = Color(0xFF1E2A3A)
private val BoardBg = Color(0xFF2B3B52)
private val Slot = Color(0xFF33465F)
private val TileColor = Color(0xFFF2A541)
private val TileHome = Color(0xFFF7C873)
private val TileText = Color(0xFF1E2A3A)
private val Muted = Color(0xFF9FB0C6)

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()
    private lateinit var music: MusicPlayer
    private lateinit var sounds: SoundEffects

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        music = MusicPlayer(applicationContext)
        sounds = SoundEffects(applicationContext)
        vm.onSlide = { sounds.playMove() }
        setContent {
            LaunchedEffect(vm.musicOn) { music.setEnabled(vm.musicOn) }
            LaunchedEffect(vm.soundsOn) { sounds.enabled = vm.soundsOn }
            MaterialTheme(colorScheme = darkColorScheme(primary = TileColor, background = Bg)) {
                Surface(Modifier.fillMaxSize(), color = Bg) { GameScreen(vm) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.resume()
        music.onForeground()
    }

    override fun onDestroy() {
        music.release()
        sounds.release()
        vm.onSlide = null
        super.onDestroy()
    }

    override fun onPause() {
        vm.pause()
        music.onBackground()
        super.onPause()
    }
}

@Composable
fun GameScreen(vm: GameViewModel) {
    Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TextButton(
                    onClick = { vm.toggleSounds() },
                    modifier = Modifier.align(Alignment.CenterStart),
                ) {
                    Text(if (vm.soundsOn) "🔊" else "🔇", fontSize = 22.sp)
                }
                Text("Number Slide", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                TextButton(
                    onClick = { vm.toggleMusic() },
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    Text(
                        "♪",
                        color = if (vm.musicOn) TileColor else Muted,
                        fontSize = 26.sp,
                        textDecoration = if (vm.musicOn) null else TextDecoration.LineThrough,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(3, 4, 5).forEach { n ->
                    val selected = vm.size == n
                    Button(
                        onClick = { if (!selected) vm.newGame(n) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (selected) TileColor else Slot,
                            contentColor = if (selected) TileText else Color.White,
                        ),
                    ) { Text("$n × $n", fontWeight = FontWeight.SemiBold) }
                }
            }
            Spacer(Modifier.height(16.dp))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat("Moves", vm.moves.toString())
                Stat("Time", formatTime(vm.elapsedMs))
                Stat("Best", vm.best?.let { "${it.moves} · ${formatTime(it.timeMs)}" } ?: "–")
            }
            Spacer(Modifier.height(16.dp))

            Box(contentAlignment = Alignment.Center) {
                PuzzleBoard(vm)
                androidx.compose.animation.AnimatedVisibility(
                    visible = vm.won,
                    enter = fadeIn() + scaleIn(initialScale = 0.85f),
                    exit = fadeOut(),
                ) { WinCard(vm) }
            }
            Spacer(Modifier.height(20.dp))

            Button(
                onClick = { vm.newGame() },
                colors = ButtonDefaults.buttonColors(containerColor = TileColor, contentColor = TileText),
            ) { Text("New game", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(8.dp))
            Text(
                "Tap a tile in the empty cell's row or column, or swipe.",
                color = Muted, fontSize = 13.sp, textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Stat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label.uppercase(), color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun PuzzleBoard(vm: GameViewModel) {
    val board = vm.board
    val n = board.size
    val touchSlop = LocalViewConfiguration.current.touchSlop

    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(BoardBg)
            .padding(8.dp),
    ) {
        val gap = 6.dp
        val cell: Dp = (maxWidth - gap * (n - 1)) / n
        val cellPx = with(LocalDensity.current) { (cell + gap).toPx() }

        // One gesture handler for the whole board: short touch = tap, longer drag = swipe.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(n, cellPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        var last: Offset = down.position
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            last = change.position
                            if (!change.pressed) break
                        }
                        val d = last - down.position
                        if (abs(d.x) < touchSlop * 2 && abs(d.y) < touchSlop * 2) {
                            val c = (down.position.x / cellPx).toInt().coerceIn(0, n - 1)
                            val r = (down.position.y / cellPx).toInt().coerceIn(0, n - 1)
                            vm.tap(r * n + c)
                        } else if (abs(d.x) > abs(d.y)) {
                            vm.swipe(if (d.x > 0) Direction.Right else Direction.Left)
                        } else {
                            vm.swipe(if (d.y > 0) Direction.Down else Direction.Up)
                        }
                    }
                },
        ) {
            // Empty slots underneath.
            for (i in 0 until n * n) {
                Box(
                    Modifier
                        .offset(x = (cell + gap) * (i % n), y = (cell + gap) * (i / n))
                        .size(cell)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Slot),
                )
            }
            // Tiles keyed by their number so they animate to new positions.
            board.tiles.forEachIndexed { index, value ->
                if (value != 0) key(n, value) {
                    Tile(
                        value = value,
                        x = (cell + gap) * (index % n),
                        y = (cell + gap) * (index / n),
                        size = cell,
                        home = value == index + 1,
                        fontSize = (cell.value * 0.42f).sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun Tile(value: Int, x: Dp, y: Dp, size: Dp, home: Boolean, fontSize: androidx.compose.ui.unit.TextUnit) {
    val spec = spring<Dp>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    val ax by animateDpAsState(x, spec, label = "x")
    val ay by animateDpAsState(y, spec, label = "y")
    val color by animateColorAsState(if (home) TileHome else TileColor, tween(200), label = "c")
    Box(
        Modifier
            .offset(x = ax, y = ay)
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(color),
        contentAlignment = Alignment.Center,
    ) {
        Text(value.toString(), color = TileText, fontSize = fontSize, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun WinCard(vm: GameViewModel) {
    Column(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(Bg.copy(alpha = 0.94f))
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Solved!", color = TileColor, fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(8.dp))
        Text(
            "${vm.moves} moves in ${formatTime(vm.elapsedMs)}",
            color = Color.White, fontSize = 18.sp,
        )
        if (vm.newRecord) {
            Spacer(Modifier.height(4.dp))
            Text("New best for ${vm.size} × ${vm.size}!", color = TileHome, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { vm.newGame() },
            colors = ButtonDefaults.buttonColors(containerColor = TileColor, contentColor = TileText),
        ) { Text("Play again", fontWeight = FontWeight.Bold) }
    }
}

fun formatTime(ms: Long): String {
    val total = ms / 1000
    return "%d:%02d".format(total / 60, total % 60)
}
