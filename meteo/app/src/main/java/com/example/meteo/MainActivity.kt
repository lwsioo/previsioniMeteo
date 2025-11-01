package com.example.meteo

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.bragettimeteo.model.WeatherResponse
import com.example.bragettimeteo.network.WeatherClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.IOException


class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.searchBtn).setOnClickListener {
            val city = findViewById<EditText>(R.id.cityInput).text.toString()
            if (city.isNotEmpty()) {
                getCoordinatesFromCity(city) { lat, lon ->
                    getWeather(lat, lon)
                }
            } else {
                findViewById<TextView>(R.id.tempText).text = "Inserisci una città"
                findViewById<TextView>(R.id.statusText).text = ""
            }
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun getCoordinatesFromCity(city: String, onResult: (Double, Double) -> Unit) {
        val url = "https://geocoding-api.open-meteo.com/v1/search?name=$city"

        val request = okhttp3.Request.Builder().url(url).build()
        val client = okhttp3.OkHttpClient()

        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: IOException) {
                runOnUiThread {
                    findViewById<TextView>(R.id.tempText).text = "Errore rete"
                    findViewById<TextView>(R.id.statusText).text = e.message
                }
            }

            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) {
                response.body()?.string()?.let { body ->
                    val json = org.json.JSONObject(body)
                    val results = json.optJSONArray("results")
                    if (results != null && results.length() > 0) {
                        val location = results.getJSONObject(0)
                        val lat = location.getDouble("latitude")
                        val lon = location.getDouble("longitude")
                        runOnUiThread { onResult(lat, lon) }
                    } else {
                        runOnUiThread {
                            findViewById<TextView>(R.id.tempText).text = "Città non trovata"
                            findViewById<TextView>(R.id.statusText).text = ""
                        }
                    }
                }
            }
        })
    }


    private fun getWeather(lat: Double, lon: Double) {
        val call = WeatherClient.api.getCurrentWeather(lat, lon)

        call.enqueue(object : Callback<WeatherResponse> {
            override fun onResponse(call: Call<WeatherResponse>, response: Response<WeatherResponse>) {
                if (response.isSuccessful) {
                    val data = response.body()
                    data?.let {
                        val temperature = it.current_weather.temperature
                        val weathercode = it.current_weather.weathercode
                        val condition = when (weathercode) {
                            in 0..1 -> "Soleggiato"
                            in 2..49 -> "Nuvoloso"
                            else -> "Pioggia"
                        }

                        findViewById<TextView>(R.id.tempText).text = "Temperatura: $temperature°C"
                        findViewById<TextView>(R.id.statusText).text = "Condizione: $condition"
                    }
                } else {
                    findViewById<TextView>(R.id.tempText).text = "Errore server"
                    findViewById<TextView>(R.id.statusText).text = "Codice: ${response.code()}"
                }
            }

            override fun onFailure(call: Call<WeatherResponse>, t: Throwable) {
                findViewById<TextView>(R.id.tempText).text = "Errore connessione"
                findViewById<TextView>(R.id.statusText).text = t.message
            }
        })
    }

}