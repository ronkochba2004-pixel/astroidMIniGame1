package com.example.minigame1

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.media.MediaPlayer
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
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import java.util.Random

class MainActivity : AppCompatActivity(), SensorEventListener {


    private lateinit var gameGrid: GridLayout
    private lateinit var scoreTextView: TextView
    private lateinit var coinsTextView: TextView
    private lateinit var livesLayout: View
    private lateinit var leftButton: ImageButton
    private lateinit var rightButton: ImageButton

    private lateinit var gameLayout: View
    private lateinit var gameOverLayout: View
    private lateinit var finalScoreTextView: TextView
    private lateinit var finalCoinsTextView: TextView
    private lateinit var restartButton: Button

    private val gridRows = 20
    private val gridCols = 5

    private lateinit var cellViews: Array<Array<ImageView>>

    private var spaceshipCol = gridCols / 2
    private val spaceshipRow = gridRows - 1

    private val asteroids = mutableListOf<Pair<Int, Int>>() // Pair of (row, col)
    private val coinsList = mutableListOf<Pair<Int, Int>>() // Pair of (row, col)

    private var score = 0
    private var lives = 3
    private var coins = 0

    private val handler = Handler(Looper.getMainLooper())
    private val random = Random()
    private var gameRunning = false

    private var controlMode = "BUTTONS"
    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null
    private var lastAccelerometerX = 0f

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private val LOCATION_PERMISSION_REQUEST_CODE = 1001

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

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        controlMode = intent.getStringExtra("CONTROL_MODE") ?: "BUTTONS"

        gameGrid = findViewById(R.id.gameGrid)
        scoreTextView = findViewById(R.id.scoreTextView)
        coinsTextView = findViewById(R.id.coinsTextView)
        livesLayout = findViewById(R.id.livesLayout)
        leftButton = findViewById(R.id.leftButton)
        rightButton = findViewById(R.id.rightButton)

        gameLayout = findViewById(R.id.gameLayout)
        gameOverLayout = findViewById(R.id.gameOverLayout)
        finalScoreTextView = findViewById(R.id.finalScoreTextView)
        finalCoinsTextView = findViewById(R.id.finalCoinsTextView)
        restartButton = findViewById(R.id.restartButton)

        if (controlMode == "SENSORS") {
            leftButton.visibility = View.GONE
            rightButton.visibility = View.GONE
            sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        } else {
            leftButton.setOnClickListener {
                if (spaceshipCol > 0) {
                    spaceshipCol--
                }
            }

            rightButton.setOnClickListener {
                if (spaceshipCol < gridCols - 1) {
                    spaceshipCol++
                }
            }
        }

        initializeGrid()

        restartButton.setOnClickListener {
            startGame()
        }

        startGame()
    }

    override fun onResume() {
        super.onResume()
        if (lives > 0) { // Only resume if game is not over
            gameRunning = true
            if (controlMode == "SENSORS") {
                accelerometer?.also { accel ->
                    sensorManager.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME)
                }
            }
            handler.post(gameLoop)
        }
    }

    override fun onPause() {
        super.onPause()
        gameRunning = false
        handler.removeCallbacks(gameLoop)
        if (controlMode == "SENSORS") {
            sensorManager.unregisterListener(this)
        }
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
        coins = 0
        spaceshipCol = gridCols / 2
        asteroids.clear()
        coinsList.clear()
        updateScore()
        updateLives()
        updateCoins()

        if (controlMode == "SENSORS") {
            accelerometer?.also { accel ->
                sensorManager.registerListener(this, accel, SensorManager.SENSOR_DELAY_GAME)
            }
        }

        gameRunning = true
        handler.removeCallbacks(gameLoop) // Ensure no multiple loops
        handler.post(gameLoop)
    }

    private fun updateGame() {
        if (controlMode == "SENSORS") {
            handleSensorInput()
        }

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

        // Move coins down
        val newCoins = mutableListOf<Pair<Int, Int>>()
        for (coin in coinsList) {
            if (coin.first < gridRows - 1) {
                newCoins.add(Pair(coin.first + 1, coin.second))
            }
        }
        coinsList.clear()
        coinsList.addAll(newCoins)

        // Add new asteroids
        if (random.nextInt(100) < 30) { // 30% chance to spawn new asteroid
            val asteroidCol = random.nextInt(gridCols)
            asteroids.add(Pair(0, asteroidCol))
        }

        // Add new coins
        if (random.nextInt(100) < 10) { // 10% chance to spawn new coin
            val coinCol = random.nextInt(gridCols)
            val newCoinPosition = Pair(0, coinCol)
            if (!asteroids.contains(newCoinPosition)) {
                coinsList.add(newCoinPosition)
            }
        }

        checkCollisions()
        drawGame()
    }

    private fun handleSensorInput() {
        // x is positive when tilted left, negative when tilted right.
        val tiltThreshold = 1.5f
        if (lastAccelerometerX > tiltThreshold) { // Tilt left
            if (spaceshipCol > 0) {
                spaceshipCol--
            }
        } else if (lastAccelerometerX < -tiltThreshold) { // Tilt right
            if (spaceshipCol < gridCols - 1) {
                spaceshipCol++
            }
        }
    }

    private fun checkCollisions() {
        val spaceshipPosition = Pair(spaceshipRow, spaceshipCol)

        // Check for asteroid collisions
        if (asteroids.contains(spaceshipPosition)) {
            lives--
            updateLives()
            asteroids.remove(spaceshipPosition)
            playSound(R.raw.hit)

            // Vibrate
            val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            if (vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(100, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(100)
                }
            }

            if (lives == 0) {
                endGame()
            }
        }

        // Check for coin collisions
        if (coinsList.contains(spaceshipPosition)) {
            coins++
            updateCoins()
            coinsList.remove(spaceshipPosition)
            playSound(R.raw.coin)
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

        // Draw coins
        for (coin in coinsList) {
            if (coin.first >= 0 && coin.first < gridRows && coin.second >= 0 && coin.second < gridCols) {
                cellViews[coin.first][coin.second].setImageResource(R.drawable.ic_coin)
            }
        }
    }

    private fun updateScore() {
        scoreTextView.text = "$score m"
    }

    private fun updateCoins() {
        coinsTextView.text = "$coins"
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
        playSound(R.raw.game_over)
        requestLocationAndSaveScore()

        if (controlMode == "SENSORS") {
            sensorManager.unregisterListener(this)
        }

        // Show game over screen
        finalScoreTextView.text = "Score: $score m"
        finalCoinsTextView.text = "Coins: $coins"
        gameOverLayout.visibility = View.VISIBLE
        gameLayout.visibility = View.GONE
    }

    private fun requestLocationAndSaveScore() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
            ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_REQUEST_CODE)
        } else {
            fusedLocationClient.lastLocation.addOnSuccessListener { location: Location? ->
                saveHighScore(score, location)
            }
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                requestLocationAndSaveScore()
            } else {
                saveHighScore(score, null) // Save score without location
            }
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_ACCELEROMETER) {
            lastAccelerometerX = event.values[0]
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not used
    }

    private fun playSound(soundId: Int) {
        val mediaPlayer = MediaPlayer.create(this, soundId)
        mediaPlayer.setOnCompletionListener { mp -> mp.release() }
        mediaPlayer.start()
    }

    private fun saveHighScore(score: Int, location: Location?) {
        val sharedPreferences = getSharedPreferences("highScores", Context.MODE_PRIVATE)
        val scoresString = sharedPreferences.getString("scores", "") ?: ""
        val scores = scoresString.split(";").filter { it.isNotEmpty() }.toMutableList()

        val scoreEntry = if (location != null) {
            "$score,${location.latitude},${location.longitude}"
        } else {
            "$score,0.0,0.0"
        }

        scores.add(scoreEntry)

        scores.sortByDescending { it.split(",")[0].toInt() } // Sort by score

        val newScores = scores.take(10)

        val editor = sharedPreferences.edit()
        editor.putString("scores", newScores.joinToString(";"))
        editor.apply()
    }
}
