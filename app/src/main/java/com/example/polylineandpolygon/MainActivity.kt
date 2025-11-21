package com.example.polylineandpolygon

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Divider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.polylineandpolygon.ui.theme.PolylineAndPolygonTheme
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Polygon as MapPolygon
import com.google.android.gms.maps.model.PolygonOptions
import com.google.android.gms.maps.model.Polyline as MapPolyline
import com.google.android.gms.maps.model.PolylineOptions
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PolylineAndPolygonTheme {
                TrailAndParkScreen()
            }
        }
    }
}

@Composable
fun TrailAndParkScreen() {
    var trailColor by remember { mutableStateOf(trailColors.first()) }
    var trailWidth by remember { mutableStateOf(8f) }
    var parkColor by remember { mutableStateOf(parkColors.first()) }
    var parkStrokeWidth by remember { mutableStateOf(5f) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    val trailPoints = remember { trailRoute }
    val parkBoundary = remember { parkOutline }
    val mapView = rememberMapViewWithLifecycle()
    var googleMap by remember { mutableStateOf<GoogleMap?>(null) }
    var trailPolyline by remember { mutableStateOf<MapPolyline?>(null) }
    var parkPolygon by remember { mutableStateOf<MapPolygon?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { mapView }
            ) { view ->
                if (googleMap == null) {
                    view.getMapAsync { map ->
                        googleMap = map.apply {
                            uiSettings.isZoomControlsEnabled = true
                            uiSettings.isCompassEnabled = true
                            mapType = GoogleMap.MAP_TYPE_TERRAIN
                            moveCamera(CameraUpdateFactory.newLatLngZoom(trailPoints[1], 14f))
                            setOnPolylineClickListener {
                                infoMessage = "Ridge Loop Trail • 4.2 km total"
                            }
                            setOnPolygonClickListener {
                                infoMessage = "Boulder Grove Park • shaded rest area"
                            }
                        }
                        trailPolyline = map.addPolyline(
                            PolylineOptions()
                                .addAll(trailPoints)
                                .color(trailColor.toArgb())
                                .width(trailWidth)
                                .clickable(true)
                        )
                        parkPolygon = map.addPolygon(
                            PolygonOptions()
                                .addAll(parkBoundary)
                                .fillColor(parkColor.copy(alpha = 0.25f).toArgb())
                                .strokeColor(parkColor.toArgb())
                                .strokeWidth(parkStrokeWidth)
                                .clickable(true)
                        )
                    }
                }
            }
        }

        infoMessage?.let {
            Text(
                text = it,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        Divider()

        StyleSection(
            title = "Trail style",
            colorOptions = trailColors,
            selectedColor = trailColor,
            onColorSelected = { trailColor = it },
            width = trailWidth,
            widthRange = 4f..18f,
            onWidthChange = { trailWidth = it }
        )

        StyleSection(
            title = "Park style",
            colorOptions = parkColors,
            selectedColor = parkColor,
            onColorSelected = { parkColor = it },
            width = parkStrokeWidth,
            widthRange = 2f..12f,
            onWidthChange = { parkStrokeWidth = it }
        )
    }

    LaunchedEffect(trailColor, trailWidth, trailPolyline) {
        trailPolyline?.color = trailColor.toArgb()
        trailPolyline?.width = trailWidth
    }

    LaunchedEffect(parkColor, parkStrokeWidth, parkPolygon) {
        parkPolygon?.fillColor = parkColor.copy(alpha = 0.25f).toArgb()
        parkPolygon?.strokeColor = parkColor.toArgb()
        parkPolygon?.strokeWidth = parkStrokeWidth
    }
}

@Composable
private fun StyleSection(
    title: String,
    colorOptions: List<Color>,
    selectedColor: Color,
    onColorSelected: (Color) -> Unit,
    width: Float,
    widthRange: ClosedFloatingPointRange<Float>,
    onWidthChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            colorOptions.forEach { option ->
                ColorChoice(
                    color = option,
                    selected = option == selectedColor,
                    onSelect = { onColorSelected(option) }
                )
            }
        }
        Slider(
            value = width,
            onValueChange = onWidthChange,
            valueRange = widthRange
        )
        Text(
            text = "Width ${width.toInt()} px",
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ColorChoice(
    color: Color,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.onBackground else Color.DarkGray,
                shape = CircleShape
            )
            .clickable(onClick = onSelect)
    )
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF)
@Composable
fun MapPreview() {
    PolylineAndPolygonTheme {
        TrailAndParkScreen()
    }
}

@Composable
private fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember { MapView(context) }

    DisposableEffect(lifecycle, mapView) {
        val observer = object : DefaultLifecycleObserver {
            override fun onCreate(owner: LifecycleOwner) {
                mapView.onCreate(null)
            }

            override fun onStart(owner: LifecycleOwner) {
                mapView.onStart()
            }

            override fun onResume(owner: LifecycleOwner) {
                mapView.onResume()
            }

            override fun onPause(owner: LifecycleOwner) {
                mapView.onPause()
            }

            override fun onStop(owner: LifecycleOwner) {
                mapView.onStop()
            }

            override fun onDestroy(owner: LifecycleOwner) {
                mapView.onDestroy()
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
        }
    }

    return mapView
}

private val trailColors = listOf(
    Color(0xFFE65100),
    Color(0xFF2E7D32),
    Color(0xFF1565C0)
)

private val parkColors = listOf(
    Color(0xFF00897B),
    Color(0xFF6A1B9A),
    Color(0xFFEF6C00)
)

private val trailRoute = listOf(
    LatLng(37.8026, -122.4783),
    LatLng(37.8048, -122.4822),
    LatLng(37.8074, -122.4857),
    LatLng(37.8102, -122.4841),
    LatLng(37.8121, -122.4805),
    LatLng(37.8095, -122.4768)
)

private val parkOutline = listOf(
    LatLng(37.8076, -122.4749),
    LatLng(37.8115, -122.4765),
    LatLng(37.8130, -122.4724),
    LatLng(37.8094, -122.4705)
)
