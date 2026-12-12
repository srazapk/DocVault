package com.docvault.reader.ui.settings

import android.os.Bundle
import android.view.*
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.docvault.reader.R
import com.docvault.reader.databinding.FragmentSettingsBinding
import com.docvault.reader.utils.PreferencesManager
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private lateinit var prefs: PreferencesManager

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = PreferencesManager(requireContext())
        loadCurrentSettings()
        setupListeners()
    }

    private fun loadCurrentSettings() {
        lifecycleScope.launch {
            val theme = prefs.theme.first()
            binding.rgTheme.check(when (theme) {
                PreferencesManager.THEME_LIGHT -> R.id.rb_light
                PreferencesManager.THEME_DARK -> R.id.rb_dark
                else -> R.id.rb_system
            })
            binding.switchHorizontalScroll.isChecked = prefs.pdfScrollHorizontal.first()
            binding.switchSnapPages.isChecked = prefs.pdfSnapPage.first()
            binding.switchNightMode.isChecked = prefs.pdfNightMode.first()
            binding.switchDoublePage.isChecked = prefs.pdfDoublePage.first()
            binding.switchKeepScreenOn.isChecked = prefs.keepScreenOn.first()
            binding.sliderFontSize.value = prefs.textFontSize.first().toFloat()
        }
    }

    private fun setupListeners() {
        binding.rgTheme.setOnCheckedChangeListener { _, checkedId ->
            val theme = when (checkedId) {
                R.id.rb_light -> PreferencesManager.THEME_LIGHT
                R.id.rb_dark -> PreferencesManager.THEME_DARK
                else -> PreferencesManager.THEME_SYSTEM
            }
            lifecycleScope.launch { prefs.setTheme(theme) }
            AppCompatDelegate.setDefaultNightMode(when (theme) {
                PreferencesManager.THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                PreferencesManager.THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            })
        }

        binding.switchHorizontalScroll.setOnCheckedChangeListener { _, checked ->
            lifecycleScope.launch { prefs.setPdfScrollHorizontal(checked) }
        }
        binding.switchSnapPages.setOnCheckedChangeListener { _, checked ->
            lifecycleScope.launch { prefs.setPdfSnapPage(checked) }
        }
        binding.switchNightMode.setOnCheckedChangeListener { _, checked ->
            lifecycleScope.launch { prefs.setPdfNightMode(checked) }
        }
        binding.switchDoublePage.setOnCheckedChangeListener { _, checked ->
            lifecycleScope.launch { prefs.setPdfDoublePage(checked) }
        }
        binding.switchKeepScreenOn.setOnCheckedChangeListener { _, checked ->
            lifecycleScope.launch { prefs.setKeepScreenOn(checked) }
        }
        binding.sliderFontSize.addOnChangeListener { _, value, fromUser ->
            if (fromUser) lifecycleScope.launch { prefs.setTextFontSize(value.toInt()) }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
