package ru.slovazaslovom.android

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import kotlinx.coroutines.delay

private val GameInk = Color(0xFF202638)
private val GameBlue = Color(0xFF315FC4)
private val GamePaper = Color(0xFFF3F5F8)
private val GameLine = Color(0xFF9BA8BC)
private val GameSelected = Color(0xFFFFE39A)
private val GameWord = Color(0xFFDDE8FC)
private val GameSolved = Color(0xFFD9F0E3)

@Composable
fun ReferenceCrosswordGame(database: PuzzleDatabase) {
    var puzzlePosition by remember { mutableIntStateOf(0) }
    var revision by remember { mutableIntStateOf(0) }
    var hintShown by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Выберите вопрос или клетку на поле") }

    val puzzles = remember(revision) { database.getPuzzles("CROSSWORD") }
    val safePosition = puzzlePosition.coerceIn(0, (puzzles.size - 1).coerceAtLeast(0))
    val layout = remember(puzzles, safePosition) {
        CrosswordGenerator.generate(puzzles, puzzles.getOrNull(safePosition)?.id)
    }
    var selectedWordIndex by remember(layout) { mutableIntStateOf(0) }
    var cursorIndex by remember(layout) { mutableIntStateOf(0) }
    val typed = remember(layout) { mutableStateMapOf<Pair<Int, Int>, Char>() }
    val selected = layout.words.getOrNull(selectedWordIndex.coerceIn(0, (layout.words.size - 1).coerceAtLeast(0)))
    val solvedCount = database.solvedCount()
    val totalCount = database.totalCount()

    fun cellOf(word: CrosswordWord, index: Int): Pair<Int, Int> =
        (word.row + if (word.horizontal) 0 else index) to
            (word.col + if (word.horizontal) index else 0)

    fun solvedLetter(point: Pair<Int, Int>): Char? {
        val member = layout.words.firstOrNull { word ->
            word.puzzle.solved && word.puzzle.answer.indices.any { cellOf(word, it) == point }
        } ?: return null
        val index = member.puzzle.answer.indices.first { cellOf(member, it) == point }
        return member.puzzle.answer[index]
    }

    fun currentValue(word: CrosswordWord, index: Int): Char? =
        solvedLetter(cellOf(word, index)) ?: typed[cellOf(word, index)]

    fun firstEmpty(word: CrosswordWord): Int =
        word.puzzle.answer.indices.firstOrNull { currentValue(word, it) == null } ?: 0

    fun chooseWord(index: Int, at: Int? = null) {
        if (index !in layout.words.indices) return
        selectedWordIndex = index
        cursorIndex = (at ?: firstEmpty(layout.words[index])).coerceIn(0, layout.words[index].puzzle.answer.lastIndex)
        hintShown = false
        status = "Введите ответ на выбранный вопрос"
    }

    fun enterLetter(letter: Char) {
        val word = selected ?: return
        if (word.puzzle.solved) return
        var target = cursorIndex.coerceIn(0, word.puzzle.answer.lastIndex)
        while (target < word.puzzle.answer.length && solvedLetter(cellOf(word, target)) != null) target++
        if (target >= word.puzzle.answer.length) target = firstEmpty(word)
        if (solvedLetter(cellOf(word, target)) != null) return
        typed[cellOf(word, target)] = letter
        val values = word.puzzle.answer.indices.map { currentValue(word, it) }
        if (values.all { it != null }) {
            val answer = values.joinToString("") { it.toString() }
            if (answer == word.puzzle.answer) {
                database.recordAttempt(word.puzzle.id, true)
                status = "Верно! Ответ засчитан."
                revision++
            } else {
                database.recordAttempt(word.puzzle.id, false)
                status = "Ответ пока неверный. Исправьте буквы."
                cursorIndex = (target + 1).coerceAtMost(word.puzzle.answer.lastIndex)
            }
        } else {
            cursorIndex = (target + 1).coerceAtMost(word.puzzle.answer.lastIndex)
            while (cursorIndex < word.puzzle.answer.length && currentValue(word, cursorIndex) != null) cursorIndex++
            if (cursorIndex >= word.puzzle.answer.length) cursorIndex = firstEmpty(word)
            status = "Буква добавлена"
        }
    }

    Column(
        Modifier.fillMaxSize().background(GamePaper).padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.fillMaxWidth().height(42.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("Слово за словом", color = GameBlue, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text("Классические кроссворды", color = GameInk.copy(alpha = .7f), fontSize = 11.sp)
            }
            Text("$solvedCount / $totalCount", color = GameBlue, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }

        Row(
            Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Кроссворд ${safePosition + 1}", color = GameInk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(selected?.let { if (it.horizontal) "По горизонтали" else "По вертикали" } ?: "", color = GameBlue, fontSize = 12.sp)
        }

        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f).padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (layout.words.isEmpty()) {
                Text("Кроссворд пока недоступен", color = GameInk)
            } else {
                val cell = minOf(maxWidth / layout.cols, maxHeight / layout.rows)
                Column(Modifier.width(cell * layout.cols)) {
                    repeat(layout.rows) { row ->
                        Row {
                            repeat(layout.cols) { col ->
                                val point = (layout.minRow + row) to (layout.minCol + col)
                                val letter = layout.letters[point]
                                if (letter == null) {
                                    Box(Modifier.size(cell).background(GameInk))
                                } else {
                                    val memberships = layout.words.mapIndexedNotNull { wordIndex, word ->
                                        val offset = word.puzzle.answer.indices.firstOrNull { cellOf(word, it) == point }
                                        if (offset == null) null else wordIndex to offset
                                    }
                                    val inSelected = memberships.any { it.first == selectedWordIndex }
                                    val solved = solvedLetter(point) != null
                                    val cursor = inSelected && memberships.any {
                                        it.first == selectedWordIndex && it.second == cursorIndex
                                    }
                                    val shown = solvedLetter(point) ?: typed[point]
                                    Box(
                                        Modifier.size(cell).padding(.5.dp)
                                            .background(when {
                                                cursor -> GameSelected
                                                solved -> GameSolved
                                                inSelected -> GameWord
                                                else -> Color.White
                                            })
                                            .border(0.8.dp, GameLine)
                                            .clickable {
                                                val preferred = memberships.firstOrNull { it.first == selectedWordIndex }
                                                    ?: memberships.firstOrNull { !layout.words[it.first].puzzle.solved }
                                                    ?: memberships.first()
                                                chooseWord(preferred.first, preferred.second)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            shown?.toString() ?: "",
                                            color = GameInk,
                                            fontSize = (cell.value * .58f).coerceIn(11f, 27f).sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Text("ВОПРОСЫ К КРОССВОРДУ", modifier = Modifier.fillMaxWidth().padding(top = 3.dp, bottom = 4.dp),
            color = GameBlue, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
        LazyColumn(
            Modifier.fillMaxWidth().height(104.dp).background(Color.White, RoundedCornerShape(10.dp)).padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            itemsIndexed(layout.words) { index, word ->
                Row(
                    Modifier.fillMaxWidth().clickable { chooseWord(index) }.padding(vertical = 4.dp, horizontal = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (word.puzzle.solved) "✓" else "${index + 1}.", color = if (word.puzzle.solved) Color(0xFF278451) else GameBlue,
                        fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                    Text(word.puzzle.clue, color = GameInk, fontSize = 13.sp,
                        fontWeight = if (index == selectedWordIndex) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.weight(1f))
                    Text(if (word.horizontal) "→" else "↓", color = GameBlue, fontSize = 15.sp)
                }
            }
        }

        if (selected != null) {
            Column(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 3.dp)) {
                Text(selected.puzzle.clue, color = GameInk, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                if (hintShown) Text(selected.puzzle.hint, color = GameBlue, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                Text(status, color = if (status.startsWith("Верно")) Color(0xFF278451) else GameInk.copy(alpha = .65f),
                    fontSize = 11.sp, modifier = Modifier.padding(top = 2.dp), maxLines = 1)
            }
        }

        RussianGameKeyboard(onLetter = { enterLetter(it) }, onDelete = {
            val word = selected
            if (word != null && !word.puzzle.solved) {
                var index = cursorIndex.coerceIn(0, word.puzzle.answer.lastIndex)
                if (currentValue(word, index) == null && index > 0) index--
                if (solvedLetter(cellOf(word, index)) == null) typed.remove(cellOf(word, index))
                cursorIndex = index
                status = "Буква удалена"
            }
        })

        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    if (selected != null) {
                        database.markHintUsed(selected.puzzle.id)
                        hintShown = !hintShown
                    }
                },
                modifier = Modifier.weight(1f).height(44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE2EAF8), contentColor = GameBlue)
            ) { Text("Подсказка", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
            Button(
                onClick = {
                    if (puzzles.isNotEmpty()) {
                        puzzlePosition = (safePosition + 1) % puzzles.size
                        hintShown = false
                        status = "Выберите вопрос или клетку на поле"
                    }
                },
                modifier = Modifier.weight(1f).height(44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GameBlue)
            ) { Text("Следующий", fontSize = 13.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
private fun RussianGameKeyboard(onLetter: (Char) -> Unit, onDelete: () -> Unit) {
    val rows = listOf("ЙЦУКЕНГШЩЗХЪ", "ФЫВАПРОЛДЖЭ", "ЯЧСМИТЬБЮ")
    Column(Modifier.fillMaxWidth().padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEach { letter ->
                    Box(
                        Modifier.weight(1f).height(38.dp)
                            .background(Color.White, RoundedCornerShape(6.dp))
                            .border(1.dp, Color(0xFFDCE1EA), RoundedCornerShape(6.dp))
                            .clickable { onLetter(letter) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(letter.toString(), color = GameInk, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Box(
                Modifier.width(104.dp).height(32.dp)
                    .background(Color(0xFFE4E8EF), RoundedCornerShape(6.dp))
                    .clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) { Text("⌫ Удалить", color = GameInk, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }
    }
}
