package ru.untriedduck.weatherforecast

import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import ru.untriedduck.weatherforecast.databinding.ActivitySettingsBinding
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.json.JSONArray
import ru.untriedduck.weatherforecast.adapters.NoFilterAdapter
import java.net.URLEncoder
import kotlin.jvm.java

class SettingsActivity : AppCompatActivity() {
    private val citiesNames = ArrayList<String>()
    private val citiesLat = ArrayList<Double>()
    private val citiesLon = ArrayList<Double>()

    private lateinit var searchAdapter: NoFilterAdapter
    private lateinit var binding: ActivitySettingsBinding

    private lateinit var requestQueue: RequestQueue
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        enableEdgeToEdge()
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { _, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.navigationBars())

            binding.main.updatePadding(bottom = insets.bottom)

            windowInsets
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.appBarLayout) { view, windowInsets ->
            val statusBarInsets = windowInsets.getInsets(WindowInsetsCompat.Type.statusBars())

            view.updatePadding(top = statusBarInsets.top)

            windowInsets
        }

        binding.topAppBar.setNavigationOnClickListener {
            finish()
        }

        binding.btnCheckUpdates.setOnClickListener {
            val intent = Intent(this, UpdateActivity::class.java)
            startActivity(intent)
        }

        try {
            val packageInfo = packageManager.getPackageInfo(packageName, 0)
            val versionName = packageInfo.versionName ?: "unknown"

            binding.tvCurrentVersion.text =
                getString(R.string.tv_current_version_format, versionName)
        } catch (e: Exception) {
            e.printStackTrace()

            binding.tvCurrentVersion.text = getString(R.string.tv_current_version_format, "unknown")
        }

        val shared: SharedPreferences = getSharedPreferences("PREFERENCES", MODE_PRIVATE)
        val editor: SharedPreferences.Editor = shared.edit()

        val isFahrenheit = shared.getBoolean("use_fahrenheit", false)

        binding.switchTempUnit.isChecked = isFahrenheit

        binding.switchTempUnit.setOnCheckedChangeListener { _, isChecked ->
            with(editor) {
                putBoolean("use_fahrenheit", isChecked)
                apply()
            }
        }

        binding.btnChangeApiKey.setOnClickListener {
            showChangeApiKeyDialog(shared, editor)
        }

        requestQueue = Volley.newRequestQueue(this@SettingsActivity)

        binding.switchWeatherUpdMode.isChecked = shared.getBoolean("USE_GPS", false)

        binding.switchWeatherUpdMode.setOnCheckedChangeListener { _, isChecked ->
            with(editor) {
                putBoolean("USE_GPS", isChecked)
                apply()
            }
            binding.cityNameTextfieldContainer.post {
                binding.cityNameTextfieldContainer.visibility =
                    if (!isChecked) View.VISIBLE else View.GONE
                binding.cityNameTextfieldContainer.requestLayout()
            }
        }

        binding.cityNameTextfieldContainer.post {
            binding.cityNameTextfieldContainer.visibility =
                if (!shared.getBoolean("USE_GPS", false)) View.VISIBLE else View.GONE
        }

        searchAdapter =
            NoFilterAdapter(this, android.R.layout.simple_dropdown_item_1line, citiesNames)
        binding.cityNameTextfield.setAdapter(searchAdapter)

        val savedCity = shared.getString("SELECTED_CITY_NAME", "")
        binding.cityNameTextfield.setText(savedCity, false)

        binding.cityNameTextfield.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                val query = s.toString().trim()
                if (query.length >= 3 && binding.cityNameTextfield.hasFocus()) {
                    fetchCities(query, shared, requestQueue)
                }
            }
        })

        binding.cityNameTextfield.setOnItemClickListener { _, _, position, _ ->
            shared.edit().apply {
                putString("SELECTED_CITY_NAME", citiesNames[position])
                putString("SELECTED_CITY_LAT", citiesLat[position].toString())
                putString("SELECTED_CITY_LON", citiesLon[position].toString())
                apply()
            }
        }

        binding.itemGitHubLink.setOnClickListener {
            val intent = Intent(
                Intent.ACTION_VIEW,
                "https://github.com/untried-duck61/weather_android/".toUri()
            )
            startActivity(intent)
        }

        binding.itemTelegramChannelLink.setOnClickListener {
            val intent = Intent(Intent.ACTION_VIEW, "tg://resolve?domain=programirovt20".toUri())
            try {
                startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                val webIntent = Intent(Intent.ACTION_VIEW, "https://t.me/programirovt20".toUri())
                try {
                    startActivity(webIntent)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(
                        this@SettingsActivity,
                        R.string.no_browser_found_error,
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }

        if (BuildConfig.YOOMONEY_WALLET == null) {
            binding.itemMakeADonationScreen.isEnabled = false
        }

        binding.itemMakeADonationScreen.setOnClickListener {
            val intent = Intent(this, MakeDonationActivity::class.java)
            startActivity(intent)
        }

    }

    fun showChangeApiKeyDialog(shared: SharedPreferences, editor: SharedPreferences.Editor) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_api_key, null)
        val tfApiKeyEdit =
            view.findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.tf_edit_api_key)
        tfApiKeyEdit.setText(shared.getString("apiKey", "").toString())
        val dialog = MaterialAlertDialogBuilder(
            this,
            R.style.CustomExpressiveCenteredDialog
        )
            .setTitle(getString(R.string.dialog_edit_api_key_title))
            .setIcon(R.drawable.ic_key)
            .setView(view)
            .setNegativeButton(getString(R.string.dialog_api_key_cancel_btn), null)
            .setPositiveButton(getString(R.string.dialog_api_key_save_btn)) { dialog, _ ->
                with(editor) {
                    putString("apiKey", tfApiKeyEdit.text.toString().trim())
                    apply()
                }
                dialog.dismiss()
            }
            .show()

        dialog.findViewById<TextView>(android.R.id.message)?.gravity = Gravity.CENTER
    }

    private fun fetchCities(query: String, shared: SharedPreferences, requestQueue: RequestQueue) {


        val citiesRequest = StringRequest(
            Request.Method.GET,
            getString(
                R.string.__city_search_api_url, URLEncoder.encode(
                    query,
                    "UTF-8"
                ), shared.getString("apiKey", "")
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
                binding.cityNameTextfieldLayout.error =
                    getString(R.string.unable_to_fetch_cities)
            })

        requestQueue.add(citiesRequest)
    }

}