package com.escom.ra10.shared

import kotlinx.serialization.Serializable

@Serializable
data class Content(
    val id: String,
    val title: String,
    val description: String,
    val modelAsset: String,
    val filter: String = "none",
    val requiredRole: String = "guest",
    val animated: Boolean = false,
)

@Serializable
data class LoginRequest(val username: String, val password: String)

@Serializable
data class LoginResponse(val token: String, val role: String, val username: String)

@Serializable
data class SessionInfo(val sessionId: String, val pairToken: String, val tvToken: String, val expiresAt: Long)

@Serializable
data class PairRequest(val pairToken: String)

@Serializable
data class SelectRequest(val contentId: String, val seq: Long)

@Serializable
data class SessionState(val version: Long, val paired: Boolean, val content: Content? = null, val by: String? = null)

@Serializable
data class Ack(val ok: Boolean? = null, val version: Long? = null)
