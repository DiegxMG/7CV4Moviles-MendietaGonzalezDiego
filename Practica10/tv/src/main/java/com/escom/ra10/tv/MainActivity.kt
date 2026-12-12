package com.escom.ra10.tv

import android.graphics.BitmapFactory
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.Card
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.tv.material3.darkColorScheme
import com.escom.ra10.shared.Content

@OptIn(ExperimentalTvMaterial3Api::class)
class MainActivity : ComponentActivity() {
    private val vm: TvViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                val s by vm.ui.collectAsState()
                BackHandler(enabled = s.showContent) { vm.hideContent() }
                Column(Modifier.fillMaxSize().padding(48.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Header(s)
                    if (s.showContent && s.current != null) ContentView(s.current!!, s.by) { vm.hideContent() }
                    else Pairing(s) { vm.start() }
                    History(s.history) { vm.show(it) }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun Header(s: TvState) {
    Text("RA10 · Pantalla compartida", style = MaterialTheme.typography.headlineMedium)
    val label = when (s.phase) {
        Phase.Loading -> "Creando sesión…"
        Phase.Waiting -> "Esperando al móvil"
        Phase.Paired -> "Móvil vinculado${s.by?.let { ": $it" } ?: ""}"
        Phase.Reconnecting -> "Reconectando…"
        Phase.Error -> "Error"
    }
    Text(listOfNotNull(label, s.error).joinToString(" · "))
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun Pairing(s: TvState, onRetry: () -> Unit) {
    val focus = remember { FocusRequester() }
    Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        val qr = remember(s.qr) { s.qr?.let { qrBitmap(it) } }
        if (qr != null) Image(qr, "QR de sesión", Modifier.size(280.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Escanea el QR desde la app móvil para vincular esta TV.")
            Text("Después elige un contenido en el teléfono y pulsa «Enviar a la TV».")
            Button(onClick = onRetry, modifier = Modifier.focusRequester(focus)) { Text("Generar nueva sesión") }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ContentView(c: Content, by: String?, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val thumb = remember(c.id) {
        runCatching { ctx.assets.open("thumbs/${c.id}.png").use { BitmapFactory.decodeStream(it) }?.asImageBitmap() }.getOrNull()
    }
    Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        thumb?.let { Image(it, c.title, Modifier.width(360.dp).height(225.dp)) }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(c.title, style = MaterialTheme.typography.displaySmall)
            Text(c.description)
            Text("Enviado desde el móvil${by?.let { " por $it" } ?: ""}")
            Spacer(Modifier.height(8.dp))
            Button(onClick = onClose) { Text("Cerrar") }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun History(items: List<Content>, onSelect: (Content) -> Unit) {
    if (items.isEmpty()) return
    Text("Recibidos", style = MaterialTheme.typography.titleMedium)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        items(items, key = { it.id }) { c ->
            Card(onClick = { onSelect(c) }) {
                Text(c.title, Modifier.padding(16.dp))
            }
        }
    }
}
