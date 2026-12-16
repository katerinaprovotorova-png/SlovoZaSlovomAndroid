package ru.slovazaslovom.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay

private val Ink = Color(0xFF202638)
private val Accent = Color(0xFF3867D6)
private val Selected = Color(0xFFFFE08A)
private val SelectedWord = Color(0xFFDCE8FF)
private val Solved = Color(0xFFD8F1E4)
private val Paper = Color(0xFFF4F6FA)
private val CellBorder = Color(0xFF9BA8BC)
private val KeyboardKey = Color(0xFFFFFFFF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        val database = PuzzleDatabase(this)
        database.writableDatabase
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = Paper) {
                    ReferenceCrosswordGame(database)
                }
            }
        }
    }
}

@Composable
private fun CrosswordGame(database: PuzzleDatabase) {
    var position by remember { mutableIntStateOf(0) }
    var refresh by remember { mutableIntStateOf(0) }
    var advanceFromIndex by remember { mutableIntStateOf(0) }
    var hintVisible by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Коснитесь клетки, чтобы выбрать слово") }

    val puzzles = remember(refresh) { database.getPuzzles("CROSSWORD") }
    val safePosition = position.coerceIn(0, (puzzles.size - 1).coerceAtLeast(0))
    val layout = remember(puzzles, safePosition, refresh) {
        CrosswordGenerator.generate(puzzles, puzzles.getOrNull(safePosition)?.id)
    }
    var selectedIndex by remember(layout, refresh) { mutableIntStateOf(0) }
    var cursorIndex by remember(layout, refresh) { mutableIntStateOf(0) }
    val entered = remember(layout) { mutableStateMapOf<Pair<Int, Int>, Char>() }
    val selected = layout.words.getOrNull(selectedIndex.coerceIn(0, (layout.words.size - 1).coerceAtLeast(0)))
    val solvedCount = database.solvedCount()
    val totalCount = database.totalCount()

    // После верного ответа даём коротко увидеть результат и автоматически
    // выбираем следующее ещё не решённое слово в этом кроссворде.
    LaunchedEffect(refresh) {
        if (refresh > 0) {
            delay(700)
            val count = layout.words.size
            val nextIndex = if (count == 0) null else
                (1..count).asSequence()
                    .map { (advanceFromIndex + it) % count }
                    .firstOrNull { index -> !layout.words[index].puzzle.solved }

            if (nextIndex != null) {
                selectedIndex = nextIndex
                cursorIndex = 0
                hintVisible = false
                message = "Следующий вопрос. Введите ответ."
            } else {
                message = "Все слова этого кроссворда решены!"
            }
        }
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.fillMaxWidth().height(46.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("СЛОВО ЗА СЛОВОМ", color = Accent, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.sp)
                Text("Классические кроссворды", color = Ink.copy(alpha = .7f), fontSize = 12.sp)
            }
            Text("Решено $solvedCount / $totalCount", color = Accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Кроссворд ${safePosition + 1}", color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text(selected?.puzzle?.difficultyLabel() ?: "", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (layout.words.isNotEmpty()) {
                // Используем доступную ширину и высоту экрана; больше нет
                // прежнего жёсткого ограничения клеток в 34 dp.
                val cell = minOf(maxWidth / layout.cols, maxHeight / layout.rows, 48.dp)
                Column(
                    Modifier.width(cell * layout.cols),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    for (r in 0 until layout.rows) {
                        Row {
                            for (c in 0 until layout.cols) {
                                val point = (layout.minRow + r) to (layout.minCol + c)
                                val correctLetter = layout.letters[point]
                                if (correctLetter == null) {
                                    Box(Modifier.size(cell).background(Color(0xFF252D3B)))
                                } else {
                                    val memberships = layout.words.mapIndexedNotNull { index, word ->
                                        val offset = if (word.horizontal) {
                                            if (word.row == point.first && point.second in word.col until word.col + word.puzzle.answer.length) point.second - word.col else null
                                        } else {
                                            if (word.col == point.second && point.first in word.row until word.row + word.puzzle.answer.length) point.first - word.row else null
                                        }
                                        if (offset == null) null else index to offset
                                    }
                                    val selectedCell = memberships.any { it.first == selectedIndex }
                                    val isSolved = memberships.any { layout.words[it.first].puzzle.solved }
                                    val isCursor = selectedCell && memberships.any { it.first == selectedIndex && it.second == cursorIndex }
                                    val typed = entered[point]
                                    val shown = if (isSolved) correctLetter else typed
                                    val bg = when {
                                        isCursor -> Selected
                                        isSolved -> Solved
                                        selectedCell -> SelectedWord
                                        else -> Color.White
                                    }
                                    Box(
                                        Modifier.size(cell)
                                            .padding(0.5.dp)
                                            .background(bg)
                                            .border(0.8.dp, CellBorder)
                                            .clickable {
                                                val current = memberships.firstOrNull { it.first == selectedIndex && !layout.words[it.first].puzzle.solved }
                                                val chosen = current ?: memberships.firstOrNull { !layout.words[it.first].puzzle.solved } ?: memberships.first()
                                                selectedIndex = chosen.first
                                                cursorIndex = chosen.second
                                                hintVisible = false
                                                message = "Введите буквы выбранного слова"
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(shown?.toString() ?: "", color = Ink, fontSize = (cell.value * .55f).coerceIn(12f, 25f).sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Text("Не удалось построить сетку кроссворда", color = Ink)
            }
        }

        if (selected != null) {
            Column(
                Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (selected.horizontal) "ПО ГОРИЗОНТАЛИ" else "ПО ВЕРТИКАЛИ", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.width(10.dp))
                    Text("${selected.puzzle.answer.length} букв", color = Ink.copy(alpha = .65f), fontSize = 12.sp)
                }
                Spacer(Modifier.height(5.dp))
                Text(selected.puzzle.clue, color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, lineHeight = 23.sp)
                if (hintVisible) {
                    Text(selected.puzzle.hint, color = Accent, fontSize = 14.sp, modifier = Modifier.padding(top = 5.dp))
                }
                Text(message, color = if (message.startsWith("Верно")) Color(0xFF258455) else Ink.copy(alpha = .7f), fontSize = 13.sp, modifier = Modifier.padding(top = 5.dp))
            }
        }

        Spacer(Modifier.height(8.dp))
        RussianKeyboard(
            onLetter = { letter ->
                if (selected != null && !selected.puzzle.solved) {
                    val row = selected.row + if (selected.horizontal) 0 else cursorIndex
                    val col = selected.col + if (selected.horizontal) cursorIndex else 0
                    entered[row to col] = letter
                    val answer = selected.puzzle.answer.mapIndexed { index, _ ->
                        val rr = selected.row + if (selected.horizontal) 0 else index
                        val cc = selected.col + if (selected.horizontal) index else 0
                        entered[rr to cc] ?: layout.letters[rr to cc]!!.takeIf {
                            layout.words.any { w -> w.puzzle.solved && (if (w.horizontal) w.row == rr && cc in w.col until w.col + w.puzzle.answer.length else w.col == cc && rr in w.row until w.row + w.puzzle.answer.length) }
                        }
                    }
                    if (answer.all { it != null }) {
                        val typedAnswer = answer.joinToString("") { it.toString() }
                        if (typedAnswer == selected.puzzle.answer) {
                            advanceFromIndex = selectedIndex
                            database.recordAttempt(selected.puzzle.id, true)
                            message = "Верно! Слово открыто."
                            refresh++
                        } else {
                            message = "Проверьте буквы и попробуйте ещё."
                            cursorIndex = (cursorIndex + 1).coerceAtMost(selected.puzzle.answer.length - 1)
                        }
                    } else {
                        cursorIndex = (cursorIndex + 1).coerceAtMost(selected.puzzle.answer.length - 1)
                        message = "Буква добавлена"
                    }
                }
            },
            onDelete = {
                if (selected != null && !selected.puzzle.solved) {
                    val idx = cursorIndex.coerceAtLeast(0)
                    val row = selected.row + if (selected.horizontal) 0 else idx
                    val col = selected.col + if (selected.horizontal) idx else 0
                    entered.remove(row to col)
                    cursorIndex = (idx - 1).coerceAtLeast(0)
                    message = "Буква удалена"
                }
            }
        )

        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = { if (selected != null) { database.markHintUsed(selected.puzzle.id); hintVisible = !hintVisible } },
                modifier = Modifier.weight(1f).height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE5EBF7), contentColor = Accent)
            ) { Text("Подсказка", fontSize = 14.sp, fontWeight = FontWeight.Bold) }
            Button(
                onClick = {
                    if (puzzles.isNotEmpty()) {
                        position = (safePosition + 1) % puzzles.size
                        hintVisible = false
                        message = "Коснитесь клетки, чтобы выбрать слово"
                    }
                },
                modifier = Modifier.weight(1f).height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent)
            ) { Text("Следующий кроссворд", fontSize = 14.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

private fun Puzzle.difficultyLabel(): String = when (difficulty) {
    "HARD" -> "СЛОЖНЫЙ"
    "MEDIUM" -> "СРЕДНИЙ"
    else -> "ЛЁГКИЙ"
}

@Composable
private fun RussianKeyboard(onLetter: (Char) -> Unit, onDelete: () -> Unit) {
    val rows = listOf("ЙЦУКЕНГШЩЗХЪ", "ФЫВАПРОЛДЖЭ", "ЯЧСМИТЬБЮ")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { letter ->
                    Box(
                        Modifier.weight(1f).height(46.dp)
                            .background(KeyboardKey, RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFDCE1EA), RoundedCornerShape(8.dp))
                            .clickable { onLetter(letter) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(letter.toString(), color = Ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier.width(104.dp).height(40.dp)
                    .background(Color(0xFFE4E8EF), RoundedCornerShape(8.dp))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) { Text("⌫ Удалить", color = Ink, fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
