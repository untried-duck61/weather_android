package ru.untriedduck.weatherforecast

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import ru.untriedduck.weatherforecast.databinding.ActivityMakeDonationBinding

class MakeDonationActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMakeDonationBinding
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMakeDonationBinding.inflate(layoutInflater)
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
    }
}