package com.example.ui.components

import android.graphics.Color as AndroidColor
import android.graphics.drawable.GradientDrawable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.LocationHelper
import com.example.ui.theme.FixivoCobalt
import com.example.ui.theme.FixivoTeal
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.util.Locale

data class MapPinData(
    val id: String,
    val title: String,
    val subtitle: String,
    val lat: Double,
    val lng: Double,
    val isTechnician: Boolean
)

@Composable
fun LiveMapTracker(
    customerLat: Double,
    customerLng: Double,
    customerLabel: String,
    techLat: Double? = null,
    techLng: Double? = null,
    techLabel: String = "Technician",
    etaMinutes: Long? = null,
    height: Dp = 260.dp,
    extraPins: List<MapPinData> = emptyList(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mapViewRef by remember { mutableStateOf<MapView?>(null) }

    val configured = remember {
        Configuration.getInstance().userAgentValue = context.packageName
        true
    }

    val pulse = rememberInfiniteTransition(label = "liveDot")
    val dotAlpha by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "dotAlpha"
    )

    val distanceKm = remember(customerLat, customerLng, techLat, techLng) {
        if (techLat != null && techLng != null) {
            LocationHelper.distanceKm(techLat, techLng, customerLat, customerLng)
        } else {
            null
        }
    }

    DisposableEffect(lifecycleOwner, mapViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapViewRef?.onResume()
                Lifecycle.Event.ON_PAUSE -> mapViewRef?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapViewRef?.onDetach()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .testTag("live_map_tracker"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (configured) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        MapView(ctx).apply {
                            setTileSource(TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)
                            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                            controller.setZoom(14.5)
                            controller.setCenter(GeoPoint(customerLat, customerLng))
                            mapViewRef = this
                        }
                    },
                    update = { map ->
                        map.overlays.clear()

                        val customerPoint = GeoPoint(customerLat, customerLng)
                        val customerMarker = Marker(map).apply {
                            position = customerPoint
                            title = customerLabel
                            snippet = "Service Location"
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            icon = createDotDrawable(AndroidColor.parseColor("#0D9488"), 42, AndroidColor.WHITE)
                        }
                        map.overlays.add(customerMarker)

                        if (techLat != null && techLng != null) {
                            val techPoint = GeoPoint(techLat, techLng)
                            val routeLine = Polyline(map).apply {
                                setPoints(listOf(techPoint, customerPoint))
                                outlinePaint.color = AndroidColor.parseColor("#2563EB")
                                outlinePaint.strokeWidth = 9f
                            }
                            map.overlays.add(routeLine)

                            val techMarker = Marker(map).apply {
                                position = techPoint
                                title = techLabel
                                snippet = etaMinutes?.let { "ETA $it min" } ?: "En route"
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                icon = createDotDrawable(AndroidColor.parseColor("#2563EB"), 46, AndroidColor.WHITE)
                            }
                            map.overlays.add(techMarker)

                            val minLat = minOf(customerLat, techLat) - 0.008
                            val maxLat = maxOf(customerLat, techLat) + 0.008
                            val minLng = minOf(customerLng, techLng) - 0.008
                            val maxLng = maxOf(customerLng, techLng) + 0.008
                            val bbox = BoundingBox(maxLat, maxLng, minLat, minLng)
                            map.post {
                                map.zoomToBoundingBox(bbox, true, 64)
                            }
                        } else if (extraPins.isNotEmpty()) {
                            var minLat = customerLat
                            var maxLat = customerLat
                            var minLng = customerLng
                            var maxLng = customerLng
                            extraPins.forEach { pin ->
                                minLat = minOf(minLat, pin.lat)
                                maxLat = maxOf(maxLat, pin.lat)
                                minLng = minOf(minLng, pin.lng)
                                maxLng = maxOf(maxLng, pin.lng)
                                val m = Marker(map).apply {
                                    position = GeoPoint(pin.lat, pin.lng)
                                    title = pin.title
                                    snippet = pin.subtitle
                                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                                    icon = createDotDrawable(
                                        if (pin.isTechnician) AndroidColor.parseColor("#2563EB") else AndroidColor.parseColor("#0D9488"),
                                        38,
                                        AndroidColor.WHITE
                                    )
                                }
                                map.overlays.add(m)
                            }
                            map.post {
                                val bbox = BoundingBox(maxLat + 0.015, maxLng + 0.015, minLat - 0.015, minLng - 0.015)
                                map.zoomToBoundingBox(bbox, true, 64)
                            }
                        } else {
                            map.controller.animateTo(customerPoint)
                        }

                        map.invalidate()
                    }
                )
            }

            // Live ETA / Coordinate HUD Pill
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background((if (techLat != null) FixivoCobalt else FixivoTeal).copy(alpha = dotAlpha))
                    )
                    Column {
                        Text(
                            text = when {
                                etaMinutes != null && etaMinutes > 0L -> "ETA $etaMinutes min"
                                techLat != null -> "Live GPS Active"
                                else -> "Pin Locked"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (distanceKm != null) {
                                String.format(Locale.US, "%.1f km away", distanceKm)
                            } else {
                                String.format(Locale.US, "%.4f, %.4f", customerLat, customerLng)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Zoom & recenter controls (48.dp touch targets!)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 3.dp
                ) {
                    IconButton(onClick = { mapViewRef?.controller?.zoomIn() }) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Zoom in map",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shadowElevation = 3.dp
                ) {
                    IconButton(onClick = { mapViewRef?.controller?.zoomOut() }) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Zoom out map",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = com.example.ui.theme.FixivoCharcoal,
                    shadowElevation = 4.dp
                ) {
                    IconButton(
                        onClick = {
                            val target = if (techLat != null && techLng != null) {
                                GeoPoint(techLat, techLng)
                            } else {
                                GeoPoint(customerLat, customerLng)
                            }
                            mapViewRef?.controller?.animateTo(target, 15.5, 450L)
                        }
                    ) {
                        Icon(
                            imageVector = if (techLat != null) Icons.Filled.Navigation else Icons.Filled.MyLocation,
                            contentDescription = "Center map",
                            tint = com.example.ui.theme.FixivoGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun createDotDrawable(fillColor: Int, sizePx: Int, strokeColor: Int): GradientDrawable {
    return GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fillColor)
        setSize(sizePx, sizePx)
        setStroke(6, strokeColor)
    }
}
