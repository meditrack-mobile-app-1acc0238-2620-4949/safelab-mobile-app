package pe.edu.upc.safelab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import pe.edu.upc.safelab.navigation.SafeLabApp
import pe.edu.upc.safelab.shared.infrastructure.data.MultiTenantStore
import pe.edu.upc.safelab.ui.theme.SafeLabTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MultiTenantStore.initialize(applicationContext)

        val preferences = getSharedPreferences("safelab_ui_preferences", MODE_PRIVATE)
        setContent {
            var darkTheme by rememberSaveable { mutableStateOf(preferences.getBoolean("dark_theme", false)) }

            SafeLabTheme(darkTheme = darkTheme) {
                SafeLabApp(
                    isDarkTheme = darkTheme,
                    onThemeToggle = {
                        darkTheme = !darkTheme
                        preferences.edit().putBoolean("dark_theme", darkTheme).apply()
                    }
                )
            }
        }
    }
}