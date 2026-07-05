package com.husni.paperlessmobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.husni.paperlessmobile.theme.PaperlessMobileTheme
import com.husni.paperlessmobile.data.DefaultDataRepository
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val repository = remember { DefaultDataRepository(context.applicationContext) }
            
            val themeMode = repository.connectionManager.themeMode
            val isDarkTheme = when (themeMode) {
                "DARK" -> true
                "LIGHT" -> false
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            val language = repository.connectionManager.language

            PaperlessMobileTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var isUnlocked by remember { 
                        mutableStateOf(!repository.connectionManager.isBiometricsEnabled || !repository.connectionManager.isConfigured) 
                    }

                    if (!isUnlocked) {
                        Box(
                            modifier = Modifier.fillMaxSize().padding(16.dp), 
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = getLocalizedString("app_locked", language),
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(onClick = {
                                    showBiometricPrompt(
                                        activity = this@MainActivity,
                                        language = language,
                                        onSuccess = { isUnlocked = true }
                                    )
                                }) {
                                    Text(getLocalizedString("verify_identity", language))
                                }
                            }
                        }
                        
                        LaunchedEffect(Unit) {
                            showBiometricPrompt(
                                activity = this@MainActivity,
                                language = language,
                                onSuccess = { isUnlocked = true }
                            )
                        }
                    } else {
                        MainNavigation()
                    }
                }
            }
        }
    }

    private fun showBiometricPrompt(activity: ComponentActivity, language: String, onSuccess: () -> Unit) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            try {
                val executor = activity.mainExecutor
                val biometricPrompt = BiometricPrompt.Builder(activity)
                    .setTitle(getLocalizedString("biometric", language))
                    .setSubtitle(getLocalizedString("biometric_prompt_subtitle", language))
                    .setNegativeButton(getLocalizedString("cancel", language), executor) { _, _ -> }
                    .build()

                val cancellationSignal = CancellationSignal()
                biometricPrompt.authenticate(
                    cancellationSignal,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            super.onAuthenticationSucceeded(result)
                            activity.runOnUiThread { onSuccess() }
                        }
                    }
                )
            } catch (e: Exception) {
                e.printStackTrace()
                onSuccess()
            }
        } else {
            onSuccess()
        }
    }
}
