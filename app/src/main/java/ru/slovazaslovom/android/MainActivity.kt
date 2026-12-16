package ru.slovazaslovom.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF25243A)
private val Purple = Color(0xFF7161C5)
private val Lilac = Color(0xFFF0EDFF)
private val Paper = Color(0xFFF8F7FC)
private val Green = Color(0xFF3A9B78)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val database = PuzzleDatabase(this)
        database.writableDatabase // Create and seed the local database on first launch.
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
                    WordGameApp(database)
                }
            }
        }
    }
}

private enum class GameMode { CROSSWORD, SCANWORD }

@Composable
private fun WordGameApp(database: PuzzleDatabase) {
    var mode by remember { mutableStateOf(GameMode.CROSSWORD) }
    var answer by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Выберите задание и впишите ответ") }
    var hintVisible by remember { mutableStateOf(false) }
    var position by remember { mutableIntStateOf(0) }
    var refresh by remember { mutableIntStateOf(0) }

    val puzzles = remember(mode, refresh) { database.getPuzzles(mode.name) }
    val puzzle = puzzles.getOrNull(position.coerceIn(0, (puzzles.size - 1).coerceAtLeast(0)))
    val solved = database.solvedCount()
    val total = database.totalCount()
    val crosswordLayout = remember(puzzles, puzzle?.id, refresh) { CrosswordGenerator.generate(puzzles, puzzle?.id) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("СЛОВО ЗА СЛОВОМ", color = Purple, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Играй. Думай. Угадывай.", color = Ink.copy(alpha = .65f), fontSize = 13.sp)
            }
            Box(Modifier.size(44.dp).background(Lilac, CircleShape), contentAlignment = Alignment.Center) {
                Text("✦", color = Purple, fontSize = 25.sp)
            }
        }

        Spacer(Modifier.height(22.dp))
        Text("Во что сыграем?", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFFECE9F7), RoundedCornerShape(18.dp)).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModeButton("Кроссворд", mode == GameMode.CROSSWORD, Modifier.weight(1f)) {
                mode = GameMode.CROSSWORD; position = 0; answer = ""; message = "Выберите задание и впишите ответ"; hintVisible = false
            }
            ModeButton("Сканворд", mode == GameMode.SCANWORD, Modifier.weight(1f)) {
                mode = GameMode.SCANWORD; position = 0; answer = ""; message = "Подсказка находится рядом с ответом"; hintVisible = false
            }
        }

        Spacer(Modifier.height(12.dp))
        Text("Решено: $solved из $total заданий", color = Green, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))

        if (puzzle != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(if (mode == GameMode.CROSSWORD) "Кроссворд" else "Сканворд", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(puzzle.difficultyLabel(), color = Green, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                    Text("${puzzle.category} · ${position + 1} / ${puzzles.size}", color = Ink.copy(alpha = .55f), fontSize = 12.sp)
                    Spacer(Modifier.height(20.dp))
                    if (mode == GameMode.CROSSWORD) {
                        CrosswordBoardView(crosswordLayout, crosswordLayout.words.filter { it.puzzle.solved }.map { it.puzzle.id }.toSet())
                        Text("Слова пересекаются по общим буквам", color = Ink.copy(alpha = .55f), fontSize = 11.sp)
                    } else {
                        ScanwordBoardView(puzzle.clue, puzzle.answer, puzzle.solved)
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(puzzle.clue, color = Ink, fontSize = 16.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { answer = it.uppercase().take(20); message = " " },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text("Ваш ответ · ${puzzle.answer.length} букв") },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val correct = PuzzleDatabase.normalize(answer) == puzzle.answer
                            database.recordAttempt(puzzle.id, correct)
                            message = if (correct) "Верно! Отличная работа ✨" else "Пока не совпало. Попробуйте ещё раз!"
                            if (correct) refresh++
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Purple)
                    ) { Text("Проверить ответ", fontWeight = FontWeight.Bold) }
                    Text(message, color = if (message.startsWith("Верно")) Green else Ink.copy(alpha = .65f), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 9.dp))
                    if (hintVisible) {
                        Text(puzzle.hint, color = Purple, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { database.markHintUsed(puzzle.id); hintVisible = true },
                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)
                ) { Text("Подсказка") }
                OutlinedButton(
                    onClick = {
                        position = (position + 1) % puzzles.size
                        answer = ""; message = "Новое задание — попробуйте решить!"; hintVisible = false
                    },
                    modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)
                ) { Text("Следующее") }
            }
        } else {
            Text("В этом разделе пока нет заданий.", color = Ink, textAlign = TextAlign.Center)
        }

        Spacer(Modifier.weight(1f))
        Text("Ваш прогресс сохраняется на устройстве", color = Ink.copy(alpha = .5f), fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

private fun Puzzle.difficultyLabel(): String = when (difficulty) {
    "HARD" -> "СЛОЖНЫЙ"
    "MEDIUM" -> "СРЕДНИЙ"
    else -> "ЛЁГКИЙ"
}

@Composable
private fun ModeButton(title: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier.background(if (selected) Color.White else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick).padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(title, color = if (selected) Purple else Ink.copy(alpha = .65f), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
private fun CrosswordBoardView(layout: CrosswordLayout, solvedIds: Set<Int>) {
    if (layout.words.isEmpty()) return
    val visible = mutableSetOf<Pair<Int, Int>>()
    layout.words.filter { it.puzzle.id in solvedIds }.forEach { word ->
        word.puzzle.answer.forEachIndexed { index, _ ->
            visible += (word.row + if (word.horizontal) 0 else index) to
                (word.col + if (word.horizontal) index else 0)
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth().background(Color(0xFFF3F1F9), RoundedCornerShape(12.dp)).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        for (row in layout.minRow..(layout.minRow + layout.rows - 1)) {
            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                for (col in layout.minCol..(layout.minCol + layout.cols - 1)) {
                    val key = row to col
                    val letter = layout.letters[key]
                    Box(
                        modifier = Modifier.size(15.dp)
                            .background(if (letter == null) Color.Transparent else Color.White, RoundedCornerShape(2.dp))
                            .then(if (letter != null) Modifier.border(0.7.dp, Color(0xFFBDB6D4), RoundedCornerShape(2.dp)) else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        if (letter != null && key in visible) {
                            Text(letter.toString(), color = Ink, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
    Text("${layout.words.size} пересекающихся слов в сетке", color = Green, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
}

@Composable
private fun ScanwordBoardView(clue: String, answer: String, solved: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            .background(Color(0xFFF3F1F9), RoundedCornerShape(12.dp)).padding(7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier.size(width = 126.dp, height = 48.dp)
                .background(Lilac, RoundedCornerShape(6.dp)).padding(5.dp),
            contentAlignment = Alignment.Center
        ) {
            Text("➜  $clue", color = Purple, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, textAlign = TextAlign.Center)
        }
        answer.forEachIndexed { index, letter ->
            Box(
                modifier = Modifier.size(22.dp).background(Color.White, RoundedCornerShape(3.dp))
                    .border(1.dp, Color(0xFFD8D3E8), RoundedCornerShape(3.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (solved) Text(letter.toString(), color = Ink, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
    }
}
