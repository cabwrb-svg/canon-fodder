package com.example.bluetoothcontroltest

import android.Manifest
import android.graphics.drawable.shapes.OvalShape
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Battery0Bar
import androidx.compose.material.icons.filled.Battery1Bar
import androidx.compose.material.icons.filled.Battery3Bar
import androidx.compose.material.icons.filled.Battery5Bar
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Grain
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.SignalCellular0Bar
import androidx.compose.material.icons.filled.SignalCellular4Bar
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetoothcontroltest.ui.theme.BluetoothControlTestTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BluetoothControlTestTheme {
                SettingsScreen()
            }
        }
    }
}

enum class WeatherCondition(val label: String, val icon: ImageVector) {
    SUNNY("Sunny", Icons.Default.WbSunny),
    CLOUDY("Cloudy", Icons.Default.Cloud),
    RAINY("Rainy", Icons.Default.Grain),
    STORMY("Stormy", Icons.Default.Thunderstorm),
    SNOWY("Snowy", Icons.Default.AcUnit)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    temperature: Int = 72,
    windSpeed: Float = 12.5f,
    windDirectionDegrees: Float = 45f, // 0° = N, 45° = NE, 90° = E, 180° = S, 270° = W
    weatherCondition: WeatherCondition = WeatherCondition.SUNNY
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val bleManager = remember(context, isPreview) {
        if (!isPreview) BleManager(context) else null
    }

    val permissionsToRequest = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_SCAN,
            Manifest.permission.BLUETOOTH_CONNECT
        )
    } else {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            bleManager?.pairTurret()
        }
    }

    var expanded by remember { mutableStateOf(false) }

    val formattedTemperature = remember(temperature) { "${temperature}°F" }
    val formattedWindSpeed = remember(windSpeed) { "%.1f mph".format(windSpeed) }

    // Helper to format degree heading into cardinal text
    val cardinalDirection = remember(windDirectionDegrees) {
        val directions = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = ((windDirectionDegrees % 360 + 360) % 360 / 45f + 0.5f).toInt() % 8
        directions[index]
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(width = 3.dp, color = Color.DarkGray),
                title = {
                    Text(
                        text = "Settings",
                        fontSize = 40.sp
                    )
                },
                navigationIcon = {
                    Box {
                        IconButton(onClick = { expanded = true }) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Open dropdown menu"
                            )
                        }
                        DropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Option 1") },
                                onClick = { expanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Option 2") },
                                onClick = { expanded = false }
                            )
                        }
                    }
                },
                actions = {
                    // Weather Condition Status (Sunny, Rainy, Cloudy, etc.)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = weatherCondition.icon,
                            contentDescription = weatherCondition.label
                        )
                        Text(text = weatherCondition.label, fontSize = 16.sp)
                    }

                    // Temperature
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Thermostat,
                            contentDescription = "Temperature"
                        )
                        Text(text = formattedTemperature, fontSize = 16.sp)
                    }

                    // Wind Speed
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Air,
                            contentDescription = "Wind Speed"
                        )
                        Text(text = formattedWindSpeed, fontSize = 16.sp)
                    }

                    // Functional Wind Direction Compass
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Navigation,
                            contentDescription = "Wind Direction",
                            modifier = Modifier.rotate(windDirectionDegrees)
                        )
                        Text(text = cardinalDirection, fontSize = 16.sp)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            ConnectivitySection(
                connectionStatus = bleManager?.connectionStatus ?: ConnectionStatus.CONNECTED,
                deviceName = bleManager?.deviceName ?: "Turret-01",
                macAddress = bleManager?.macAddress ?: "AA:BB:CC:DD:EE:FF",
                batteryLevel = bleManager?.batteryLevel ?: 85,
                rssi = bleManager?.rssi ?: -65,
                isBoardLedFlashing = bleManager?.isBoardLedFlashingState ?: false,
                isD11LedFlashing = bleManager?.isD11LedFlashingState ?: false,
                isD12LedFlashing = bleManager?.isD12LedFlashingState ?: false,
                onConnectBluetoothClick = {
                    if (bleManager != null) {
                        permissionLauncher.launch(permissionsToRequest)
                    }
                },
                onForgetBluetoothClick = {
                    bleManager?.forgetTurret()
                },
                flashBoardLED = { enabled ->
                    bleManager?.toggleBoardLed(enabled)
                },
                flashD11LED = { enabled ->
                    bleManager?.toggleD11Led(enabled)
                },
                flashD12LED = { enabled ->
                    bleManager?.toggleD12Led(enabled)
                }
                /*
                , onServoMoveLeft = {
                    bleManager?.setServoDirection(ServoDirection.LEFT)
                },
                onServoMoveRight = {
                    bleManager?.setServoDirection(ServoDirection.RIGHT)
                },
                onServoStop = {
                    bleManager?.setServoDirection(ServoDirection.STOP)
                }
                */
            )
        }
    }
}

enum class ConnectionStatus(val label: String) {
    CONNECTED("Connected"),
    DISCONNECTED("Disconnected"),
    CONNECTING("Connecting...")
}

@Composable
fun ConnectivitySection(
    modifier: Modifier = Modifier,
    onConnectBluetoothClick: () -> Unit = {},
    onForgetBluetoothClick: () -> Unit = {},
    connectionStatus: ConnectionStatus = ConnectionStatus.CONNECTED,
    deviceName: String = "Turret-01",
    macAddress: String = "AA:BB:CC:DD:EE:FF",
    batteryLevel: Int = 85, // 0 to 100%
    rssi: Int = -65, // dBm signal strength
    isBoardLedFlashing: Boolean = false,
    isD11LedFlashing: Boolean = false,
    isD12LedFlashing: Boolean = false,
    flashBoardLED: (Boolean) -> Unit = {},
    flashD11LED: (Boolean) -> Unit = {},
    flashD12LED: (Boolean) -> Unit = {},
    onServoMoveLeft: () -> Unit = {},
    onServoMoveRight: () -> Unit = {},
    onServoStop: () -> Unit = {}
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Connectivity",
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp
        )
        Box(
            modifier = Modifier
                .border(width = 2.dp, color = Color.DarkGray)
                .background(color = Color.LightGray)
                .padding(20.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onConnectBluetoothClick,
                        enabled = (connectionStatus == ConnectionStatus.DISCONNECTED),
                        shape = CircleShape
                    ) {
                        Text(
                            text = if (connectionStatus == ConnectionStatus.CONNECTING) "Connecting..." else "Pair Turret"
                        )
                    }
                    Button(
                        onClick = onForgetBluetoothClick,
                        enabled = (connectionStatus == ConnectionStatus.CONNECTED || connectionStatus == ConnectionStatus.CONNECTING),
                        shape = CircleShape
                    ) {
                        Text(text = "Forget Turret")
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Connection Status: ",
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = when (connectionStatus) {
                                ConnectionStatus.CONNECTED -> Icons.Default.Check
                                ConnectionStatus.DISCONNECTED -> Icons.Default.Close
                                ConnectionStatus.CONNECTING -> Icons.Default.Warning
                            },
                            contentDescription = connectionStatus.label,
                            tint = when (connectionStatus) {
                                ConnectionStatus.CONNECTED -> Color(0xFF2E7D32)
                                ConnectionStatus.DISCONNECTED -> Color(0xFFC62828)
                                ConnectionStatus.CONNECTING -> Color(0xFFEF6C00)
                            }
                        )
                        Text(
                            text = connectionStatus.label,
                            fontWeight = FontWeight.Medium,
                            color = when (connectionStatus) {
                                ConnectionStatus.CONNECTED -> Color(0xFF2E7D32)
                                ConnectionStatus.DISCONNECTED -> Color(0xFFC62828)
                                ConnectionStatus.CONNECTING -> Color(0xFFEF6C00)
                            }
                        )
                    }
                }
                if (connectionStatus == ConnectionStatus.CONNECTED) {
                    Text(text = "Device Info: ", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Name: ", fontWeight = FontWeight.SemiBold)
                            Text(deviceName)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("BLE MAC Address: ", fontWeight = FontWeight.SemiBold)
                            Text(macAddress)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Battery Level: ", fontWeight = FontWeight.SemiBold)
                            BatteryIndicator(batteryLevel = batteryLevel)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Signal Strength: ", fontWeight = FontWeight.SemiBold)
                            SignalBars(rssi = rssi)
                            Text("($rssi dBm)", fontSize = 14.sp, color = Color.DarkGray)
                        }
                    }

                    // Board LED Button
                    Button(
                        onClick = {
                            flashBoardLED(!isBoardLedFlashing)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isBoardLedFlashing) Color(0xFFFFB300) else MaterialTheme.colorScheme.primary,
                            contentColor = if (isBoardLedFlashing) Color.Black else MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isBoardLedFlashing) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = "Board LED"
                            )
                            Text(if (isBoardLedFlashing) "Board LED: ON" else "Board LED: OFF")
                        }
                    }

                    // D11 LED Button
                    Button(
                        onClick = {
                            flashD11LED(!isD11LedFlashing)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isD11LedFlashing) Color(0xFFFFB300) else MaterialTheme.colorScheme.primary,
                            contentColor = if (isD11LedFlashing) Color.Black else MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isD11LedFlashing) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = "D11 LED"
                            )
                            Text(if (isD11LedFlashing) "D11 LED: ON" else "D11 LED: OFF")
                        }
                    }

                    // D12 LED Button
                    Button(
                        onClick = {
                            flashD12LED(!isD12LedFlashing)
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isD12LedFlashing) Color(0xFFFFB300) else MaterialTheme.colorScheme.primary,
                            contentColor = if (isD12LedFlashing) Color.Black else MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isD12LedFlashing) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                contentDescription = "D12 LED"
                            )
                            Text(if (isD12LedFlashing) "D12 LED: ON" else "D12 LED: OFF")
                        }
                    }

                    /*
                    // D2 Servo Controls (Momentary Press & Release)
                    Text(text = "Servo D2 Control: ", fontWeight = FontWeight.Bold, fontSize = 18.sp)

                    val leftInteractionSource = remember { MutableInteractionSource() }
                    val isLeftPressed by leftInteractionSource.collectIsPressedAsState()

                    val rightInteractionSource = remember { MutableInteractionSource() }
                    val isRightPressed by rightInteractionSource.collectIsPressedAsState()

                    LaunchedEffect(isLeftPressed) {
                        if (isLeftPressed) {
                            onServoMoveLeft()
                        } else if (!isRightPressed) {
                            onServoStop()
                        }
                    }

                    LaunchedEffect(isRightPressed) {
                        if (isRightPressed) {
                            onServoMoveRight()
                        } else if (!isLeftPressed) {
                            onServoStop()
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { /* Handled by InteractionSource */ },
                            enabled = !isRightPressed,
                            interactionSource = leftInteractionSource,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isLeftPressed) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
                                contentColor = if (isLeftPressed) Color.White else MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Rotate Left")
                                Text("Rotate Left")
                            }
                        }

                        Button(
                            onClick = { /* Handled by InteractionSource */ },
                            enabled = !isLeftPressed,
                            interactionSource = rightInteractionSource,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isRightPressed) Color(0xFF2E7D32) else MaterialTheme.colorScheme.primary,
                                contentColor = if (isRightPressed) Color.White else MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Rotate Right")
                                Icon(imageVector = Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Rotate Right")
                            }
                        }
                    }
                    */
                }
            }
        }
    }
}

@Composable
fun BatteryIndicator(
    batteryLevel: Int,
    modifier: Modifier = Modifier
) {
    val batteryIcon = when {
        batteryLevel >= 75 -> Icons.Default.BatteryFull
        batteryLevel >= 50 -> Icons.Default.Battery5Bar
        batteryLevel >= 25 -> Icons.Default.Battery3Bar
        batteryLevel > 0 -> Icons.Default.Battery1Bar
        else -> Icons.Default.Battery0Bar
    }
    val batteryColor = when {
        batteryLevel >= 50 -> Color(0xFF2E7D32) // Green
        batteryLevel >= 20 -> Color(0xFFEF6C00) // Orange
        else -> Color(0xFFC62828) // Red
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
    ) {
        Icon(
            imageVector = batteryIcon,
            contentDescription = "Battery level $batteryLevel%",
            tint = batteryColor
        )
        Text(
            text = "$batteryLevel%",
            fontWeight = FontWeight.Medium,
            color = batteryColor
        )
    }
}

@Composable
fun SignalBars(
    rssi: Int,
    modifier: Modifier = Modifier
) {
    val activeBars = when {
        rssi >= -60 -> 4
        rssi >= -75 -> 3
        rssi >= -90 -> 2
        rssi > -100 -> 1
        else -> 0
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = modifier
    ) {
        for (i in 1..4) {
            val barHeight = (6 + i * 4).dp
            val isFilled = i <= activeBars
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(barHeight)
                    .background(
                        color = if (isFilled) Color(0xFF2E7D32) else Color.Gray.copy(alpha = 0.4f),
                        shape = RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

@Preview(
    name = "Tablet Landscape",
    device = "spec:width=1280dp,height=800dp,orientation=landscape",
    showSystemUi = true,
    showBackground = true
)
@Composable
fun GreetingPreview() {
    BluetoothControlTestTheme {
        SettingsScreen()
    }
}