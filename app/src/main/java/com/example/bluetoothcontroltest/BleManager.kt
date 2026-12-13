package com.example.bluetoothcontroltest

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.ParcelUuid
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.UUID

/*
enum class ServoDirection(val commandByte: Byte) {
    STOP(0),
    LEFT(1),
    RIGHT(2)
}
*/

@SuppressLint("MissingPermission")
class BleManager(private val context: Context) {
    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private var bluetoothGatt: BluetoothGatt? = null

    var connectionStatus by mutableStateOf(ConnectionStatus.DISCONNECTED)
    var deviceName by mutableStateOf("Turret-01")
    var macAddress by mutableStateOf("AA:BB:CC:DD:EE:FF")
    var batteryLevel by mutableIntStateOf(85)
    var rssi by mutableIntStateOf(-65)

    var isBoardLedFlashingState by mutableStateOf(false)
    var isD11LedFlashingState by mutableStateOf(false)
    var isD12LedFlashingState by mutableStateOf(false)

    private val mainHandler = Handler(Looper.getMainLooper())
    private var isScanning = false

    // Default Arduino ESP32 UUIDs
    val SERVICE_UUID: UUID = UUID.fromString("4fafc201-1fb5-459e-8fcc-c5c9c331914b")
    val LED_BOARD_CHAR_UUID: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26a8")
    val LED_D11_CHAR_UUID: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26a9")
    val LED_D12_CHAR_UUID: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26aa")
    val SERVO_D2_CHAR_UUID: UUID = UUID.fromString("beb5483e-36e1-4688-b7f5-ea07361b26ab")
    val BATTERY_SERVICE_UUID: UUID = UUID.fromString("0000180f-0000-1000-8000-00805f9b34fb")
    val BATTERY_CHAR_UUID: UUID = UUID.fromString("00002a19-0000-1000-8000-00805f9b34fb")

    fun pairTurret() {
        val scanner = bluetoothAdapter?.bluetoothLeScanner
        if (scanner == null) {
            connectionStatus = ConnectionStatus.DISCONNECTED
            return
        }

        if (isScanning) return

        connectionStatus = ConnectionStatus.CONNECTING
        isScanning = true

        mainHandler.postDelayed({
            if (isScanning) {
                scanner.stopScan(scanCallback)
                isScanning = false
                if (connectionStatus == ConnectionStatus.CONNECTING) {
                    connectionStatus = ConnectionStatus.DISCONNECTED
                }
            }
        }, 10000)

        val scanFilter = ScanFilter.Builder()
            .setServiceUuid(ParcelUuid(SERVICE_UUID))
            .build()

        val scanSettings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()

        try {
            scanner.startScan(listOf(scanFilter), scanSettings, scanCallback)
        } catch (e: Exception) {
            scanner.startScan(scanCallback)
        }
    }

    private val scanCallback = object : ScanCallback() {
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            val advertisedName = result.scanRecord?.deviceName
            val name = device.name ?: advertisedName ?: ""
            val serviceUuids = result.scanRecord?.serviceUuids ?: emptyList()

            val hasTargetService = serviceUuids.any { it.uuid == SERVICE_UUID }
            val hasTargetName = name.contains("Turret", ignoreCase = true) || name.contains("Arduino", ignoreCase = true)

            if (hasTargetService || hasTargetName) {
                bluetoothAdapter?.bluetoothLeScanner?.stopScan(this)
                isScanning = false

                mainHandler.post {
                    deviceName = if (name.isNotEmpty()) name else "Arduino Turret"
                    macAddress = device.address
                    rssi = result.rssi
                }

                connectToDevice(device)
            }
        }
    }

    private fun connectToDevice(device: BluetoothDevice) {
        bluetoothGatt = device.connectGatt(context, false, object : BluetoothGattCallback() {
            override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
                mainHandler.post {
                    if (newState == BluetoothProfile.STATE_CONNECTED) {
                        connectionStatus = ConnectionStatus.CONNECTED
                        gatt.discoverServices()
                        startRssiPolling()
                    } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                        connectionStatus = ConnectionStatus.DISCONNECTED
                        stopRssiPolling()
                    }
                }
            }

            override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    val batteryChar = gatt.getService(BATTERY_SERVICE_UUID)?.getCharacteristic(BATTERY_CHAR_UUID)
                    if (batteryChar != null) {
                        gatt.readCharacteristic(batteryChar)
                    }
                }
            }

            override fun onCharacteristicRead(
                gatt: BluetoothGatt,
                characteristic: android.bluetooth.BluetoothGattCharacteristic,
                status: Int
            ) {
                if (status == BluetoothGatt.GATT_SUCCESS && characteristic.uuid == BATTERY_CHAR_UUID) {
                    val value = characteristic.value
                    if (value != null && value.isNotEmpty()) {
                        mainHandler.post {
                            batteryLevel = value[0].toInt() and 0xFF
                        }
                    }
                }
            }

            override fun onReadRemoteRssi(gatt: BluetoothGatt, rssiValue: Int, status: Int) {
                if (status == BluetoothGatt.GATT_SUCCESS) {
                    mainHandler.post {
                        rssi = rssiValue
                    }
                }
            }
        })
    }

    private fun writeChar(charUuid: UUID, valueByte: Byte) {
        val gatt = bluetoothGatt ?: return
        val service = gatt.getService(SERVICE_UUID) ?: return
        val characteristic = service.getCharacteristic(charUuid) ?: return

        characteristic.value = byteArrayOf(valueByte)
        gatt.writeCharacteristic(characteristic)
    }

    fun toggleBoardLed(enable: Boolean) {
        writeChar(LED_BOARD_CHAR_UUID, if (enable) 1 else 0)
        isBoardLedFlashingState = enable
    }

    fun toggleD11Led(enable: Boolean) {
        writeChar(LED_D11_CHAR_UUID, if (enable) 1 else 0)
        isD11LedFlashingState = enable
    }

    fun toggleD12Led(enable: Boolean) {
        writeChar(LED_D12_CHAR_UUID, if (enable) 1 else 0)
        isD12LedFlashingState = enable
    }

    /*
    fun setServoDirection(direction: ServoDirection) {
        writeChar(SERVO_D2_CHAR_UUID, direction.commandByte)
    }
    */

    fun forgetTurret() {
        bluetoothGatt?.disconnect()
        bluetoothGatt?.close()
        bluetoothGatt = null
        stopRssiPolling()
        connectionStatus = ConnectionStatus.DISCONNECTED
        isBoardLedFlashingState = false
        isD11LedFlashingState = false
        isD12LedFlashingState = false
    }

    private val rssiRunnable = object : Runnable {
        override fun run() {
            if (connectionStatus == ConnectionStatus.CONNECTED) {
                bluetoothGatt?.readRemoteRssi()
                mainHandler.postDelayed(this, 2000)
            }
        }
    }

    private fun startRssiPolling() {
        mainHandler.post(rssiRunnable)
    }

    private fun stopRssiPolling() {
        mainHandler.removeCallbacks(rssiRunnable)
    }
}