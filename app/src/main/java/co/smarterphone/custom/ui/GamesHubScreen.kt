package co.smarterphone.custom.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.smarterphone.custom.data.LauncherPalette
import co.smarterphone.custom.data.LauncherSettings
import kotlinx.coroutines.delay
import java.util.ArrayDeque
import kotlin.math.abs
import kotlin.random.Random

enum class RetroGameId(val title: String, val blurb: String) {
    SNAKE("Snake", "Classic keypad snake. Eat food, don't hit walls."),
    BLOCKS("Blocks (Tetris)", "Falling tetrominoes with rotate & drop."),
    GAME_2048("2048", "Slide & merge matching tiles to 2048."),
    MINES("Mines", "8x8 Minesweeper. Tap to uncover, hold to flag."),
    PAIRS("Pairs", "20 cards. Find all 10 matching pairs."),
    SUDOKU("Sudoku", "Offline 9x9 logic puzzle with check."),
    PONG("Retro Pong", "Fast paddle duel against phone AI."),
    BRICKS("Bricks", "Breakout paddle & bouncing ball."),
    RAIDERS("Raiders", "Rows of invaders. Move & fire."),
    CHECKERS("Checkers", "8x8 board. Pass-and-play or practice."),
    CHESS("Chess", "8x8 classic board. Pass-and-play."),
    SOLITAIRE("Solitaire", "Quick Klondike card draw & foundation.")
}

@Composable
fun GamesHubScreen(
    settings: LauncherSettings,
    palette: LauncherPalette,
    font: FontFamily,
    onUpdateSettings: (LauncherSettings) -> Unit,
    onBack: () -> Unit
) {
    var activeGame by remember { mutableStateOf<RetroGameId?>(null) }
    val latestSettings by rememberUpdatedState(settings)
    val latestOnUpdate by rememberUpdatedState(onUpdateSettings)
    val capSec = settings.dailyGameCapMin * 60
    val overCap = capSec > 0 && settings.gameUsedTodaySec >= capSec

    BackHandler(enabled = activeGame != null) {
        activeGame = null
    }

    LaunchedEffect(activeGame) {
        while (activeGame != null) {
            delay(5000L)
            val cur = latestSettings
            val nextSec = cur.gameUsedTodaySec + 5
            latestOnUpdate(cur.copy(gameUsedTodaySec = nextSec))
            val limitSec = cur.dailyGameCapMin * 60
            if (limitSec > 0 && nextSec >= limitSec) {
                activeGame = null
            }
        }
    }

    if (activeGame != null) {
        val g = activeGame!!
        Column(Modifier.fillMaxSize().background(palette.paper).statusBarsPadding().navigationBarsPadding()) {
            RetroTopBar(g.title, palette, font, onBack = { activeGame = null })
            when (g) {
                RetroGameId.SNAKE -> SnakeGame(palette, font)
                RetroGameId.BLOCKS -> BlocksTetrisGame(palette, font)
                RetroGameId.GAME_2048 -> Game2048(palette, font)
                RetroGameId.MINES -> MinesGame(palette, font)
                RetroGameId.PAIRS -> PairsGame(palette, font)
                RetroGameId.SUDOKU -> SudokuGame(palette, font)
                RetroGameId.PONG -> PongGame(palette, font)
                RetroGameId.BRICKS -> BricksGame(palette, font)
                RetroGameId.RAIDERS -> RaidersGame(palette, font)
                RetroGameId.CHECKERS -> BoardGameSimple("Checkers", isChess = false, palette, font)
                RetroGameId.CHESS -> BoardGameSimple("Chess", isChess = true, palette, font)
                RetroGameId.SOLITAIRE -> SolitaireQuickGame(palette, font)
            }
        }
        return
    }

    Column(Modifier.fillMaxSize().background(palette.paper).statusBarsPadding().navigationBarsPadding()) {
        RetroTopBar("RETRO ARCADE (12 GAMES)", palette, font, onBack)
        Column(Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            val usedMin = settings.gameUsedTodaySec / 60
            val capText = if (settings.dailyGameCapMin == 0) "Game Guard: Off" else "Game Guard: ${usedMin}m / ${settings.dailyGameCapMin}m today"
            Text(capText, color = if (overCap) palette.accent else palette.dim, fontFamily = font, fontSize = 12.sp)
        }
        if (overCap) {
            RetroCard(palette, Modifier.padding(14.dp)) {
                Text("Daily Game Time Cap Reached", color = palette.ink, fontFamily = font, fontWeight = FontWeight.SemiBold)
                Text("You hit your ${settings.dailyGameCapMin}m/day limit. Adjust it in Settings if needed.", color = palette.dim, fontFamily = font, fontSize = 12.sp)
            }
        } else {
            LazyColumn(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(RetroGameId.entries) { game ->
                    RetroCard(palette, Modifier.clickable { activeGame = game }) {
                        Text(game.title, color = palette.ink, fontFamily = font, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(game.blurb, color = palette.dim, fontFamily = font, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun SnakeGame(palette: LauncherPalette, font: FontFamily) {
    val grid = 16
    fun spawnFood(body: List<Pair<Int, Int>>): Pair<Int, Int>? {
        val occupied = body.toSet()
        val free = buildList {
            for (y in 0 until grid) for (x in 0 until grid) {
                val cell = x to y
                if (cell !in occupied) add(cell)
            }
        }
        return if (free.isEmpty()) null else free.random()
    }

    var snake by remember { mutableStateOf(listOf(8 to 8, 7 to 8, 6 to 8)) }
    var dir by remember { mutableStateOf(1 to 0) }
    var lastMovedDir by remember { mutableStateOf(1 to 0) }
    var food by remember { mutableStateOf(12 to 8) }
    var alive by remember { mutableStateOf(true) }
    var won by remember { mutableStateOf(false) }
    var score by remember { mutableStateOf(0) }

    LaunchedEffect(alive) {
        while (alive) {
            delay(170L)
            lastMovedDir = dir
            val head = snake.first()
            val next = (head.first + dir.first) to (head.second + dir.second)
            val bodyToCheck = if (next == food) snake else snake.dropLast(1)
            if (next.first !in 0 until grid || next.second !in 0 until grid || next in bodyToCheck) {
                alive = false
            } else {
                val ate = next == food
                val updatedSnake = if (ate) listOf(next) + snake else listOf(next) + snake.dropLast(1)
                snake = updatedSnake
                if (ate) {
                    score += 10
                    val nextFood = spawnFood(updatedSnake)
                    if (nextFood == null) {
                        won = true
                        alive = false
                    } else {
                        food = nextFood
                    }
                }
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Text(
            when {
                won -> "YOU WIN! · SCORE: $score"
                alive -> "SCORE: $score"
                else -> "GAME OVER · SCORE: $score"
            },
            color = palette.ink, fontFamily = font, fontSize = 16.sp, fontWeight = FontWeight.SemiBold
        )
        Canvas(Modifier.size(280.dp).border(2.dp, palette.ink).background(palette.surface)) {
            val cell = size.width / grid
            drawRect(palette.accent, Offset(food.first * cell, food.second * cell), Size(cell - 2f, cell - 2f))
            snake.forEach { (x, y) ->
                drawRect(palette.ink, Offset(x * cell, y * cell), Size(cell - 2f, cell - 2f))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RetroButton("▲", palette, font, modifier = Modifier.width(84.dp)) { if (lastMovedDir.second != 1) dir = 0 to -1 }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RetroButton("◀", palette, font, modifier = Modifier.width(84.dp)) { if (lastMovedDir.first != 1) dir = -1 to 0 }
                RetroButton(if (alive) "5" else "NEW", palette, font, filled = !alive, modifier = Modifier.width(84.dp)) {
                    if (!alive) {
                        val init = listOf(8 to 8, 7 to 8, 6 to 8)
                        snake = init; dir = 1 to 0; lastMovedDir = 1 to 0
                        food = spawnFood(init) ?: (12 to 8)
                        score = 0; won = false; alive = true
                    }
                }
                RetroButton("▶", palette, font, modifier = Modifier.width(84.dp)) { if (lastMovedDir.first != -1) dir = 1 to 0 }
            }
            RetroButton("▼", palette, font, modifier = Modifier.width(84.dp)) { if (lastMovedDir.second != -1) dir = 0 to 1 }
        }
    }
}

@Composable
private fun BlocksTetrisGame(palette: LauncherPalette, font: FontFamily) {
    val cols = 10; val rows = 16
    val shapes = listOf(
        listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0), // I
        listOf(0 to 0, 1 to 0, 0 to 1, 1 to 1), // O
        listOf(1 to 0, 0 to 1, 1 to 1, 2 to 1), // T
        listOf(0 to 0, 0 to 1, 1 to 1, 2 to 1), // J
        listOf(2 to 0, 0 to 1, 1 to 1, 2 to 1), // L
        listOf(1 to 0, 2 to 0, 0 to 1, 1 to 1), // S
        listOf(0 to 0, 1 to 0, 1 to 1, 2 to 1)  // Z
    )
    var board by remember { mutableStateOf(List(rows) { BooleanArray(cols) }) }
    var piece by remember { mutableStateOf(shapes.random()) }
    var px by remember { mutableStateOf(3) }
    var py by remember { mutableStateOf(0) }
    var score by remember { mutableStateOf(0) }
    var over by remember { mutableStateOf(false) }

    fun valid(p: List<Pair<Int, Int>>, nx: Int, ny: Int, b: List<BooleanArray>): Boolean =
        p.all { (dx, dy) ->
            val x = nx + dx; val y = ny + dy
            x in 0 until cols && y in 0 until rows && !b[y][x]
        }

    fun lockAndSpawn() {
        val next = board.map { it.copyOf() }.toMutableList()
        piece.forEach { (dx, dy) ->
            val x = px + dx; val y = py + dy
            if (y in 0 until rows && x in 0 until cols) next[y][x] = true
        }
        val kept = next.filter { row -> !row.all { it } }.toMutableList()
        val cleared = rows - kept.size
        score += cleared * 100
        repeat(cleared) { kept.add(0, BooleanArray(cols)) }
        board = kept
        piece = shapes.random(); px = 3; py = 0
        if (!valid(piece, px, py, board)) over = true
    }

    LaunchedEffect(over) {
        while (!over) {
            delay(420L)
            if (valid(piece, px, py + 1, board)) py++ else lockAndSpawn()
        }
    }

    Column(Modifier.fillMaxSize().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Text(if (over) "GAME OVER · SCORE $score" else "BLOCKS · SCORE $score", color = palette.ink, fontFamily = font, fontWeight = FontWeight.SemiBold)
        Canvas(Modifier.width(200.dp).height(320.dp).border(2.dp, palette.ink).background(palette.surface)) {
            val cw = size.width / cols; val ch = size.height / rows
            for (r in 0 until rows) for (c in 0 until cols) {
                if (board[r][c]) drawRect(palette.ink, Offset(c * cw, r * ch), Size(cw - 2f, ch - 2f))
            }
            piece.forEach { (dx, dy) ->
                drawRect(palette.accent, Offset((px + dx) * cw, (py + dy) * ch), Size(cw - 2f, ch - 2f))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RetroButton("◀", palette, font) { if (!over && valid(piece, px - 1, py, board)) px-- }
            RetroButton("ROT", palette, font) {
                val rot = piece.map { (x, y) -> -y + 2 to x }
                val minX = rot.minOf { it.first }; val minY = rot.minOf { it.second }
                val norm = rot.map { (x, y) -> (x - minX) to (y - minY) }
                if (!over && valid(norm, px, py, board)) piece = norm
            }
            RetroButton("▼", palette, font) { if (!over && valid(piece, px, py + 1, board)) py++ }
            RetroButton("▶", palette, font) { if (!over && valid(piece, px + 1, py, board)) px++ }
            if (over) RetroButton("NEW", palette, font, filled = true) {
                board = List(rows) { BooleanArray(cols) }; score = 0; over = false; px = 3; py = 0
            }
        }
    }
}

@Composable
private fun Game2048(palette: LauncherPalette, font: FontFamily) {
    fun spawn(g: List<Int>): List<Int> {
        val empty = g.indices.filter { g[it] == 0 }
        if (empty.isEmpty()) return g
        val m = g.toMutableList()
        m[empty.random()] = if (Random.nextFloat() < 0.9f) 2 else 4
        return m
    }

    var grid by remember { mutableStateOf(spawn(spawn(List(16) { 0 }))) }
    var score by remember { mutableStateOf(0) }

    fun slideLine(line: List<Int>): Pair<List<Int>, Int> {
        val nz = line.filter { it != 0 }.toMutableList()
        val out = mutableListOf<Int>()
        var pts = 0
        var i = 0
        while (i < nz.size) {
            if (i + 1 < nz.size && nz[i] == nz[i + 1]) {
                val v = nz[i] * 2; out.add(v); pts += v; i += 2
            } else { out.add(nz[i]); i++ }
        }
        while (out.size < 4) out.add(0)
        return out to pts
    }

    fun move(dir: String) {
        val next = grid.toMutableList()
        var gained = 0
        for (idx in 0 until 4) {
            val coords = when (dir) {
                "L" -> listOf(idx * 4, idx * 4 + 1, idx * 4 + 2, idx * 4 + 3)
                "R" -> listOf(idx * 4 + 3, idx * 4 + 2, idx * 4 + 1, idx * 4)
                "U" -> listOf(idx, idx + 4, idx + 8, idx + 12)
                else -> listOf(idx + 12, idx + 8, idx + 4, idx)
            }
            val (slid, p) = slideLine(coords.map { grid[it] })
            gained += p
            coords.forEachIndexed { pos, c -> next[c] = slid[pos] }
        }
        if (next != grid) { score += gained; grid = spawn(next) }
    }

    fun hasMoves(g: List<Int>): Boolean {
        if (g.any { it == 0 }) return true
        for (r in 0 until 4) for (c in 0 until 4) {
            val v = g[r * 4 + c]
            if (c < 3 && g[r * 4 + c + 1] == v) return true
            if (r < 3 && g[(r + 1) * 4 + c] == v) return true
        }
        return false
    }

    val gameOver = remember(grid) { !hasMoves(grid) }

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (gameOver) "NO MOVES · SCORE: $score" else "SCORE: $score",
                color = if (gameOver) palette.accent else palette.ink,
                fontFamily = font, fontSize = 18.sp, fontWeight = FontWeight.SemiBold
            )
            RetroButton("NEW", palette, font) { grid = spawn(spawn(List(16) { 0 })); score = 0 }
        }
        Column(
            modifier = Modifier.pointerInput(Unit) {
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = { dx = 0f; dy = 0f },
                    onDrag = { _, dragAmount ->
                        dx += dragAmount.x
                        dy += dragAmount.y
                    },
                    onDragEnd = {
                        if (abs(dx) > abs(dy) && abs(dx) > 40f) {
                            move(if (dx > 0f) "R" else "L")
                        } else if (abs(dy) > 40f) {
                            move(if (dy > 0f) "D" else "U")
                        }
                    }
                )
            },
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (r in 0 until 4) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (c in 0 until 4) {
                        val v = grid[r * 4 + c]
                        Box(
                            Modifier.size(68.dp).background(if (v == 0) palette.surface else palette.accent).border(1.dp, palette.border),
                            contentAlignment = Alignment.Center
                        ) {
                            if (v > 0) Text("$v", color = palette.onAccent, fontFamily = font, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            RetroButton("▲", palette, font, modifier = Modifier.width(84.dp)) { move("U") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RetroButton("◀", palette, font, modifier = Modifier.width(84.dp)) { move("L") }
                RetroButton("▼", palette, font, modifier = Modifier.width(84.dp)) { move("D") }
                RetroButton("▶", palette, font, modifier = Modifier.width(84.dp)) { move("R") }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MinesGame(palette: LauncherPalette, font: FontFamily) {
    val n = 8
    fun newMines(): Set<Int> = (0 until n * n).shuffled().take(10).toSet()
    var mines by remember { mutableStateOf(newMines()) }
    var revealed by remember { mutableStateOf(emptySet<Int>()) }
    var flagged by remember { mutableStateOf(emptySet<Int>()) }
    var hitMine by remember { mutableStateOf(false) }

    fun adjCount(idx: Int, currentMines: Set<Int> = mines): Int {
        val r = idx / n; val c = idx % n
        var cnt = 0
        for (dr in -1..1) for (dc in -1..1) {
            val nr = r + dr; val nc = c + dc
            if (nr in 0 until n && nc in 0 until n && (nr * n + nc) in currentMines) cnt++
        }
        return cnt
    }

    fun floodReveal(startIdx: Int, currentMines: Set<Int>) {
        val nextRev = revealed.toMutableSet()
        val queue = ArrayDeque<Int>()
        queue.add(startIdx)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            if (cur in nextRev || cur in currentMines || cur in flagged) continue
            nextRev.add(cur)
            if (adjCount(cur, currentMines) == 0) {
                val r = cur / n; val c = cur % n
                for (dr in -1..1) for (dc in -1..1) {
                    val nr = r + dr; val nc = c + dc
                    if (nr in 0 until n && nc in 0 until n) {
                        val ni = nr * n + nc
                        if (ni !in nextRev && ni !in currentMines) queue.add(ni)
                    }
                }
            }
        }
        revealed = nextRev
    }

    val won = !hitMine && revealed.size == n * n - mines.size

    Column(Modifier.fillMaxSize().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(when { hitMine -> "BOOM! HIT A MINE"; won -> "BOARD CLEARED!"; else -> "MINES LEFT: ${mines.size - flagged.size}" }, color = palette.ink, fontFamily = font, fontWeight = FontWeight.SemiBold)
            RetroButton("NEW", palette, font) { mines = newMines(); revealed = emptySet(); flagged = emptySet(); hitMine = false }
        }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            for (r in 0 until n) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (c in 0 until n) {
                        val idx = r * n + c
                        val isRev = idx in revealed || (hitMine && idx in mines)
                        val txt = when {
                            isRev && idx in mines -> "*"
                            isRev -> adjCount(idx).let { if (it == 0) "" else "$it" }
                            idx in flagged -> "F"
                            else -> ""
                        }
                        Box(
                            Modifier.size(36.dp)
                                .background(if (isRev) palette.paper else palette.surface)
                                .border(1.dp, palette.border)
                                .combinedClickable(
                                    onClick = {
                                        if (!hitMine && !won && idx !in flagged) {
                                            val activeMines = if (revealed.isEmpty() && idx in mines) {
                                                val safeSpot = (0 until n * n).first { it !in mines && it != idx }
                                                (mines - idx + safeSpot).also { mines = it }
                                            } else mines
                                            if (idx in activeMines) hitMine = true else floodReveal(idx, activeMines)
                                        }
                                    },
                                    onLongClick = {
                                        if (!hitMine && !won && idx !in revealed) {
                                            flagged = if (idx in flagged) flagged - idx else flagged + idx
                                        }
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(txt, color = if (txt == "*" || txt == "F") palette.accent else palette.ink, fontFamily = font, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        Text("Tap to uncover · Hold to mark mine", color = palette.dim, fontFamily = font, fontSize = 12.sp)
    }
}

@Composable
private fun PairsGame(palette: LauncherPalette, font: FontFamily) {
    val symbols = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I", "J")
    var deck by remember { mutableStateOf((symbols + symbols).shuffled()) }
    var matched by remember { mutableStateOf(emptySet<Int>()) }
    var open by remember { mutableStateOf(emptyList<Int>()) }
    var turns by remember { mutableStateOf(0) }

    LaunchedEffect(open) {
        if (open.size == 2) {
            delay(550L)
            if (deck[open[0]] == deck[open[1]]) matched = matched + open[0] + open[1]
            open = emptyList()
        }
    }

    Column(Modifier.fillMaxSize().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(if (matched.size == 20) "ALL 10 PAIRS IN $turns TURNS!" else "TURNS: $turns", color = palette.ink, fontFamily = font, fontWeight = FontWeight.SemiBold)
            RetroButton("NEW", palette, font) { deck = (symbols + symbols).shuffled(); matched = emptySet(); open = emptyList(); turns = 0 }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            for (r in 0 until 5) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0 until 4) {
                        val idx = r * 4 + c
                        val show = idx in matched || idx in open
                        Box(
                            Modifier.size(64.dp)
                                .background(if (idx in matched) palette.paper else if (show) palette.accent else palette.surface)
                                .border(1.dp, palette.border)
                                .clickable {
                                    if (!show && open.size < 2) {
                                        open = open + idx
                                        if (open.size == 2) turns++
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (show) deck[idx] else "?", color = if (show && idx !in matched) palette.onAccent else palette.ink, fontFamily = font, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
        Text("Find all 10 matching pairs.", color = palette.dim, fontFamily = font, fontSize = 12.sp)
    }
}

@Composable
private fun SudokuGame(palette: LauncherPalette, font: FontFamily) {
    val baseSolution = remember {
        listOf(
            5,3,4,6,7,8,9,1,2, 6,7,2,1,9,5,3,4,8, 1,9,8,3,4,2,5,6,7,
            8,5,9,7,6,1,4,2,3, 4,2,6,8,5,3,7,9,1, 7,1,3,9,2,4,8,5,6,
            9,6,1,5,3,7,2,8,4, 2,8,7,4,1,9,6,3,5, 3,4,5,2,8,6,1,7,9
        )
    }
    fun makePuzzle(): Triple<List<Int>, List<Int>, Set<Int>> {
        val perm = (1..9).shuffled()
        val sol = baseSolution.map { perm[it - 1] }
        val masked = sol.toMutableList()
        val fixed = mutableSetOf<Int>()
        for (i in masked.indices) {
            if (Random.nextFloat() < 0.45f) fixed.add(i) else masked[i] = 0
        }
        return Triple(sol, masked, fixed)
    }
    var state by remember { mutableStateOf(makePuzzle()) }
    val solution = state.first
    var grid by remember { mutableStateOf(state.second) }
    val fixed = state.third
    var selected by remember { mutableStateOf(-1) }
    val solved = grid == solution

    Column(Modifier.fillMaxSize().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (solved) "SUDOKU SOLVED!" else "SUDOKU", color = palette.ink, fontFamily = font, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RetroButton("CLR", palette, font) {
                    if (selected in grid.indices && selected !in fixed) {
                        val m = grid.toMutableList(); m[selected] = 0; grid = m
                    }
                }
                RetroButton("NEW", palette, font) { state = makePuzzle(); grid = state.second; selected = -1 }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            for (r in 0 until 9) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (c in 0 until 9) {
                        val idx = r * 9 + c
                        val v = grid[idx]
                        Box(
                            Modifier.size(34.dp)
                                .background(if (idx == selected) palette.accent else if (idx in fixed) palette.surface else palette.paper)
                                .border(1.dp, palette.border)
                                .clickable { if (idx !in fixed) selected = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            if (v > 0) Text("$v", color = if (idx == selected) palette.onAccent else palette.ink, fontFamily = font, fontSize = 14.sp, fontWeight = if (idx in fixed) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (1..9).forEach { num ->
                RetroButton("$num", palette, font, modifier = Modifier.weight(1f)) {
                    if (selected in grid.indices && selected !in fixed) {
                        val m = grid.toMutableList(); m[selected] = num; grid = m
                    }
                }
            }
        }
    }
}

@Composable
private fun PongGame(palette: LauncherPalette, font: FontFamily) {
    var playerX by remember { mutableStateOf(0.5f) }
    var aiX by remember { mutableStateOf(0.5f) }
    var bx by remember { mutableStateOf(0.5f) }
    var by by remember { mutableStateOf(0.5f) }
    var vx by remember { mutableStateOf(0.015f) }
    var vy by remember { mutableStateOf(0.018f) }
    var pScore by remember { mutableStateOf(0) }
    var aiScore by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(25L)
            bx += vx; by += vy
            if (bx <= 0.03f || bx >= 0.97f) vx = -vx
            aiX += ((bx - aiX) * 0.08f)
            if (by >= 0.90f && abs(bx - playerX) < 0.14f) vy = -abs(vy)
            if (by <= 0.10f && abs(bx - aiX) < 0.14f) vy = abs(vy)
            if (by > 1.0f) { aiScore++; bx = 0.5f; by = 0.5f; vy = -0.018f }
            if (by < 0.0f) { pScore++; bx = 0.5f; by = 0.5f; vy = 0.018f }
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Text("PHONE $aiScore  —  YOU $pScore", color = palette.ink, fontFamily = font, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Canvas(Modifier.fillMaxWidth().height(340.dp).border(2.dp, palette.ink).background(palette.surface)) {
            val pw = size.width * 0.24f; val ph = 14f
            drawRect(palette.dim, Offset(aiX * size.width - pw / 2, size.height * 0.08f), Size(pw, ph))
            drawRect(palette.ink, Offset(playerX * size.width - pw / 2, size.height * 0.90f), Size(pw, ph))
            drawCircle(palette.accent, 10f, Offset(bx * size.width, by * size.height))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RetroButton("◀ LEFT", palette, font, modifier = Modifier.weight(1f).height(52.dp)) { playerX = (playerX - 0.14f).coerceIn(0.12f, 0.88f) }
            RetroButton("RIGHT ▶", palette, font, modifier = Modifier.weight(1f).height(52.dp)) { playerX = (playerX + 0.14f).coerceIn(0.12f, 0.88f) }
        }
    }
}

@Composable
private fun BricksGame(palette: LauncherPalette, font: FontFamily) {
    var paddle by remember { mutableStateOf(0.5f) }
    var bx by remember { mutableStateOf(0.5f) }
    var by by remember { mutableStateOf(0.75f) }
    var vx by remember { mutableStateOf(0.016f) }
    var vy by remember { mutableStateOf(-0.018f) }
    var bricks by remember { mutableStateOf((0 until 24).toSet()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(25L)
            bx += vx; by += vy
            if (bx <= 0.03f || bx >= 0.97f) vx = -vx
            if (by <= 0.03f) vy = abs(vy)
            if (by >= 0.88f && abs(bx - paddle) < 0.16f) vy = -abs(vy)
            if (by > 1f) { bx = 0.5f; by = 0.75f; vy = -0.018f }
            val hit = bricks.firstOrNull { id ->
                val r = id / 6; val c = id % 6
                val x0 = c / 6f; val y0 = 0.08f + r * 0.07f
                bx in x0..(x0 + 1f / 6f) && by in y0..(y0 + 0.06f)
            }
            if (hit != null) { bricks = bricks - hit; vy = -vy }
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Text(if (bricks.isEmpty()) "WALL CLEARED!" else "BRICKS LEFT: ${bricks.size}", color = palette.ink, fontFamily = font, fontWeight = FontWeight.SemiBold)
        Canvas(Modifier.fillMaxWidth().height(340.dp).border(2.dp, palette.ink).background(palette.surface)) {
            bricks.forEach { id ->
                val r = id / 6; val c = id % 6
                drawRect(palette.ink, Offset(c * size.width / 6f + 4f, size.height * (0.08f + r * 0.07f)), Size(size.width / 6f - 8f, size.height * 0.05f))
            }
            val pw = size.width * 0.28f
            drawRect(palette.ink, Offset(paddle * size.width - pw / 2, size.height * 0.88f), Size(pw, 14f))
            drawCircle(palette.accent, 10f, Offset(bx * size.width, by * size.height))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RetroButton("◀", palette, font, modifier = Modifier.weight(1f).height(50.dp)) { paddle = (paddle - 0.15f).coerceIn(0.14f, 0.86f) }
            RetroButton("RESET", palette, font) { bricks = (0 until 24).toSet() }
            RetroButton("▶", palette, font, modifier = Modifier.weight(1f).height(50.dp)) { paddle = (paddle + 0.15f).coerceIn(0.14f, 0.86f) }
        }
    }
}

@Composable
private fun RaidersGame(palette: LauncherPalette, font: FontFamily) {
    fun spawnWave(): Set<Pair<Int, Int>> = (0 until 18).map { (it % 6) + 1 to (it / 6) + 1 }.toSet()
    var shipX by remember { mutableStateOf(4) }
    var bullet by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var raiders by remember { mutableStateOf(spawnWave()) }
    var marchDir by remember { mutableStateOf(1) }
    var tickCount by remember { mutableStateOf(0) }
    var invaded by remember { mutableStateOf(false) }
    var score by remember { mutableStateOf(0) }

    LaunchedEffect(invaded) {
        while (!invaded) {
            delay(130L)
            tickCount++
            bullet?.let { (bx, by) ->
                val nb = bx to (by - 1)
                if (nb in raiders) { raiders = raiders - nb; score += 20; bullet = null }
                else if (nb.second < 0) bullet = null
                else bullet = nb
            }
            if (tickCount % 6 == 0 && raiders.isNotEmpty()) {
                val hitEdge = raiders.any { (x, _) -> x + marchDir !in 0..8 }
                val moved = if (hitEdge) {
                    marchDir = -marchDir
                    raiders.map { (x, y) -> x to (y + 1) }.toSet()
                } else {
                    raiders.map { (x, y) -> (x + marchDir) to y }.toSet()
                }
                raiders = moved
                if (moved.any { (_, y) -> y >= 8 }) invaded = true
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    invaded -> "INVADED! · SCORE $score"
                    raiders.isEmpty() -> "WAVE CLEARED · SCORE $score"
                    else -> "RAIDERS · SCORE $score"
                },
                color = palette.ink, fontFamily = font, fontWeight = FontWeight.SemiBold
            )
            if (invaded || raiders.isEmpty()) {
                RetroButton("NEW WAVE", palette, font, filled = true) {
                    if (invaded) score = 0
                    raiders = spawnWave(); bullet = null; marchDir = 1; invaded = false
                }
            }
        }
        Canvas(Modifier.size(280.dp).border(2.dp, palette.ink).background(palette.surface)) {
            val cell = size.width / 9f
            raiders.forEach { (x, y) -> drawRect(palette.ink, Offset(x * cell + 4f, y * cell + 4f), Size(cell - 8f, cell - 8f)) }
            bullet?.let { (x, y) -> drawRect(palette.accent, Offset(x * cell + cell / 3f, y * cell), Size(cell / 3f, cell / 2f)) }
            drawRect(palette.accent, Offset(shipX * cell + 4f, 8 * cell), Size(cell - 8f, cell * 0.6f))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RetroButton("◀ 4", palette, font, modifier = Modifier.weight(1f)) { shipX = (shipX - 1).coerceAtLeast(0) }
            RetroButton("FIRE 5", palette, font, filled = true, modifier = Modifier.weight(1f)) { if (!invaded && bullet == null) bullet = shipX to 7 }
            RetroButton("6 ▶", palette, font, modifier = Modifier.weight(1f)) { shipX = (shipX + 1).coerceAtMost(8) }
        }
    }
}

@Composable
private fun BoardGameSimple(name: String, isChess: Boolean, palette: LauncherPalette, font: FontFamily) {
    fun initBoard(): List<String> {
        val b = MutableList(64) { "" }
        if (isChess) {
            val backB = listOf("r","n","b","q","k","b","n","r")
            val backW = listOf("R","N","B","Q","K","B","N","R")
            for (i in 0 until 8) { b[i] = backB[i]; b[8 + i] = "p"; b[48 + i] = "P"; b[56 + i] = backW[i] }
        } else {
            for (r in 0..2) for (c in 0..7) if ((r + c) % 2 == 1) b[r * 8 + c] = "b"
            for (r in 5..7) for (c in 0..7) if ((r + c) % 2 == 1) b[r * 8 + c] = "W"
        }
        return b
    }
    var board by remember { mutableStateOf(initBoard()) }
    var sel by remember { mutableStateOf(-1) }
    var turnWhite by remember { mutableStateOf(true) }

    Column(Modifier.fillMaxSize().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$name · ${if (turnWhite) "LIGHT" else "DARK"} TO MOVE", color = palette.ink, fontFamily = font, fontWeight = FontWeight.SemiBold)
            RetroButton("NEW", palette, font) { board = initBoard(); sel = -1; turnWhite = true }
        }
        Column {
            for (r in 0 until 8) {
                Row {
                    for (c in 0 until 8) {
                        val idx = r * 8 + c
                        val darkSq = (r + c) % 2 == 1
                        Box(
                            Modifier.size(38.dp)
                                .background(if (idx == sel) palette.accent else if (darkSq) palette.surface else palette.paper)
                                .border(0.5.dp, palette.border)
                                .clickable {
                                    if (sel == -1) {
                                        if (board[idx].isNotEmpty()) sel = idx
                                    } else {
                                        if (sel != idx) {
                                            val m = board.toMutableList()
                                            m[idx] = m[sel]; m[sel] = ""
                                            board = m; turnWhite = !turnWhite
                                        }
                                        sel = -1
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(board[idx], color = if (idx == sel) palette.onAccent else palette.ink, fontFamily = font, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Text("Tap a piece, then tap destination square.", color = palette.dim, fontFamily = font, fontSize = 12.sp)
    }
}

@Composable
private fun SolitaireQuickGame(palette: LauncherPalette, font: FontFamily) {
    val suits = listOf("♠", "♥", "♦", "♣")
    val ranks = listOf("A","2","3","4","5","6","7","8","9","10","J","Q","K")
    var deck by remember { mutableStateOf(suits.flatMap { s -> ranks.mapIndexed { i, r -> Triple(s, r, i + 1) } }.shuffled()) }
    var drawIdx by remember { mutableStateOf(0) }
    var foundations by remember { mutableStateOf(mapOf("♠" to 0, "♥" to 0, "♦" to 0, "♣" to 0)) }
    val currentCard = deck.getOrNull(drawIdx)

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
        Text("FOUNDATIONS (ACE → KING)", color = palette.dim, fontFamily = font, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            suits.forEach { s ->
                val v = foundations[s] ?: 0
                RetroCard(palette, Modifier.width(72.dp)) {
                    Text(s, color = palette.accent, fontFamily = font, fontSize = 20.sp)
                    Text(if (v == 0) "-" else ranks[v - 1], color = palette.ink, fontFamily = font, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        RetroCard(palette, Modifier.width(160.dp)) {
            Text("CURRENT CARD", color = palette.dim, fontFamily = font, fontSize = 11.sp)
            Spacer(Modifier.height(8.dp))
            Text(currentCard?.let { "${it.second}${it.first}" } ?: "EMPTY", color = palette.ink, fontFamily = font, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            RetroButton("NEXT CARD", palette, font) { if (deck.isNotEmpty()) drawIdx = (drawIdx + 1) % deck.size }
            RetroButton("PLACE", palette, font, filled = true) {
                currentCard?.let { card ->
                    if ((foundations[card.first] ?: 0) + 1 == card.third) {
                        foundations = foundations + (card.first to card.third)
                        deck = deck.filterIndexed { i, _ -> i != drawIdx }
                        if (drawIdx >= deck.size) drawIdx = 0
                    }
                }
            }
            RetroButton("DEAL", palette, font) {
                deck = suits.flatMap { s -> ranks.mapIndexed { i, r -> Triple(s, r, i + 1) } }.shuffled()
                drawIdx = 0; foundations = mapOf("♠" to 0, "♥" to 0, "♦" to 0, "♣" to 0)
            }
        }
    }
}
