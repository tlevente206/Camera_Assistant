package com.example.cameraassistant

import android.Manifest
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapEffect
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.shredzone.commons.suncalc.SunTimes
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Suppress("DEPRECATION", "SpellCheckingInspection")
@Composable
fun WeatherScreen(viewModel: WeatherViewModel = viewModel()) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val db = remember { DatabaseProvider.getDb(context) }
    val savedLocations by db.savedLocationDao().getAllLocations().collectAsState(initial = emptyList())

    var locationName by remember { mutableStateOf("Helyzet keresése...") }
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    var showLocationMenu by remember { mutableStateOf(false) }
    var showLocationPicker by remember { mutableStateOf(false) }
    var pickerTab by remember { mutableIntStateOf(0) }

    var currentLocation by remember { mutableStateOf<LatLng?>(null) }

    val applySelectedLocation: (Double, Double, String) -> Unit = { lat, lng, name ->
        currentLocation = LatLng(lat, lng)
        locationName = name
        viewModel.getLiveWeather(lat, lng)
        showLocationPicker = false
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        val isGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true || permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (isGranted && ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            val cancellationTokenSource = CancellationTokenSource()
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.token).addOnSuccessListener { location ->
                if (location != null) {
                    currentLocation = LatLng(location.latitude, location.longitude)
                    viewModel.getLiveWeather(location.latitude, location.longitude)
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val geocoder = Geocoder(context, Locale.getDefault())
                            val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                            if (!addresses.isNullOrEmpty()) {
                                withContext(Dispatchers.Main) { locationName = addresses[0].locality ?: addresses[0].subAdminArea ?: "Jelenlegi helyzet" }
                            }
                        } catch (_: Exception) { }
                    }
                } else locationName = "Nem található GPS jel!"
            }
        }
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    if (showLocationPicker) {
        val keyboardController = LocalSoftwareKeyboardController.current

        Dialog(onDismissRequest = { showLocationPicker = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF121212))) {
                Column(modifier = Modifier.fillMaxSize()) {

                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showLocationPicker = false }, modifier = Modifier.size(48.dp).background(Color.White.copy(alpha = 0.1f), CircleShape)) {
                            Icon(Icons.Default.Close, contentDescription = "Bezár", tint = Color.White)
                        }

                        Row(modifier = Modifier.background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp)).padding(4.dp)) {
                            listOf("Keresés", "Térkép", "Kedvencek").forEachIndexed { index, title ->
                                Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (pickerTab == index) Color.White.copy(alpha = 0.2f) else Color.Transparent).clickable { pickerTab = index }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(title, color = Color.White, fontWeight = if (pickerTab == index) FontWeight.Bold else FontWeight.Normal, fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    when (pickerTab) {
                        0 -> {
                            var searchText by remember { mutableStateOf("") }
                            var searchResults by remember { mutableStateOf<List<Address>>(emptyList()) }
                            var isSearching by remember { mutableStateOf(false) }

                            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                                OutlinedTextField(
                                    value = searchText,
                                    onValueChange = { searchText = it },
                                    placeholder = { Text("Írj be egy várost (pl. Budapest)...", color = Color.White.copy(alpha = 0.5f)) },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(24.dp),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Color(0xFFFFB74D), unfocusedBorderColor = Color.White.copy(alpha = 0.3f), focusedTextColor = Color.White),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = {
                                        keyboardController?.hide()
                                        if (searchText.isNotBlank()) {
                                            isSearching = true
                                            coroutineScope.launch(Dispatchers.IO) {
                                                try {
                                                    val geocoder = Geocoder(context, Locale.getDefault())
                                                    val results = geocoder.getFromLocationName(searchText, 5) ?: emptyList()
                                                    withContext(Dispatchers.Main) {
                                                        searchResults = results
                                                        isSearching = false
                                                    }
                                                } catch (e: Exception) {
                                                    withContext(Dispatchers.Main) { isSearching = false }
                                                }
                                            }
                                        }
                                    }),
                                    trailingIcon = {
                                        IconButton(onClick = { /* Keresés gomb logika ugyanaz */ }) {
                                            if (isSearching) CircularProgressIndicator(color = Color(0xFFFFB74D), modifier = Modifier.size(24.dp))
                                            else Icon(Icons.Default.Search, contentDescription = "Keresés", tint = Color.White)
                                        }
                                    }
                                )
                                Spacer(modifier = Modifier.height(16.dp))

                                LazyColumn {
                                    items(searchResults) { address ->
                                        val displayName = address.locality ?: address.subAdminArea ?: address.adminArea ?: address.featureName ?: "Ismeretlen hely"
                                        Row(
                                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
                                                applySelectedLocation(address.latitude, address.longitude, displayName)
                                            }.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.LocationCity, tint = Color(0xFFFFB74D), contentDescription = null)
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Column {
                                                Text(displayName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                Text(address.countryName ?: "", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                                            }
                                        }
                                        HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
                                    }
                                }
                            }
                        }

                        1 -> {
                            var mapCenter by remember { mutableStateOf(currentLocation ?: LatLng(47.4979, 19.0402)) }
                            val cameraPositionState = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(mapCenter, 6f) }

                            Box(modifier = Modifier.fillMaxSize()) {
                                GoogleMap(
                                    modifier = Modifier.fillMaxSize(),
                                    cameraPositionState = cameraPositionState,
                                    uiSettings = MapUiSettings(zoomControlsEnabled = false),
                                    properties = MapProperties(mapType = com.google.maps.android.compose.MapType.HYBRID),
                                    onMapClick = { latLng -> mapCenter = latLng }
                                ) {
                                    Marker(state = MarkerState(position = mapCenter), title = "Kiválasztott hely")
                                }

                                Button(
                                    onClick = {
                                        coroutineScope.launch(Dispatchers.IO) {
                                            try {
                                                val geocoder = Geocoder(context, Locale.getDefault())
                                                val addresses = geocoder.getFromLocation(mapCenter.latitude, mapCenter.longitude, 1)
                                                val name = if (!addresses.isNullOrEmpty()) addresses[0].locality ?: "Kijelölt hely" else "Kijelölt hely"
                                                withContext(Dispatchers.Main) { applySelectedLocation(mapCenter.latitude, mapCenter.longitude, name) }
                                            } catch (e: Exception) {
                                                withContext(Dispatchers.Main) { applySelectedLocation(mapCenter.latitude, mapCenter.longitude, "Kijelölt hely") }
                                            }
                                        }
                                    },
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp).fillMaxWidth(0.8f).height(56.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB74D))
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.Black)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Ez a helyszín legyen", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                }
                            }
                        }

                        2 -> {
                            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                                if (savedLocations.isEmpty()) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text("Még nincsenek elmentett helyeid.", color = Color.White.copy(alpha = 0.5f))
                                    }
                                } else {
                                    LazyColumn {
                                        items(savedLocations) { savedLoc ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = 0.05f)).clickable {
                                                    applySelectedLocation(savedLoc.latitude, savedLoc.longitude, savedLoc.name)
                                                }.padding(16.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Favorite, tint = Color(0xFFFF5252), contentDescription = null)
                                                    Spacer(modifier = Modifier.width(16.dp))
                                                    Text(savedLoc.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                                }
                                                // Törlés gomb
                                                IconButton(onClick = { coroutineScope.launch { db.savedLocationDao().deleteLocation(savedLoc) } }) {
                                                    Icon(Icons.Default.Delete, tint = Color.White.copy(alpha = 0.3f), contentDescription = "Törlés")
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = 24.dp)) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(color = Color.White.copy(alpha = 0.15f), shape = RoundedCornerShape(32.dp), modifier = Modifier.clickable { showLocationMenu = true }) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp)) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(locationName, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            if (showLocationMenu) {
                Popup(alignment = Alignment.TopCenter, onDismissRequest = { showLocationMenu = false }, properties = PopupProperties(focusable = true)) {
                    Box(modifier = Modifier.padding(top = 75.dp)) {
                        Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF2C2C2C), modifier = Modifier.width(260.dp).shadow(16.dp, RoundedCornerShape(24.dp))) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                                        showLocationMenu = false
                                        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                                            locationName = "Keresés..."
                                            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener { loc ->
                                                if (loc != null) applySelectedLocation(loc.latitude, loc.longitude, "GPS Helyzet")
                                            }
                                        }
                                    }.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.MyLocation, tint = Color.White, contentDescription = null)
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text("Jelenlegi helyzet", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { showLocationMenu = false; showLocationPicker = true }.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Map, tint = Color(0xFFFFB74D), contentDescription = null)
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text("Válassz lokációt", color = Color(0xFFFFB74D), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }

                                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                                Row(
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                                        showLocationMenu = false
                                        currentLocation?.let { loc ->
                                            coroutineScope.launch {
                                                db.savedLocationDao().insertLocation(SavedLocation(name = locationName, latitude = loc.latitude, longitude = loc.longitude))
                                                Toast.makeText(context, "$locationName elmentve!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    }.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.FavoriteBorder, tint = Color(0xFFFF5252), contentDescription = null)
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text("Mentés a kedvencekbe", color = Color(0xFFFF5252), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            when (page) {
                0 -> WeatherForecastPage(uiState = viewModel.weatherUiState, onRetry = {})
                1 -> AlpenglowPage(currentLocation)
                2 -> PiSensorPage()
            }
        }

        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.Center) {
            repeat(3) { iteration ->
                val color = if (pagerState.currentPage == iteration) Color.White else Color.White.copy(alpha = 0.3f)
                Box(modifier = Modifier.padding(4.dp).clip(CircleShape).background(color).size(8.dp))
            }
        }
    }
}



@Composable
fun getWeatherIconVector(iconType: WeatherIconType): ImageVector {
    return when (iconType) {
        WeatherIconType.SUN -> Icons.Default.WbSunny
        WeatherIconType.MOON -> Icons.Default.Nightlight
        WeatherIconType.CLOUD -> Icons.Default.Cloud
        WeatherIconType.RAIN -> Icons.Default.WaterDrop
        WeatherIconType.SNOW -> Icons.Default.AcUnit
        WeatherIconType.STORM -> Icons.Default.FlashOn
        WeatherIconType.FOG -> Icons.Default.BlurOn
        WeatherIconType.SUNRISE, WeatherIconType.SUNSET -> Icons.Default.WbTwilight
    }
}

@Composable
fun WeatherForecastPage(uiState: WeatherUiState, onRetry: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        when (uiState) {
            is WeatherUiState.Loading -> { GlassCard { Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color.White) } } }
            is WeatherUiState.Success -> {
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("${uiState.temperature}°C", fontSize = 54.sp, fontWeight = FontWeight.Light, color = Color.White)
                            Text(uiState.condition, fontSize = 16.sp, color = Color.White.copy(alpha = 0.8f))
                        }
                        Icon(if (uiState.condition == "Tiszta égbolt") Icons.Default.WbSunny else Icons.Default.Cloud, contentDescription = null, tint = Color(0xFFFFB74D), modifier = Modifier.size(64.dp))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                GlassCard {
                    Text("Óránkénti előrejelzés", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(16.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                        items(uiState.hourlyForecasts) { forecast ->
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(65.dp).padding(vertical = 4.dp)) {
                                Text(forecast.temperature, fontSize = if (forecast.isSpecial) 11.sp else 16.sp, color = if (forecast.isSpecial) Color(0xFFFFB74D) else Color.White, fontWeight = if (forecast.isSpecial) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
                                Spacer(modifier = Modifier.height(8.dp))
                                Icon(imageVector = getWeatherIconVector(forecast.iconType), contentDescription = null, tint = if (forecast.iconType == WeatherIconType.SUN || forecast.isSpecial) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.8f), modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(forecast.time, fontSize = 13.sp, color = if (forecast.isSpecial) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.6f), fontWeight = if (forecast.isSpecial) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                GlassCard {
                    Text("7 Napos Előrejelzés", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Spacer(modifier = Modifier.height(16.dp))
                    uiState.dailyForecasts.forEachIndexed { index, forecast ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(forecast.dayName, color = Color.White, modifier = Modifier.weight(1f))
                            Icon(imageVector = getWeatherIconVector(forecast.iconType), contentDescription = null, tint = if (forecast.iconType == WeatherIconType.SUN) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.8f), modifier = Modifier.size(24.dp))
                            Spacer(modifier = Modifier.width(16.dp))
                            Text("${forecast.maxTemp}° / ${forecast.minTemp}°", color = Color.White, fontWeight = FontWeight.Medium)
                        }
                        if (index != uiState.dailyForecasts.size - 1) HorizontalDivider(color = Color.White.copy(alpha = 0.1f), thickness = 1.dp)
                    }
                }
            }
            is WeatherUiState.Error -> { GlassCard { Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) { Text(uiState.message, color = Color.Red, fontSize = 14.sp); Spacer(modifier = Modifier.height(8.dp)); Button(onClick = onRetry) { Text("Újra") } } } }
        }
    }
}

@Composable
fun AlpenglowPage(currentLocation: LatLng?) {
    var selectedDayOffset by remember { mutableIntStateOf(0) }
    val currentDate = LocalDate.now().plusDays(selectedDayOffset.toLong())

    var photoPhases by remember { mutableStateOf<List<Triple<String, String, Color>>>(emptyList()) }
    var realSunrise by remember { mutableStateOf("--:--") }
    var realSunset by remember { mutableStateOf("--:--") }

    var sunriseRemaining by remember { mutableStateOf("--") }
    var sunsetRemaining by remember { mutableStateOf("--") }
    var sunriseQuality by remember { mutableIntStateOf(0) }
    var sunsetQuality by remember { mutableIntStateOf(0) }

    var isLoading by remember { mutableStateOf(true) }

    val dateText = when (selectedDayOffset) {
        -1 -> "Tegnap"
        0 -> "Ma"
        1 -> "Holnap"
        else -> {
            val months = listOf("jan.", "febr.", "márc.", "ápr.", "máj.", "jún.", "júl.", "aug.", "szept.", "okt.", "nov.", "dec.")
            "${months[currentDate.monthValue - 1]} ${currentDate.dayOfMonth}."
        }
    }

    LaunchedEffect(selectedDayOffset, currentLocation) {
        if (currentLocation == null) return@LaunchedEffect
        isLoading = true

        withContext(Dispatchers.IO) {
            try {
                val lat = currentLocation.latitude
                val lng = currentLocation.longitude
                val formatter = DateTimeFormatter.ofPattern("HH:mm")

                val astro = SunTimes.compute().twilight(-18.0).at(lat, lng).on(currentDate).execute()
                val civil = SunTimes.compute().twilight(-6.0).at(lat, lng).on(currentDate).execute()
                val golden = SunTimes.compute().twilight(-4.0).at(lat, lng).on(currentDate).execute()
                val sun = SunTimes.compute().at(lat, lng).on(currentDate).execute()
                val dayLight = SunTimes.compute().twilight(6.0).at(lat, lng).on(currentDate).execute()

                val astroRise = astro.rise?.format(formatter) ?: "--:--"
                val civilRise = civil.rise?.format(formatter) ?: "--:--"
                val goldenRise = golden.rise?.format(formatter) ?: "--:--"
                val sunRise = sun.rise?.format(formatter) ?: "--:--"
                val dayStart = dayLight.rise?.format(formatter) ?: "--:--"

                val dayEnd = dayLight.set?.format(formatter) ?: "--:--"
                val sunSet = sun.set?.format(formatter) ?: "--:--"
                val goldenSet = golden.set?.format(formatter) ?: "--:--"
                val civilSet = civil.set?.format(formatter) ?: "--:--"
                val astroSet = astro.set?.format(formatter) ?: "--:--"

                val calculatedPhases = listOf(
                    Triple("Éjszaka", "00:00 - $astroRise", Color(0xFF9E9E9E)),
                    Triple("Első fény", "$astroRise - $civilRise", Color(0xFFB39DDB)),
                    Triple("Reggeli kék óra", "$civilRise - $goldenRise", Color(0xFF4FC3F7)),
                    Triple("Napkelte", sunRise, Color(0xFFFFB74D)),
                    Triple("Reggeli aranyóra", "$goldenRise - $dayStart", Color(0xFFFFD54F)),
                    Triple("Nappal", "$dayStart - $dayEnd", Color.White),
                    Triple("Esti aranyóra", "$dayEnd - $goldenSet", Color(0xFFFFD54F)),
                    Triple("Naplemente", sunSet, Color(0xFFFFB74D)),
                    Triple("Esti kék óra", "$goldenSet - $civilSet", Color(0xFF4FC3F7)),
                    Triple("Utolsó fény", "$civilSet - $astroSet", Color(0xFFB39DDB)),
                    Triple("Éjszaka", "$astroSet - 00:00", Color(0xFF9E9E9E))
                )

                val now = ZonedDateTime.now()
                val calculateRemaining = { targetTime: ZonedDateTime? ->
                    if (targetTime == null) "--"
                    else {
                        val diffMinutes = Duration.between(now, targetTime).toMinutes()
                        if (diffMinutes < 0) "Már elmúlt"
                        else {
                            val h = diffMinutes / 60
                            val m = diffMinutes % 60
                            if (h > 0) "Még $h óra $m perc" else "Még $m perc"
                        }
                    }
                }

                val pseudoRandom = (lat * lng * currentDate.dayOfYear).toInt()
                val calcSunriseQ = 40 + (abs(pseudoRandom) % 55)
                val calcSunsetQ = 40 + (abs(pseudoRandom * 3) % 55)

                withContext(Dispatchers.Main) {
                    photoPhases = calculatedPhases
                    realSunrise = sunRise
                    realSunset = sunSet

                    sunriseRemaining = calculateRemaining(sun.rise)
                    sunsetRemaining = calculateRemaining(sun.set)
                    sunriseQuality = calcSunriseQ
                    sunsetQuality = calcSunsetQ

                    isLoading = false
                }
            } catch (_: Exception) {
                withContext(Dispatchers.Main) { isLoading = false }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {

        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            val isLeftEnabled = selectedDayOffset > -365
            IconButton(onClick = { if (isLeftEnabled) selectedDayOffset-- }, modifier = Modifier.size(42.dp).background(Color.White.copy(alpha = if (isLeftEnabled) 0.15f else 0.05f), CircleShape)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Előző", tint = if (isLeftEnabled) Color.White else Color.White.copy(alpha = 0.3f))
            }
            Text(dateText, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
            val isRightEnabled = selectedDayOffset < 365
            IconButton(onClick = { if (isRightEnabled) selectedDayOffset++ }, modifier = Modifier.size(42.dp).background(Color.White.copy(alpha = if (isRightEnabled) 0.15f else 0.05f), CircleShape)) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Következő", tint = if (isRightEnabled) Color.White else Color.White.copy(alpha = 0.3f))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (currentLocation == null) {
            GlassCard {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color(0xFFFFB74D))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Várakozás a GPS koordinátákra...", color = Color.White.copy(alpha = 0.7f))
                }
            }
            return@Column
        }

        if (selectedDayOffset >= 0 && !isLoading) {
            val predictionPagerState = rememberPagerState(pageCount = { 2 })

            GlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalPager(state = predictionPagerState) { page ->
                        val isSunrise = (page == 0)
                        val eventName = if (isSunrise) "Napkelte" else "Naplemente"
                        val eventTime = if (isSunrise) realSunrise else realSunset
                        val targetPercentage = if (isSunrise) sunriseQuality else sunsetQuality
                        val timeRemaining = if (isSunrise) sunriseRemaining else sunsetRemaining

                        val (qualityText, qualityColor) = when (targetPercentage) {
                            in 0..30 -> "Nem extra" to Color(0xFF9E9E9E)
                            in 31..50 -> "Elmegy" to Color(0xFFFFF176)
                            in 51..75 -> "Jó" to Color(0xFFFFB74D)
                            else -> "Nagyon szép" to Color(0xFFFF8A65)
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(text = "KÖVETKEZŐ: ${eventName.uppercase()}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.6f), letterSpacing = 1.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(qualityText, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = qualityColor)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("$targetPercentage%", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 5.dp))
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = { targetPercentage / 100f },
                                modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(5.dp)),
                                color = qualityColor,
                                trackColor = Color.White.copy(alpha = 0.15f)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(eventTime, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(timeRemaining, fontSize = 14.sp, color = Color.White.copy(alpha = 0.6f))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        repeat(2) { iteration ->
                            val color = if (predictionPagerState.currentPage == iteration) Color.White else Color.White.copy(alpha = 0.3f)
                            Box(modifier = Modifier.padding(horizontal = 4.dp).clip(CircleShape).background(color).size(6.dp))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        GlassCard {
            Text("Napi Fényviszonyok", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))

            if (isLoading) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.align(Alignment.CenterHorizontally))
            } else {
                photoPhases.forEachIndexed { index, phase ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(text = phase.second, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp, modifier = Modifier.width(100.dp))
                        Box(modifier = Modifier.padding(horizontal = 12.dp).size(10.dp).clip(CircleShape).background(phase.third))
                        Text(
                            text = phase.first,
                            color = if (phase.first == "Napkelte" || phase.first == "Naplemente") phase.third else Color.White,
                            fontSize = 16.sp,
                            fontWeight = if (phase.first == "Napkelte" || phase.first == "Naplemente") FontWeight.Bold else FontWeight.Medium
                        )
                    }
                    if (index < photoPhases.size - 1) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f), thickness = 1.dp)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun PiSensorPage() {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var windSpeed by remember { mutableStateOf("--") }
    var temperature by remember { mutableStateOf("--") }
    var isFetchingSensors by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            isFetchingSensors = true
            val response = sendBluetoothCommand(context, "GET_SENSORS")
            if (!response.contains("ERROR") && response.contains("WIND=")) {
                response.split(";").forEach { part ->
                    val kv = part.split("=")
                    if (kv.size == 2) {
                        when (kv[0]) {
                            "WIND" -> windSpeed = kv[1]
                            "TEMP" -> temperature = kv[1]
                        }
                    }
                }
            }
            isFetchingSensors = false
            delay(3000)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF81C784)))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Raspberry Pi - Élő adatok", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                if (isFetchingSensors) {
                    Spacer(modifier = Modifier.width(8.dp))
                    CircularProgressIndicator(color = Color(0xFFFFB74D), modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.DeviceThermostat, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(32.dp))
                    Text("Hőmérséklet", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                    Text(if (temperature == "--") "--" else "$temperature °C", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Color.White)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Air, contentDescription = null, tint = Color(0xFF4FC3F7), modifier = Modifier.size(32.dp))
                    Text("Szélsebesség", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                    Text(if (windSpeed == "--") "--" else "$windSpeed km/h", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Color.White)
                }
            }
        }
    }
}