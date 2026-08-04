package com.example.cameraassistant

import android.Manifest
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.IconButton
import java.time.LocalDate
import com.google.android.gms.location.Priority
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.clickable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Map
import com.google.android.gms.tasks.CancellationTokenSource
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                MainAppScreen()
            }
        }
    }
}

sealed class BottomNavItem(val route: String, val icon: ImageVector, val label: String) {
    object Weather : BottomNavItem("weather", Icons.Default.WbSunny, "Időjárás")
    object Camera : BottomNavItem("camera", Icons.Default.CameraAlt, "Kamera")
    object Map : BottomNavItem("map", Icons.Default.Map, "Térkép")
    object AI : BottomNavItem("ai", Icons.Default.Star, "AI Labor")
}

@Composable
fun MainBackground(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A1C29), Color(0xFF321E30), Color(0xFF4A2832), Color(0xFF743A36))
                )
            )
    ) { content() }
}

@Composable
fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            // 1. LÉPÉS: A forma kivágása
            .clip(RoundedCornerShape(28.dp))
            // 2. LÉPÉS: Mélység adása (Árnyék helyett egy finom sötétítő réteg alulra)
            .background(Color.Black.copy(alpha = 0.2f))
            // 3. LÉPÉS: Maga az üveg (nagyon halvány opálos fehér réteg rárakva)
            .background(Color.White.copy(alpha = 0.08f))
            // 4. LÉPÉS: A csillogó perem (vonal)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.2f), Color.White.copy(alpha = 0.01f))
                ),
                shape = RoundedCornerShape(28.dp)
            )
    ) {
        Column(modifier = Modifier.padding(24.dp), content = content)
    }
}

@Composable
fun MainAppScreen() {
    val navController = rememberNavController()
    MainBackground {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = { AppBottomNavigation(navController = navController) }
        ) { innerPadding ->
            NavHost(navController = navController, startDestination = BottomNavItem.Weather.route, modifier = Modifier.padding(innerPadding)) {
                composable(BottomNavItem.Weather.route) { WeatherScreen() }
                composable(BottomNavItem.Camera.route) { CameraScreen() }
                composable(BottomNavItem.Map.route) { MapScreen() }
                composable(BottomNavItem.AI.route) { AIScreen() }
            }
        }
    }
}

@Composable
fun AppBottomNavigation(navController: NavHostController) {
    val items = listOf(BottomNavItem.Weather, BottomNavItem.Camera, BottomNavItem.Map, BottomNavItem.AI)
    NavigationBar(containerColor = Color.Black.copy(alpha = 0.3f), tonalElevation = 0.dp) {
        val navBackStackEntry by navController.currentBackStackEntryAsState()
        val currentRoute = navBackStackEntry?.destination?.route
        items.forEach { item ->
            val selected = currentRoute == item.route
            NavigationBarItem(
                icon = { Icon(item.icon, contentDescription = item.label, tint = if (selected) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.6f)) },
                label = { Text(item.label, color = if (selected) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.6f)) },
                selected = selected,
                colors = NavigationBarItemDefaults.colors(indicatorColor = Color.White.copy(alpha = 0.1f)),
                onClick = { navController.navigate(item.route) { popUpTo(navController.graph.findStartDestination().id) { saveState = true }; launchSingleTop = true; restoreState = true } }
            )
        }
    }
}

@Suppress("DEPRECATION")
@Composable
fun WeatherScreen(viewModel: WeatherViewModel = viewModel()) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val context = LocalContext.current
    var locationName by remember { mutableStateOf("Helyzet keresése...") }
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    var showLocationMenu by remember { mutableStateOf(false) }
    var showLocationPicker by remember { mutableStateOf(false) }
    var pickerTab by remember { mutableStateOf(0) }
    var searchText by remember { mutableStateOf("") }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
        val isGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true || permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (isGranted && ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {

            // Létrehozunk egy tokent, amit a getCurrentLocation kér
            val cancellationTokenSource = CancellationTokenSource()

            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.token)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        viewModel.getLiveWeather(location.latitude, location.longitude)
                        CoroutineScope(Dispatchers.IO).launch {
                            try {
                                val geocoder = Geocoder(context, Locale.getDefault())
                                val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                                if (!addresses.isNullOrEmpty()) {
                                    val address = addresses[0]
                                    val resolvedName = address.locality ?: address.subAdminArea ?: address.adminArea ?: "Ismeretlen régió"
                                    withContext(Dispatchers.Main) { locationName = resolvedName }
                                } else {
                                    // Ha a Google nem tudja lefordítani a helyet
                                    withContext(Dispatchers.Main) {
                                        locationName = "Hely: ${location.latitude.toString().take(5)}, ${location.longitude.toString().take(5)}"
                                    }
                                }
                            } catch (e: Exception) {
                                // Ha nincs internet a fordításhoz, vagy hiba van
                                withContext(Dispatchers.Main) {
                                    locationName = "Hiba: ${location.latitude.toString().take(5)}, ${location.longitude.toString().take(5)}"
                                }
                            }
                        }
                    } else {
                        locationName = "Nem található GPS jel!"
                    }
                }
                .addOnFailureListener {
                    locationName = "GPS hiba történt!"
                }
        } else {
            locationName = "Nincs GPS engedély"
        }
    }

    LaunchedEffect(Unit) {
        permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    // --- SÖTÉT ABLAK: LOKÁCIÓ VÁLASZTÓ (Keresés / Térkép) - Ez változatlan maradt ---
    if (showLocationPicker) {
        Dialog(
            onDismissRequest = { showLocationPicker = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFF121212))) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showLocationPicker = false }, modifier = Modifier.size(48.dp).background(Color.White.copy(alpha = 0.1f), CircleShape)) {
                            Icon(Icons.Default.Close, contentDescription = "Bezár", tint = Color.White)
                        }
                        Row(modifier = Modifier.background(Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp)).padding(4.dp)) {
                            Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (pickerTab == 0) Color.White.copy(alpha = 0.2f) else Color.Transparent).clickable { pickerTab = 0 }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text("Keresés", color = Color.White, fontWeight = if (pickerTab == 0) FontWeight.Bold else FontWeight.Normal)
                            }
                            Box(modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(if (pickerTab == 1) Color.White.copy(alpha = 0.2f) else Color.Transparent).clickable { pickerTab = 1 }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                                Text("Térkép", color = Color.White, fontWeight = if (pickerTab == 1) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                        IconButton(onClick = { showLocationPicker = false; locationName = "Kiválasztott hely (Demo)" }, modifier = Modifier.size(48.dp).background(Color(0xFF81C784).copy(alpha = 0.2f), CircleShape)) {
                            Icon(Icons.Default.Check, contentDescription = "Mentés", tint = Color(0xFF81C784))
                        }
                    }

                    if (pickerTab == 0) {
                        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Bottom) {
                            Text("Keresési eredmények helye...", color = Color.White.copy(alpha = 0.4f), modifier = Modifier.weight(1f).align(Alignment.CenterHorizontally))
                            OutlinedTextField(
                                value = searchText,
                                onValueChange = { searchText = it },
                                placeholder = { Text("Írj be egy várost...", color = Color.White.copy(alpha = 0.5f)) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color(0xFFFFB74D),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                )
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 16.dp).clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = 0.05f))) {
                            Text("Itt lesz a Google Térkép", color = Color.White.copy(alpha = 0.4f), modifier = Modifier.align(Alignment.TopCenter).padding(16.dp))
                            Icon(Icons.Default.Add, contentDescription = "Középpont", tint = Color(0xFFFFB74D), modifier = Modifier.align(Alignment.Center).size(36.dp))
                        }
                    }
                }
            }
        }
    }

    // --- ALAP KÉPERNYŐ (Mögöttes tartalom) ---
    Column(modifier = Modifier.fillMaxSize().padding(top = 24.dp)) {

        // --- PRÉMIUM LOKÁCIÓ BUBORÉK ÉS KÖZÉPRE IGAZÍTOTT EGYEDI MENÜ ---
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {

            // Hatalmas, hangsúlyos gomb (Buborék)
            Surface(
                color = Color.White.copy(alpha = 0.15f),
                shape = RoundedCornerShape(32.dp), // Még jobban lekerekítve
                modifier = Modifier.clickable { showLocationMenu = true }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    // Megnövelt belső térköz (padding) hogy nagyobb legyen a gomb
                    modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp)
                ) {
                    // Nagyobb ikon
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    // Nagyobb betűméret
                    Text(locationName, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }

            // --- SAJÁT KÉSZÍTÉSŰ POPUP MENÜ (A "gagyi kocka" helyett) ---
            if (showLocationMenu) {
                Popup(
                    alignment = Alignment.TopCenter, // Középre igazodik a gombhoz képest!
                    onDismissRequest = { showLocationMenu = false },
                    properties = PopupProperties(focusable = true)
                ) {
                    // Ezzel toljuk le a gomb alá (Margó)
                    Box(modifier = Modifier.padding(top = 75.dp)) {
                        Surface(
                            shape = RoundedCornerShape(24.dp), // Gyönyörűen lekerekített
                            color = Color(0xFF2C2C2C), // Szilárd, átlátszatlan sötét háttér
                            modifier = Modifier
                                .width(260.dp)
                                .shadow(16.dp, RoundedCornerShape(24.dp)) // Kis térbeli árnyék
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {

                                // 1. Menüpont: Jelenlegi helyzet
                                // 1. Menüpont: Jelenlegi helyzet
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            showLocationMenu = false // Menü bezárása
                                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                                                locationName = "Helyzet keresése..." // Töltés jelzése

                                                val cancellationTokenSource = CancellationTokenSource()
                                                fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancellationTokenSource.token)
                                                    .addOnSuccessListener { location ->
                                                        if (location != null) {
                                                            // Élő időjárás lekérése
                                                            viewModel.getLiveWeather(location.latitude, location.longitude)

                                                            // Városnév fordítása
                                                            CoroutineScope(Dispatchers.IO).launch {
                                                                try {
                                                                    val geocoder = Geocoder(context, Locale.getDefault())
                                                                    val addresses = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                                                                    if (!addresses.isNullOrEmpty()) {
                                                                        val address = addresses[0]
                                                                        val resolvedName = address.locality ?: address.subAdminArea ?: address.adminArea ?: "Ismeretlen régió"
                                                                        withContext(Dispatchers.Main) { locationName = resolvedName }
                                                                    } else {
                                                                        withContext(Dispatchers.Main) { locationName = "Hely: ${location.latitude.toString().take(5)}, ${location.longitude.toString().take(5)}" }
                                                                    }
                                                                } catch (e: Exception) {
                                                                    withContext(Dispatchers.Main) { locationName = "GPS: ${location.latitude.toString().take(5)}, ${location.longitude.toString().take(5)}" }
                                                                }
                                                            }
                                                        } else {
                                                            locationName = "Nem található GPS jel!"
                                                        }
                                                    }
                                                    .addOnFailureListener {
                                                        locationName = "GPS hiba történt!"
                                                    }
                                            } else {
                                                locationName = "Nincs GPS engedély"
                                            }
                                        }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.MyLocation, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text("Jelenlegi helyzet", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                                }

                                // 2. Menüpont: Lokáció választás
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            showLocationMenu = false
                                            showLocationPicker = true
                                        }
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Map, contentDescription = null, tint = Color(0xFFFFB74D))
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Text("Válassz lokációt", color = Color(0xFFFFB74D), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- IDŐJÁRÁS ÉS ALPENGLOW LAPOZÓ (Változatlan marad) ---
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
            when (page) {
                0 -> WeatherForecastPage(uiState = viewModel.weatherUiState, onRetry = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener { loc ->
                            if (loc != null) viewModel.getLiveWeather(loc.latitude, loc.longitude)
                        }
                    }
                })
                1 -> AlpenglowPage()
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

// IKONOK BEÁLLÍTÁSA EMOJIK HELYETT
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
            is WeatherUiState.Loading -> {
                GlassCard { Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color.White) } }
            }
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
                                // MODERN IKON KIRAJZOLÁSA
                                Icon(
                                    imageVector = getWeatherIconVector(forecast.iconType),
                                    contentDescription = null,
                                    tint = if (forecast.iconType == WeatherIconType.SUN || forecast.isSpecial) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(28.dp)
                                )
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

                            // MODERN IKON KIRAJZOLÁSA
                            Icon(
                                imageVector = getWeatherIconVector(forecast.iconType),
                                contentDescription = null,
                                tint = if (forecast.iconType == WeatherIconType.SUN) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(24.dp)
                            )

                            Spacer(modifier = Modifier.width(16.dp))
                            Text("${forecast.maxTemp}° / ${forecast.minTemp}°", color = Color.White, fontWeight = FontWeight.Medium)
                        }
                        if (index != uiState.dailyForecasts.size - 1) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.1f), thickness = 1.dp)
                        }
                    }
                }
            }
            is WeatherUiState.Error -> {
                GlassCard {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text(uiState.message, color = Color.Red, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = onRetry) { Text("Újra") }
                    }
                }
            }
        }
    }
}

// ---------------- AL-OLDALAK (EGYELŐRE STATIKUS VÁZLATOK) ----------------
@Composable
fun AlpenglowPage() {
    // --- ÁLLAPOT: Melyik napot nézzük? (-1 = Tegnap, 0 = Ma, 1 = Holnap, 2-3 = +2/+3 nap)
    var selectedDayOffset by remember { mutableStateOf(0) }

    // Dátum kiszámítása és formázása
    val currentDate = LocalDate.now().plusDays(selectedDayOffset.toLong())
    val dateText = when (selectedDayOffset) {
        -1 -> "Tegnap"
        0 -> "Ma"
        1 -> "Holnap"
        else -> {
            val months = listOf("január", "február", "március", "április", "május", "június", "július", "augusztus", "szeptember", "október", "november", "december")
            "${months[currentDate.monthValue - 1]} ${currentDate.dayOfMonth}."
        }
    }

    // --- DUMMY ADATOK A NAPI IDŐVONALHOZ ---
    val photoPhases = listOf(
        Triple("Éjszaka", "00:00 - 04:30", Color(0xFF9E9E9E)),
        Triple("Első fény", "04:30 - 05:00", Color(0xFFB39DDB)),
        Triple("Reggeli kék óra", "05:00 - 05:30", Color(0xFF4FC3F7)),
        Triple("Napkelte", "05:30", Color(0xFFFFB74D)),
        Triple("Reggeli aranyóra", "05:30 - 06:30", Color(0xFFFFD54F)),
        Triple("Nappal", "06:30 - 19:30", Color.White),
        Triple("Esti aranyóra", "19:30 - 20:30", Color(0xFFFFD54F)),
        Triple("Naplemente", "20:30", Color(0xFFFFB74D)),
        Triple("Esti kék óra", "20:30 - 21:00", Color(0xFF4FC3F7)),
        Triple("Utolsó fény", "21:00 - 21:30", Color(0xFFB39DDB)),
        Triple("Éjszaka", "21:30 - 00:00", Color(0xFF9E9E9E))
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // --- 1. DÁTUM VÁLASZTÓ (Szervező sáv) ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Bal gomb (Tegnap felé)
            val isLeftEnabled = selectedDayOffset > -1
            IconButton(
                onClick = { if (isLeftEnabled) selectedDayOffset-- },
                modifier = Modifier
                    .size(42.dp)
                    .background(Color.White.copy(alpha = if (isLeftEnabled) 0.15f else 0.05f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowLeft,
                    contentDescription = "Előző nap",
                    tint = if (isLeftEnabled) Color.White else Color.White.copy(alpha = 0.3f)
                )
            }

            // Középső szöveg
            Text(dateText, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)

            // Jobb gomb (Jövő felé, max +3 nap)
            val isRightEnabled = selectedDayOffset < 3
            IconButton(
                onClick = { if (isRightEnabled) selectedDayOffset++ },
                modifier = Modifier
                    .size(42.dp)
                    .background(Color.White.copy(alpha = if (isRightEnabled) 0.15f else 0.05f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowRight,
                    contentDescription = "Következő nap",
                    tint = if (isRightEnabled) Color.White else Color.White.copy(alpha = 0.3f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- 2. ELŐREJELZŐ KÁRTYA (Csak ha Ma vagy Jövőbeli nap van kiválasztva) ---
        if (selectedDayOffset >= 0) {
            // A kártyán belüli lapozó állapota (0 = Napkelte, 1 = Naplemente)
            val predictionPagerState = rememberPagerState(pageCount = { 2 })

            GlassCard {
                Column(modifier = Modifier.fillMaxWidth()) {

                    // Maga a lapozható tartalom
                    HorizontalPager(state = predictionPagerState) { page ->
                        val isSunrise = (page == 0)

                        // Dummy adatok attól függően, hogy melyik oldalon állunk
                        val targetPercentage = if (isSunrise) 85 else 42
                        val eventName = if (isSunrise) "Napkelte" else "Naplemente"
                        val eventTime = if (isSunrise) "05:30" else "20:30"
                        val timeRemaining = if (isSunrise) "Még 5 óra 27 perc" else "Még 20 óra 27 perc"

                        val (qualityText, qualityColor) = when (targetPercentage) {
                            in 0..30 -> "Nem extra" to Color(0xFF9E9E9E)
                            in 31..50 -> "Elmegy" to Color(0xFFFFF176)
                            in 51..75 -> "Jó" to Color(0xFFFFB74D)
                            else -> "Nagyon szép" to Color(0xFFFF8A65)
                        }

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "KÖVETKEZŐ: ${eventName.uppercase()}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.6f),
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(qualityText, fontSize = 32.sp, fontWeight = FontWeight.Bold, color = qualityColor)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("$targetPercentage%", fontSize = 18.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(bottom = 5.dp))
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            androidx.compose.material3.LinearProgressIndicator(
                                progress = targetPercentage / 100f,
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

                    // Pöttyök a kártya alján (Napkelte / Naplemente jelzők)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        repeat(2) { iteration ->
                            val color = if (predictionPagerState.currentPage == iteration) Color.White else Color.White.copy(alpha = 0.3f)
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 4.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .size(6.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        // --- 3. ALSÓ KÁRTYA: Napi fényviszonyok (Idővonal) ---
        GlassCard {
            Text("Napi Fényviszonyok", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(modifier = Modifier.height(16.dp))

            photoPhases.forEachIndexed { index, phase ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = phase.second,
                        color = Color.White.copy(alpha = 0.7f),
                        fontSize = 13.sp,
                        modifier = Modifier.width(90.dp)
                    )

                    Box(
                        modifier = Modifier
                            .padding(horizontal = 12.dp)
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(phase.third)
                    )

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

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
fun PiSensorPage() {
    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) { Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF81C784))); Spacer(modifier = Modifier.width(8.dp)); Text("Raspberry Pi - Élő adatok", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White) }
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.DeviceThermostat, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(32.dp)); Text("Hőmérséklet", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f)); Text("18.4 °C", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Color.White) }
                Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(Icons.Default.WaterDrop, contentDescription = null, tint = Color(0xFF4FC3F7), modifier = Modifier.size(32.dp)); Text("Páratartalom", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f)); Text("52 %", fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Color.White) }
            }
        }
    }
}

@Composable
fun CameraScreen() {
    // --- DUMMY ADATOK (Később a Bluetooth ViewModel-ből jönnek) ---
    val isConnected = true
    val cameraName = "Nikon D610"
    val batteryLevel = 85

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {

        // --- 1. FEJLÉC: Kamera ikon Glow effekttel ---
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        ) {
            if (isConnected) {
                // Glow effekt (Sugárzó zöld aura a kamera mögött)
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF81C784).copy(alpha = 0.4f), Color.Transparent)
                            ),
                            shape = CircleShape
                        )
                )
            }

            // Maga a kamera ikon
            Icon(
                imageVector = Icons.Default.CameraAlt,
                contentDescription = "Kamera",
                tint = Color.White,
                modifier = Modifier.size(54.dp)
            )
        }

        // --- 2. STÁTUSZ: Név, Bluetooth, Akku ---
        Text(
            text = if (isConnected) cameraName else "Nincs kamera csatlakoztatva",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (isConnected) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Bluetooth státusz
                Icon(Icons.Default.BluetoothConnected, contentDescription = null, tint = Color(0xFF4FC3F7), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Aktív", color = Color(0xFF4FC3F7), fontSize = 14.sp, fontWeight = FontWeight.Medium)

                Spacer(modifier = Modifier.width(20.dp))

                // Akkumulátor státusz
                Icon(Icons.Default.BatteryFull, contentDescription = null, tint = Color(0xFF81C784), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("$batteryLevel%", color = Color(0xFF81C784), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // --- 3. DASHBOARD MENÜ (Rács elrendezés) ---
        // 1. Sor
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MenuGlassCard(title = "Élőkép", icon = Icons.Default.Visibility, modifier = Modifier.weight(1f)) {
                // TODO: Navigálás az Élőképhez
            }
            MenuGlassCard(title = "Expozíció", icon = Icons.Default.Tune, modifier = Modifier.weight(1f)) {
                // TODO: Navigálás a Beállításokhoz
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. Sor
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MenuGlassCard(title = "Kamera Infó", icon = Icons.Default.Info, modifier = Modifier.weight(1f)) {
                // TODO: Navigálás az Infókhoz
            }
            MenuGlassCard(title = "Galéria", icon = Icons.Default.PhotoLibrary, modifier = Modifier.weight(1f)) {
                // TODO: Navigálás a Letöltésekhez
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. Sor
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MenuGlassCard(title = "Időzítő", icon = Icons.Default.Timer, modifier = Modifier.weight(1f)) {
                // TODO: Navigálás a Timelapse-hez
            }
            MenuGlassCard(title = "Fókusz", icon = Icons.Default.FilterCenterFocus, modifier = Modifier.weight(1f)) {
                // TODO: Navigálás a Fókuszvezérléshez
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

// --- ÚJ SEGÉDKOMPONENS: Négyzetes üvegkártya a menügomboknak ---
@Composable
fun MenuGlassCard(title: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            // Aránytartás: a kártya magassága igazodjon a szélességéhez (majdnem négyzet)
            .aspectRatio(1.1f)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black.copy(alpha = 0.2f))
            .background(Color.White.copy(alpha = 0.08f))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.2f), Color.White.copy(alpha = 0.01f))
                ),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = Color(0xFFFFB74D), // Narancsos arany ikonok
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                color = Color.White,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1 // Ne törjön több sorba
            )
        }
    }
}

@Composable
fun MapScreen() {
    Column(modifier = Modifier.fillMaxSize().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Térkép", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
fun AIScreen() {
    Column(modifier = Modifier.fillMaxSize().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("AI Fotólabor", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MainAppPreview() {
    MaterialTheme {
        MainAppScreen()
    }
}