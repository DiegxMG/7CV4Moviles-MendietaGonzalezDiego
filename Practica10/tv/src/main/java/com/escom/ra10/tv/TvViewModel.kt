package com.escom.ra10.tv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.escom.ra10.shared.ApiResult
import com.escom.ra10.shared.Content
import com.escom.ra10.shared.ErrorKind
import com.escom.ra10.shared.QrFormat
import com.escom.ra10.shared.Ra10Api
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class Phase { Loading, Waiting, Paired, Reconnecting, Error }

data class TvState(
    val phase: Phase = Phase.Loading,
    val qr: String? = null,
    val sessionId: String? = null,
    val current: Content? = null,
    val showContent: Boolean = false,
    val by: String? = null,
    val history: List<Content> = emptyList(),
    val error: String? = null,
)

class TvViewModel : ViewModel() {
    private val api = Ra10Api(BuildConfig.API_BASE_URL)
    private var job: Job? = null
    val ui = MutableStateFlow(TvState())

    init { start() }

    fun start() {
        job?.cancel()
        ui.value = TvState()
        job = viewModelScope.launch { run() }
    }

    fun show(c: Content) = ui.update { it.copy(current = c, showContent = true) }
    fun hideContent() = ui.update { it.copy(showContent = false) }

    private suspend fun run() {
        var backoff = 1500L
        var session: com.escom.ra10.shared.SessionInfo? = null
        var version = -1L
        while (viewModelScope.isActive) {
            val s = session
            if (s == null) {
                when (val r = api.createSession()) {
                    is ApiResult.Ok -> {
                        session = r.value
                        version = -1
                        backoff = 1500
                        ui.update { it.copy(phase = Phase.Waiting, qr = QrFormat.session(r.value.sessionId, r.value.pairToken), sessionId = r.value.sessionId, error = null) }
                    }
                    is ApiResult.Err -> {
                        ui.update { it.copy(phase = Phase.Error, error = "No se pudo crear la sesión. Reintentando…") }
                        delay(backoff); backoff = (backoff * 2).coerceAtMost(15_000)
                    }
                }
                continue
            }
            when (val r = api.state(s.sessionId, s.tvToken)) {
                is ApiResult.Ok -> {
                    backoff = 1500
                    val st = r.value
                    if (st.version != version) {
                        version = st.version
                        ui.update {
                            val c = st.content
                            it.copy(
                                phase = if (st.paired) Phase.Paired else Phase.Waiting,
                                error = null,
                                by = st.by,
                                current = c ?: it.current,
                                showContent = if (c != null && c.id != it.current?.id) true else it.showContent,
                                history = if (c != null && it.history.none { h -> h.id == c.id }) (listOf(c) + it.history).take(8) else it.history,
                            )
                        }
                    } else ui.update { if (it.phase == Phase.Reconnecting || it.phase == Phase.Error) it.copy(phase = if (st.paired) Phase.Paired else Phase.Waiting, error = null) else it }
                    delay(1500)
                }
                is ApiResult.Err -> when (r.kind) {
                    ErrorKind.NotFound, ErrorKind.Unauthorized -> { session = null; ui.update { it.copy(phase = Phase.Loading, error = "La sesión expiró. Generando una nueva…") } }
                    else -> {
                        ui.update { it.copy(phase = Phase.Reconnecting, error = "Sin conexión. Reconectando…") }
                        delay(backoff); backoff = (backoff * 2).coerceAtMost(15_000)
                    }
                }
            }
        }
    }
}
