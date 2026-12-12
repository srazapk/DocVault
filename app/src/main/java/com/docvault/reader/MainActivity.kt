package com.docvault.reader

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.docvault.reader.databinding.ActivityMainBinding
import com.docvault.reader.ui.viewer.PdfViewerActivity
import com.docvault.reader.ui.viewer.TextViewerActivity
import com.docvault.reader.utils.FileUtils

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupNavigation()
        handleIncomingIntent(intent)
    }

    private fun setupNavigation() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        val navController = navHostFragment.navController

        binding.bottomNavigation.setupWithNavController(navController)

        navController.addOnDestinationChangedListener { _, destination, _ ->
            when (destination.id) {
                R.id.homeFragment, R.id.recentFragment,
                R.id.bookmarksFragment, R.id.settingsFragment -> {
                    binding.bottomNavigation.visibility = View.VISIBLE
                }
                else -> {
                    binding.bottomNavigation.visibility = View.GONE
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        intent?.let { handleIncomingIntent(it) }
    }

    private fun handleIncomingIntent(intent: Intent) {
        val uri = intent.data ?: return
        val mimeType = intent.type ?: contentResolver.getType(uri) ?: return

        when {
            mimeType == "application/pdf" -> {
                val i = Intent(this, PdfViewerActivity::class.java).apply {
                    putExtra(PdfViewerActivity.EXTRA_URI, uri.toString())
                    putExtra(PdfViewerActivity.EXTRA_TITLE, FileUtils.getFileNameFromUri(this@MainActivity, uri))
                }
                startActivity(i)
            }
            mimeType.startsWith("image/") -> {
                // handled by ImageViewerActivity via intent filter
            }
            else -> {
                val i = Intent(this, TextViewerActivity::class.java).apply {
                    putExtra(TextViewerActivity.EXTRA_URI, uri.toString())
                    putExtra(TextViewerActivity.EXTRA_TITLE, FileUtils.getFileNameFromUri(this@MainActivity, uri))
                    putExtra(TextViewerActivity.EXTRA_MIME, mimeType)
                }
                startActivity(i)
            }
        }
    }
}
