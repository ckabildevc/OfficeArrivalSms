package com.example.officearrival.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Color as AColor
import android.location.Geocoder
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapListener
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.ZoomEvent
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Polygon
import java.io.File

/**
 * Full-screen map. The pin is fixed at the screen centre: drag the map underneath it.
 * Uses OpenStreetMap tiles (no API key). [onConfirm] receives the centre latitude/longitude.
 */
@SuppressLint("MissingPermission")
@Composable
fun MapPicker(
    initialLat: Double,
    initialLng: Double,
    hasInitial: Boolean,
    radiusMeters: Float,
    onRadiusChange: (Float) -> Unit,
    onConfirm: (Double, Double) -> Unit,
    onCancel: () -> Unit,
    onMessage: (String) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    BackHandler(onBack = onCancel)

    // Cache tiles in the app's cache dir so no storage permission is needed.
    remember {
        Configuration.getInstance().apply {
            userAgentValue = ctx.packageName
            osmdroidBasePath = File(ctx.cacheDir, "osmdroid")
            osmdroidTileCache = File(ctx.cacheDir, "osmdroid/tiles")
        }
        true
    }

    val circle = remember {
        Polygon().apply {
            fillPaint.color = AColor.argb(50, 79, 70, 229)
            outlinePaint.color = AColor.argb(220, 79, 70, 229)
            outlinePaint.strokeWidth = 4f
        }
    }
    var radius by remember { mutableStateOf(radiusMeters) }
    var query by remember { mutableStateOf("") }

    val mapView = remember {
        MapView(ctx).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            overlays.add(circle)
            if (hasInitial) {
                controller.setZoom(17.0)
                controller.setCenter(GeoPoint(initialLat, initialLng))
            } else {
                controller.setZoom(3.0)
                controller.setCenter(GeoPoint(20.0, 0.0))
            }
        }
    }

    fun redrawCircle() {
        val c = mapView.mapCenter
        circle.points = Polygon.pointsAsCircle(GeoPoint(c.latitude, c.longitude), radius.toDouble())
        mapView.invalidate()
    }

    fun goToMyLocation(silent: Boolean = false) {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) {
            if (!silent) onMessage("Grant location permission first.")
            return
        }
        LocationServices.getFusedLocationProviderClient(ctx)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    mapView.controller.setZoom(17.0)
                    mapView.controller.animateTo(GeoPoint(loc.latitude, loc.longitude))
                } else if (!silent) onMessage("Couldn't get location. Try outdoors.")
            }
    }

    @Suppress("DEPRECATION")
    fun search() {
        val q = query.trim()
        if (q.isEmpty()) return
        if (!Geocoder.isPresent()) { onMessage("Address search isn't available on this phone."); return }
        scope.launch {
            val hit = withContext(Dispatchers.IO) {
                try { Geocoder(ctx).getFromLocationName(q, 1)?.firstOrNull() } catch (e: Exception) { null }
            }
            if (hit == null) onMessage("Address not found (check your internet).")
            else {
                mapView.controller.setZoom(17.0)
                mapView.controller.animateTo(GeoPoint(hit.latitude, hit.longitude))
            }
        }
    }

    DisposableEffect(Unit) {
        mapView.onResume()
        mapView.addMapListener(object : MapListener {
            override fun onScroll(event: ScrollEvent?): Boolean { redrawCircle(); return false }
            override fun onZoom(event: ZoomEvent?): Boolean { redrawCircle(); return false }
        })
        redrawCircle()
        if (!hasInitial) goToMyLocation(silent = true)
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    Box(Modifier.fillMaxSize().then(Modifier)) {
        AndroidView(
            factory = { mapView },
            update = { redrawCircle() },
            modifier = Modifier.fillMaxSize()
        )

        // Fixed centre pin: the emoji's tip sits on the map centre.
        Text("📍", fontSize = 40.sp, modifier = Modifier.align(Alignment.Center).offset(y = (-20).dp))

        // Search bar.
        Surface(
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(12.dp).fillMaxWidth(),
            shape = RoundedCornerShape(20.dp), tonalElevation = 4.dp, shadowElevation = 6.dp
        ) {
            Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    query, { query = it }, placeholder = { Text("Search address or place") },
                    singleLine = true, shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { search() }),
                    modifier = Modifier.weight(1f)
                )
                Button(onClick = { search() }, shape = RoundedCornerShape(14.dp)) { Text("Go") }
            }
        }

        // Bottom controls.
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            tonalElevation = 6.dp, shadowElevation = 10.dp
        ) {
            Column(
                Modifier.navigationBarsPadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Drag the map so the pin is on your office", style = MaterialTheme.typography.bodyMedium)
                Text("Radius: ${radius.toInt()} m")
                Slider(
                    value = radius,
                    onValueChange = { radius = it; onRadiusChange(it); redrawCircle() },
                    valueRange = 50f..1000f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onCancel, shape = RoundedCornerShape(16.dp)) { Text("Cancel") }
                    OutlinedButton(onClick = { goToMyLocation() }, shape = RoundedCornerShape(16.dp)) { Text("My location") }
                    Button(
                        onClick = {
                            val c = mapView.mapCenter
                            onConfirm(c.latitude, c.longitude)
                        },
                        shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f)
                    ) { Text("Confirm office") }
                }
            }
        }
    }
}
