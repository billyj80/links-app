package com.home.servicelinks.model

import kotlinx.serialization.Serializable

@Serializable
data class ServiceCategory(
    val id: String,
    val nameEn: String,
    val namePl: String,
    val color: String = "#38BDF8"
) {
    fun label(polish: Boolean): String = (if (polish) namePl else nameEn).ifBlank { nameEn }
}

val DefaultServiceCategories = listOf(
    ServiceCategory("Media", "Media", "Multimedia", "#A78BFA"),
    ServiceCategory("Server", "Server", "Serwer", "#38BDF8"),
    ServiceCategory("Storage", "Storage", "Pamięć masowa", "#34D399"),
    ServiceCategory("Monitoring", "Monitoring", "Monitoring", "#FBBF24"),
    ServiceCategory("Development", "Development", "Programowanie", "#60A5FA"),
    ServiceCategory("Network", "Network", "Sieć", "#22D3EE"),
    ServiceCategory("Security", "Security", "Bezpieczeństwo", "#F87171"),
    ServiceCategory("Automation", "Automation", "Automatyzacja", "#FB923C"),
    ServiceCategory("Communication", "Communication", "Komunikacja", "#F472B6"),
    ServiceCategory("Database", "Database", "Baza danych", "#A3E635"),
    ServiceCategory("Other", "Other", "Inne", "#94A3B8")
)

val CategoryPalette = listOf(
    // Reds, oranges and yellows
    "#F87171", "#DC2626", "#FB923C", "#FDE047", "#EAB308", "#A3E635",
    // Greens, cyans and blues
    "#34D399", "#16A34A", "#22D3EE", "#38BDF8", "#60A5FA", "#1D4ED8",
    // Purples, pinks, brown and greys
    "#A78BFA", "#E879F9", "#F472B6", "#92400E", "#94A3B8", "#475569"
)
