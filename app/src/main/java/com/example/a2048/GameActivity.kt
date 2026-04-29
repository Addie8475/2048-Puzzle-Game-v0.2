package com.example.a2048

import android.animation.Animator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.GestureDetectorCompat
import kotlin.math.abs
import kotlin.random.Random

class GameActivity : AppCompatActivity() {

    private lateinit var gameGrid: GridLayout
    private lateinit var highScoreTextView: TextView
    private var board = Array(4) { IntArray(4) }
    private lateinit var tiles: Array<Array<TextView?>>
    private var score = 0
    private var highScore = 0

    private lateinit var gestureDetector: GestureDetectorCompat
    private var isAnimating = false

    private lateinit var gameOverGroup: ConstraintLayout
    private lateinit var menuButton: Button

    // Variabel Mode AI
    private var isAiMode = false          // AI main terus-menerus
    private var isPlayWithBot = false    // Pemain vs AI (Gantian)
    private var isAiMoving = false       // Kunci input saat giliran bot
    private val aiHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)

        gameGrid = findViewById(R.id.gameGrid)
        highScoreTextView = findViewById(R.id.highScoreValueTextView)
        menuButton = findViewById(R.id.menuButton)
        gameOverGroup = findViewById(R.id.gameOverGroup)
        val playAgainButton = findViewById<Button>(R.id.playAgainButton)
        val menuGameOverButton = findViewById<Button>(R.id.menuGameOverButton)

        isAiMode = intent.getBooleanExtra("IS_AI_MODE", false)
        isPlayWithBot = intent.getBooleanExtra("IS_PLAY_WITH_BOT", false)

        menuButton.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Kembali ke Menu")
                .setMessage("Apakah Anda yakin?")
                .setPositiveButton("Ya") { _, _ -> finish() }
                .setNegativeButton("Tidak", null)
                .show()
        }

        playAgainButton.setOnClickListener {
            gameOverGroup.visibility = View.GONE

            // Kembalikan tombol Menu ke kondisi aktif dan terang
            menuButton.isEnabled = true
            menuButton.alpha = 1.0f

            setupBoard() // Reset game
        }

        menuGameOverButton.setOnClickListener { finish() }

        setupBoard()
        gestureDetector = GestureDetectorCompat(this, MyGestureListener())

        if (isAiMode) {
            startAiBotContinuous()
        }
    }

    // --- LOGIKA AI BOT ---

    private fun startAiBotContinuous() {
        aiHandler.postDelayed(object : Runnable {
            override fun run() {
                if (gameOverGroup.visibility == View.VISIBLE) return
                if (!isAnimating) {
                    executeAiStrategy()
                }
                aiHandler.postDelayed(this, 1000) // Jeda 1 detik antar gerakan
            }
        }, 1000)
    }

    private fun executeAiStrategy(): Boolean {
        // Buat daftar semua arah yang tersedia
        val directions = Direction.values().toList().shuffled() // Diacak posisinya

        // Coba setiap arah hasil acakan tersebut
        for (dir in directions) {
            if (move(dir)) {
                return true // Jika arah ini berhasil menggeser ubin, berhenti di sini
            }
        }
        return false // Tidak ada arah yang bisa digerakkan
    }

    // --- LOGIKA PERMAINAN ---

    private fun move(direction: Direction): Boolean {
        if (isAnimating) return false

        val newBoard = Array(4) { IntArray(4) { 0 } }
        var scoreFromThisMove = 0

        // Logika pergeseran angka (Standard 2048)
        for (i in 0 until 4) {
            val line = mutableListOf<Int>()
            for (j in 0 until 4) {
                val value = when (direction) {
                    Direction.LEFT -> board[i][j]
                    Direction.RIGHT -> board[i][3 - j]
                    Direction.UP -> board[j][i]
                    Direction.DOWN -> board[3 - j][i]
                }
                if (value != 0) line.add(value)
            }

            val mergedLine = mutableListOf<Int>()
            var k = 0
            while (k < line.size) {
                if (k + 1 < line.size && line[k] == line[k + 1]) {
                    val mergedValue = line[k] * 2
                    scoreFromThisMove += mergedValue
                    mergedLine.add(mergedValue)
                    k += 2
                } else {
                    mergedLine.add(line[k])
                    k += 1
                }
            }

            for (newIndex in 0 until 4) {
                val value = if (newIndex < mergedLine.size) mergedLine[newIndex] else 0
                val pos = getOriginalPosition(direction, i, newIndex)
                newBoard[pos.first][pos.second] = value
            }
        }

        val moved = !board.contentDeepEquals(newBoard)

        if (moved) {
            isAnimating = true
            board = newBoard
            updateScore(scoreFromThisMove)
            updateBoardUI()

            // Tambahkan angka baru setelah jeda singkat animasi
            Handler(Looper.getMainLooper()).postDelayed({
                addNewNumber()
                checkGameOver()
                isAnimating = false

                // PERBAIKAN LOGIKA TURN-BASED (Play with Bot)
                if (isPlayWithBot && gameOverGroup.visibility != View.VISIBLE) {
                    if (!isAiMoving) {
                        // Jika yang baru saja bergerak adalah PEMAIN
                        isAiMoving = true // Kunci input pemain
                        aiHandler.postDelayed({
                            executeAiStrategy()
                            // Note: executeAiStrategy akan memanggil move() lagi,
                            // tapi isAiMoving sudah True, sehingga bagian 'else' di bawah yang akan jalan.
                        }, 1000)
                    } else {
                        // Jika yang baru saja bergerak adalah AI
                        isAiMoving = false // Buka kunci, giliran kembali ke pemain
                    }
                }
            }, 150)
        }
        return moved
    }

    // --- FUNGSI PEMBANTU ---

    private fun setupBoard() {
        board = Array(4) { IntArray(4) { 0 } }
        tiles = Array(4) { arrayOfNulls<TextView>(4) }
        score = 0
        updateScore(0)
        gameGrid.removeAllViews()
        for (i in 0 until 4) {
            for (j in 0 until 4) {
                val tile = layoutInflater.inflate(R.layout.tile_layout, gameGrid, false) as TextView
                val params = GridLayout.LayoutParams(GridLayout.spec(i, 1f), GridLayout.spec(j, 1f))
                params.width = 0; params.height = 0; params.setMargins(12, 12, 12, 12)
                tile.layoutParams = params
                gameGrid.addView(tile)
                tiles[i][j] = tile
            }
        }
        addNewNumber(); addNewNumber()
        updateBoardUI()
    }

    private fun updateBoardUI() {
        for (i in 0 until 4) {
            for (j in 0 until 4) {
                val value = board[i][j]
                tiles[i][j]?.apply {
                    text = if (value == 0) "" else value.toString()
                    setBackgroundColor(getTileColor(value))
                }
            }
        }
    }

    private fun addNewNumber() {
        val emptyCells = mutableListOf<Pair<Int, Int>>()
        for (i in 0 until 4) {
            for (j in 0 until 4) { if (board[i][j] == 0) emptyCells.add(Pair(i, j)) }
        }
        if (emptyCells.isNotEmpty()) {
            val (r, c) = emptyCells.random()
            board[r][c] = if (Random.nextInt(10) < 9) 2 else 4
            updateBoardUI()
        }
    }

    private fun getTileColor(value: Int): Int {
        return when (value) {
            2 -> getColor(R.color.tile_2)
            4 -> getColor(R.color.tile_4)
            8 -> getColor(R.color.tile_8)
            16 -> getColor(R.color.tile_16)
            32 -> getColor(R.color.tile_32)
            64 -> getColor(R.color.tile_64)
            128 -> getColor(R.color.tile_128)
            256 -> getColor(R.color.tile_256)
            512 -> getColor(R.color.tile_512)
            1024 -> getColor(R.color.tile_1024)
            2048 -> getColor(R.color.tile_2048)
            else -> if (value > 0) getColor(R.color.tile_super) else getColor(R.color.tile_empty)
        }
    }

    private fun updateScore(points: Int) {
        score += points
        highScoreTextView.text = String.format("%04d", score)
    }

    private fun getOriginalPosition(dir: Direction, lIdx: Int, cIdx: Int): Pair<Int, Int> {
        return when (dir) {
            Direction.LEFT -> Pair(lIdx, cIdx)
            Direction.RIGHT -> Pair(lIdx, 3 - cIdx)
            Direction.UP -> Pair(cIdx, lIdx)
            Direction.DOWN -> Pair(3 - cIdx, lIdx)
        }
    }

    private fun checkGameOver() {
        if (isGameOver()) {
            // 1. Tampilkan overlay Game Over
            gameOverGroup.visibility = View.VISIBLE

            // 2. Matikan tombol Menu utama agar tidak bisa dipencet
            menuButton.isEnabled = false

            // 3. Redupkan opasitas tombol Menu menjadi 30% (0.3f)
            menuButton.alpha = 0.3f

            // Hentikan AI jika sedang berjalan
            aiHandler.removeCallbacksAndMessages(null)
        }
    }

    private fun isGameOver(): Boolean {
        for (i in 0 until 4) {
            for (j in 0 until 4) { if (board[i][j] == 0) return false }
        }
        for (i in 0 until 4) {
            for (j in 0 until 3) { if (board[i][j] == board[i][j+1]) return false }
            for (j in 0 until 3) { if (board[j][i] == board[j+1][i]) return false }
        }
        return true
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean {
        // Input disentuh hanya diterima jika:
        // 1. Bukan mode Full AI
        // 2. Tidak sedang giliran Bot (isAiMoving == false)
        // 3. Tidak sedang animasi ubin
        if (!isAiMode && !isAiMoving && !isAnimating && event != null) {
            gestureDetector.onTouchEvent(event)
        }
        return super.onTouchEvent(event)
    }

    override fun onDestroy() {
        super.onDestroy()
        aiHandler.removeCallbacksAndMessages(null)
    }

    enum class Direction { UP, DOWN, LEFT, RIGHT }

    private inner class MyGestureListener : GestureDetector.SimpleOnGestureListener() {
        override fun onFling(e1: MotionEvent?, e2: MotionEvent, vX: Float, vY: Float): Boolean {
            if (e1 == null) return false
            val dX = e2.x - e1.x
            val dY = e2.y - e1.y
            if (abs(dX) > abs(dY) && abs(dX) > 50) {
                if (dX > 0) move(Direction.RIGHT) else move(Direction.LEFT)
            } else if (abs(dY) > 50) {
                if (dY > 0) move(Direction.DOWN) else move(Direction.UP)
            }
            return true
        }
    }
}