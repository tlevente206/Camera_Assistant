package com.example.cameraassistant

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image

// === BLUETOOTH KOMMUNIKÁCIÓS FÜGGVÉNY ===
@SuppressLint("MissingPermission")
suspend fun sendBluetoothCommand(context: Context, command: String): String = withContext(Dispatchers.IO) {
    var socket: android.bluetooth.BluetoothSocket? = null
    try {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = bluetoothManager.adapter ?: return@withContext "ERROR: No Adapter"

        val piMacAddress = "88:A2:9E:79:FB:8E"
        val device = adapter.getRemoteDevice(piMacAddress)
        val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

        socket = device.createInsecureRfcommSocketToServiceRecord(uuid)
        socket.connect()

        val outputStream: OutputStream = socket.outputStream
        val inputStream: InputStream = socket.inputStream

        outputStream.write(command.toByteArray())
        outputStream.flush()

        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        var bytesRead: Int

        try {
            while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                output.write(buffer, 0, bytesRead)
            }
        } catch (e: Exception) {
        }

        return@withContext output.toString("UTF-8")

    } catch (e: Exception) {
        e.printStackTrace()
        return@withContext "ERROR: ${e.message}"
    } finally {
        try { socket?.close() } catch (e: Exception) {}
    }
}

@Composable
fun CameraScreen() {
    var activePage by remember { mutableStateOf("dashboard") }

    BackHandler(enabled = activePage != "dashboard") {
        activePage = "dashboard"
    }

    Crossfade(targetState = activePage, label = "CameraPages") { page ->
        when (page) {
            "dashboard" -> CameraDashboard(onNavigate = { activePage = it })
            "live_view" -> LiveViewPage(onBack = { activePage = "dashboard" })
            "exposure" -> ExposurePage(onBack = { activePage = "dashboard" })
            "info" -> CameraInfoPage(onBack = { activePage = "dashboard" })
            "gallery" -> GalleryPage(onBack = { activePage = "dashboard" })
        }
    }
}

@Composable
fun CameraDashboard(onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var isConnected by remember { mutableStateOf(false) }
    var isFetching by remember { mutableStateOf(false) }
    var cameraName by remember { mutableStateOf("Kamera keresése...") }
    var batteryLevel by remember { mutableStateOf("--") }

    var showTimerDialog by remember { mutableStateOf(false) }
    var timerSeconds by remember { mutableStateOf("5") }
    var isCountingDown by remember { mutableStateOf(false) }
    var remainingTime by remember { mutableStateOf(0) }

    val refreshCameraInfo = {
        if (!isFetching) {
            isFetching = true
            coroutineScope.launch {
                val response = sendBluetoothCommand(context, "GET_INFO")

                if (response.startsWith("ERROR")) {
                    isConnected = false
                    cameraName = "Nincs kapcsolat"
                    batteryLevel = "--"
                    Toast.makeText(context, "Nem sikerült kapcsolódni a kamerához.", Toast.LENGTH_SHORT).show()
                } else {
                    try {
                        val parts = response.split(";")
                        parts.forEach { part ->
                            val kv = part.split("=")
                            if (kv.size == 2) {
                                if (kv[0] == "NAME") cameraName = kv[1]
                                if (kv[0] == "BATTERY") batteryLevel = kv[1]
                            }
                        }
                        isConnected = true
                    } catch (e: Exception) {
                        isConnected = false
                        cameraName = "Ismeretlen hiba"
                    }
                }
                isFetching = false
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshCameraInfo()
    }


    if (showTimerDialog) {
        Dialog(onDismissRequest = {

            if (!isCountingDown) showTimerDialog = false
        }) {
            Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF2C2C2C), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {

                    if (isCountingDown) {
                        Text("Időzítő", color = Color.White.copy(alpha = 0.5f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(32.dp))
                        Text(
                            text = "$remainingTime",
                            color = Color(0xFFFFB74D),
                            fontSize = 80.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Készülj fel...", color = Color.White.copy(alpha = 0.7f), fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(48.dp))

                    } else {
                        Text("Időzítő Beállítása", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(24.dp))

                        ScrollablePicker(
                            label = "Másodperc",
                            items = listOf("2", "5", "10", "15", "30"),
                            selectedValue = timerSeconds
                        ) { timerSeconds = it }

                        Spacer(modifier = Modifier.height(32.dp))


                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable {
                                    isCountingDown = true
                                    remainingTime = timerSeconds.toInt()

                                    coroutineScope.launch {
                                        while (remainingTime > 0) {
                                            kotlinx.coroutines.delay(1000)
                                            remainingTime--
                                        }

                                        val response = sendBluetoothCommand(context, "CAPTURE")

                                        isCountingDown = false
                                        showTimerDialog = false
                                        val msg = if (response.contains("SUCCESS")) "Sikeres fotó!" else "Hiba az exponáláskor."
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(modifier = Modifier.size(70.dp).border(3.dp, Color.Black.copy(alpha = 0.8f), CircleShape))
                        }

                        Spacer(modifier = Modifier.height(24.dp))
                        TextButton(onClick = { showTimerDialog = false }) {
                            Text("Mégse", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 16.dp, bottom = 8.dp)
                .clickable(enabled = !isFetching && !isCountingDown) { refreshCameraInfo() }
                .alpha(if (isFetching) 0.5f else 1f)
        ) {
            if (isConnected) {
                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF81C784).copy(alpha = 0.4f), Color.Transparent)
                            ), shape = CircleShape
                        )
                )
            }
            Icon(
                Icons.Default.CameraAlt,
                contentDescription = "Kamera frissítése",
                tint = if (isConnected) Color.White else Color.Gray,
                modifier = Modifier.size(54.dp)
            )
        }

        Text(
            text = if (isFetching) "Lekérdezés..." else cameraName,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = if (isConnected) Color.White else Color.Gray
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            if (isConnected) {
                Icon(Icons.Default.BluetoothConnected, contentDescription = null, tint = Color(0xFF4FC3F7), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Aktív", color = Color(0xFF4FC3F7), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(modifier = Modifier.width(20.dp))
                Icon(Icons.Default.BatteryFull, contentDescription = null, tint = Color(0xFF81C784), modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("$batteryLevel%", color = Color(0xFF81C784), fontSize = 14.sp, fontWeight = FontWeight.Medium)
            } else {
                Icon(Icons.Default.BluetoothDisabled, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Inaktív", color = Color.Gray, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

// --- MENÜ GOMBOK ---
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            MenuGlassCard(title = "Fénykép készítése", icon = Icons.Default.Visibility, modifier = Modifier.weight(1f)) { onNavigate("live_view") }
            MenuGlassCard(title = "Expozíció", icon = Icons.Default.Tune, modifier = Modifier.weight(1f)) { onNavigate("exposure") }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            MenuGlassCard(title = "Kamera Infó", icon = Icons.Default.Info, modifier = Modifier.weight(1f)) { onNavigate("info") }
            MenuGlassCard(title = "Időzítő", icon = Icons.Default.Timer, modifier = Modifier.weight(1f)) { showTimerDialog = true }
        }
        Spacer(modifier = Modifier.height(16.dp))

    }
}

@Composable
fun MenuGlassCard(title: String, icon: ImageVector, modifier: Modifier = Modifier, aspectRatio: Float = 1.1f, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(24.dp))
            .background(Color.Black.copy(alpha = 0.2f))
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.2f), Color.White.copy(alpha = 0.01f))), RoundedCornerShape(24.dp))
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = icon, contentDescription = title, tint = Color(0xFFFFB74D), modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
fun LiveViewPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var currentShutter by remember { mutableStateOf("--") }
    var currentAperture by remember { mutableStateOf("--") }
    var currentIso by remember { mutableStateOf("--") }

    var showSettingsDialog by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            if (!isCapturing && !showSettingsDialog) {
                val response = sendBluetoothCommand(context, "GET_STATUS")
                if (!response.contains("ERROR") && response.contains("SHUTTER=")) {
                    val parts = response.split(";")
                    parts.forEach { part ->
                        val kv = part.split("=")
                        if (kv.size == 2) {
                            when (kv[0]) {
                                "SHUTTER" -> currentShutter = kv[1]
                                "APERTURE" -> currentAperture = kv[1]
                                "ISO" -> currentIso = kv[1]
                            }
                        }
                    }
                }
            }
            kotlinx.coroutines.delay(3000)
        }
    }

    if (showSettingsDialog) {
        var tempShutter by remember { mutableStateOf(currentShutter) }
        var tempAperture by remember { mutableStateOf(currentAperture) }
        var tempIso by remember { mutableStateOf(currentIso) }

        Dialog(onDismissRequest = { showSettingsDialog = false }) {
            Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF2C2C2C), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Text("Expozíció Beállítása", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
                    Spacer(modifier = Modifier.height(24.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        ScrollablePicker("Záridő", listOf("1/4000", "1/2000", "1/1000", "1/500", "1/250", "1/125", "1/60", "1/30", "1/15"), tempShutter) { tempShutter = it }
                        ScrollablePicker("Rekesz", listOf("f/1.4", "f/1.8", "f/2.8", "f/4", "f/5.6", "f/8", "f/11", "f/16"), tempAperture) { tempAperture = it }
                        ScrollablePicker("ISO", listOf("ISO 100", "ISO 200", "ISO 400", "ISO 800", "ISO 1600", "ISO 3200", "ISO 6400"), tempIso) { tempIso = it }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { showSettingsDialog = false }) { Text("Vissza", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp) }
                        Button(
                            onClick = {
                                showSettingsDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB74D))
                        ) { Text("Mentés", color = Color.Black, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Vissza", tint = Color.White) }
            Text("Fénykép készítése", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
        }

        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).aspectRatio(3f / 2f).clip(RoundedCornerShape(16.dp)).background(Color.Black.copy(alpha = 0.5f)).border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Visibility, contentDescription = null, tint = Color.White.copy(alpha = 0.3f), modifier = Modifier.size(48.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(if (isCapturing) "Fénykép készítése..." else "Várakozás a kamera jelére...", color = if (isCapturing) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.5f))
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color.Black.copy(alpha = 0.4f))
                    .clickable(enabled = !isCapturing) { showSettingsDialog = true }
                    .padding(horizontal = 32.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(32.dp)
            ) {
                Text(if (currentShutter == "--") "Auto" else currentShutter, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(if (currentAperture == "--") "Auto" else currentAperture, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(if (currentIso == "--") "Auto" else currentIso, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(24.dp))

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(if (isCapturing) Color.Gray else Color.White)
                    .clickable(enabled = !isCapturing) {
                        isCapturing = true
                        coroutineScope.launch {
                            val response = sendBluetoothCommand(context, "CAPTURE")
                            isCapturing = false
                            val msg = if (response.contains("SUCCESS")) "Sikeres fotó!" else "Hiba az exponáláskor."
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(70.dp).border(3.dp, Color.Black.copy(alpha = 0.8f), CircleShape))
            }
        }
    }
}

@Composable
fun ScrollablePicker(label: String, items: List<String>, selectedValue: String, onValueChange: (String) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label.uppercase(), color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(12.dp))
        LazyColumn(modifier = Modifier.height(140.dp).width(80.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            items(items) { item ->
                val isSelected = item == selectedValue
                Text(
                    text = item,
                    color = if (isSelected) Color(0xFFFFB74D) else Color.White.copy(alpha = 0.3f),
                    fontSize = if (isSelected) 22.sp else 16.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    modifier = Modifier.padding(vertical = 10.dp).clickable { onValueChange(item) }
                )
            }
        }
    }
}

@Composable
fun ExposurePage(onBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var cameraMode by remember { mutableStateOf("Lekérdezés...") }
    var isCapturing by remember { mutableStateOf(false) }
    var isSyncing by remember { mutableStateOf(false) }
    var isFetchingOptions by remember { mutableStateOf(false) }

    var shutter by remember { mutableStateOf("--") }
    var aperture by remember { mutableStateOf("--") }
    var iso by remember { mutableStateOf("--") }
    var ev by remember { mutableStateOf("--") }
    var whiteBalance by remember { mutableStateOf("--") }
    var format by remember { mutableStateOf("--") }
    var focusMode by remember { mutableStateOf("--") }
    var metering by remember { mutableStateOf("--") }
    var driveMode by remember { mutableStateOf("--") }
    var target by remember { mutableStateOf("--") }

    var activeSettingTitle by remember { mutableStateOf<String?>(null) }
    var activeSettingInternalKey by remember { mutableStateOf("") }

    var dynamicOptions by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var tempValueRaw by remember { mutableStateOf("") }


// --- JAVÍTOTT KONVERTER A ZÁRIDŐHÖZ (FOTÓS SZÓTÁR) ---
    val formatCameraValue = { key: String, rawValue: String ->
        var displayValue = rawValue
        if (key == "Záridő" || key == "SHUTTER") {

            // Fix szótár a gphoto2 furcsa kerekítéseihez és tudományos jelöléseihez
            val knownSpeeds = mapOf(
                "0.0002s" to "1/4000",
                "0.00025s" to "1/4000",
                "3.0E-4s" to "1/3200",
                "0.0003s" to "1/3200",
                "0.0004s" to "1/2500",
                "0.0005s" to "1/2000",
                "0.0006s" to "1/1600",
                "0.0008s" to "1/1250",
                "0.0010s" to "1/1000",
                "0.0012s" to "1/800",
                "0.0015s" to "1/640",
                "0.0020s" to "1/500",
                "0.0025s" to "1/400",
                "0.0031s" to "1/320",
                "0.0040s" to "1/250",
                "0.0050s" to "1/200",
                "0.0062s" to "1/160",
                "0.0080s" to "1/125",
                "0.0100s" to "1/100",
                "0.0125s" to "1/80",
                "0.0166s" to "1/60",
                "0.0200s" to "1/50",
                "0.0250s" to "1/40",
                "0.0333s" to "1/30",
                "0.0400s" to "1/25",
                "0.0500s" to "1/20",
                "0.0666s" to "1/15",
                "0.0769s" to "1/13",
                "0.1000s" to "1/10",
                "0.1250s" to "1/8",
                "0.1666s" to "1/6",
                "0.2000s" to "1/5",
                "0.2500s" to "1/4",
                "0.3333s" to "1/3",
                "0.4000s" to "1/2.5",
                "0.5000s" to "1/2",
                "0.6250s" to "1/1.6",
                "0.7692s" to "1/1.3"
            )

            if (knownSpeeds.containsKey(rawValue)) {
                // Ha ismerjük a fura gphoto2 értéket, azonnal a szép formát adjuk vissza
                displayValue = knownSpeeds[rawValue]!!
            } else if (rawValue.endsWith("s")) {
                // Ha nincs a listában, megpróbáljuk matekkal (sokkal megengedőbb kerekítéssel)
                val num = rawValue.removeSuffix("s").toDoubleOrNull()
                if (num != null) {
                    if (num > 0 && num < 1.0) {
                        val inv = 1.0 / num
                        val roundedInv = Math.round(inv).toInt()
                        // 15%-os tolerancia a gphoto2 matekja miatt
                        if (Math.abs(inv - roundedInv) < (inv * 0.15)) {
                            displayValue = "1/$roundedInv"
                        } else {
                            displayValue = "$num\""
                        }
                    } else {
                        val formatted = if (num % 1.0 == 0.0) num.toInt().toString() else num.toString()
                        displayValue = "$formatted\""
                    }
                }
            }
        }
        displayValue
    }

    val syncSettingsFromCamera = {
        isSyncing = true
        coroutineScope.launch {
            val response = sendBluetoothCommand(context, "GET_STATUS")
            if (!response.contains("ERROR") && response.contains("MODE=")) {
                val parts = response.split(";")
                parts.forEach { part ->
                    val keyValue = part.split("=")
                    if (keyValue.size == 2) {
                        when (keyValue[0]) {
                            "MODE" -> cameraMode = keyValue[1]
                            "SHUTTER" -> shutter = keyValue[1]
                            "APERTURE" -> aperture = keyValue[1]
                            "ISO" -> iso = keyValue[1]
                            "EV" -> ev = keyValue[1]
                            "WB" -> whiteBalance = keyValue[1]
                            "FORMAT" -> format = keyValue[1]
                            "FOCUS" -> focusMode = keyValue[1]
                            "METER" -> metering = keyValue[1]
                            "DRIVE" -> driveMode = keyValue[1]
                        }
                    }
                }
            } else {
                cameraMode = "Hiba"
                Toast.makeText(context, "Nem sikerült lekérni a beállításokat.", Toast.LENGTH_SHORT).show()
            }
            isSyncing = false
        }
    }

    LaunchedEffect(Unit) { syncSettingsFromCamera() }

    val isShutterEnabled = cameraMode.contains("M") || cameraMode.contains("S") || cameraMode.contains("Manual")
    val isApertureEnabled = cameraMode.contains("M") || cameraMode.contains("A") || cameraMode.contains("Manual")

    val configKeys = mapOf(
        "Záridő" to "shutterspeed",
        "Rekesz" to "f-number",
        "ISO" to "iso",
        "Expo. Komp." to "exposurecompensation",
        "Fehéregyensúly" to "whitebalance",
        "Formátum" to "imagequality",
        "Fókusz Mód" to "focusmode",
        "Fénymérés" to "exposuremetermode",
        "Hajtásmód" to "capturemode"
    )

    val openSettingDialog = { title: String, currentRawValue: String ->
        val configKey = configKeys[title]
        if (configKey != null) {
            coroutineScope.launch {
                isFetchingOptions = true
                val response = sendBluetoothCommand(context, "GET_CHOICES:$configKey")
                isFetchingOptions = false

                if (response.isNotBlank() && !response.contains("ERROR")) {
                    val rawList = response.split(",")
                    dynamicOptions = rawList.map { raw -> Pair(raw, formatCameraValue(title, raw)) }
                    tempValueRaw = currentRawValue
                    activeSettingTitle = title
                    activeSettingInternalKey = configKey
                } else {
                    Toast.makeText(context, "Nem sikerült lekérni a lehetőségeket.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    if (activeSettingTitle != null) {
        Dialog(onDismissRequest = { activeSettingTitle = null }) {
            Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFF2C2C2C), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = activeSettingTitle!!, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(24.dp))

                    val currentDisplayValue = formatCameraValue(activeSettingTitle!!, tempValueRaw)

                    ScrollablePicker(
                        label = activeSettingTitle!!,
                        items = dynamicOptions.map { it.second },
                        selectedValue = currentDisplayValue
                    ) { selectedDisplay ->
                        val match = dynamicOptions.firstOrNull { it.second == selectedDisplay }
                        if (match != null) {
                            tempValueRaw = match.first
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { activeSettingTitle = null }) {
                            Text("Mégse", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
                        }
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val result = sendBluetoothCommand(context, "SET_CONFIG:$activeSettingInternalKey:$tempValueRaw")
                                    if (result.contains("SUCCESS")) {
                                        Toast.makeText(context, "Sikeres mentés!", Toast.LENGTH_SHORT).show()
                                        syncSettingsFromCamera()
                                    } else {
                                        Toast.makeText(context, "Hiba a mentés során.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                activeSettingTitle = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB74D))
                        ) { Text("Mentés", color = Color.Black, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Vissza", tint = Color.White) }
                Text("Expozíció Beállítások", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { syncSettingsFromCamera() }, enabled = !isSyncing && !isCapturing && !isFetchingOptions) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Szinkronizálás", tint = if (isSyncing || isFetchingOptions) Color.Gray else Color(0xFFFFB74D))
                }
                Box(modifier = Modifier.background(Color(0xFFFFB74D).copy(alpha = 0.2f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text("Mód: $cameraMode", color = Color(0xFFFFB74D), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Column(modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {

            if (isFetchingOptions) {
                Text("Kamera opciók beolvasása...", color = Color(0xFFFFB74D), fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
            }

            Text("ALAPBEÁLLÍTÁSOK", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingTile(title = "Záridő", value = if (isShutterEnabled) formatCameraValue("Záridő", shutter) else "Auto", enabled = isShutterEnabled && !isFetchingOptions, modifier = Modifier.weight(1f)) { openSettingDialog("Záridő", shutter) }
                SettingTile(title = "Rekesz", value = if (isApertureEnabled) aperture else "Auto", enabled = isApertureEnabled && !isFetchingOptions, modifier = Modifier.weight(1f)) { openSettingDialog("Rekesz", aperture) }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingTile(title = "ISO", value = iso, enabled = !isFetchingOptions, modifier = Modifier.weight(1f)) { openSettingDialog("ISO", iso) }
                SettingTile(title = "Expo. Komp.", value = ev, enabled = !isFetchingOptions, modifier = Modifier.weight(1f)) { openSettingDialog("Expo. Komp.", ev) }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("MINŐSÉG ÉS SZÍN", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingTile(title = "Fehéregyensúly", value = whiteBalance, enabled = !isFetchingOptions, modifier = Modifier.weight(1f)) { openSettingDialog("Fehéregyensúly", whiteBalance) }
                SettingTile(title = "Formátum", value = format, enabled = !isFetchingOptions, modifier = Modifier.weight(1f)) { openSettingDialog("Formátum", format) }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("FÓKUSZ ÉS MÉRÉS", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingTile(title = "Fókusz Mód", value = focusMode, enabled = !isFetchingOptions, modifier = Modifier.weight(1f)) { openSettingDialog("Fókusz Mód", focusMode) }
                SettingTile(title = "Fénymérés", value = metering, enabled = !isFetchingOptions, modifier = Modifier.weight(1f)) { openSettingDialog("Fénymérés", metering) }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Text("RENDSZER ÉS MENTÉS", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SettingTile(title = "Hajtásmód", value = driveMode, enabled = !isFetchingOptions, modifier = Modifier.weight(1f)) { openSettingDialog("Hajtásmód", driveMode) }
                SettingTile(title = "Mentés helye", value = target, enabled = false, modifier = Modifier.weight(1f)) { }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        Box(modifier = Modifier.fillMaxWidth().background(Color(0xFF121212)).padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(CircleShape)
                    .background(if (isCapturing || isSyncing || isFetchingOptions) Color.Gray else Color.White)
                    .clickable(enabled = !isCapturing && !isSyncing && !isFetchingOptions) {
                        isCapturing = true
                        coroutineScope.launch {
                            val response = sendBluetoothCommand(context, "CAPTURE")
                            isCapturing = false
                            val msg = if (response.contains("SUCCESS")) "Sikeres fotó!" else "Hiba az exponáláskor."
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(70.dp).border(3.dp, Color.Black.copy(alpha = 0.8f), CircleShape))
            }
        }
    }
}



@Composable
fun SettingTile(title: String, value: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = if (enabled) 0.1f else 0.05f))
            .then(if (enabled) Modifier.clickable { onClick() } else Modifier)
            .padding(16.dp)
            .alpha(if (enabled) 1f else 0.4f)
    ) {
        Text(text = title, color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, color = Color(0xFFFFB74D), fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun CameraInfoPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Állapotok a valós adatoknak
    var isFetching by remember { mutableStateOf(true) }
    var model by remember { mutableStateOf("Adatok betöltése...") }
    var battery by remember { mutableStateOf("--") }
    var firmware by remember { mutableStateOf("--") }
    var serial by remember { mutableStateOf("--") }
    var lens by remember { mutableStateOf("--") }
    var shots by remember { mutableStateOf("--") }
    var usbPort by remember { mutableStateOf("--") }

    LaunchedEffect(Unit) {
        coroutineScope.launch {
            val response = sendBluetoothCommand(context, "GET_HARDWARE_INFO")
            if (!response.contains("ERROR") && response.contains("MODEL=")) {
                val parts = response.split(";")
                parts.forEach { part ->
                    val keyValue = part.split("=")
                    if (keyValue.size == 2) {
                        when (keyValue[0]) {
                            "MODEL" -> model = keyValue[1]
                            "BATTERY" -> battery = keyValue[1]
                            "FIRMWARE" -> firmware = keyValue[1]
                            "SERIAL" -> serial = keyValue[1]
                            "LENS" -> lens = keyValue[1]
                            "SHOTS" -> shots = keyValue[1]
                            "PORT" -> usbPort = keyValue[1]
                        }
                    }
                }
            } else {
                model = "Hiba a lekérdezéskor"
                Toast.makeText(context, "Nem sikerült lekérni az infókat.", Toast.LENGTH_SHORT).show()
            }
            isFetching = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Vissza", tint = Color.White) }
            Text("Kamera Információk", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Column(modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {

            Box(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Brush.linearGradient(listOf(Color(0xFF2C2C2C), Color(0xFF1A1A1A)))).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = null,
                        tint = if (isFetching) Color.Gray else Color(0xFFFFB74D),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(model, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("PTP Csatlakozás (gPhoto2)", color = Color.White.copy(alpha = 0.6f), fontSize = 14.sp)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            InfoCard(title = "TÁRHELY ÉS ÁLLAPOT") {
                InfoRow(icon = Icons.Default.BatteryFull, label = "Akkumulátor szint", value = if (battery == "--") "--" else "$battery%")
                InfoRow(icon = Icons.Default.PhotoLibrary, label = "Hátralévő képek (SD)", value = shots)
            }

            Spacer(modifier = Modifier.height(16.dp))

            InfoCard(title = "HARDVER") {
                InfoRow(icon = Icons.Default.Memory, label = "Firmware verzió", value = firmware)
                InfoRow(icon = Icons.Default.Numbers, label = "Szériaszám", value = serial)
                InfoRow(icon = Icons.Default.FilterCenterFocus, label = "Csatlakoztatott Objektív", value = lens)
            }

            Spacer(modifier = Modifier.height(16.dp))

            InfoCard(title = "KAPCSOLAT (RASPBERRY PI)") {
                InfoRow(icon = Icons.Default.BluetoothConnected, label = "Bluetooth státusz", value = "Aktív (RFCOMM)")
                InfoRow(icon = Icons.Default.Usb, label = "USB Port", value = usbPort)
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
fun InfoCard(title: String, content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = title, color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp, bottom = 8.dp))
        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.05f))) { content() }
    }
}

@Composable
fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = icon, contentDescription = null, tint = Color.White.copy(alpha = 0.4f), modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(text = label, color = Color.White.copy(alpha = 0.8f), fontSize = 15.sp)
        }
        Text(text = value, color = Color(0xFFFFB74D), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
    HorizontalDivider(color = Color.White.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 16.dp))
}

data class PhotoItem(
    val id: String,
    val filename: String,
    val format: String,
    var thumbnailBase64: String? = null,
    val isDownloaded: Boolean = false,
    val shutter: String = "--",
    val aperture: String = "--",
    val iso: String = "--"
)

@Composable
fun GalleryPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var photoList by remember { mutableStateOf<List<PhotoItem>>(emptyList()) }
    var isLoadingList by remember { mutableStateOf(true) }
    var selectedPhoto by remember { mutableStateOf<PhotoItem?>(null) }
    var listError by remember { mutableStateOf("") }

    BackHandler(enabled = selectedPhoto != null) { selectedPhoto = null }

    LaunchedEffect(Unit) {
        isLoadingList = true
        val response = sendBluetoothCommand(context, "GET_FILE_LIST")
        if (response.startsWith("FILE_LIST:")) {
            val content = response.removePrefix("FILE_LIST:")
            if (content == "EMPTY") {
                listError = "Az SD kártya üres."
            } else {
                val parsedList = content.split(",").mapNotNull { item ->
                    val parts = item.split(":")
                    if (parts.size == 2) {
                        val format = if (parts[1].uppercase().endsWith("NEF") || parts[1].uppercase().endsWith("RAW")) "RAW" else "JPEG"
                        PhotoItem(id = parts[0], filename = parts[1], format = format)
                    } else null
                }
                photoList = parsedList.reversed()
            }
        } else {
            listError = "Hiba a fájlok listázásakor."
        }
        isLoadingList = false
    }

    LaunchedEffect(photoList) {
        val nextToLoad = photoList.firstOrNull { it.thumbnailBase64 == null }

        if (nextToLoad != null) {
            kotlinx.coroutines.delay(300)

            val thumbResponse = sendBluetoothCommand(context, "GET_THUMBNAIL:${nextToLoad.id}")

            if (thumbResponse.startsWith("THUMB:")) {
                val parts = thumbResponse.split(":", limit = 3)
                if (parts.size == 3) {
                    val fetchedId = parts[1]
                    val fetchedBase64 = parts[2]

                    photoList = photoList.map {
                        if (it.id == fetchedId) it.copy(thumbnailBase64 = fetchedBase64) else it
                    }
                }
            } else {
                photoList = photoList.map {
                    if (it.id == nextToLoad.id) it.copy(thumbnailBase64 = "ERROR") else it
                }
            }
        }
    }

    if (selectedPhoto != null) {
        PhotoDetailPage(photo = selectedPhoto!!, onBack = { selectedPhoto = null })
    } else {
        Column(modifier = Modifier.fillMaxSize().padding(top = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Vissza", tint = Color.White) }
                Text("Kamera Galéria", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp).weight(1f))
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (isLoadingList) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFFFB74D))
                }
            } else if (listError.isNotEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(listError, color = Color.White.copy(alpha = 0.5f))
                }
            } else {
                LazyVerticalGrid(columns = GridCells.Fixed(3), contentPadding = PaddingValues(horizontal = 2.dp, vertical = 2.dp), modifier = Modifier.fillMaxSize()) {
                    items(photoList) { photo ->
                        // Dekódoljuk a képet a UI kirajzolása ELŐTT (így nem kell try-catch a Composable-re)
                        val decodedBitmap = remember(photo.thumbnailBase64) {
                            try {
                                if (photo.thumbnailBase64 != null && photo.thumbnailBase64 != "ERROR") {
                                    val imageBytes = android.util.Base64.decode(photo.thumbnailBase64, android.util.Base64.DEFAULT)
                                    android.graphics.BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                                } else null
                            } catch (e: Exception) {
                                null
                            }
                        }

                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.linearGradient(listOf(Color(0xFF2C2C2C), Color(0xFF1A1A1A))))
                                .clickable { selectedPhoto = photo },
                            contentAlignment = Alignment.Center
                        ) {
                            if (photo.thumbnailBase64 == null) {
                                CircularProgressIndicator(color = Color.White.copy(alpha = 0.3f), modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                            } else if (photo.thumbnailBase64 == "ERROR" || decodedBitmap == null) {
                                Icon(Icons.Default.BrokenImage, contentDescription = null, tint = Color.White.copy(alpha = 0.2f), modifier = Modifier.size(32.dp))
                            } else {
                                Image(
                                    bitmap = decodedBitmap.asImageBitmap(),
                                    contentDescription = photo.filename,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }

                            Box(modifier = Modifier.align(Alignment.TopStart).padding(4.dp).background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 2.dp)) {
                                Text(photo.format, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PhotoDetailPage(photo: PhotoItem, onBack: () -> Unit) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var isDownloading by remember { mutableStateOf(false) }
    var fullImageBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var isDownloadedLocal by remember { mutableStateOf(photo.isDownloaded) }

    Column(modifier = Modifier.fillMaxSize().padding(top = 16.dp).background(Color(0xFF121212))) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBackIosNew, contentDescription = "Vissza", tint = Color.White) }
            Text(photo.filename, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))

        Box(modifier = Modifier.fillMaxWidth().weight(1f).background(Color.Black), contentAlignment = Alignment.Center) {
            if (isDownloading) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color(0xFFFFB74D))
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Letöltés folyamatban...", color = Color.White)
                    Text("Kérlek várj, ez Bluetooth-on 20-40 mp is lehet!", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp)
                }
            } else if (fullImageBitmap != null) {
                Image(
                    bitmap = fullImageBitmap!!.asImageBitmap(),
                    contentDescription = photo.filename,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit // Kép méretarányos megjelenítése
                )
            } else {
                Icon(Icons.Default.Image, contentDescription = null, tint = Color.White.copy(alpha = 0.1f), modifier = Modifier.size(120.dp))
                Text("Nagy felbontású kép helye", color = Color.White.copy(alpha = 0.3f), modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
            }
        }

        Column(modifier = Modifier.fillMaxWidth().background(Color(0xFF1E1E1E)).padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                ExifItem("ZÁRIDŐ", photo.shutter)
                ExifItem("REKESZ", photo.aperture)
                ExifItem("ISO", photo.iso)
            }
            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (!isDownloading && fullImageBitmap == null) {
                        isDownloading = true
                        coroutineScope.launch {
                            val response = sendBluetoothCommand(context, "DOWNLOAD_FILE:${photo.id}:${photo.filename}")
                            if (response.startsWith("FILE:")) {
                                val parts = response.split(":", limit = 3)
                                if (parts.size == 3) {
                                    val base64Data = parts[2]
                                    try {
                                        val imageBytes = android.util.Base64.decode(base64Data, android.util.Base64.DEFAULT)
                                        fullImageBitmap = android.graphics.BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
                                        isDownloadedLocal = true
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Hiba a kép dekódolásakor. Talán RAW fájl?", Toast.LENGTH_LONG).show()
                                    }
                                }
                            } else {
                                Toast.makeText(context, "Hiba a letöltés során!", Toast.LENGTH_SHORT).show()
                            }
                            isDownloading = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = if (isDownloadedLocal) Color(0xFF388E3C) else Color(0xFFFFB74D))
            ) {
                Icon(imageVector = if (isDownloadedLocal) Icons.Default.DownloadDone else Icons.Default.CloudDownload, contentDescription = null, tint = if (isDownloadedLocal) Color.White else Color.Black)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = if (isDownloadedLocal) "Letöltve és megnyitva" else "Kép letöltése (Teljes méret)", color = if (isDownloadedLocal) Color.White else Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@Composable
fun ExifItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, color = Color.White.copy(alpha = 0.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}