package com.example.cameraassistant

import android.Manifest
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun MapScreen() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    var isSatelliteView by remember { mutableStateOf(false) }
    var showLegend by remember { mutableStateOf(true) }

    var searchQuery by remember { mutableStateOf("") }
    var searchMarker by remember { mutableStateOf<LatLng?>(null) }
    var searchMarkerTitle by remember { mutableStateOf("") }

    var searchResults by remember { mutableStateOf<List<Address>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    var currentLocation by remember { mutableStateOf<LatLng?>(null) }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(47.1625, 19.5033), 7f)
    }

    val mapProperties = MapProperties(
        mapType = if (isSatelliteView) MapType.HYBRID else MapType.TERRAIN,
        isBuildingEnabled = true,
        isMyLocationEnabled = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED // Jelenlegi helyzet dot engedélyezése
    )

    val mapUiSettings = MapUiSettings(
        zoomControlsEnabled = false,
        compassEnabled = false,
        myLocationButtonEnabled = false
    )


    LaunchedEffect(Unit) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener { location ->
                if (location != null) {
                    val userLocation = LatLng(location.latitude, location.longitude)
                    currentLocation = userLocation
                    coroutineScope.launch {
                        cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(userLocation, 12f), 1500)
                    }
                }
            }
        }
    }

    LaunchedEffect(searchQuery) {
        if (searchQuery.length > 2) {
            isSearching = true
            delay(600)

            withContext(Dispatchers.IO) {
                try {
                    val geocoder = Geocoder(context, Locale.getDefault())
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocationName(searchQuery, 5)

                    withContext(Dispatchers.Main) {
                        searchResults = addresses ?: emptyList()
                        isSearching = false
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        searchResults = emptyList()
                        isSearching = false
                    }
                }
            }
        } else {
            searchResults = emptyList()
        }
    }


    val onLocationSelected = { address: Address ->
        val location = LatLng(address.latitude, address.longitude)
        searchMarker = location
        searchMarkerTitle = address.getAddressLine(0) ?: searchQuery

        // UI takarítás
        searchQuery = address.featureName ?: address.locality ?: searchQuery
        searchResults = emptyList()
        keyboardController?.hide()

        coroutineScope.launch {
            cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(location, 14f), 1500)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {

        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = mapProperties,
            uiSettings = mapUiSettings
        ) {

            searchMarker?.let { location ->
                Marker(
                    state = MarkerState(position = location),
                    title = searchMarkerTitle,
                    snippet = "Kiválasztott hely"
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 48.dp, start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {

                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF1E1E1E).copy(alpha = 0.85f),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = {
                            if (searchResults.isNotEmpty()) {
                                onLocationSelected(searchResults[0])
                            }
                        }),
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        decorationBox = @Composable { innerTextField: @Composable () -> Unit ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Search, contentDescription = "Keresés", tint = Color.White.copy(alpha = 0.6f))
                                Spacer(modifier = Modifier.width(8.dp))

                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text("Keress hegyet, várost...", color = Color.White.copy(alpha = 0.5f), fontSize = 15.sp)
                                    }
                                    innerTextField()
                                }

                                if (searchQuery.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Törlés",
                                        tint = Color.White.copy(alpha = 0.4f),
                                        modifier = Modifier.clickable {
                                            searchQuery = ""
                                            searchResults = emptyList()
                                            searchMarker = null
                                        }
                                    )
                                }
                            }
                        }
                    )
                }


                AnimatedVisibility(visible = searchResults.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF1E1E1E).copy(alpha = 0.95f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                            .heightIn(max = 250.dp)
                    ) {
                        LazyColumn {
                            items(searchResults) { address ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onLocationSelected(address) }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.LocationCity, contentDescription = null, tint = Color(0xFFFFB74D))
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = address.featureName ?: "Ismeretlen hely",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp
                                        )
                                        Text(
                                            text = address.getAddressLine(0) ?: "",
                                            color = Color.White.copy(alpha = 0.6f),
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                shape = CircleShape,
                color = Color(0xFF1E1E1E).copy(alpha = 0.85f),
                modifier = Modifier.size(48.dp).clickable { isSatelliteView = !isSatelliteView }
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = "Rétegek",
                    tint = if (isSatelliteView) Color(0xFF81C784) else Color(0xFFFFB74D),
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFF1E1E1E).copy(alpha = 0.85f),
                modifier = Modifier.size(48.dp).clickable {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener { location ->
                            if (location != null) {
                                val userLocation = LatLng(location.latitude, location.longitude)
                                currentLocation = userLocation
                                coroutineScope.launch {
                                    cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(userLocation, 12f), 1500)
                                }
                            }
                        }
                    }
                }
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Helyzetem", tint = Color.White, modifier = Modifier.padding(12.dp))
            }

            Surface(
                shape = CircleShape,
                color = Color(0xFF1E1E1E).copy(alpha = 0.85f),
                modifier = Modifier.size(48.dp).clickable {
                    val currentPos = cameraPositionState.position
                    cameraPositionState.position = CameraPosition.Builder(currentPos)
                        .tilt(if (currentPos.tilt > 20f) 0f else 45f)
                        .build()
                }
            ) {
                Icon(Icons.Default.Terrain, contentDescription = "Domborzat", tint = Color.White, modifier = Modifier.padding(12.dp))
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 90.dp, start = 16.dp, end = 16.dp)
                .fillMaxWidth()
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                color = Color(0xFF1E1E1E).copy(alpha = 0.9f),
                modifier = Modifier
                    .wrapContentWidth()
                    .clickable { showLegend = !showLegend }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Icon(
                        imageVector = if (showLegend) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowUp,
                        contentDescription = null,
                        tint = Color(0xFFFFB74D)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Egyezményes Jelek (Túra)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }

            AnimatedVisibility(visible = showLegend) {
                Surface(
                    shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp, topEnd = 16.dp),
                    color = Color(0xFF1E1E1E).copy(alpha = 0.9f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TrailLegendItem("Sáv", "Főútvonal", Color(0xFF42A5F5), "➖")
                            TrailLegendItem("Kereszt", "Átkötő út", Color(0xFFEF5350), "✖️")
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            TrailLegendItem("Háromszög", "Hegycsúcs, Kilátó", Color(0xFFFFCA28), "▲")
                            TrailLegendItem("Kör", "Forrás, Víz", Color(0xFF66BB6A), "●")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrailLegendItem(symbol: String, meaning: String, color: Color, iconString: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.width(150.dp)) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(Color.White, RoundedCornerShape(4.dp))
                .border(1.dp, Color.Gray, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = iconString, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(text = symbol, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(text = meaning, color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
        }
    }
}