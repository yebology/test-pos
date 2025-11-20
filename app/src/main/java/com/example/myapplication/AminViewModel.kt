package com.example.myapplication

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.*

class BluetoothViewModel : ViewModel() {

    // Adapter utama untuk akses ke hardware Bluetooth di Android.
    // Dipakai untuk melihat paired devices, connect, dll.
    private val bluetoothAdapter: BluetoothAdapter? = BluetoothAdapter.getDefaultAdapter()

    // Menyimpan printer yang dipilih user setelah klik.
    var selectedDevice: BluetoothDevice? = null

    // Menyimpan koneksi aktif (socket) ke printer.
    // Kalau socket != null dan connected → bisa print.
    var socket: BluetoothSocket? = null


    // ------------------------------------------------------------
    // 1. Ambil daftar printer Bluetooth yang sudah di-pair di HP
    // ------------------------------------------------------------
    @SuppressLint("MissingPermission")
    fun getPairedPrinters(): List<BluetoothDevice> {

        // bondedDevices = semua device yang SUDAH pair
        return bluetoothAdapter?.bondedDevices
            // thermal printer biasanya Bluetooth Classic (bukan BLE)
            ?.filter { it.type != BluetoothDevice.DEVICE_TYPE_LE }
            ?: emptyList()
    }


    // ------------------------------------------------------------
    // 2. Connect ke printer menggunakan RFCOMM (Serial Port)
    //    Harus dijalankan di background (IO thread)
    // ------------------------------------------------------------
    @SuppressLint("MissingPermission")
    suspend fun connect(device: BluetoothDevice): Boolean = withContext(Dispatchers.IO) {

        return@withContext try {

            // UUID standar Bluetooth Serial Port Profile (SPP)
            // Hampir semua thermal printer memakai UUID ini.
            val uuid = UUID.fromString("00001101-0000-1000-8000-00805f9b34fb")

            // Membuat socket RFCOMM untuk koneksi bluetooth
            val s = device.createRfcommSocketToServiceRecord(uuid)

            // Mencoba menghubungkan ke printer
            s.connect()

            // Kalau sukses:
            socket = s             // simpan socket untuk print
            selectedDevice = device // simpan device yang terhubung

            true // berhasil
        } catch (e: Exception) {
            e.printStackTrace()
            false // gagal connect
        }
    }


    // ------------------------------------------------------------
    // 3. Mengirim teks ke printer thermal
    //    ESC/POS basic: kirim byte, tambahkan newline
    // ------------------------------------------------------------
    suspend fun printText(text: String) = withContext(Dispatchers.IO) {

        try {
            // Ambil output stream dari socket
            // Kalau null → belum connect, maka return
            val os = socket?.outputStream ?: return@withContext

            // Convert text ke byte dan kirim ke printer
            os.write(text.toByteArray(Charsets.UTF_8))

            // Tambah newline biar printer mencetak baris baru
            os.write(byteArrayOf(0x0A))

            // Pastikan semua data terkirim
            os.flush()

        } catch (e: IOException) {
            e.printStackTrace()
        }
    }
}
