package com.escom.ra10.mobile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.escom.ra10.shared.ApiResult
import com.escom.ra10.shared.Content
import com.escom.ra10.shared.ErrorKind
import com.escom.ra10.shared.LoginResponse
import com.escom.ra10.shared.QrFormat
import com.escom.ra10.shared.QrParse
import com.escom.ra10.shared.QrPayload
import com.escom.ra10.shared.Ra10Api
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class Screen { Login, Home, Detail, Ar }

data class UiState(
    val screen: Screen = Screen.Login,
    val user: LoginResponse? = null,
    val contents: List<Content> = emptyList(),
    val selected: Content? = null,
    val offline: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val tvSessionId: String? = null,
    val tvStatus: String? = null,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val api = Ra10Api(BuildConfig.API_BASE_URL)
    private val cache = ContentCache(app)
    private var seq = System.currentTimeMillis()

    val ui = MutableStateFlow(UiState(contents = cache.load()))

    fun consumeMessage() = ui.update { it.copy(message = null) }
    fun go(screen: Screen) = ui.update { it.copy(screen = screen) }

    fun back() = ui.update {
        when (it.screen) {
            Screen.Ar -> it.copy(screen = Screen.Detail)
            Screen.Detail -> it.copy(screen = Screen.Home)
            else -> it
        }
    }

    fun login(user: String, pass: String) = viewModelScope.launch {
        ui.update { it.copy(busy = true) }
        when (val r = api.login(user, pass)) {
            is ApiResult.Ok -> {
                ui.update { it.copy(user = r.value, screen = Screen.Home, busy = false, offline = false) }
                refresh()
            }
            is ApiResult.Err -> ui.update {
                it.copy(busy = false, message = when (r.kind) {
                    ErrorKind.Unauthorized -> "Usuario o contraseña incorrectos"
                    ErrorKind.Network -> "Sin conexión con el servidor"
                    else -> "Error del servidor"
                })
            }
        }
    }

    fun useOffline() = ui.update { it.copy(screen = Screen.Home, offline = true, message = "Modo sin conexión: contenido local") }

    fun refresh() = viewModelScope.launch {
        if (ui.value.offline) return@launch
        when (val r = api.contents()) {
            is ApiResult.Ok -> { cache.save(r.value); ui.update { it.copy(contents = r.value, offline = false) } }
            is ApiResult.Err -> ui.update {
                it.copy(offline = r.kind == ErrorKind.Network,
                    message = if (r.kind == ErrorKind.Network) "Sin conexión. Mostrando contenido guardado" else "No se pudo actualizar")
            }
        }
    }

    fun open(c: Content) = ui.update { it.copy(selected = c, screen = Screen.Detail) }

    fun onQr(raw: String?) = viewModelScope.launch {
        when (val p = QrFormat.parse(raw)) {
            is QrParse.Invalid -> ui.update { it.copy(message = "QR no válido: ${p.reason}") }
            is QrParse.Ok -> when (val payload = p.payload) {
                is QrPayload.ContentRef -> loadContent(payload.contentId)
                is QrPayload.SessionRef -> pairTv(payload)
            }
        }
    }

    private suspend fun loadContent(id: String) {
        if (ui.value.offline) {
            val local = ui.value.contents.firstOrNull { it.id == id }
            ui.update { if (local != null) it.copy(selected = local, screen = Screen.Detail) else it.copy(message = "Contenido no disponible sin conexión") }
            return
        }
        ui.update { it.copy(busy = true) }
        when (val r = api.content(id)) {
            is ApiResult.Ok -> ui.update { it.copy(busy = false, selected = r.value, screen = Screen.Detail) }
            is ApiResult.Err -> ui.update {
                it.copy(busy = false, message = when (r.kind) {
                    ErrorKind.NotFound -> "El recurso no existe"
                    ErrorKind.Forbidden -> "Tu cuenta no tiene acceso a este contenido"
                    ErrorKind.Unauthorized -> "Sesión expirada, inicia sesión de nuevo"
                    ErrorKind.Network -> "Sin conexión. Reintenta"
                    else -> "Error del servidor"
                })
            }
        }
    }

    private suspend fun pairTv(p: QrPayload.SessionRef) {
        if (ui.value.offline || ui.value.user == null) {
            ui.update { it.copy(message = "Vincular con la TV requiere iniciar sesión y conexión") }
            return
        }
        ui.update { it.copy(busy = true) }
        when (val r = api.pair(p.sessionId, p.pairToken)) {
            is ApiResult.Ok -> ui.update { it.copy(busy = false, tvSessionId = p.sessionId, tvStatus = "TV vinculada", message = "TV vinculada") }
            is ApiResult.Err -> ui.update {
                it.copy(busy = false, message = when (r.kind) {
                    ErrorKind.NotFound -> "La sesión de la TV expiró. Genera otro QR"
                    ErrorKind.Forbidden -> "QR de TV ya usado o inválido"
                    ErrorKind.Network -> "Sin conexión. Reintenta"
                    else -> "No se pudo vincular"
                })
            }
        }
    }

    fun sendToTv() = viewModelScope.launch {
        val s = ui.value
        val sid = s.tvSessionId ?: return@launch
        val c = s.selected ?: return@launch
        seq += 1
        ui.update { it.copy(tvStatus = "Enviando…") }
        when (val r = api.select(sid, c.id, seq)) {
            is ApiResult.Ok -> ui.update { it.copy(tvStatus = "Enviado a la TV: ${c.title}") }
            is ApiResult.Err -> ui.update {
                when (r.kind) {
                    ErrorKind.NotFound -> it.copy(tvSessionId = null, tvStatus = null, message = "La sesión de la TV expiró. Escanea el QR nuevo")
                    ErrorKind.Network -> it.copy(tvStatus = "Sin conexión. Reintenta")
                    ErrorKind.Stale -> it.copy(tvStatus = "Envío duplicado ignorado")
                    else -> it.copy(tvStatus = "No se pudo enviar")
                }
            }
        }
    }
}
