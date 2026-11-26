package net.bkmachine.shopapp.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A network printer managed in the shop-app web settings (Settings > Printers). */
@Serializable
data class PrinterDto(
    @SerialName("_id") val id: String,
    val name: String,
    val hostname: String,
    val showInAndroid: Boolean = true
)

@Serializable
data class PrintPhotoResponse(
    val printer: String? = null,
    val jobId: Int? = null
)

/** Server error body; the API sends `{ "error": "..." }`. */
@Serializable
data class ServerErrorResponse(
    val error: String? = null,
    val message: String? = null
)
