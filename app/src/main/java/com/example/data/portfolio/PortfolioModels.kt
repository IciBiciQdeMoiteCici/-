package com.example.data.portfolio

import androidx.annotation.Keep
import com.example.data.remote.ServiceCategory
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PortfolioProject(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val category: String = ServiceCategory.CONSTRUCTION.name,
    val description: String = "",
    val beforeImages: List<String> = emptyList(),
    val afterImages: List<String> = emptyList(),
    val galleryImages: List<String> = emptyList(),
    val durationLabel: String = "",
    val priceLabel: String = "",
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun allPhotos(): List<String> =
        (beforeImages + afterImages + galleryImages).filter { it.isNotBlank() }.distinct()
}
