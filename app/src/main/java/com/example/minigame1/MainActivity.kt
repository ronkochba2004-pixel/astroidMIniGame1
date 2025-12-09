package com.example.minigame1

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.util.Random

class MainActivity : AppCompatActivity() {

    private lateinit var gameGrid: GridLayout
    private lateinit var scoreTextView: TextView
    private lateinit var livesLayout: View
    private lateinit var leftButton: ImageButton
    private lateinit var rightButton: ImageButton

    private lateinit var gameLayout: View
    private lateinit var gameOverLayout: View
    private lateinit var finalScoreTextView: TextView
    private lateinit var restartButton: Button

    private val gridRows = 15
    private val gridCols = 3

    private lateinit var cellViews: Array<Array<ImageView>>

    private var spaceshipCol = gridCols / 2
    private val spaceshipRow = gridRows - 1

    private val asteroids = mutableListOf<Pair<Int, Int>>() // Pair of (row, col)

    private var score = 0
    private var lives = 3

    private val handler = Handler(Looper.getMainLooper())
    private val random = Random()
    private var gameRunning = false

    private val gameLoop = object : Runnable {
        override fun run() {
            if (gameRunning) {
                updateGame()
                handler.postDelayed(this, 500) // Game speed
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        gameGrid = findViewById(R.id.gameGrid)
        scoreTextView = findViewById(R.id.scoreTextView)
        livesLayout = findViewById(R.id.livesLayout)
        leftButton = findViewById(R.id.leftButton)
        rightButton = findViewById(R.id.rightButton)

        gameLayout = findViewById(R.id.gameLayout)
        gameOverLayout = findViewById(R.id.gameOverLayout)
        finalScoreTextView = findViewById(R.id.finalScoreTextView)
        restartButton = findViewById(R.id.restartButton)

        initializeGrid()

        leftButton.setOnClickListener {
            if (spaceshipCol > 0) {
                spaceshipCol--
                drawGame()
            }
        }

        rightButton.setOnClickListener {
            if (spaceshipCol < gridCols - 1) {
                spaceshipCol++
                drawGame()
            }
        }

        restartButton.setOnClickListener {
            startGame()
        }

        startGame()
    }

    private fun initializeGrid() {
        gameGrid.rowCount = gridRows
        gameGrid.columnCount = gridCols

        // Clear any previous views from design editor
        gameGrid.removeAllViews()

        cellViews = Array(gridRows) { row ->
            Array(gridCols) { col ->
                val imageView = ImageView(this)
                val params = GridLayout.LayoutParams().apply {
                    rowSpec = GridLayout.spec(row, 1, 1f)
                    columnSpec = GridLayout.spec(col, 1, 1f)
                    width = 0
                    height = 0
                }
                imageView.layoutParams = params
                gameGrid.addView(imageView)
                imageView
            }
        }
    }

    private fun startGame() {
        // Hide game over screen, show game screen
        gameOverLayout.visibility = View.GONE
        gameLayout.visibility = View.VISIBLE

        score = 0
        lives = 3
        spaceshipCol = gridCols / 2
        asteroids.clear()
        updateScore()
        updateLives()
        gameRunning = true
        handler.post(gameLoop)
    }

    private fun updateGame() {
        score += 10
        updateScore()

        // Move asteroids down
        val newAsteroids = mutableListOf<Pair<Int, Int>>()
        for (asteroid in asteroids) {
            if (asteroid.first < gridRows - 1) {
                newAsteroids.add(Pair(asteroid.first + 1, asteroid.second))
            }
        }
        asteroids.clear()
        asteroids.addAll(newAsteroids)

        // Add new asteroids
        if (random.nextInt(100) < 30) { // 30% chance to spawn new asteroid
            val asteroidCol = random.nextInt(gridCols)
            asteroids.add(Pair(0, asteroidCol))
        }

        checkCollisions()
        drawGame()
    }

    private fun checkCollisions() {
        val spaceshipPosition = Pair(spaceshipRow, spaceshipCol)
        if (asteroids.contains(spaceshipPosition)) {
            lives--
            updateLives()
            asteroids.remove(spaceshipPosition)

            // Vibrate
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    //deprecated in API 26
                    //My phone uses SDK 26
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(100)
                }
            }

            if (lives == 0) {
                endGame()
            }
        }
    }

    private fun drawGame() {
        // Clear the entire board
        for (row in cellViews) {
            for (cell in row) {
                cell.setImageResource(android.R.color.transparent)
            }
        }

        // Draw spaceship
        cellViews[spaceshipRow][spaceshipCol].setImageResource(R.drawable.ic_spaceship)

        // Draw asteroids
        for (asteroid in asteroids) {
            if (asteroid.first >= 0 && asteroid.first < gridRows && asteroid.second >= 0 && asteroid.second < gridCols) {
                cellViews[asteroid.first][asteroid.second].setImageResource(R.drawable.ic_asteroid)
            }
        }
    }

    private fun updateScore() {
        scoreTextView.text = "Score: $score"
    }

    private fun updateLives() {
        for (i in 0 until (livesLayout as android.widget.LinearLayout).childCount) {
            val heart = (livesLayout as android.widget.LinearLayout).getChildAt(i)
            heart.visibility = if (i < lives) View.VISIBLE else View.GONE
        }
    }

    private fun endGame() {
        gameRunning = false
        handler.removeCallbacks(gameLoop)

        // Show game over screen
        finalScoreTextView.text = "This is your score: $score"
        gameOverLayout.visibility = View.VISIBLE
        gameLayout.visibility = View.GONE
    }
}
