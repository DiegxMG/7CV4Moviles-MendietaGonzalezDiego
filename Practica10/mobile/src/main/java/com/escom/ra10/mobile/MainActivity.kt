package com.escom.ra10.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.google.android.gms.codescanner.GmsBarcodeScannerOptions
import com.google.android.gms.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                val state by vm.ui.collectAsState()
                BackHandler(enabled = state.screen == Screen.Detail || state.screen == Screen.Ar) { vm.back() }
                App(state, vm, ::scan)
            }
        }
    }

    private fun scan() {
        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
        GmsBarcodeScanning.getClient(this, options).startScan()
            .addOnSuccessListener { vm.onQr(it.rawValue) }
            .addOnFailureListener { vm.onQr(null) }
    }
}

@Composable
private fun App(state: UiState, vm: AppViewModel, scan: () -> Unit) {
    when (state.screen) {
        Screen.Login -> LoginScreen(state, vm)
        Screen.Home -> HomeScreen(state, vm, scan)
        Screen.Detail -> DetailScreen(state, vm)
        Screen.Ar -> state.selected?.let { ArGate(it, onBack = vm::back) }
    }
}
