package com.samsul.adinspector.ui

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.samsul.adinspector.AdInspector

class AdInspectorActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val darkTheme = isSystemInDarkTheme()
            val colorScheme = if (darkTheme) darkColorScheme() else lightColorScheme()
            val state by AdInspector.state.collectAsState()

            MaterialTheme(colorScheme = colorScheme) {
                AdInspectorScreen(
                    state = state,
                    onBackClick = { finish() },
                    onResetClick = { AdInspector.reset() },
                    onShareClick = { shareReport() },
                    onOpenAdMobInspectorClick = { openAdMobInspector() }
                )
            }
        }
    }

    private fun shareReport() {
        val report = AdInspector.exportReport()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Ad Inspector Report")
            putExtra(Intent.EXTRA_TEXT, report)
        }
        startActivity(Intent.createChooser(intent, "Share Ad Inspector Report"))
    }

    private fun openAdMobInspector() {
        runCatching {
            val mobileAdsClass = Class.forName("com.google.android.gms.ads.MobileAds")
            val listenerClass = Class.forName("com.google.android.gms.ads.OnAdInspectorClosedListener")
            val method = mobileAdsClass.getMethod(
                "openAdInspector",
                android.content.Context::class.java,
                listenerClass
            )
            val proxy = java.lang.reflect.Proxy.newProxyInstance(
                listenerClass.classLoader,
                arrayOf(listenerClass)
            ) { _, _, args ->
                val error = args?.firstOrNull()
                if (error != null) {
                    runOnUiThread {
                        Toast.makeText(this, error.toString(), Toast.LENGTH_LONG).show()
                    }
                }
                null
            }
            method.invoke(null, this, proxy)
        }.onFailure {
            Toast.makeText(this, "AdMob SDK not found in this app", Toast.LENGTH_SHORT).show()
        }
    }
}
