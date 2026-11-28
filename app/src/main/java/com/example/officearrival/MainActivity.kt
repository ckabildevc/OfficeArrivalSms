package com.example.officearrival

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { Screen() } }
    }
}

private fun Context.has(p: String) =
    ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
@Composable
private fun Screen() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }

    var phone by remember { mutableStateOf(prefs.phone) }
    var radius by remember { mutableStateOf(prefs.radiusMeters.toInt().toString()) }
    var template by remember { mutableStateOf(prefs.template) }
    var locationSet by remember { mutableStateOf(prefs.locationSet) }
    var locationText by remember {
        mutableStateOf(if (prefs.locationSet) "Office: %.5f, %.5f".format(prefs.lat, prefs.lng) else "Office location not set")
    }
    var enabled by remember { mutableStateOf(prefs.enabled) }
    var status by remember { mutableStateOf("") }

    fun saveFields() {
        prefs.phone = phone
        prefs.radiusMeters = radius.toFloatOrNull()?.coerceIn(50f, 1000f) ?: 150f
        prefs.template = template
    }

    val bgLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        status = if (it) "Background location granted." else
            "Background location denied. In Settings > Permissions > Location choose 'Allow all the time'."
    }
    val basics = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r[Manifest.permission.ACCESS_FINE_LOCATION] == true && Build.VERSION.SDK_INT >= 29) {
            bgLocation.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else status = "Granted: " + r.filterValues { it }.keys.joinToString { it.substringAfterLast('.') }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).statusBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Office Arrival SMS", style = MaterialTheme.typography.headlineSmall)
        Text("Sends one SMS when you reach the office between 11:00 and 12:00 on Mon-Fri.")

        OutlinedTextField(phone, { phone = it }, label = { Text("Wife's mobile number (with country code)") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(template, { template = it }, label = { Text("Message ({time} = arrival time)") },
            modifier = Modifier.fillMaxWidth())
        OutlinedTextField(radius, { radius = it.filter(Char::isDigit) }, label = { Text("Radius in metres (50-1000)") },
            singleLine = true, modifier = Modifier.fillMaxWidth())

        Text(locationText)
        Button(onClick = {
            if (!ctx.has(Manifest.permission.ACCESS_FINE_LOCATION)) {
                status = "Grant permissions first."
            } else {
                status = "Getting location..."
                LocationServices.getFusedLocationProviderClient(ctx)
                    .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { loc ->
                        if (loc == null) status = "Could not get location. Try outdoors."
                        else {
                            prefs.lat = loc.latitude; prefs.lng = loc.longitude; prefs.locationSet = true
                            locationSet = true
                            locationText = "Office: %.5f, %.5f".format(loc.latitude, loc.longitude)
                            status = "Office location saved."
                        }
                    }
                    .addOnFailureListener { status = "Location failed: ${it.message}" }
            }
        }) { Text("Use my current location as office") }

        Button(onClick = {
            val perms = mutableListOf(Manifest.permission.SEND_SMS, Manifest.permission.ACCESS_FINE_LOCATION)
            if (Build.VERSION.SDK_INT >= 33) perms += Manifest.permission.POST_NOTIFICATIONS
            basics.launch(perms.toTypedArray())
        }) { Text("1. Grant permissions") }

        OutlinedButton(onClick = {
            val pm = ctx.getSystemService(PowerManager::class.java)
            if (!pm.isIgnoringBatteryOptimizations(ctx.packageName)) {
                ctx.startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${ctx.packageName}")))
            } else status = "Battery optimization already disabled."
        }) { Text("2. Disable battery optimization") }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Switch(checked = enabled, onCheckedChange = { on ->
                saveFields()
                if (on && !prefs.isConfigured) {
                    status = "Enter the phone number and set the office location first."
                } else {
                    enabled = on; prefs.enabled = on
                    if (on) { Scheduler.setupAll(ctx); status = "Enabled." }
                    else { GeofenceManager.unregister(ctx); Scheduler.cancelDaily(ctx); status = "Disabled." }
                }
            })
            Text(if (enabled) "Automation ON" else "Automation OFF")
        }

        OutlinedButton(onClick = {
            saveFields()
            status = if (!ctx.has(Manifest.permission.SEND_SMS)) "Grant SMS permission first."
            else if (prefs.phone.isBlank()) "Enter a phone number first."
            else if (SmsSender.sendArrival(ctx)) "Test SMS sent." else "Test SMS failed."
        }) { Text("Send test SMS now") }

        if (status.isNotEmpty()) Text(status, color = MaterialTheme.colorScheme.primary)
    }
}
