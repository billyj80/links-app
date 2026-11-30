package com.home.servicelinks.data

import android.content.SharedPreferences
import com.home.servicelinks.model.AppShortcut
import com.home.servicelinks.model.CustomLink
import com.home.servicelinks.model.ServiceEntry
import com.home.servicelinks.model.ServiceCategory
import com.home.servicelinks.model.DefaultServiceCategories
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject
import android.util.Base64
import java.io.File
import java.util.UUID

/** App settings stored in SharedPreferences. Nullable fields mean "not present in the backup". */
data class BackupSettings(
    val language: String? = null,
    val theme: String? = null,
    val compact: Boolean? = null,
    val colorLinks: Boolean? = null,
    val slideAnimation: Boolean? = null,
    val dynamicColor: Boolean? = null,
    val hideNavigationBar: Boolean? = null
)

data class BackupResult(
    val services: List<ServiceEntry>,
    val shortcuts: List<AppShortcut>,
    val categories: List<ServiceCategory> = emptyList(),
    val settings: BackupSettings? = null
)

object LinksRepository {

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = true
        encodeDefaults = true
    }

    fun loadCategories(prefs: SharedPreferences): List<ServiceCategory> {
        val raw = prefs.getString("categories", null) ?: return DefaultServiceCategories
        return runCatching { json.decodeFromString<List<ServiceCategory>>(raw) }
            .getOrDefault(DefaultServiceCategories)
            .ifEmpty { DefaultServiceCategories }
    }

    fun saveCategories(prefs: SharedPreferences, categories: List<ServiceCategory>) {
        prefs.edit().putString("categories", json.encodeToString(categories)).apply()
    }

    fun loadServices(prefs: SharedPreferences): List<ServiceEntry> {
        val raw = prefs.getString("services", null) ?: return defaultServices()
        return runCatching {
            json.decodeFromString<List<ServiceEntry>>(raw)
        }.recoverCatching {
            importServicesJson(raw)
        }.getOrElse { defaultServices() }
    }

    fun saveServices(prefs: SharedPreferences, list: List<ServiceEntry>) {
        val encoded = json.encodeToString(list)
        prefs.edit().putString("services", encoded).apply()
    }

    fun loadShortcuts(prefs: SharedPreferences): List<AppShortcut> {
        val raw = prefs.getString("shortcuts", null) ?: return emptyList()
        return runCatching {
            json.decodeFromString<List<AppShortcut>>(raw)
        }.recoverCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                AppShortcut(
                    packageName = o.optString("package", o.optString("packageName")),
                    label = o.optString("label"),
                    customIconUri = o.optString("customIconUri").takeIf { s -> s.isNotBlank() },
                    customIconName = o.optString("customIconName").takeIf { s -> s.isNotBlank() }
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveShortcuts(prefs: SharedPreferences, list: List<AppShortcut>) {
        val encoded = json.encodeToString(list)
        prefs.edit().putString("shortcuts", encoded).apply()
    }

    fun exportBackupJson(
        services: List<ServiceEntry>,
        shortcuts: List<AppShortcut>,
        categories: List<ServiceCategory> = emptyList(),
        settings: BackupSettings? = null
    ): String {
        val root = JSONObject()
        root.put("version", 3)
        root.put("exportedAt", System.currentTimeMillis())

        // Settings (language, theme, compact cards, colour-coded links, tab animation)
        if (settings != null) {
            val so = JSONObject()
            settings.language?.let { so.put("language", it) }
            settings.theme?.let { so.put("theme", it) }
            settings.compact?.let { so.put("compact", it) }
            settings.colorLinks?.let { so.put("colorLinks", it) }
            settings.slideAnimation?.let { so.put("slideAnimation", it) }
            settings.dynamicColor?.let { so.put("dynamicColor", it) }
            settings.hideNavigationBar?.let { so.put("hideNavigationBar", it) }
            root.put("settings", so)
        }

        // Categories (id, names, colour)
        if (categories.isNotEmpty()) {
            val catArr = JSONArray()
            categories.forEach { c ->
                catArr.put(
                    JSONObject()
                        .put("id", c.id)
                        .put("nameEn", c.nameEn)
                        .put("namePl", c.namePl)
                        .put("color", c.color)
                )
            }
            root.put("categories", catArr)
        }

        val arr = JSONArray()
        services.forEach { s ->
            val o = JSONObject()
            o.put("id", s.id)
            o.put("name", s.name)
            o.put("description", s.description)
            o.put("category", s.category)
            o.put("icon", s.icon)
            o.put("createdAt", s.created)

            val linksObj = JSONObject()
            if (s.lan.isNotBlank()) linksObj.put("lan", s.lan)
            if (s.tailscale.isNotBlank()) linksObj.put("tailscale", s.tailscale)
            if (s.cloudflare.isNotBlank()) linksObj.put("cloudflare", s.cloudflare)
            o.put("links", linksObj)

            if (s.customLinks.isNotEmpty()) {
                val customArr = JSONArray()
                s.customLinks.forEach { c ->
                    customArr.put(JSONObject().put("label", c.label).put("url", c.url))
                }
                o.put("customLinks", customArr)
            }

            arr.put(o)
        }
        root.put("services", arr)

        val scArr = JSONArray()
        shortcuts.forEach { sc ->
            val scObj = JSONObject()
            scObj.put("packageName", sc.packageName)
            scObj.put("label", sc.label)
            if (!sc.customIconUri.isNullOrBlank()) {
                scObj.put("customIconUri", sc.customIconUri)
                // Embed the custom icon image itself so it survives reinstalls / other devices
                runCatching {
                    val f = File(sc.customIconUri)
                    if (f.isFile) scObj.put("customIconData", Base64.encodeToString(f.readBytes(), Base64.NO_WRAP))
                }
            }
            if (!sc.customIconName.isNullOrBlank()) {
                scObj.put("customIconName", sc.customIconName)
            }
            scArr.put(scObj)
        }
        root.put("shortcuts", scArr)

        return root.toString(2)
    }

    fun exportServicesJson(list: List<ServiceEntry>): String {
        return exportBackupJson(list, emptyList())
    }

    /**
     * @param iconsDir where embedded custom icon images are restored to (app private storage).
     */
    fun importBackupJson(raw: String, iconsDir: File? = null): BackupResult {
        val services = importServicesJson(raw)
        val shortcuts = mutableListOf<AppShortcut>()
        val categories = mutableListOf<ServiceCategory>()
        var settings: BackupSettings? = null
        val trimmed = raw.trim()
        if (trimmed.startsWith("{")) {
            runCatching {
                val rootObj = JSONObject(trimmed)

                val scArr = rootObj.optJSONArray("shortcuts") ?: rootObj.optJSONArray("appShortcuts")
                if (scArr != null) {
                    for (i in 0 until scArr.length()) {
                        val o = scArr.optJSONObject(i) ?: continue
                        val pkg = o.optString("packageName", o.optString("package", "")).trim()
                        if (pkg.isBlank()) continue
                        val label = o.optString("label", "").trim()
                        var customUri = o.optString("customIconUri").takeIf { it.isNotBlank() }
                        val customName = o.optString("customIconName").takeIf { it.isNotBlank() }
                        val data = o.optString("customIconData").takeIf { it.isNotBlank() }
                        if (data != null && iconsDir != null) {
                            // Restore the embedded image into private storage
                            customUri = runCatching {
                                if (!iconsDir.exists()) iconsDir.mkdirs()
                                val dest = File(iconsDir, pkg.replace(".", "_") + "_" + System.currentTimeMillis() + "_" + i + ".png")
                                dest.writeBytes(Base64.decode(data, Base64.DEFAULT))
                                dest.absolutePath
                            }.getOrNull()
                        } else if (customUri != null && !File(customUri).isFile) {
                            customUri = null
                        }
                        shortcuts.add(AppShortcut(pkg, label, customUri, customName))
                    }
                }

                val catArr = rootObj.optJSONArray("categories")
                if (catArr != null) {
                    for (i in 0 until catArr.length()) {
                        val o = catArr.optJSONObject(i) ?: continue
                        val id = o.optString("id").trim()
                        if (id.isBlank()) continue
                        val nameEn = o.optString("nameEn", id).ifBlank { id }
                        val namePl = o.optString("namePl", nameEn).ifBlank { nameEn }
                        val color = o.optString("color", "#38BDF8").ifBlank { "#38BDF8" }
                        categories.add(ServiceCategory(id, nameEn, namePl, color))
                    }
                }

                val so = rootObj.optJSONObject("settings")
                if (so != null) {
                    settings = BackupSettings(
                        language = if (so.has("language")) so.optString("language") else null,
                        theme = if (so.has("theme")) so.optString("theme") else null,
                        compact = if (so.has("compact")) so.optBoolean("compact") else null,
                        colorLinks = if (so.has("colorLinks")) so.optBoolean("colorLinks") else null,
                        slideAnimation = if (so.has("slideAnimation")) so.optBoolean("slideAnimation") else null,
                        dynamicColor = if (so.has("dynamicColor")) so.optBoolean("dynamicColor") else null,
                        hideNavigationBar = if (so.has("hideNavigationBar")) so.optBoolean("hideNavigationBar") else null
                    )
                }
            }
        }
        return BackupResult(services, shortcuts, categories, settings)
    }

    /**
     * Imports services from JSON text.
     * Supports both:
     * 1) Root object with "services" array: { "version": 1, "services": [ ... ] } (e.g. Service Links Backup.txt)
     * 2) Direct JSON array: [ ... ]
     * 3) Direct or nested "links": { "lan": "...", "tailscale": "...", "cloudflare": "..." }
     */
    fun importServicesJson(raw: String): List<ServiceEntry> {
        val trimmed = raw.trim()
        val servicesArray: JSONArray = when {
            trimmed.startsWith("{") -> {
                val rootObj = JSONObject(trimmed)
                when {
                    rootObj.has("services") -> rootObj.getJSONArray("services")
                    rootObj.has("data") -> rootObj.getJSONArray("data")
                    else -> JSONArray().apply { put(rootObj) }
                }
            }
            trimmed.startsWith("[") -> JSONArray(trimmed)
            else -> error("Invalid JSON file: must start with { or [")
        }

        val result = mutableListOf<ServiceEntry>()
        for (i in 0 until servicesArray.length()) {
            val o = servicesArray.optJSONObject(i) ?: continue
            val name = o.optString("name", "").trim()
            if (name.isBlank()) continue

            val description = o.optString("description", "").trim()
            val category = o.optString("category", "Other").trim()
            val icon = o.optString("icon", "").trim()
            val id = o.optString("id", UUID.randomUUID().toString())
            val created = o.optLong("createdAt", o.optLong("created", System.currentTimeMillis()))

            var lan = ""
            var tailscale = ""
            var cloudflare = ""
            val customLinks = mutableListOf<CustomLink>()

            // Check nested "links" object first
            if (o.has("links") && o.optJSONObject("links") != null) {
                val linksObj = o.getJSONObject("links")
                lan = linksObj.optString("lan", "").trim()
                tailscale = linksObj.optString("tailscale", "").trim()
                cloudflare = linksObj.optString("cloudflare", "").trim()

                // Any other key in "links" is captured as a custom link
                val keys = linksObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (key !in listOf("lan", "tailscale", "cloudflare")) {
                        val url = linksObj.optString(key, "").trim()
                        if (url.isNotBlank()) {
                            val label = key.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                            customLinks.add(CustomLink(label, url))
                        }
                    }
                }
            } else {
                // Fall back to top-level URL fields
                lan = o.optString("lan", "").trim()
                tailscale = o.optString("tailscale", "").trim()
                cloudflare = o.optString("cloudflare", "").trim()
            }

            // Check "customLinks" array
            val cArr = o.optJSONArray("customLinks")
            if (cArr != null) {
                for (j in 0 until cArr.length()) {
                    val cObj = cArr.optJSONObject(j) ?: continue
                    val label = cObj.optString("label", cObj.optString("name", "")).trim()
                    val url = cObj.optString("url", "").trim()
                    if (url.isNotBlank()) {
                        customLinks.add(CustomLink(label.ifBlank { "Link" }, url))
                    }
                }
            }

            result.add(
                ServiceEntry(
                    id = id,
                    name = name,
                    description = description,
                    category = category,
                    icon = icon,
                    lan = lan,
                    tailscale = tailscale,
                    cloudflare = cloudflare,
                    customLinks = customLinks,
                    created = created
                )
            )
        }

        if (result.isEmpty()) error("No valid services found in JSON")
        return result
    }

    fun defaultServices(): List<ServiceEntry> = listOf(
        ServiceEntry(
            name = "Trigkey",
            description = "Server",
            category = "Server",
            icon = "server",
            tailscale = "http://trigkey:8080",
            cloudflare = "https://trigkey.example.com",
            lan = "http://192.168.0.120:8080"
        ),
        ServiceEntry(
            name = "Synology",
            description = "Server",
            category = "Server",
            icon = "server",
            tailscale = "http://synology:5000",
            cloudflare = "https://nas.example.com",
            lan = "http://192.168.0.110:5000"
        ),
        ServiceEntry(
            name = "DietPi",
            description = "Monitoring",
            category = "Monitoring",
            icon = "server",
            tailscale = "http://dietpi:3000",
            lan = "http://192.168.0.105:3000"
        )
    )
}
