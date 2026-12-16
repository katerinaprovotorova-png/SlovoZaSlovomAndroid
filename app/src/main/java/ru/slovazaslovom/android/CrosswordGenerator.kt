package ru.slovazaslovom.android

data class CrosswordWord(
    val puzzle: Puzzle,
    val row: Int,
    val col: Int,
    val horizontal: Boolean
)

data class CrosswordLayout(
    val words: List<CrosswordWord>,
    val letters: Map<Pair<Int, Int>, Char>,
    val minRow: Int,
    val minCol: Int,
    val rows: Int,
    val cols: Int
)

object CrosswordGenerator {
    private const val SIZE = 17

    fun generate(source: List<Puzzle>, anchorId: Int? = null): CrosswordLayout {
        val words = source.distinctBy { it.id }
            .filter { it.answer.length in 2..14 }
            .sortedWith(compareByDescending<Puzzle> { it.id == anchorId }.thenByDescending { it.answer.length })
            .take(9)
        if (words.isEmpty()) return CrosswordLayout(emptyList(), emptyMap(), 0, 0, 1, 1)

        val placed = mutableListOf<CrosswordWord>()
        val cells = mutableMapOf<Pair<Int, Int>, Char>()
        val first = words.first()
        val firstCol = ((SIZE - first.answer.length) / 2).coerceAtLeast(0)
        place(CrosswordWord(first, SIZE / 2, firstCol, true), cells)
        placed += CrosswordWord(first, SIZE / 2, firstCol, true)

        words.drop(1).forEach { puzzle ->
            val candidate = bestPlacement(puzzle, placed, cells)
            if (candidate != null) {
                place(candidate, cells)
                placed += candidate
            }
        }

        val minRow = cells.keys.minOfOrNull { it.first } ?: 0
        val maxRow = cells.keys.maxOfOrNull { it.first } ?: 0
        val minCol = cells.keys.minOfOrNull { it.second } ?: 0
        val maxCol = cells.keys.maxOfOrNull { it.second } ?: 0
        return CrosswordLayout(placed, cells, minRow, minCol, maxRow - minRow + 1, maxCol - minCol + 1)
    }

    private fun bestPlacement(
        puzzle: Puzzle,
        placed: List<CrosswordWord>,
        cells: Map<Pair<Int, Int>, Char>
    ): CrosswordWord? {
        var best: CrosswordWord? = null
        var bestScore = -1
        placed.forEach { existing ->
            existing.puzzle.answer.forEachIndexed { oldIndex, oldChar ->
                puzzle.answer.forEachIndexed { newIndex, newChar ->
                    if (oldChar == newChar) {
                        val horizontal = !existing.horizontal
                        val row = if (existing.horizontal) existing.row - newIndex else existing.row + oldIndex
                        val col = if (existing.horizontal) existing.col + oldIndex else existing.col - newIndex
                        val candidate = CrosswordWord(puzzle, row, col, horizontal)
                        val score = isValid(candidate, cells)
                        if (score > bestScore) {
                            bestScore = score
                            best = candidate
                        }
                    }
                }
            }
        }
        return if (bestScore > 0) best else null
    }

    private fun isValid(word: CrosswordWord, cells: Map<Pair<Int, Int>, Char>): Int {
        var crossings = 0
        word.puzzle.answer.forEachIndexed { index, letter ->
            val row = word.row + if (word.horizontal) 0 else index
            val col = word.col + if (word.horizontal) index else 0
            if (row !in 0 until SIZE || col !in 0 until SIZE) return -1
            val current = cells[row to col]
            if (current != null) {
                if (current != letter) return -1
                crossings++
            } else {
                val sideCells = if (word.horizontal) listOf((row - 1) to col, (row + 1) to col)
                    else listOf(row to (col - 1), row to (col + 1))
                if (sideCells.any { it in cells }) return -1
            }
        }
        if (crossings != 1) return -1
        val before = if (word.horizontal) word.row to (word.col - 1) else (word.row - 1) to word.col
        val end = if (word.horizontal) word.row to (word.col + word.puzzle.answer.length)
            else (word.row + word.puzzle.answer.length) to word.col
        if (before in cells || end in cells) return -1
        return crossings
    }

    private fun place(word: CrosswordWord, cells: MutableMap<Pair<Int, Int>, Char>) {
        word.puzzle.answer.forEachIndexed { index, letter ->
            val row = word.row + if (word.horizontal) 0 else index
            val col = word.col + if (word.horizontal) index else 0
            cells[row to col] = letter
        }
    }
}
