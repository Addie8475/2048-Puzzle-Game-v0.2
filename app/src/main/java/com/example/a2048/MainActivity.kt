package com.example.a2048

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class MainActivity : AppCompatActivity() {

    private lateinit var continueButton: AppCompatButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // 1. Inisialisasi View
        val startButton = findViewById<AppCompatButton>(R.id.startButton)
        continueButton = findViewById(R.id.continueButton)
        val instructionsButton = findViewById<AppCompatButton>(R.id.instructionsButton)
        val quitButton = findViewById<AppCompatButton>(R.id.quitButton)

        // 2. Logika Tombol Start (dengan pilihan Mode)
        startButton.setOnClickListener {
            // Di dalam MainActivity.kt pada listener startButton
            val options = arrayOf("Normal Mode", "AI Mode", "Play with Bot")
            val builder = AlertDialog.Builder(this)
            builder.setTitle("Pilih Mode Permainan")
            builder.setItems(options) { _, which ->
                val intent = Intent(this, GameActivity::class.java)
                when (which) {
                    0 -> { // Normal
                        intent.putExtra("IS_AI_MODE", false)
                        intent.putExtra("IS_PLAY_WITH_BOT", false)
                    }
                    1 -> { // Full AI
                        intent.putExtra("IS_AI_MODE", true)
                        intent.putExtra("IS_PLAY_WITH_BOT", false)
                    }
                    2 -> { // Play with Bot
                        intent.putExtra("IS_AI_MODE", false)
                        intent.putExtra("IS_PLAY_WITH_BOT", true)
                    }
                }
                startActivity(intent)
            }
            builder.show()
        }

        // 3. Logika Tombol Continue
        continueButton.setOnClickListener {
            val intent = Intent(this, GameActivity::class.java)
            intent.putExtra("CONTINUE_GAME", true)
            // Default continue biasanya mode normal, kecuali Anda menyimpan status AI di SharedPreferences
            intent.putExtra("IS_AI_MODE", false)
            startActivity(intent)
        }

        // 4. Logika Tombol Instructions
        instructionsButton.setOnClickListener {
            startActivity(Intent(this, InstructionsActivity::class.java))
        }

        // 5. Logika Tombol Quit
        quitButton.setOnClickListener {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        // Cek apakah ada game yang tersimpan setiap kali kembali ke menu utama
        checkSavedGame()
    }

    /**
     * Fungsi untuk mengecek status game di SharedPreferences.
     * Jika ada game tersimpan, tombol "Continue" akan muncul.
     */
    private fun checkSavedGame() {
        val prefs = getSharedPreferences("GameState", MODE_PRIVATE)
        val isGameSaved = prefs.getBoolean("isGameSaved", false)

        if (isGameSaved) {
            continueButton.visibility = View.VISIBLE
        } else {
            continueButton.visibility = View.GONE
        }
    }
}