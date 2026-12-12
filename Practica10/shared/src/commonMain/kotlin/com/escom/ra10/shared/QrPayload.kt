package com.escom.ra10.shared

sealed interface QrPayload {
    data class ContentRef(val contentId: String) : QrPayload
    data class SessionRef(val sessionId: String, val pairToken: String) : QrPayload
}

sealed interface QrParse {
    data class Ok(val payload: QrPayload) : QrParse
    data class Invalid(val reason: String) : QrParse
}

object QrFormat {
    const val PREFIX = "ESC10"
    const val VERSION = "1"
    const val MAX_LENGTH = 100
    private val ID = Regex("^[A-Za-z0-9_-]{3,32}$")
    private val TOKEN = Regex("^[A-Za-z0-9]{16,64}$")

    fun content(id: String) = "$PREFIX:$VERSION:C:$id"
    fun session(id: String, pairToken: String) = "$PREFIX:$VERSION:S:$id:$pairToken"

    fun parse(raw: String?): QrParse {
        if (raw.isNullOrBlank()) return QrParse.Invalid("Código vacío")
        if (raw.length > MAX_LENGTH) return QrParse.Invalid("Código demasiado largo")
        val p = raw.split(':')
        if (p.size < 4 || p[0] != PREFIX) return QrParse.Invalid("Formato no reconocido")
        if (p[1] != VERSION) return QrParse.Invalid("Versión no soportada")
        return when (p[2]) {
            "C" -> when {
                p.size != 4 || !ID.matches(p[3]) -> QrParse.Invalid("Identificador de contenido inválido")
                else -> QrParse.Ok(QrPayload.ContentRef(p[3]))
            }
            "S" -> when {
                p.size != 5 || !ID.matches(p[3]) || !TOKEN.matches(p[4]) -> QrParse.Invalid("Sesión inválida")
                else -> QrParse.Ok(QrPayload.SessionRef(p[3], p[4]))
            }
            else -> QrParse.Invalid("Tipo de acción desconocido")
        }
    }
}
