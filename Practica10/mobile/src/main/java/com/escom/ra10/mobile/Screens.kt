package com.escom.ra10.mobile

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.escom.ra10.shared.Content

@Composable
private fun Banner(state: UiState, vm: AppViewModel) {
    val msg = state.message ?: return
    LaunchedEffect(msg) { kotlinx.coroutines.delay(4000); vm.consumeMessage() }
    Card(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Text(msg, Modifier.padding(12.dp), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
fun LoginScreen(state: UiState, vm: AppViewModel) {
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text("RA10", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(16.dp))
        Banner(state, vm)
        OutlinedTextField(user, { user = it }, label = { Text("Usuario") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(pass, { pass = it }, label = { Text("Contraseña") }, singleLine = true,
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Button({ vm.login(user.trim(), pass) }, enabled = !state.busy && user.isNotBlank() && pass.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            if (state.busy) CircularProgressIndicator(Modifier.size(18.dp)) else Text("Entrar")
        }
        OutlinedButton(vm::useOffline, modifier = Modifier.fillMaxWidth()) { Text("Continuar sin conexión") }
    }
}

@Composable
fun HomeScreen(state: UiState, vm: AppViewModel, scan: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            if (state.offline) "Sin conexión" else "Hola, ${state.user?.username ?: ""} (${state.user?.role ?: ""})",
            style = MaterialTheme.typography.titleMedium,
        )
        state.tvStatus?.let { Text("TV: $it") }
        Spacer(Modifier.height(8.dp))
        Banner(state, vm)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(scan, enabled = !state.busy) { Text("Escanear QR") }
            OutlinedButton(vm::refresh) { Text("Actualizar") }
        }
        if (state.busy) CircularProgressIndicator(Modifier.padding(8.dp))
        Spacer(Modifier.height(8.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.contents, key = { it.id }) { c ->
                Card(Modifier.fillMaxWidth().clickable { vm.open(c) }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(c.title, style = MaterialTheme.typography.titleMedium)
                        Text(c.description, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

fun filterFor(name: String): ColorFilter? = when (name) {
    "grayscale" -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    "sepia" -> ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
        0.393f, 0.769f, 0.189f, 0f, 0f,
        0.349f, 0.686f, 0.168f, 0f, 0f,
        0.272f, 0.534f, 0.131f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f)))
    else -> null
}

@Composable
fun DetailScreen(state: UiState, vm: AppViewModel) {
    val c: Content = state.selected ?: return
    val ctx = LocalContext.current
    val thumb = remember(c.id) {
        runCatching { ctx.assets.open("thumbs/${c.id}.png").use { BitmapFactory.decodeStream(it) }?.asImageBitmap() }.getOrNull()
    }
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Banner(state, vm)
        Text(c.title, style = MaterialTheme.typography.headlineSmall)
        Text(c.description)
        thumb?.let {
            Image(it, c.title, Modifier.fillMaxWidth().height(180.dp), contentScale = ContentScale.Crop, colorFilter = filterFor(c.filter))
        }
        Text("Filtro: ${c.filter}  ·  Animación: ${if (c.animated) "sí" else "no"}", style = MaterialTheme.typography.bodySmall)
        Button({ vm.go(Screen.Ar) }, modifier = Modifier.fillMaxWidth()) { Text("Ver en realidad aumentada") }
        if (state.tvSessionId != null) {
            Button(vm::sendToTv, modifier = Modifier.fillMaxWidth()) { Text("Enviar a la TV") }
            state.tvStatus?.let { Text(it, Modifier.align(Alignment.CenterHorizontally)) }
        }
        OutlinedButton(vm::back, modifier = Modifier.fillMaxWidth()) { Text("Volver") }
    }
}
