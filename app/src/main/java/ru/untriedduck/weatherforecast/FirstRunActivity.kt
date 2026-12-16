package ru.untriedduck.weatherforecast

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import org.json.JSONArray
import ru.untriedduck.weatherforecast.adapters.NoFilterAdapter
import ru.untriedduck.weatherforecast.databinding.ActivityFirstRunBinding
import java.net.URLEncoder

@Suppress("DEPRECATION")
class FirstRunActivity : AppCompatActivity() {
    private val citiesNames = ArrayList<String>()
    private val citiesLat = ArrayList<Double>()
    private val citiesLon = ArrayList<Double>()

    private lateinit var searchAdapter: NoFilterAdapter
    private lateinit var binding: ActivityFirstRunBinding

    private lateinit var requestQueue: RequestQueue
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFirstRunBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
        val shared: SharedPreferences = getSharedPreferences(
            "PREFERENCES",
            MODE_PRIVATE
        )
        val firstTime: Boolean = shared.getBoolean("firstRun", false)
        if (!firstTime && !shared.getString("apiKey", "").isNullOrEmpty()) {
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            finish()
        } else {
            shared.edit {
                putBoolean("firstRun", true)
            }
        }
        binding.btnFinish.setOnClickListener {
            val editor: SharedPreferences.Editor = shared.edit()
            if (binding.tfApiKey.text.isNullOrEmpty()) {
                Toast.makeText(this, R.string.empty_api_key_error_text, Toast.LENGTH_SHORT).show()
            } else {
                editor.putString("apiKey", binding.tfApiKey.text.toString())
                editor.putBoolean("firstRun", false)
                editor.apply()
                val intent = Intent(this, MainActivity::class.java)
                startActivity(intent)
                finish()
            }
        }

        requestQueue = Volley.newRequestQueue(this@FirstRunActivity)

        val weatherUpdateModes = arrayOf(
            getString(R.string.upd_mode_only_gps),
            getString(R.string.upd_mode_only_city)
        )

        binding.updModeSpinner.setAdapter(
            ArrayAdapter(
                this,
                android.R.layout.simple_dropdown_item_1line,
                weatherUpdateModes
            )
        )

        binding.updModeSpinner.setOnItemClickListener { _, _, position, _ ->
            when (position) {
                0 -> {
                    binding.citySearchInputLayout.visibility = View.GONE
                    binding.welcomeTextStepThree.visibility = View.GONE
                    shared.edit { putBoolean("USE_GPS", true) }
                }

                1 -> {
                    binding.citySearchInputLayout.visibility = View.VISIBLE
                    binding.welcomeTextStepThree.visibility = View.VISIBLE
                    shared.edit { putBoolean("USE_GPS", false) }
                }
            }
        }

        searchAdapter =
            NoFilterAdapter(this, android.R.layout.simple_dropdown_item_1line, citiesNames)
        binding.citySearchAutoComplete.setAdapter(searchAdapter)

        binding.citySearchAutoComplete.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val query = s.toString().trim()
                if (query.length >= 3) {
                    fetchCities(query, requestQueue)
                }
            }
        })

        binding.citySearchAutoComplete.setOnItemClickListener { _, _, position, _ ->
            shared.edit().apply {
                putString("SELECTED_CITY_NAME", citiesNames[position])
                putString("SELECTED_CITY_LAT", citiesLat[position].toString())
                putString("SELECTED_CITY_LON", citiesLon[position].toString())
                apply()
            }
        }

        binding.btnReadArticle.setOnClickListener {
            val intent = Intent(
                Intent.ACTION_VIEW,
                "https://github.com/untried-duck61/weather_android/blob/master/README.md".toUri()
            )
            startActivity(intent)
        }
    }

    private fun fetchCities(query: String, requestQueue: RequestQueue) {
        if (binding.tfApiKey.text.isNullOrEmpty() && !binding.citySearchAutoComplete.text.isNullOrEmpty()) {
            binding.citySearchInputLayout.error =
                getString(R.string.blank_api_key_error_city_search)
        } else {
            binding.citySearchInputLayout.error = null

            val citiesRequest = StringRequest(
                Request.Method.GET,
                getString(
                    R.string.__city_search_api_url, URLEncoder.encode(
                        query,
                        "UTF-8"
                    ), binding.tfApiKey.text.toString()
                ),


                { citiesResponse ->

                    val jsonArray =
                        JSONArray(citiesResponse.toString())

                    citiesNames.clear()
                    citiesLat.clear()
                    citiesLon.clear()

                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)

                        val name = obj.optJSONObject("local_names")
                            ?.optString(getString(R.string.lang)).takeIf { !it.isNullOrEmpty() }
                            ?: obj.optString("name", "")
                        val country = obj.getString("country")
                        val state = obj.optString("state", "")
                        val fullName =
                            if (state.isNotEmpty()) "$name, $country ($state)" else "$name, $country"

                        citiesNames.add(fullName)
                        citiesLat.add(obj.getDouble("lat"))
                        citiesLon.add(obj.getDouble("lon"))
                    }

                    searchAdapter.notifyDataSetChanged()
                }, { _ ->
                    binding.citySearchInputLayout.error =
                        getString(R.string.unable_to_fetch_cities)
                })

            requestQueue.add(citiesRequest)
        }
    }
}
