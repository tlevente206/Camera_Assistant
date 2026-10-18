package com.example.cameraassistant

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.BluetoothSearching
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.roundToInt

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val sharedPrefs = remember { context.getSharedPreferences("CameraAssistantPrefs", Context.MODE_PRIVATE) }
    val coroutineScope = rememberCoroutineScope()

    var isBluetoothConnected by remember { mutableStateOf(false) }
    var isConnecting by remember { mutableStateOf(false) }

    var notificationsEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("notifications", true)) }
    var sunsetWarningMinutes by remember { mutableFloatStateOf(sharedPrefs.getFloat("sunset_warning", 45f)) }
    var sunriseEnabled by remember { mutableStateOf(sharedPrefs.getBoolean("sunrise", false)) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            sendTestNotification(context, sunsetWarningMinutes.roundToInt())
        } else {
            Toast.makeText(context, "Az értesítésekhez engedély szükséges!", Toast.LENGTH_SHORT).show()
            notificationsEnabled = false
            sharedPrefs.edit().putBoolean("notifications", false).apply()
        }
    }

    val connectToBluetooth: () -> Unit = {
        isConnecting = true
        coroutineScope.launch {
            val success = testBluetoothConnection(context)
            isBluetoothConnected = success
            isConnecting = false
            if (!success) {
                Toast.makeText(context, "Nem sikerült csatlakozni a Pi-hoz.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val isGranted = permissions.entries.all { it.value }
        if (isGranted) {
            connectToBluetooth()
        } else {
            Toast.makeText(context, "A csatlakozáshoz Bluetooth engedély szükséges!", Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel("SUN_CHANNEL", "Fényviszony Értesítések", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Értesítések a közelgő naplementéről és napkeltéről"
            }
            val notificationManager: NotificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    val bgColor = Color(0xFF121212)
    val textColor = Color.White
    val subTextColor = Color.White.copy(alpha = 0.6f)
    val cardBgColor = Color.White.copy(alpha = 0.1f)
    val accentColor = Color(0xFFFFB74D)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .padding(top = 24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Beállítások", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = textColor)
        Spacer(modifier = Modifier.height(24.dp))

        SettingsCard(cardBgColor) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Bluetooth, contentDescription = null, tint = accentColor)
                Spacer(modifier = Modifier.width(12.dp))
                Text("Kamera és Szenzor (Raspberry Pi)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = textColor)
            }
            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Állapot", fontSize = 14.sp, color = subTextColor)
                    Text(
                        text = if (isConnecting) "Kapcsolat tesztelése..." else if (isBluetoothConnected) "Aktív kapcsolat" else "Nincs kapcsolat",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isBluetoothConnected) Color(0xFF81C784) else subTextColor
                    )
                }

                Button(
                    onClick = {
                        val hasBluetoothPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                        } else {
                            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH) == PackageManager.PERMISSION_GRANTED
                        }

                        if (hasBluetoothPermission) {
                            connectToBluetooth()
                        } else {
                            val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
                            } else {
                                arrayOf(Manifest.permission.BLUETOOTH, Manifest.permission.BLUETOOTH_ADMIN)
                            }
                            bluetoothPermissionLauncher.launch(permissionsToRequest)
                        }
                    },
                    enabled = !isBluetoothConnected && !isConnecting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isBluetoothConnected) Color.Transparent else Color(0xFF2C2C2C),
                        disabledContainerColor = if (isBluetoothConnected) Color.Transparent else Color(0xFF2C2C2C).copy(alpha = 0.5f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = if (isBluetoothConnected) Modifier.border(1.dp, Color(0xFF81C784), RoundedCornerShape(12.dp)) else Modifier
                ) {
                    Icon(
                        imageVector = if (isBluetoothConnected) Icons.Default.BluetoothConnected else Icons.Default.BluetoothSearching,
                        contentDescription = null,
                        tint = if (isBluetoothConnected) Color(0xFF81C784) else textColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isBluetoothConnected) "Csatlakoztatva" else "Csatlakozás",
                        color = if (isBluetoothConnected) Color(0xFF81C784) else textColor
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        SettingsCard(cardBgColor) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Notifications, contentDescription = null, tint = accentColor)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text("Fényviszony Értesítések", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = textColor)
                }
                Switch(
                    checked = notificationsEnabled,
                    onCheckedChange = { isChecked ->
                        notificationsEnabled = isChecked
                        sharedPrefs.edit().putBoolean("notifications", isChecked).apply()
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = bgColor, checkedTrackColor = accentColor, uncheckedThumbColor = subTextColor, uncheckedTrackColor = Color.Transparent)
                )
            }

            AnimatedVisibility(visible = notificationsEnabled) {
                Column(modifier = Modifier.padding(top = 16.dp)) {
                    HorizontalDivider(color = subTextColor.copy(alpha = 0.2f))
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WbTwilight, contentDescription = null, tint = subTextColor, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Naplemente figyelmeztetés", fontSize = 16.sp, color = textColor)
                    }
                    Text("Értesítés az aranyóra előtt: ${sunsetWarningMinutes.roundToInt()} perccel", fontSize = 14.sp, color = subTextColor, modifier = Modifier.padding(top = 4.dp))

                    Slider(
                        value = sunsetWarningMinutes,
                        onValueChange = { sunsetWarningMinutes = it },
                        valueRange = 15f..120f,
                        steps = 6,
                        colors = SliderDefaults.colors(thumbColor = accentColor, activeTrackColor = accentColor, inactiveTrackColor = subTextColor.copy(alpha = 0.3f))
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.WbSunny, contentDescription = null, tint = subTextColor, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Hajnali értesítések", fontSize = 16.sp, color = textColor)
                                Text("Napkelte / Hajnali kék óra", fontSize = 12.sp, color = subTextColor)
                            }
                        }
                        Switch(
                            checked = sunriseEnabled,
                            onCheckedChange = { sunriseEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = bgColor, checkedTrackColor = accentColor, uncheckedThumbColor = subTextColor, uncheckedTrackColor = Color.Transparent)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            sharedPrefs.edit()
                                .putFloat("sunset_warning", sunsetWarningMinutes)
                                .putBoolean("sunrise", sunriseEnabled)
                                .apply()

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                                    sendTestNotification(context, sunsetWarningMinutes.roundToInt())
                                } else {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                sendTestNotification(context, sunsetWarningMinutes.roundToInt())
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color.Black)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mentés és Tesztelés", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@SuppressLint("MissingPermission")
fun sendTestNotification(context: Context, minutes: Int) {
    val builder = NotificationCompat.Builder(context, "SUN_CHANNEL")
        .setSmallIcon(android.R.drawable.ic_menu_camera)
        .setContentTitle("🌄 Aranyóra közeledik!")
        .setContentText("A naplemente $minutes perc múlva kezdődik. Ideje előkészíteni a kamerát!")
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(true)

    try {
        NotificationManagerCompat.from(context).notify(1001, builder.build())
        Toast.makeText(context, "Beállítások elmentve! Teszt értesítés elküldve.", Toast.LENGTH_SHORT).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Hiba történt az értesítés küldésekor.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun SettingsCard(bgColor: Color, content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(24.dp)).background(bgColor).border(1.dp, Color.White.copy(alpha = 0.05f), RoundedCornerShape(24.dp)).padding(20.dp)) {
        Column { content() }
    }
}

@SuppressLint("MissingPermission")
suspend fun testBluetoothConnection(context: Context): Boolean = withContext(Dispatchers.IO) {
    try {
        val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
        val adapter = bluetoothManager.adapter ?: return@withContext false

        val piMacAddress = "88:A2:9E:79:FB:8E"
        val device = adapter.getRemoteDevice(piMacAddress)
        val uuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

        var socket = device.createRfcommSocketToServiceRecord(uuid)

        try {
            socket.connect()
        } catch (e: Exception) {
            Log.w("BluetoothTest", "Standard socket fail, próbálkozás Insecure sockettel...", e)
            socket = device.createInsecureRfcommSocketToServiceRecord(uuid)
            socket.connect()
        }

        socket.close()
        return@withContext true

    } catch (e: Exception) {
        Log.e("BluetoothTest", "Kritikus csatlakozási hiba: ${e.message}", e)
        return@withContext false
    }
}