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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
        val database = PuzzleDatabase(this)
        database.writableDatabase
        setContent {
            MaterialTheme {
                Surface(Modifier.fillMaxSize(), color = Paper) {
                    CrosswordGame(database)
                }
            }
        }
    }
}

@Composable
private fun CrosswordGame(database: PuzzleDatabase) {
    var position by remember { mutableIntStateOf(0) }
    var refresh by remember { mutableIntStateOf(0) }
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

    Column(
        Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.fillMaxWidth().height(42.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("СЛОВО ЗА СЛОВОМ", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                Text("Классические кроссворды", color = Ink.copy(alpha = .65f), fontSize = 11.sp)
            }
            Text("Решено $solvedCount / $totalCount", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Кроссворд ${safePosition + 1}", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(selected?.puzzle?.difficultyLabel() ?: "", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }

        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center
        ) {
            if (layout.words.isNotEmpty()) {
                val cell = minOf(maxWidth / layout.cols, maxHeight / layout.rows, 34.dp)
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
                                            .border(0.7.dp, CellBorder)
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
                                        Text(shown?.toString() ?: "", color = Ink, fontSize = (cell.value * .48f).coerceIn(9f, 17f).sp, fontWeight = FontWeight.Bold)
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
                Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(if (selected.horizontal) "ПО ГОРИЗОНТАЛИ" else "ПО ВЕРТИКАЛИ", color = Accent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.width(8.dp))
                    Text("${selected.puzzle.answer.length} букв", color = Ink.copy(alpha = .55f), fontSize = 10.sp)
                }
                Spacer(Modifier.height(4.dp))
                Text(selected.puzzle.clue, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp)
                if (hintVisible) {
                    Text(selected.puzzle.hint, color = Accent, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                }
                Text(message, color = if (message.startsWith("Верно")) Color(0xFF258455) else Ink.copy(alpha = .55f), fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }

        Spacer(Modifier.height(7.dp))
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

        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { if (selected != null) { database.markHintUsed(selected.puzzle.id); hintVisible = !hintVisible } },
                modifier = Modifier.weight(1f).height(42.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE5EBF7), contentColor = Accent)
            ) { Text("Подсказка", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
            Button(
                onClick = {
                    if (puzzles.isNotEmpty()) {
                        position = (safePosition + 1) % puzzles.size
                        hintVisible = false
                        message = "Коснитесь клетки, чтобы выбрать слово"
                    }
                },
                modifier = Modifier.weight(1f).height(42.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Accent)
            ) { Text("Следующий", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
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
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEach { letter ->
                    Box(
                        Modifier.weight(1f).height(39.dp)
                            .background(KeyboardKey, RoundedCornerShape(7.dp))
                            .border(1.dp, Color(0xFFDCE1EA), RoundedCornerShape(7.dp))
                            .clickable { onLetter(letter) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(letter.toString(), color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier.width(86.dp).height(34.dp)
                    .background(Color(0xFFE4E8EF), RoundedCornerShape(7.dp))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) { Text("⌫ Удалить", color = Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
