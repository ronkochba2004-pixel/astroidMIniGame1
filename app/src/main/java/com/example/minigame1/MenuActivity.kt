package com.example.minigame1

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity

class MenuActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_menu)

        val buttonControlsButton: Button = findViewById(R.id.buttonControlsButton)
        val sensorControlsButton: Button = findViewById(R.id.sensorControlsButton)
        val highScoresButton: Button = findViewById(R.id.highScoresButton)

        buttonControlsButton.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.putExtra("CONTROL_MODE", "BUTTONS")
            startActivity(intent)
        }

        sensorControlsButton.setOnClickListener {
            val intent = Intent(this, MainActivity::class.java)
            intent.putExtra("CONTROL_MODE", "SENSORS")
            startActivity(intent)
        }

        highScoresButton.setOnClickListener {
            val intent = Intent(this, HighScoresActivity::class.java)
            startActivity(intent)
        }
    }
}