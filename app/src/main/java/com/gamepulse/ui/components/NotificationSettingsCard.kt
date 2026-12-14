package com.gamepulse.ui.components

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.gamepulse.R
import com.gamepulse.core.notification.NotificationChannels
import com.gamepulse.core.notification.ReminderScheduler
import com.gamepulse.ui.model.GameAccent
import com.gamepulse.ui.model.GlassMode
import com.gamepulse.ui.util.minTouchTarget

@Composable
fun NotificationSettingsCard(
    glassMode: GlassMode,
    textColor: Color,
    subColor: Color
) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val scheduler = remember(context) { ReminderScheduler(context) }
    var notificationsEnabled by remember {
        mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled())
    }
    var blockedChannels by remember { mutableStateOf(readBlockedChannels(context)) }
    var exactAllowed by remember { mutableStateOf(scheduler.canScheduleExactAlarms()) }
    val powerManager = remember(context) { context.getSystemService(PowerManager::class.java) }
    var batteryRestricted by remember {
        mutableStateOf(!powerManager.isIgnoringBatteryOptimizations(context.packageName))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        blockedChannels = readBlockedChannels(context)
    }
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
                blockedChannels = readBlockedChannels(context)
                exactAllowed = scheduler.canScheduleExactAlarms()
                batteryRestricted = !powerManager.isIgnoringBatteryOptimizations(context.packageName)
            }
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }
    GlassCard(
        glassMode,
        GameAccent(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary),
        Modifier.fillMaxWidth()
    ) {
        Text(stringResource(R.string.notifications_title), color = textColor, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Text(
            stringResource(R.string.notifications_description),
            color = subColor,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(if (notificationsEnabled) R.string.notifications_enabled else R.string.notifications_disabled),
            color = textColor,
            fontSize = 12.sp
        )
        if (!notificationsEnabled) {
            TextButton(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        context.startSettings(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                        )
                    }
                }
            ) {
                Text(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        stringResource(R.string.notifications_allow)
                    } else {
                        stringResource(R.string.notifications_settings)
                    }
                )
            }
        }
        if (notificationsEnabled && blockedChannels.any) {
            val blockedLabels = listOfNotNull(
                stringResource(R.string.notifications_resource).takeIf { blockedChannels.resource },
                stringResource(R.string.notifications_upgrade).takeIf { blockedChannels.upgrade }
            ).joinToString()
            Text(
                stringResource(R.string.notifications_blocked, blockedLabels),
                color = subColor,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (exactAllowed) {
                stringResource(R.string.notifications_exact_allowed)
            } else {
                stringResource(R.string.notifications_exact_denied)
            },
            color = subColor,
            fontSize = 11.sp
        )
        if (!exactAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            TextButton(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    context.startSettings(
                        Intent(
                            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }
            ) { Text(stringResource(R.string.notifications_allow_exact)) }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (batteryRestricted) {
                stringResource(R.string.notifications_battery_restricted)
            } else {
                stringResource(R.string.notifications_battery_unrestricted)
            },
            color = subColor,
            fontSize = 11.sp
        )
        if (batteryRestricted) {
            TextButton(
                modifier = Modifier.minTouchTarget(),
                onClick = {
                    context.startSettings(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            ) { Text(stringResource(R.string.notifications_battery_settings)) }
        }
    }
}

private data class BlockedChannels(val resource: Boolean, val upgrade: Boolean) {
    val any: Boolean get() = resource || upgrade
}

private fun readBlockedChannels(context: Context): BlockedChannels {
    val manager = context.getSystemService(NotificationManager::class.java)
    fun blocked(channelId: String): Boolean =
        manager.getNotificationChannel(channelId)?.importance == NotificationManager.IMPORTANCE_NONE
    return BlockedChannels(
        resource = blocked(NotificationChannels.RESOURCE_ALERTS),
        upgrade = blocked(NotificationChannels.UPGRADE_ALERTS)
    )
}

private fun Context.startSettings(intent: Intent) {
    if (this !is ComponentActivity) intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    startActivity(intent)
}
