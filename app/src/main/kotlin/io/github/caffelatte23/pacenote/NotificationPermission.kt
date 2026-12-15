package io.github.caffelatte23.pacenote

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit

@Composable
internal fun rememberNotificationRequest(onDone: () -> Unit = {}): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onDone() }
    return {
        val prefs = context.getSharedPreferences("notifications", Context.MODE_PRIVATE)
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (prefs.getBoolean("requested", false) ||
            context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
        ) {
            onDone()
        } else {
            prefs.edit { putBoolean("requested", true) }
            launcher.launch(permission)
        }
    }
}
