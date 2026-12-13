package ru.untriedduck.weatherforecast

import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import ru.untriedduck.weatherforecast.databinding.FragmentNearbyAirportForecastBinding
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

class NearbyAirportForecastFragment : Fragment() {
    private var _binding: FragmentNearbyAirportForecastBinding? = null
    val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNearbyAirportForecastBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val mainAct = activity as? MainActivity
        if (mainAct?.lastAirportData != null) {
            val lastAirportData = mainAct.lastAirportData
            _binding?.tvAirportName?.text = lastAirportData?.iata
            _binding?.tvAirportName?.setFlexStyle(400, 50f)
            _binding?.tvAirportFullName?.text = lastAirportData?.name
        }
        val weather = mainAct?.lastAirportWeather
        if (weather != null && mainAct.lastAirportData != null) {
            _binding?.tvAirportTemp?.text =
                if (weather.temp != null) getString(
                    R.string.temp,
                    if (mainAct.units == "imperial") (weather.temp.times(
                        1.8
                    ).plus(32)).roundToInt().toString() else weather.temp.toString(),
                    if (mainAct.units == "imperial") "F" else "C"
                ) else getString(R.string.temp_placeholder)
            _binding?.tvAirportTemp?.setFlexStyle(400, 50f)
            _binding?.tvAirportLastUpdated?.text = getString(
                R.string.airport_last_updated_format,
                Instant.parse(weather.observedAt).atZone(ZoneId.systemDefault()).format(
                    DateTimeFormatter.ofPattern("HH:mm")
                )
            )
            _binding?.tvAirportVisibilityValue?.text = getString(
                R.string.visibility_text_format,
                java.text.DecimalFormat("#.#").format(weather.visibility)
            )
            _binding?.tvAirportVisibilityDesc?.text = getVisibilityDesc(weather.visibility)
        }
    }

    fun updateData(data: NearbyAirportWeather?, parsedData: AirportWeatherParsed?, units: String) {
        _binding?.apply {
            tvAirportName.text = data?.iata
            tvAirportFullName.text = data?.name
            tvAirportTemp.text = if (parsedData?.temp != null) getString(
                R.string.temp,
                if (units == "imperial") (parsedData.temp.times(
                    1.8
                ).plus(32)).roundToInt().toString() else parsedData.temp.toString(),
                if (units == "imperial") "F" else "C"
            ) else getString(R.string.temp_placeholder)
            tvAirportVisibilityValue.text = getString(
                R.string.visibility_text_format,
                java.text.DecimalFormat("#.#").format(parsedData?.visibility)
            )
            tvAirportVisibilityDesc.text = getVisibilityDesc(parsedData?.visibility)
        }
    }

    fun getVisibilityDesc(visibility: Double?): String {
        return if (visibility != null) {
            when {
                visibility < 0.5 -> getString(R.string.visibility_val_very_bad)
                visibility in 0.5..0.9 -> getString(R.string.visibility_val_bad)
                visibility in 1.0..3.9 -> getString(R.string.visibility_val_moderate)
                visibility in 4.0..9.9 -> getString(R.string.visibility_val_good)
                visibility >= 10.0 -> getString(R.string.visibility_val_very_good)
                else -> getString(R.string.unknown)
            }
        } else getString(R.string.unknown)
    }

    private val typefaceCache = mutableMapOf<String, Typeface>()

    fun TextView.setFlexStyle(weight: Int = 400, round: Float = 0f, width: Float = 100f) {
        val settings = "'wght' $weight, 'ROND' $round, 'wdth' $width"

        typeface = typefaceCache.getOrPut(settings) {
            val font = Font.Builder(context.resources, R.font.google_sans_flex)
                .setFontVariationSettings(settings)
                .build()

            val family = FontFamily.Builder(font).build()
            Typeface.CustomFallbackBuilder(family).build()
        }
    }
}