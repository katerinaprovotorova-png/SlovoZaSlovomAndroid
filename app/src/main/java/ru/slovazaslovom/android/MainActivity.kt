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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
                    WordGameApp()
                }
            }
        }
    }
}

private enum class GameMode { CROSSWORD, SCANWORD }

@Composable
private fun WordGameApp() {
    var mode by remember { mutableStateOf(GameMode.CROSSWORD) }
    var answer by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("Выберите слово и впишите ответ") }
    var hintUsed by remember { mutableStateOf(false) }

    val cells = listOf(
        "К", "О", "Т", "", "С",
        "", "А", "", "О", "",
        "Л", "И", "С", "", "Н",
        "", "", "А", "", "",
        "Д", "О", "М", "", "А"
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text("СЛОВО ЗА СЛОВОМ", color = Purple, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text("Играй. Думай. Угадывай.", color = Ink.copy(alpha = .65f), fontSize = 13.sp)
            }
            Box(
                modifier = Modifier.size(44.dp).background(Lilac, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text("✦", color = Purple, fontSize = 25.sp)
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("Во что сыграем?", color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth().background(Color(0xFFECE9F7), RoundedCornerShape(18.dp)).padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ModeButton("Кроссворд", mode == GameMode.CROSSWORD, Modifier.weight(1f)) {
                mode = GameMode.CROSSWORD
                message = "Выберите слово и впишите ответ"
            }
            ModeButton("Сканворд", mode == GameMode.SCANWORD, Modifier.weight(1f)) {
                mode = GameMode.SCANWORD
                message = "Подсказки находятся прямо в игровом поле"
            }
        }

        Spacer(Modifier.height(18.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (mode == GameMode.CROSSWORD) "Кроссворд № 1" else "Сканворд № 1", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("ЛЁГКИЙ", color = Green, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Spacer(Modifier.height(16.dp))
                if (mode == GameMode.CROSSWORD) {
                    CrosswordGrid(cells)
                } else {
                    ScanwordBoard()
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    if (mode == GameMode.CROSSWORD) "По горизонтали: домашнее животное" else "Домашнее животное, которое говорит «мяу»",
                    color = Ink, fontSize = 14.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it.uppercase().take(12); message = " " },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Ваш ответ") },
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        message = if (answer.trim() in listOf("КОТ", "КОШКА")) "Верно! Отличная работа ✨" else "Попробуйте ещё раз — у вас получится"
                    },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Purple)
                ) {
                    Text("Проверить ответ", fontWeight = FontWeight.Bold)
                }
                Text(message, color = if (message.startsWith("Верно")) Green else Ink.copy(alpha = .65f), fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 9.dp))
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { hintUsed = true; message = "Подсказка: это животное часто живёт дома." },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (hintUsed) "Подсказка дана" else "Подсказка")
            }
            OutlinedButton(
                onClick = { answer = ""; message = "Выберите слово и впишите ответ"; hintUsed = false },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Сбросить")
            }
        }

        Spacer(Modifier.weight(1f))
        Text("Новые задания будут ждать вас каждый день", color = Ink.copy(alpha = .5f), fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun ModeButton(title: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .background(if (selected) Color.White else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(title, color = if (selected) Purple else Ink.copy(alpha = .65f), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
private fun CrosswordGrid(cells: List<String>) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(5),
        modifier = Modifier.fillMaxWidth(.78f).height(230.dp),
        userScrollEnabled = false,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        itemsIndexed(cells) { index, letter ->
            val active = letter.isNotEmpty()
            Box(
                modifier = Modifier.aspectRatio(1f)
                    .background(if (active) Color.White else Ink, RoundedCornerShape(4.dp))
                    .border(1.dp, if (active) Color(0xFFD8D3E8) else Ink, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (active) Text(letter, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        }
    }
}

@Composable
private fun ScanwordBoard() {
    Column(
        modifier = Modifier.fillMaxWidth(.92f),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ScanCell("КОТ", Modifier.weight(1.3f), true)
            ScanCell("→", Modifier.weight(.7f), false)
            ScanCell("Л", Modifier.weight(1f), true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ScanCell("МЯУ", Modifier.weight(1.3f), false)
            ScanCell("К", Modifier.weight(1f), true)
            ScanCell("О", Modifier.weight(1f), true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ScanCell("ДОМ", Modifier.weight(1.3f), false)
            ScanCell("Т", Modifier.weight(1f), true)
            ScanCell("!", Modifier.weight(1f), false)
        }
    }
}

@Composable
private fun ScanCell(text: String, modifier: Modifier, active: Boolean) {
    Box(
        modifier = modifier.height(58.dp)
            .background(if (active) Color.White else Lilac, RoundedCornerShape(8.dp))
            .border(1.dp, Color(0xFFD8D3E8), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = if (active) Ink else Purple, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}
