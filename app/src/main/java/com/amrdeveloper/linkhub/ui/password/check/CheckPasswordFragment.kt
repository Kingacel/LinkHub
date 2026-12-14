package com.amrdeveloper.linkhub.ui.password.check

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.amrdeveloper.linkhub.R
import com.amrdeveloper.linkhub.databinding.FragmentCheckPasswordBinding
import com.amrdeveloper.linkhub.ui.MainActivity
import com.amrdeveloper.linkhub.util.UiPreferences
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class CheckPasswordFragment : Fragment() {

    private var _binding: FragmentCheckPasswordBinding? = null
    private val binding get() = _binding!!

    @Inject
    lateinit var uiPreferences: UiPreferences

    private var biometricPrompt: BiometricPrompt? = null
    private var isBiometricShowing = false

    private val biometricAuthenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCheckPasswordBinding.inflate(inflater, container, false)

        setupListeners()
        setupBiometricPrompt()

        return binding.root
    }

    override fun onResume() {
        super.onResume()
        showBiometricPrompt()
    }

    private fun setupBiometricPrompt() {
        biometricPrompt = BiometricPrompt(
            this,
            ContextCompat.getMainExecutor(requireContext()),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    isBiometricShowing = false
                    if (!isAdded || findNavController().currentDestination?.id != R.id.checkPasswordFragment) return
                    findNavController().navigateUp()
                    (requireActivity() as MainActivity).handleLinkHubIntent()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    isBiometricShowing = false
                }
            })
    }

    private fun showBiometricPrompt() {
        if (isBiometricShowing) return
        val canAuthenticate =
            BiometricManager.from(requireContext()).canAuthenticate(biometricAuthenticators)
        if (canAuthenticate != BiometricManager.BIOMETRIC_SUCCESS) return

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock LinkHub")
            .setSubtitle("Use your fingerprint or face")
            .setNegativeButtonText("Use password")
            .setAllowedAuthenticators(biometricAuthenticators)
            .build()
        isBiometricShowing = true
        biometricPrompt?.authenticate(promptInfo)
    }

    private fun setupListeners() {
        binding.passwrdChecKButton.setOnClickListener {
            val userPassword = binding.passwordEdit.text.toString()
            if (userPassword.isEmpty()) {
                Toast.makeText(requireContext(), R.string.error_password_empty, Toast.LENGTH_SHORT)
                    .show()
                return@setOnClickListener
            }

            val savedPassword = uiPreferences.getPasswordText()
            if (userPassword != savedPassword) {
                Toast.makeText(
                    requireContext(),
                    R.string.error_incorrect_password,
                    Toast.LENGTH_SHORT
                ).show()
                return@setOnClickListener
            }

            findNavController().navigateUp()
            (requireActivity() as MainActivity).handleLinkHubIntent()
        }
    }

    override fun onAttach(context: Context) {
        super.onAttach(context)
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                Toast.makeText(
                    requireContext(),
                    R.string.error_password_back_from_check,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(this, callback)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        biometricPrompt?.cancelAuthentication()
        isBiometricShowing = false
        _binding = null
    }
}
