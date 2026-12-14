package com.amrdeveloper.linkhub.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.bundleOf
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.findNavController
import androidx.navigation.fragment.NavHostFragment
import com.amrdeveloper.linkhub.R
import com.amrdeveloper.linkhub.data.Folder
import com.amrdeveloper.linkhub.data.Theme
import com.amrdeveloper.linkhub.util.ACTION_CREATE_FOLDER
import com.amrdeveloper.linkhub.util.ACTION_CREATE_LINK
import com.amrdeveloper.linkhub.util.ACTION_OPEN_FOLDER
import com.amrdeveloper.linkhub.util.ACTION_OPEN_LINK
import com.amrdeveloper.linkhub.util.UiPreferences
import com.amrdeveloper.linkhub.util.openLinkIntent
import com.google.gson.Gson
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var uiPreferences: UiPreferences

    private var needsLock = false

    private val openFromHomeOptions = NavOptions.Builder()
        .setPopUpTo(R.id.homeFragment, false)
        .build()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        handleMultiThemeOption()

        if (uiPreferences.isPasswordEnabled()) {
            findNavHostController(R.id.nav_host_fragment).navigate(R.id.checkPasswordFragment)
        } else {
            handleLinkHubIntent()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (uiPreferences.isPasswordEnabled() && (needsLock || isLockScreenShowing())) return
        handleLinkHubIntent()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) needsLock = true
    }

    override fun onResume() {
        super.onResume()
        if (needsLock) {
            needsLock = false
            if (uiPreferences.isPasswordEnabled() && !isLockScreenShowing()) {
                findNavHostController(R.id.nav_host_fragment).navigate(R.id.checkPasswordFragment)
            }
        }
    }

    private fun isLockScreenShowing(): Boolean {
        val navController = findNavHostController(R.id.nav_host_fragment)
        return navController.currentDestination?.id == R.id.checkPasswordFragment
    }

    fun handleLinkHubIntent() {
        processLinkHubIntent()
        setIntent(Intent())
    }

    private fun processLinkHubIntent() {
        when (intent.action) {
            Intent.ACTION_VIEW -> return
            Intent.ACTION_SEND -> {
                val sharedLink = intent.getStringExtra(Intent.EXTRA_TEXT)
                val sharedLinkSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT) ?: ""
                val bundle = bundleOf(
                    "shared_link" to sharedLink,
                    "shared_link_subject" to sharedLinkSubject
                )
                findNavHostController(R.id.nav_host_fragment).navigate(
                    R.id.linkFragment,
                    bundle,
                    openFromHomeOptions
                )
                return
            }

            Intent.ACTION_PROCESS_TEXT -> {
                val sharedLink =
                    intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT).toString()
                val bundle = bundleOf("shared_link" to sharedLink)
                findNavHostController(R.id.nav_host_fragment).navigate(
                    R.id.linkFragment,
                    bundle,
                    openFromHomeOptions
                )
            }

            ACTION_CREATE_LINK -> {
                findNavHostController(R.id.nav_host_fragment).navigate(R.id.linkFragment)
            }

            ACTION_CREATE_FOLDER -> {
                findNavHostController(R.id.nav_host_fragment).navigate(R.id.folderFragment)
            }

            ACTION_OPEN_LINK -> {
                try {
                    intent.getStringExtra("link_url")?.let { linkUrl ->
                        openLinkIntent(this, linkUrl)
                    }
                } catch (e: Exception) {
                }
            }

            ACTION_OPEN_FOLDER -> {
                intent.getStringExtra("folder_json")?.let { folderJson ->
                    val folder = Gson().fromJson(folderJson, Folder::class.java)
                    val bundle = bundleOf("folder" to folder)
                    findNavHostController(R.id.nav_host_fragment).navigate(
                        R.id.explorerFragment,
                        bundle
                    )
                }
            }
        }
    }

    private fun handleMultiThemeOption() {
        val theme = uiPreferences.getThemeType()
        val themeMode = if (theme == Theme.DARK) AppCompatDelegate.MODE_NIGHT_YES
        else AppCompatDelegate.MODE_NIGHT_NO
        AppCompatDelegate.setDefaultNightMode(themeMode)
    }
}

fun AppCompatActivity.findNavHostController(hostId: Int): NavController {
    val navHostFragment = supportFragmentManager.findFragmentById(hostId) as NavHostFragment
    return navHostFragment.navController
}
