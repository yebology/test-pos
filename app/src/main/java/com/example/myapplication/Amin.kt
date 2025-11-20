package com.example.myapplication

import android.bluetooth.BluetoothDevice
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import kotlinx.coroutines.launch

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun HomePage() {
    val vm: BluetoothViewModel = viewModel()
    val scope = rememberCoroutineScope()

    val permissions = rememberMultiplePermissionsState(
        listOf(
            android.Manifest.permission.BLUETOOTH_CONNECT,
            android.Manifest.permission.BLUETOOTH_SCAN,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        )
    )

    var printers by remember { mutableStateOf<List<BluetoothDevice>>(emptyList()) }
    var status by remember { mutableStateOf("Idle") }

    Column(Modifier.padding(16.dp)) {

        // 1️⃣ Jika permission belum granted → tampilkan tombol untuk minta
        if (!permissions.allPermissionsGranted) {
            Button(onClick = { permissions.launchMultiplePermissionRequest() }) {
                Text("Allow Bluetooth Permissions")
            }
            Spacer(Modifier.height(12.dp))
            Text("Bluetooth permissions required to scan printers.")
            return@Column
        }

        // 2️⃣ Button scan printer
        Button(onClick = {
            printers = vm.getPairedPrinters()
            status = "Found ${printers.size} device(s)"
        }) {
            Text("Scan Printers")
        }

        Spacer(Modifier.height(16.dp))

        // 3️⃣ List printer yang muncul
        printers.forEach { device ->
            Text(
                text = device.name ?: "Unknown",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        scope.launch {
                            status = "Connecting to ${device.name}..."
                            val ok = vm.connect(device)
                            status = if (ok) "Connected!" else "Failed to connect"
                        }
                    }
                    .padding(12.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        // 4️⃣ Tombol print
        Button(
            onClick = {
                scope.launch {
                    vm.printText("hahaha")
                    status = "Printed!"
                }
            },
            enabled = vm.socket != null
        ) {
            Text("Print 'hahaha'")
        }

        Spacer(Modifier.height(16.dp))

        // 5️⃣ Status text
        Text("Status: $status")
    }
}