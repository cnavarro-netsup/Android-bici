package com.example.androidbici

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import com.example.androidbici.service.SpeedAnnounceService
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat

/**
 * UI MVP: only two buttons to control the ForegroundService.
 */
class MainActivity : ComponentActivity() {

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            // The service itself will work only when it has permissions.
            // UI does not try to reflect denial states to keep MVP minimal.
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        setContent {
            MaterialTheme {
                Surface {
                    AnnounceButtonsScreen(
                        onStart = { ensureLocationPermissionAndStartService() },
                        onStop = { SpeedAnnounceService.startStop(this, start = false) },
                    )
                }
            }
        }
    }

    private fun ensureLocationPermissionAndStartService() {
        if (!hasFineLocationPermission()) {
            permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION))
            return
        }
        SpeedAnnounceService.startStop(this, start = true)
    }

    private fun hasFineLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
}

@Composable
private fun AnnounceButtonsScreen(
    onStart: () -> Unit,
    onStop: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(onClick = onStart) {
            Text(text = "Iniciar anuncios")
        }
        Button(onClick = onStop) {
            Text(text = "Detener anuncios")
        }
    }
}
