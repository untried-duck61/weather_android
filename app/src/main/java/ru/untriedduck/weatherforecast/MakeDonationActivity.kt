package ru.untriedduck.weatherforecast

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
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

        var isUpdatedProgrammatically = false
        binding.amountChipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            if (isUpdatedProgrammatically) return@setOnCheckedStateChangeListener
            if (checkedIds.isNotEmpty()) {
                isUpdatedProgrammatically = true
                binding.tfSum.text?.clear()
                binding.tfSum.clearFocus()
                isUpdatedProgrammatically = false
            }
            validateAmount()
        }

        binding.tfSum.doAfterTextChanged { editable ->
            if (isUpdatedProgrammatically) return@doAfterTextChanged
            if (!editable.isNullOrBlank()) {
                isUpdatedProgrammatically = true
                binding.amountChipGroup.clearCheck()
                isUpdatedProgrammatically = false
            } else if (binding.amountChipGroup.checkedChipId == View.NO_ID) {
                isUpdatedProgrammatically = true
                binding.amountChipGroup.check(R.id.chip50sum)
                isUpdatedProgrammatically = false
            }
            validateAmount()
        }

        binding.btnAction.setOnClickListener {
            val amount = getSelectedAmount() ?: return@setOnClickListener

            val uri = Uri.Builder()
                .scheme("https")
                .authority("yoomoney.ru")
                .path("quickpay/confirm")
                .appendQueryParameter("receiver", BuildConfig.YOOMONEY_WALLET)
                .appendQueryParameter("quickpay-form", "button")
                .appendQueryParameter(
                    "paymentType", when (binding.radioGroupPaymentType.checkedRadioButtonId) {
                        R.id.radioPaymentTypeAC -> "AC"
                        R.id.radioPaymentTypePC -> "PC"
                        else -> "AC"
                    }
                )
                .appendQueryParameter("sum", amount.toString())
                .appendQueryParameter("label", getString(R.string.donation_targets_string))
                .build()

            val intent = Intent(Intent.ACTION_VIEW, uri)
            try {
                startActivity(intent)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this@MakeDonationActivity, R.string.no_browser_found_error, Toast.LENGTH_LONG).show()
            }
        }
    }

    fun getSelectedAmount(): Int? {
        return if (!binding.tfSum.text.isNullOrEmpty()) {
            binding.tfSum.text.toString().toIntOrNull()
        } else {
            when (binding.amountChipGroup.checkedChipId) {
                R.id.chip10sum -> 10
                R.id.chip20sum -> 20
                R.id.chip50sum -> 50
                R.id.chip100sum -> 100
                R.id.chip200sum -> 200
                else -> null
            }
        }
    }

    fun validateAmount() {
        val amount = getSelectedAmount()

        if (amount != null && amount in 10..15000) {
            binding.btnAction.isEnabled = true
            binding.tfSumLayout.error = null
        } else {
            binding.btnAction.isEnabled = false
            binding.tfSumLayout.error =
                if (!binding.tfSum.text.isNullOrEmpty()) getString(R.string.tf_sum_error_invalid_sum) else null
        }
    }
}