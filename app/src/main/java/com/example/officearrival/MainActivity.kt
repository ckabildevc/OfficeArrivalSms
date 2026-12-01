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
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.officearrival.ui.AppCard
import com.example.officearrival.ui.AppTheme
import com.example.officearrival.ui.ArmButton
import com.example.officearrival.ui.Confetti
import com.example.officearrival.ui.GradientBackground
import com.example.officearrival.ui.HistoryScreen
import com.example.officearrival.ui.MapPicker
import com.example.officearrival.ui.RadarHero
import com.example.officearrival.ui.SmsBubble
import com.example.officearrival.ui.Staggered
import com.example.officearrival.ui.StepRow
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
    // Bumped on every resume so the checklist re-reads permissions after returning from system settings.
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppTheme { Screen(resumeTick) } }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }
}

private fun Context.has(p: String) =
    ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
@Composable
private fun Screen(resumeTick: Int) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }

    var phone by remember { mutableStateOf(prefs.phone) }
    var radius by remember { mutableStateOf(prefs.radiusMeters.coerceIn(50f, 1000f)) }
    var template by remember { mutableStateOf(prefs.template) }
    var exitTemplate by remember { mutableStateOf(prefs.exitTemplate) }
    var locationSet by remember { mutableStateOf(prefs.locationSet) }
    var locationText by remember {
        mutableStateOf(if (prefs.locationSet) "%.5f, %.5f".format(prefs.lat, prefs.lng) else "Not set yet")
    }
    var enabled by remember { mutableStateOf(prefs.enabled) }
    var status by remember { mutableStateOf("") }
    var confetti by remember { mutableIntStateOf(0) }
    var localTick by remember { mutableIntStateOf(0) }
    var showMap by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }

    // Auto-save fields as they change.
    LaunchedEffect(phone, radius, template, exitTemplate) {
        prefs.phone = phone
        prefs.radiusMeters = radius
        prefs.template = template
        prefs.exitTemplate = exitTemplate
    }
    // Auto-hide the status pill.
    LaunchedEffect(status) {
        if (status.isNotEmpty()) { delay(3500); status = "" }
    }

    // Recompute checklist state whenever the app resumes or something changes.
    val key = resumeTick + localTick
    val permsDone = remember(key) {
        ctx.has(Manifest.permission.SEND_SMS) && ctx.has(Manifest.permission.ACCESS_FINE_LOCATION) &&
            (Build.VERSION.SDK_INT < 33 || ctx.has(Manifest.permission.POST_NOTIFICATIONS))
    }
    val bgDone = remember(key) {
        Build.VERSION.SDK_INT < 29 || ctx.has(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
    }
    val batteryDone = remember(key) {
        ctx.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(ctx.packageName)
    }
    val stepsDone = listOf(permsDone, bgDone, locationSet, batteryDone).count { it }
    val progress by animateFloatAsState(stepsDone / 4f, label = "progress")

    val sentToday = remember(key) { prefs.lastSentDate == LocalDate.now().toString() }
    val exitSentToday = remember(key) { prefs.lastExitSentDate == LocalDate.now().toString() }
    LaunchedEffect(sentToday) { if (sentToday) confetti++ }

    val bgLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        localTick++
        status = if (it) "Background location granted 🎉"
        else "Choose 'Allow all the time' in the location permission settings."
    }
    val basics = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        localTick++
        status = "Permissions updated"
    }

    fun grabLocation() {
        if (!ctx.has(Manifest.permission.ACCESS_FINE_LOCATION)) {
            status = "Grant permissions first."
            return
        }
        status = "Finding you..."
        LocationServices.getFusedLocationProviderClient(ctx)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc == null) status = "Couldn't get location. Try outdoors."
                else {
                    prefs.lat = loc.latitude; prefs.lng = loc.longitude; prefs.locationSet = true
                    locationSet = true
                    locationText = "%.5f, %.5f".format(loc.latitude, loc.longitude)
                    status = "Office pinned 📍"
                }
            }
            .addOnFailureListener { status = "Location failed: ${it.message}" }
    }

    Box(Modifier.fillMaxSize()) {
        GradientBackground {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .statusBarsPadding().navigationBarsPadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Staggered(0) { RadarHero(armed = enabled) }

                Staggered(1) {
                    AppCard {
                        Text("Today", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (sentToday) "Sent at ${prefs.lastSentTime} ✓" else "Waiting for you at the office",
                            fontSize = 20.sp, fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Arrival window 11:00 - 12:00 · Mon-Fri · one message per day",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            if (exitSentToday) "Left at ${prefs.lastExitSentTime} ✓" else "Not left yet",
                            fontSize = 16.sp, fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "Exit: any time · Mon-Fri · one message per day",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Staggered(2) {
                    AppCard {
                        Text("Setup  ($stepsDone/4)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                        if (stepsDone == 4) {
                            Text("All set! You're ready to arm 🎉", fontWeight = FontWeight.SemiBold)
                        } else {
                            StepRow("🔐", "Permissions", "SMS, location, notifications", permsDone) {
                                val perms = mutableListOf(Manifest.permission.SEND_SMS, Manifest.permission.ACCESS_FINE_LOCATION)
                                if (Build.VERSION.SDK_INT >= 33) perms += Manifest.permission.POST_NOTIFICATIONS
                                basics.launch(perms.toTypedArray())
                            }
                            StepRow("🌍", "Location: all the time", "Needed to notice you arriving", bgDone) {
                                if (!ctx.has(Manifest.permission.ACCESS_FINE_LOCATION)) status = "Grant permissions first."
                                else bgLocation.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                            }
                            StepRow("📍", "Office location", "Pick it on the map", locationSet) { showMap = true }
                            StepRow("🔋", "Battery", "Don't let the phone kill the app", batteryDone) {
                                ctx.startActivity(
                                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}"))
                                )
                            }
                        }
                    }
                }

                Staggered(3) {
                    AppCard {
                        Text("Who to tell", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        OutlinedTextField(
                            phone, { phone = it }, label = { Text("Mobile number (with country code)") },
                            singleLine = true, shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("Office radius: ${radius.toInt()} m", fontWeight = FontWeight.SemiBold)
                        Slider(value = radius, onValueChange = { radius = it }, valueRange = 50f..1000f)
                        Text(
                            "Office pin: $locationText", fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = { showMap = true }, shape = RoundedCornerShape(16.dp)) {
                            Text("🗺️ Pick office on map")
                        }
                        OutlinedButton(onClick = { grabLocation() }, shape = RoundedCornerShape(16.dp)) {
                            Text("📍 Use my current location")
                        }
                    }
                }

                Staggered(4) {
                    AppCard {
                        Text("Messages", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        OutlinedTextField(
                            template, { template = it }, label = { Text("Arrival text ({time} = arrival time)") },
                            shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
                        )
                        SmsBubble(
                            template.replace("{time}", LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a")))
                        )
                        OutlinedTextField(
                            exitTemplate, { exitTemplate = it }, label = { Text("Exit text ({time} = departure time)") },
                            shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()
                        )
                        SmsBubble(
                            exitTemplate.replace("{time}", LocalTime.now().format(DateTimeFormatter.ofPattern("h:mm a")))
                        )
                    }
                }

                Staggered(5) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ArmButton(armed = enabled) {
                            if (!enabled && !(phone.isNotBlank() && locationSet)) {
                                status = "Add the number and pin the office first."
                            } else {
                                prefs.phone = phone; prefs.radiusMeters = radius; prefs.template = template
                                enabled = !enabled
                                prefs.enabled = enabled
                                if (enabled) { Scheduler.setupAll(ctx); status = "Armed. Have a great day! 🚀"; confetti++ }
                                else { GeofenceManager.unregister(ctx); Scheduler.cancelDaily(ctx); status = "Automation off" }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                prefs.phone = phone; prefs.template = template
                                when {
                                    !ctx.has(Manifest.permission.SEND_SMS) -> status = "Grant SMS permission first."
                                    phone.isBlank() -> status = "Enter a number first."
                                    SmsSender.sendArrival(ctx, isTest = true) -> { status = "Test SMS sent ✅"; confetti++ }
                                    else -> status = "Test SMS failed."
                                }
                            },
                            shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()
                        ) { Text("Send a test arrival SMS") }
                        OutlinedButton(
                            onClick = {
                                prefs.phone = phone; prefs.exitTemplate = exitTemplate
                                when {
                                    !ctx.has(Manifest.permission.SEND_SMS) -> status = "Grant SMS permission first."
                                    phone.isBlank() -> status = "Enter a number first."
                                    SmsSender.sendExit(ctx, isTest = true) -> { status = "Test SMS sent ✅"; confetti++ }
                                    else -> status = "Test SMS failed."
                                }
                            },
                            shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()
                        ) { Text("Send a test exit SMS") }
                        OutlinedButton(
                            onClick = { showHistory = true },
                            shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()
                        ) { Text("📜 View SMS history") }
                    }
                }
            }
        }

        if (showMap) {
            MapPicker(
                initialLat = prefs.lat, initialLng = prefs.lng, hasInitial = locationSet,
                radiusMeters = radius,
                onRadiusChange = { radius = it },
                onConfirm = { lat, lng ->
                    prefs.lat = lat; prefs.lng = lng; prefs.locationSet = true
                    locationSet = true
                    locationText = "%.5f, %.5f".format(lat, lng)
                    status = "Office pinned 📍"
                    showMap = false
                },
                onCancel = { showMap = false },
                onMessage = { status = it }
            )
        }

        if (showHistory) {
            HistoryScreen(onClose = { showHistory = false })
        }

        Confetti(trigger = confetti)

        // Floating status pill.
        Box(Modifier.fillMaxSize().navigationBarsPadding().padding(24.dp), contentAlignment = Alignment.BottomCenter) {
            AnimatedVisibility(
                visible = status.isNotEmpty(),
                enter = fadeIn() + slideInVertically { it },
                exit = fadeOut() + slideOutVertically { it }
            ) {
                Surface(
                    shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.onSurface,
                    shadowElevation = 8.dp
                ) {
                    Text(
                        status, color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp).animateContentSize()
                    )
                }
            }
        }
    }
}
