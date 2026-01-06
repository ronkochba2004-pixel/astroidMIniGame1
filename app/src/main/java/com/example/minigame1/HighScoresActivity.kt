package com.example.minigame1

import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.ListView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.res.ResourcesCompat
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

class HighScoresActivity : AppCompatActivity() {

    private lateinit var highScoresListView: ListView
    private lateinit var backButton: Button
    private lateinit var mapView: MapView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Initialize osmdroid configuration
        val ctx = applicationContext
        Configuration.getInstance().load(ctx, getSharedPreferences("osmdroid", Context.MODE_PRIVATE))

        setContentView(R.layout.activity_high_scores)

        highScoresListView = findViewById(R.id.highScoresListView)
        backButton = findViewById(R.id.backButton)
        mapView = findViewById(R.id.mapView)

        mapView.setTileSource(TileSourceFactory.MAPNIK)
        mapView.setMultiTouchControls(true)

        val sharedPreferences = getSharedPreferences("highScores", Context.MODE_PRIVATE)
        val scoresString = sharedPreferences.getString("scores", "") ?: ""
        val scores = scoresString.split(";").filter { it.isNotEmpty() }

        val displayScores = scores.mapIndexed { index, scoreEntry ->
            val parts = scoreEntry.split(",")
            val score = parts[0]
            "${index + 1}. $score"
        }

        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, displayScores)
        highScoresListView.adapter = adapter

        highScoresListView.setOnItemClickListener { _, _, position, _ ->
            val parts = scores[position].split(",")
            if (parts.size == 3) {
                val lat = parts[1].toDouble()
                val lng = parts[2].toDouble()
                if (lat != 0.0 || lng != 0.0) {
                    showMap(GeoPoint(lat, lng))
                }
            }
        }

        backButton.setOnClickListener {
            if (mapView.visibility == View.VISIBLE) {
                hideMap()
            } else {
                finish()
            }
        }
    }

    private fun showMap(geoPoint: GeoPoint) {
        highScoresListView.visibility = View.GONE
        mapView.visibility = View.VISIBLE

        val mapController = mapView.controller
        mapController.setZoom(15.0)
        mapController.setCenter(geoPoint)

        mapView.overlays.clear()
        val pointMarker = Marker(mapView)
        pointMarker.position = geoPoint
        pointMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        pointMarker.icon = ResourcesCompat.getDrawable(resources, R.drawable.ic_asteroid, null)
        pointMarker.title = "High Score Location"
        mapView.overlays.add(pointMarker)
        mapView.invalidate() // Refresh the map
    }

    private fun hideMap() {
        mapView.visibility = View.GONE
        highScoresListView.visibility = View.VISIBLE
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
    }

    override fun onBackPressed() {
        if (mapView.visibility == View.VISIBLE) {
            hideMap()
        } else {
            super.onBackPressed()
        }
    }
}