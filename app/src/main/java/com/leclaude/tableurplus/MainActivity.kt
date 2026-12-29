package com.leclaude.tableurplus

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.leclaude.tableurplus.data.backup.AndroidBackupFiles
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get

/** Point d'entrée unique de l'application Android ; l'interface est dans le code commun ([App]). */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch { get<AndroidBackupFiles>().finishInterruptedWrite() }
        setContent { App(onDarkTheme = ::styleSystemBars) }
    }

    /** Accorde les icônes des barres du système au thème choisi dans l'appli, qui peut différer du téléphone. */
    private fun styleSystemBars(darkTheme: Boolean) {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { darkTheme }
        enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
}
