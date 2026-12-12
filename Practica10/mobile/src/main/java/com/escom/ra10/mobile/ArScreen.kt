package com.escom.ra10.mobile

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.escom.ra10.shared.Content
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Frame
import com.google.ar.core.Plane
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.TrackingState
import io.github.sceneview.ar.ARScene
import io.github.sceneview.ar.node.AnchorNode
import io.github.sceneview.node.ModelNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberModelLoader
import io.github.sceneview.rememberNodes
import io.github.sceneview.rememberOnGestureListener
import kotlinx.coroutines.delay

private const val MAX_AR_SESSION_MS = 5 * 60 * 1000L

private sealed interface Gate {
    data object Checking : Gate
    data object NeedsInstall : Gate
    data object Unsupported : Gate
    data object Ready : Gate
}

@Composable
fun ArGate(content: Content, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var asked by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted = it; asked = true }
    var gate by remember { mutableStateOf<Gate>(Gate.Checking) }

    LaunchedEffect(gate) {
        if (gate is Gate.Ready || gate is Gate.Unsupported) return@LaunchedEffect
        while (true) {
            gate = when (ArCoreApk.getInstance().checkAvailability(ctx)) {
                ArCoreApk.Availability.SUPPORTED_INSTALLED -> Gate.Ready
                ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD, ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED -> Gate.NeedsInstall
                ArCoreApk.Availability.UNKNOWN_CHECKING, ArCoreApk.Availability.UNKNOWN_TIMED_OUT, ArCoreApk.Availability.UNKNOWN_ERROR -> Gate.Checking
                else -> Gate.Unsupported
            }
            if (gate !is Gate.Checking) break
            delay(300)
        }
    }

    when {
        gate is Gate.Unsupported -> Fallback(content, "Este dispositivo no es compatible con ARCore. Se muestra la información del contenido sin realidad aumentada.", onBack)
        gate is Gate.NeedsInstall -> Fallback(content, "Falta instalar o actualizar Google Play Services for AR.", onBack, actionLabel = "Instalar") {
            runCatching { ArCoreApk.getInstance().requestInstall(ctx as Activity, true) }
        }
        !granted -> Fallback(
            content,
            if (asked) "Permiso de cámara denegado. La realidad aumentada necesita la cámara; puedes activarla en los ajustes de la app."
            else "La realidad aumentada necesita acceso a la cámara.",
            onBack, actionLabel = "Permitir cámara",
        ) { launcher.launch(Manifest.permission.CAMERA) }
        gate is Gate.Ready -> ArView(content, onBack)
        else -> Fallback(content, "Comprobando compatibilidad con ARCore…", onBack)
    }
}

@Composable
private fun Fallback(content: Content, reason: String, onBack: () -> Unit, actionLabel: String? = null, action: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
        Text(content.title, style = MaterialTheme.typography.headlineSmall)
        Text(content.description)
        Text(reason, color = MaterialTheme.colorScheme.error)
        if (actionLabel != null) Button(action, Modifier.fillMaxWidth()) { Text(actionLabel) }
        OutlinedButton(onBack, Modifier.fillMaxWidth()) { Text("Volver") }
    }
}

private fun trackingText(r: TrackingFailureReason): String = when (r) {
    TrackingFailureReason.INSUFFICIENT_LIGHT -> "Poca luz"
    TrackingFailureReason.EXCESSIVE_MOTION -> "Movimiento muy rápido"
    TrackingFailureReason.INSUFFICIENT_FEATURES -> "Superficie con pocos detalles"
    TrackingFailureReason.CAMERA_UNAVAILABLE -> "Cámara no disponible"
    else -> "Estado de seguimiento inválido"
}

@Composable
private fun ArView(content: Content, onBack: () -> Unit) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val childNodes = rememberNodes()
    var frame by remember { mutableStateOf<Frame?>(null) }
    var failure by remember { mutableStateOf<TrackingFailureReason?>(null) }
    var planeFound by remember { mutableStateOf(false) }
    var placed by remember { mutableStateOf(false) }
    var wasLost by remember { mutableStateOf(false) }
    var recovered by remember { mutableStateOf(false) }
    val lost = failure != null && failure != TrackingFailureReason.NONE

    LaunchedEffect(Unit) { delay(MAX_AR_SESSION_MS); onBack() }
    LaunchedEffect(lost) {
        if (lost) wasLost = true
        else if (wasLost) { recovered = true; delay(2000); recovered = false; wasLost = false }
    }

    val status = when {
        lost -> "Seguimiento perdido: ${trackingText(failure!!)}. Mueve el teléfono despacio"
        recovered -> "Seguimiento recuperado"
        placed -> "Arrastra para mover, gira con dos dedos o pellizca para escalar"
        planeFound -> "Superficie detectada. Toca para colocar el objeto"
        else -> "Escaneando… mueve el teléfono para detectar una superficie"
    }

    Box(Modifier.fillMaxSize()) {
        ARScene(
            modifier = Modifier.fillMaxSize(),
            childNodes = childNodes,
            engine = engine,
            modelLoader = modelLoader,
            planeRenderer = !placed,
            sessionConfiguration = { session, config ->
                config.planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
                config.lightEstimationMode = Config.LightEstimationMode.ENVIRONMENTAL_HDR
                config.depthMode = if (session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)) Config.DepthMode.AUTOMATIC else Config.DepthMode.DISABLED
            },
            onSessionUpdated = { session, f ->
                frame = f
                planeFound = session.getAllTrackables(Plane::class.java).any { it.trackingState == TrackingState.TRACKING }
            },
            onTrackingFailureChanged = { failure = it },
            onGestureListener = rememberOnGestureListener(
                onSingleTapConfirmed = { e, node ->
                    if (node != null || placed || lost) return@rememberOnGestureListener
                    val hit = frame?.hitTest(e.x, e.y)?.firstOrNull {
                        val t = it.trackable
                        t is Plane && t.isPoseInPolygon(it.hitPose) && t.trackingState == TrackingState.TRACKING
                    } ?: return@rememberOnGestureListener
                    val anchor = runCatching { hit.createAnchor() }.getOrNull() ?: return@rememberOnGestureListener
                    val anchorNode = AnchorNode(engine = engine, anchor = anchor)
                    val model = ModelNode(
                        modelInstance = modelLoader.createModelInstance(assetFileLocation = content.modelAsset),
                        autoAnimate = content.animated,
                        scaleToUnits = 0.4f,
                    ).apply { isEditable = true }
                    anchorNode.addChildNode(model)
                    childNodes += anchorNode
                    placed = true
                },
            ),
        )
        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Color(0xAA000000)).padding(12.dp)) {
            Text(status, color = Color.White)
        }
        ControlBar(
            onReset = {
                childNodes.forEach { (it as? AnchorNode)?.anchor?.detach() }
                childNodes.clear()
                placed = false
            },
            onBack = onBack,
            canReset = placed,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ControlBar(onReset: () -> Unit, onBack: () -> Unit, canReset: Boolean, modifier: Modifier) {
    androidx.compose.foundation.layout.Row(modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onReset, enabled = canReset) { Text("Reiniciar", color = Color.White) }
        Button(onBack) { Text("Salir") }
    }
}
