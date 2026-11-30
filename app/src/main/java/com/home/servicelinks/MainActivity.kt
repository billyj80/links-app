package com.home.servicelinks


import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import com.home.servicelinks.data.BackupSettings
import com.home.servicelinks.data.LinksRepository
import com.home.servicelinks.model.AppShortcut
import com.home.servicelinks.model.ServiceEntry
import com.home.servicelinks.model.ServiceCategory
import com.home.servicelinks.model.DefaultServiceCategories
import com.home.servicelinks.ui.components.*
import com.home.servicelinks.ui.i18n.getAppStrings
import com.home.servicelinks.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    @Suppress("DEPRECATION") // Required for transparent system bars on pre-Android 15 devices.
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        // Keep the system gesture-navigation area transparent on Android 10+
        // (Android 13 otherwise applies a contrasting navigation-bar scrim).
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.navigationBarDividerColor = android.graphics.Color.TRANSPARENT
        }

        setContent { LinksApp() }
    }
}

/**
 * Tab transition, selectable in Settings > Appearance.
 *
 * slide = false (default, "Glide"): no fade and no horizontal slide. The content switches
 * instantly and only the default AnimatedContent size animation remains, which is the smooth
 * vertical glide as the header/content height changes between tabs.
 *
 * slide = true ("Slide & glide", the original): a soft fade with a very small horizontal drift
 * (1/12 of the width) on top of the same default size animation.
 */
private fun AnimatedContentTransitionScope<Int>.tabTransition(slide: Boolean): ContentTransform =
    if (slide) {
        (fadeIn() + slideInHorizontally { it / 12 }) togetherWith (fadeOut() + slideOutHorizontally { -it / 12 })
    } else {
        EnterTransition.None togetherWith ExitTransition.None
    }

@Suppress("DEPRECATION") // Legacy navigation-bar colour fallback is retained for older Android versions.
@Composable
fun LinksApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val prefs = remember { context.getSharedPreferences("links_app", 0) }

    var language by remember { mutableStateOf(prefs.getString("language", "en") ?: "en") }
    val strings = remember(language) { getAppStrings(language) }

    var services by remember { mutableStateOf(LinksRepository.loadServices(prefs)) }
    var serviceCategories by remember { mutableStateOf(LinksRepository.loadCategories(prefs)) }
    var categoryManagerOpen by remember { mutableStateOf(false) }
    var categoryEditorOpen by remember { mutableStateOf(false) }
    var categoryEditing by remember { mutableStateOf<ServiceCategory?>(null) }
    var categoryDraft by remember { mutableStateOf(serviceCategories) }
    var shortcuts by remember { mutableStateOf(LinksRepository.loadShortcuts(prefs)) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("All") }
    var sort by remember { mutableStateOf("Custom order") }
    var searchAppsQuery by remember { mutableStateOf("") }
    var tab by remember { mutableIntStateOf(0) }
    var editingService by remember { mutableStateOf<ServiceEntry?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ServiceEntry?>(null) }
    var sortMenuOpen by remember { mutableStateOf(false) }
    var darkMode by remember { mutableStateOf(prefs.getString("theme", "Dark") ?: "Dark") }
    var compact by remember { mutableStateOf(prefs.getBoolean("compact", true)) }
    var colorLinks by remember { mutableStateOf(prefs.getBoolean("colorLinks", true)) }
    var dynamicColor by remember { mutableStateOf(prefs.getBoolean("dynamicColor", false)) }
    var slideAnimation by remember { mutableStateOf(prefs.getBoolean("slideAnimation", false)) }
    var hideNavigationBar by remember { mutableStateOf(prefs.getBoolean("hideNavigationBar", false)) }
    var navigationBarHidden by remember { mutableStateOf(false) }

    LaunchedEffect(hideNavigationBar) {
        if (!hideNavigationBar) navigationBarHidden = false
    }

    // Reorder state for Services and Apps tabs
    var reorderServices by remember { mutableStateOf(false) }
    var reorderApps by remember { mutableStateOf(false) }

    // App customization dialog state
    var editingShortcut by remember { mutableStateOf<AppShortcut?>(null) }
    var appPickerOpen by remember { mutableStateOf(false) }

    // Background loaded installed app list
    var installedApps by remember { mutableStateOf<List<AppShortcut>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(false) }

    fun loadInstalledAppsAsync() {
        if (installedApps.isNotEmpty() || isLoadingApps) return
        isLoadingApps = true
        scope.launch(Dispatchers.Default) {
            val pm = context.packageManager
            val list = runCatching {
                // One query for launchable apps instead of a per-package launch-intent lookup
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                pm.queryIntentActivities(intent, 0)
                    .asSequence()
                    .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                    .distinctBy { it.first }
                    .map { AppShortcut(it.first, it.second) }
                    .sortedBy { it.label.lowercase() }
                    .toList()
            }.getOrDefault(emptyList())
            withContext(Dispatchers.Main) {
                installedApps = list
                isLoadingApps = false
            }
        }
    }

    // Lazy prefetch: wait until the first frames are drawn, then load the installed-app
    // list in the background so the picker opens instantly. Also loads on demand.
    LaunchedEffect(Unit) {
        delay(1200)
        loadInstalledAppsAsync()
    }
    LaunchedEffect(tab) {
        if (tab == 1) loadInstalledAppsAsync()
    }
    val installedByPackage = remember(installedApps) { installedApps.associateBy { it.packageName } }

    fun saveServices(v: List<ServiceEntry>) {
        services = v
        LinksRepository.saveServices(prefs, v)
    }

    fun saveShortcuts(v: List<AppShortcut>) {
        shortcuts = v
        LinksRepository.saveShortcuts(prefs, v)
    }

    fun openUrl(raw: String) {
        val u = if (raw.startsWith("http://") || raw.startsWith("https://")) raw else "http://$raw"
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
        }.onFailure {
            scope.launch { snackbarHostState.showSnackbar(strings.unableToOpenUrl + raw) }
        }
    }

    val filteredServices = remember(services, category, query, sort, serviceCategories, language, strings) { services.filter {
        (category == "All" || it.category == category) &&
        (query.isBlank() || listOf(it.name, it.description, it.category, serviceCategories.firstOrNull { c -> c.id == it.category }?.label(language == "pl").orEmpty()).any { v -> v.contains(query, true) })
    }.let { l ->
        when (sort) {
            "Name A–Z" -> l.sortedBy { it.name.lowercase() }
            "Name Z–A" -> l.sortedByDescending { it.name.lowercase() }
            "Category" -> l.sortedWith(compareBy<ServiceEntry> { serviceCategories.firstOrNull { c -> c.id == it.category }?.label(language == "pl") ?: strings.formatCategory(it.category) }.thenBy { it.name })
            "Newest" -> l.sortedByDescending { it.created }
            "Oldest" -> l.sortedBy { it.created }
            else -> l
        }
    } }

    val isDark = darkMode == "Dark" || darkMode == "Navy" || (darkMode == "System" && isSystemInDarkTheme())

    // Keep the gesture handle legible in both app themes without adding a
    // background behind the system navigation area.
    val activity = context as? ComponentActivity
    SideEffect {
        activity?.window?.let { window ->
            window.navigationBarColor = android.graphics.Color.TRANSPARENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                window.isNavigationBarContrastEnforced = false
                window.navigationBarDividerColor = android.graphics.Color.TRANSPARENT
            }
            WindowCompat.getInsetsController(window, window.decorView)
                .isAppearanceLightNavigationBars = !isDark
        }
    }

    // Whole app and all dialogs wrapped in LinksTheme so dark mode is fully inherited
    LinksTheme(darkMode = darkMode, dynamicColor = dynamicColor) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = { tabTransition(slideAnimation) },
                    label = "tabHeaderTransition"
                ) { targetTab ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 8.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = when (targetTab) { 0 -> strings.tabLinks; 1 -> strings.tabApps; else -> strings.tabSettings },
                                    style = MaterialTheme.typography.headlineMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = when (targetTab) {
                                        0 -> strings.headerSubtitleLinks
                                        1 -> strings.headerSubtitleApps
                                        else -> strings.headerSubtitleSettings
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            // Top bar actions
                            if (targetTab == 0) {
                                FilledIconButton(
                                    onClick = { editingService = null; editorOpen = true },
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                ) {
                                    Icon(Icons.Default.Add, strings.addService)
                                }
                            }

                            if (targetTab == 1) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { reorderApps = !reorderApps }
                                    ) {
                                        Icon(
                                            imageVector = if (reorderApps) Icons.Default.Done else Icons.Default.SwapVert,
                                            contentDescription = if (reorderApps) strings.done else strings.reorderApps,
                                            tint = if (reorderApps) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilledIconButton(
                                        onClick = {
                                            loadInstalledAppsAsync()
                                            appPickerOpen = true
                                        },
                                        shape = CircleShape,
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    ) {
                                        Icon(Icons.Default.Add, strings.addAppShortcut)
                                    }
                                }
                            }
                        }

                        if (targetTab == 1) {
                            Spacer(Modifier.height(14.dp))
                            SearchField(
                                value = searchAppsQuery,
                                onValueChange = { searchAppsQuery = it },
                                placeholder = strings.searchServicesPlaceholder,
                                leadingIcon = Icons.Default.Search
                            )
                        }

                        if (targetTab == 0) {
                            Spacer(Modifier.height(14.dp))
                            // Restored original clean Search services bar style without extra tinting
                            SearchField(
                                value = query,
                                onValueChange = { query = it },
                                placeholder = strings.searchServicesPlaceholder,
                                leadingIcon = Icons.Default.Search
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Box {
                                    val currentSortLabel = when (sort) {
                                        "Name A–Z" -> strings.sortNameAZ
                                        "Name Z–A" -> strings.sortNameZA
                                        "Category" -> strings.sortCategory
                                        "Newest" -> strings.sortNewest
                                        "Oldest" -> strings.sortOldest
                                        else -> strings.sortCustomOrder
                                    }
                                    OutlinedButton(
                                        onClick = { sortMenuOpen = true },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                                    ) {
                                        Icon(Icons.Default.Tune, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(currentSortLabel)
                                        Icon(Icons.Default.ArrowDropDown, null)
                                    }
                                    DropdownMenu(
                                        expanded = sortMenuOpen,
                                        onDismissRequest = { sortMenuOpen = false },
                                        modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                    ) {
                                        listOf(
                                            "Custom order" to strings.sortCustomOrder,
                                            "Name A–Z" to strings.sortNameAZ,
                                            "Name Z–A" to strings.sortNameZA,
                                            "Category" to strings.sortCategory,
                                            "Newest" to strings.sortNewest,
                                            "Oldest" to strings.sortOldest
                                        ).forEach { (key, label) ->
                                            DropdownMenuItem(
                                                text = { Text(label, color = MaterialTheme.colorScheme.onSurface) },
                                                onClick = { sort = key; sortMenuOpen = false }
                                            )
                                        }
                                    }
                                }

                                // Minimal reorder button for services (icon only)
                                IconButton(
                                    onClick = {
                                        reorderServices = !reorderServices
                                        if (reorderServices) {
                                            sort = "Custom order"
                                            category = "All"
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (reorderServices) Icons.Default.Done else Icons.Default.SwapVert,
                                        contentDescription = if (reorderServices) strings.done else strings.reorder,
                                        tint = if (reorderServices) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        ) { padding ->
            // Root Box allows the list content to reach all the way to the bottom of the screen
            // while the FloatingBottomBar overlays directly above it with no solid background!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding())
                    .pointerInput(hideNavigationBar) {
                        if (hideNavigationBar) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var totalY = 0f
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull() ?: continue
                                    if (change.pressed) {
                                        totalY += change.position.y - change.previousPosition.y
                                    } else {
                                        when {
                                            totalY < -50f -> navigationBarHidden = true
                                            totalY > 50f -> navigationBarHidden = false
                                        }
                                        break
                                    }
                                }
                            }
                        }
                    }
            ) {
                AnimatedContent(
                    targetState = tab,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = { tabTransition(slideAnimation) },
                    label = "tabContentTransition"
                ) { targetTab ->
                    when (targetTab) {
                        0 -> Column(Modifier.fillMaxSize()) {
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                (listOf("All") + serviceCategories.map { it.id }.filter { c -> services.any { it.category == c } }).forEach {
                                    FilterChip(
                                        selected = category == it,
                                        onClick = { category = it },
                                        shape = CircleShape,
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ),
                                        leadingIcon = if (category == it) { { Icon(Icons.Default.Check, null, Modifier.size(18.dp)) } } else null,
                                        label = { Text(if (it == "All") strings.categoryAll else serviceCategories.firstOrNull { c -> c.id == it }?.label(language == "pl") ?: strings.formatCategory(it)) }
                                    )
                                }
                            }
                            if (filteredServices.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(strings.noServicesFound, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 14.dp, bottom = if (navigationBarHidden) 32.dp else 106.dp),
                                    verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredServices, key = { it.id }, contentType = { "service" }) { service ->
                                        ServiceCard(
                                            service = service,
                                            compact = compact,
                                            colorLinks = colorLinks,
                                            reorder = reorderServices,
                                            strings = strings,
                                            categoryLabel = serviceCategories.firstOrNull { it.id == service.category }?.label(language == "pl") ?: strings.formatCategory(service.category),
                                            categoryColor = serviceCategories.firstOrNull { it.id == service.category }?.let { parseCategoryColor(it.color) } ?: MaterialTheme.colorScheme.onSurfaceVariant,
                                            onOpen = { openUrl(it) },
                                            onEdit = { editingService = service; editorOpen = true },
                                            onMove = { delta ->
                                                val idx = services.indexOfFirst { it.id == service.id }
                                                val dest = (idx + delta).coerceIn(0, services.lastIndex)
                                                if (idx >= 0 && idx != dest) {
                                                    val m = services.toMutableList()
                                                    val item = m.removeAt(idx)
                                                    m.add(dest, item)
                                                    saveServices(m)
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        1 -> {
                            val pm = context.packageManager
                            val filteredShortcuts = remember(shortcuts, searchAppsQuery, installedByPackage) { if (searchAppsQuery.isBlank()) shortcuts
                            else shortcuts.filter { sc ->
                                val app = installedByPackage[sc.packageName]
                                val label = sc.label.ifBlank { app?.label ?: sc.packageName }
                                label.contains(searchAppsQuery, ignoreCase = true) ||
                                    sc.packageName.contains(searchAppsQuery, ignoreCase = true)
                            } }
                            if (isLoadingApps && shortcuts.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                }
                            } else if (shortcuts.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Default.Apps, null, Modifier.size(52.dp), tint = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.height(8.dp))
                                        Text(strings.noAppShortcuts, style = MaterialTheme.typography.titleLarge)
                                        Text(strings.tapToChooseApp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            } else {
                                LazyColumn(
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = if (navigationBarHidden) 32.dp else 106.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredShortcuts, key = { it.packageName }, contentType = { "app" }) { sc ->
                                        val app = installedByPackage[sc.packageName]
                                        Surface(
                                            shape = RoundedCornerShape(28.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainer
                                        ) {
                                            Row(
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        pm.getLaunchIntentForPackage(sc.packageName)?.let { context.startActivity(it) }
                                                    }
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                AppShortcutIcon(
                                                    packageName = sc.packageName,
                                                    customIconUri = sc.customIconUri,
                                                    presetName = sc.customIconName
                                                )

                                                Spacer(Modifier.width(14.dp))

                                                Column(Modifier.weight(1f)) {
                                                    Text(sc.label.ifBlank { app?.label ?: sc.packageName }, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                                    Text(sc.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }

                                                if (reorderApps) {
                                                    // Reorder buttons: Move up & Move down
                                                    IconButton(onClick = {
                                                        val idx = shortcuts.indexOfFirst { it.packageName == sc.packageName }
                                                        if (idx > 0) {
                                                            val m = shortcuts.toMutableList()
                                                            val item = m.removeAt(idx)
                                                            m.add(idx - 1, item)
                                                            saveShortcuts(m)
                                                        }
                                                    }, modifier = Modifier.size(34.dp)) {
                                                        Icon(Icons.Default.KeyboardArrowUp, strings.moveUp, tint = MaterialTheme.colorScheme.primary)
                                                    }
                                                    IconButton(onClick = {
                                                        val idx = shortcuts.indexOfFirst { it.packageName == sc.packageName }
                                                        if (idx in 0 until shortcuts.lastIndex) {
                                                            val m = shortcuts.toMutableList()
                                                            val item = m.removeAt(idx)
                                                            m.add(idx + 1, item)
                                                            saveShortcuts(m)
                                                        }
                                                    }, modifier = Modifier.size(34.dp)) {
                                                        Icon(Icons.Default.KeyboardArrowDown, strings.moveDown, tint = MaterialTheme.colorScheme.primary)
                                                    }
                                                } else {
                                                    IconButton(onClick = { editingShortcut = sc }, modifier = Modifier.size(34.dp)) {
                                                        Icon(Icons.Default.Edit, strings.edit, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = if (navigationBarHidden) 32.dp else 106.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Language Selection Card
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    Text(
                                        text = strings.languageSectionTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    val languageOptions = listOf(
                                        "en" to strings.languageEnglishName,
                                        "pl" to strings.languagePolishName
                                    )
                                    languageOptions.forEach { (key, label) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    language = key
                                                    prefs.edit().putString("language", key).apply()
                                                }
                                                .padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = language == key,
                                                onClick = {
                                                    language = key
                                                    prefs.edit().putString("language", key).apply()
                                                },
                                                colors = RadioButtonDefaults.colors(
                                                    selectedColor = MaterialTheme.colorScheme.primary
                                                ),
                                                modifier = Modifier.size(36.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            // Appearance Card with compact spacing and updated descriptive labels
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                                    Text(
                                        text = strings.appearanceSectionTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                        SettingSwitch(strings.dynamicColorTitle, strings.dynamicColorSubtitle, dynamicColor) {
                                            dynamicColor = it
                                            prefs.edit().putBoolean("dynamicColor", it).apply()
                                        }
                                    }
                                    val themeOptions = listOf(
                                        "System" to strings.themeFollowSystem,
                                        "Light" to strings.themeLight,
                                        "Dark" to strings.themeDark,
                                        "Navy" to strings.themeNavy
                                    )
                                    themeOptions.forEach { (key, label) ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    darkMode = key
                                                    prefs.edit().putString("theme", key).apply()
                                                }
                                                .padding(vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = darkMode == key,
                                                onClick = {
                                                    darkMode = key
                                                    prefs.edit().putString("theme", key).apply()
                                                },
                                                colors = RadioButtonDefaults.colors(
                                                    selectedColor = MaterialTheme.colorScheme.primary
                                                ),
                                                modifier = Modifier.size(36.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    SettingSwitch(strings.tabAnimationTitle, strings.tabAnimationSubtitle, slideAnimation) {
                                        slideAnimation = it
                                        prefs.edit().putBoolean("slideAnimation", it).apply()
                                    }
                                    SettingSwitch(strings.hideNavigationBarTitle, strings.hideNavigationBarSubtitle, hideNavigationBar) {
                                        hideNavigationBar = it
                                        navigationBarHidden = false
                                        prefs.edit().putBoolean("hideNavigationBar", it).apply()
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(strings.serviceListSectionTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    SettingSwitch(strings.compactCardsTitle, strings.compactCardsSubtitle, compact) {
                                        compact = it
                                        prefs.edit().putBoolean("compact", it).apply()
                                    }
                                    SettingSwitch(strings.colorLinksTitle, strings.colorLinksSubtitle, colorLinks) {
                                        colorLinks = it
                                        prefs.edit().putBoolean("colorLinks", it).apply()
                                    }
                                    if (colorLinks) {
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            LinkLegend(strings.pillTailscale, LinkTail)
                                            LinkLegend(strings.pillCloudflare, LinkCloud)
                                            LinkLegend(strings.pillLan, LinkLan)
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                            .clickable { categoryDraft = serviceCategories; categoryManagerOpen = true }
                                            .padding(vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(Modifier.weight(1f)) {
                                            Text(strings.manageCategories, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
                                            Text(strings.manageCategoriesSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(strings.backupSectionTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    Spacer(Modifier.height(4.dp))
                                    Text(strings.backupSubtitle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(10.dp))
                                    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
                                        if (uri != null) runCatching {
                                            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                                                it.write(
                                                LinksRepository.exportBackupJson(
                                                    services,
                                                    shortcuts,
                                                    serviceCategories,
                                                    BackupSettings(
                                                        language = language,
                                                        theme = darkMode,
                                                        compact = compact,
                                                        colorLinks = colorLinks,
                                                        slideAnimation = slideAnimation,
                                                        dynamicColor = dynamicColor,
                                                        hideNavigationBar = hideNavigationBar
                                                    )
                                                )
                                            )
                                            }
                                        }.onSuccess {
                                            scope.launch { snackbarHostState.showSnackbar(strings.backupExportSuccess) }
                                        }.onFailure {
                                            scope.launch { snackbarHostState.showSnackbar(strings.backupExportFailed + it.localizedMessage) }
                                        }
                                    }
                                    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                                        if (uri != null) runCatching {
                                            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText() ?: error(strings.couldNotReadFile)
                                            val backupResult = LinksRepository.importBackupJson(raw, java.io.File(context.filesDir, "custom_app_icons"))
                                            if (backupResult.services.isNotEmpty()) {
                                                saveServices(backupResult.services)
                                            }
                                            if (backupResult.shortcuts.isNotEmpty()) {
                                                saveShortcuts(backupResult.shortcuts)
                                            }
                                            if (backupResult.categories.isNotEmpty()) {
                                                val cats = backupResult.categories
                                                serviceCategories = cats
                                                categoryDraft = cats
                                                LinksRepository.saveCategories(prefs, cats)
                                                if (category != "All" && cats.none { it.id == category }) category = "All"
                                            }
                                            backupResult.settings?.let { st ->
                                                val ed = prefs.edit()
                                                st.language?.takeIf { it.isNotBlank() }?.let { language = it; ed.putString("language", it) }
                                                st.theme?.takeIf { it in listOf("System", "Light", "Dark", "Navy") }?.let { darkMode = it; ed.putString("theme", it) }
                                                st.compact?.let { compact = it; ed.putBoolean("compact", it) }
                                                st.colorLinks?.let { colorLinks = it; ed.putBoolean("colorLinks", it) }
                                                st.dynamicColor?.let { dynamicColor = it; ed.putBoolean("dynamicColor", it) }
                                                st.slideAnimation?.let { slideAnimation = it; ed.putBoolean("slideAnimation", it) }
                                                st.hideNavigationBar?.let {
                                                    hideNavigationBar = it
                                                    navigationBarHidden = false
                                                    ed.putBoolean("hideNavigationBar", it)
                                                }
                                                ed.apply()
                                            }
                                            backupResult
                                        }.onSuccess { result ->
                                            val msg = if (result.categories.isNotEmpty() || result.settings != null) {
                                                strings.backupImportSuccessFull.format(result.services.size, result.shortcuts.size, result.categories.size)
                                            } else if (result.shortcuts.isNotEmpty()) {
                                                strings.backupImportSuccessWithShortcuts.format(result.services.size, result.shortcuts.size)
                                            } else {
                                                strings.backupImportSuccess.format(result.services.size)
                                            }
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        }.onFailure {
                                            scope.launch { snackbarHostState.showSnackbar(strings.backupImportFailed + it.localizedMessage) }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { export.launch("links-backup.json") },
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                                        ) {
                                            Icon(Icons.Default.FileDownload, null)
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.exportButton)
                                        }
                                        OutlinedButton(
                                            onClick = { import.launch(arrayOf("application/json", "text/plain", "*/*")) },
                                            shape = CircleShape,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                                        ) {
                                            Icon(Icons.Default.FileUpload, null)
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.importButton)
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(strings.backupFormatNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer
                            ) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(strings.aboutSectionTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                    Spacer(Modifier.height(4.dp))
                                    Text("${services.size} ${strings.servicesCountWord} · ${shortcuts.size} ${strings.appShortcutsCountWord}", color = MaterialTheme.colorScheme.onSurface)
                                    Spacer(Modifier.height(6.dp))
                                    Text(strings.aboutDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(12.dp))
                                    OutlinedButton(
                                        onClick = { openUrl("https://buymeacoffee.com/billyj") },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, Color(0xFFFFDD00)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = Color(0xFFFFDD00).copy(alpha = 0.10f),
                                            contentColor = Color(0xFFB8860B)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(strings.buyMeACoffee, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating bar overlays on top of the list with no solid background underneath
                // HomeBills-style slide-under animation: the bar moves below the screen
                // while the scrollable content reclaims its bottom spacing.
                val navigationBarOffset by animateDpAsState(
                    targetValue = if (navigationBarHidden) 96.dp else 0.dp,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    label = "floating-nav-under-slide"
                )
                FloatingBottomBar(
                    currentTab = tab,
                    onTabSelected = { tab = it },
                    isDark = isDark,
                    labelLinks = strings.tabLinks,
                    labelApps = strings.tabApps,
                    labelSettings = strings.tabSettings,
                    bottomPadding = if (hideNavigationBar) 32.dp else 32.dp,
                    modifier = Modifier.align(Alignment.BottomCenter).offset(y = navigationBarOffset)
                )
            }
        }

        // Dialogs placed directly inside LinksTheme so they inherit the active theme
        if (editorOpen) {
            ServiceEditorDialog(
                existing = editingService,
                darkMode = darkMode,
                strings = strings,
                categories = serviceCategories,
                onDismiss = { editorOpen = false },
                onDelete = { deleteTarget = editingService; editorOpen = false },
                onSave = { entry ->
                    saveServices(if (editingService == null) services + entry else services.map { if (it.id == entry.id) entry else it })
                    editorOpen = false
                }
            )
        }

        if (categoryManagerOpen) {
            CategoryManagerDialog(
                categories = categoryDraft,
                strings = strings,
                onDismiss = { categoryManagerOpen = false },
                onEditCategory = { selected, current ->
                    categoryDraft = current
                    categoryEditing = selected
                    categoryManagerOpen = false
                    categoryEditorOpen = true
                },
                onSave = { updated ->
                    val validIds = updated.map { it.id }.toSet()
                    val fallbackId = updated.firstOrNull { it.id == "Other" }?.id ?: updated.firstOrNull()?.id ?: "Other"
                    saveServices(services.map { if (it.category !in validIds) it.copy(category = fallbackId) else it })
                    serviceCategories = updated
                    categoryDraft = updated
                    LinksRepository.saveCategories(prefs, updated)
                    if (category !in validIds && category != "All") category = "All"
                    categoryManagerOpen = false
                }
            )
        }

        if (categoryEditorOpen) {
            CategoryEditorDialog(
                category = categoryEditing,
                strings = strings,
                onDismiss = {
                    categoryEditorOpen = false
                    categoryManagerOpen = true
                },
                onSave = { updated ->
                    categoryDraft = if (categoryEditing == null) categoryDraft + updated
                        else categoryDraft.map { if (it.id == updated.id) updated else it }
                    categoryEditorOpen = false
                    categoryManagerOpen = true
                }
            )
        }

        // App shortcut customizer dialog
        editingShortcut?.let { sc ->
            AppCustomizerDialog(
                shortcut = sc,
                darkMode = darkMode,
                strings = strings,
                onDismiss = { editingShortcut = null },
                onDelete = { saveShortcuts(shortcuts.filterNot { it.packageName == sc.packageName }); editingShortcut = null },
                onSave = { updated ->
                    saveShortcuts(shortcuts.map { if (it.packageName == updated.packageName) updated else it })
                    editingShortcut = null
                }
            )
        }

        deleteTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(28.dp),
                title = { Text(strings.deleteServiceConfirmTitle.format(target.name), color = MaterialTheme.colorScheme.onSurface) },
                text = { Text(strings.deleteServiceConfirmText, color = MaterialTheme.colorScheme.onSurfaceVariant) },
                confirmButton = {
                    Button(
                        onClick = {
                            saveServices(services.filterNot { it.id == target.id })
                            deleteTarget = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) { Text(strings.delete) }
                },
                dismissButton = {
                    OutlinedTextButton(
                        onClick = { deleteTarget = null },
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ) { Text(strings.cancel) }
                }
            )
        }

        if (appPickerOpen) {
            var appQuery by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { appPickerOpen = false },
                properties = DialogProperties(usePlatformDefaultWidth = false),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurface,
                shape = RoundedCornerShape(28.dp),
                title = { Text(strings.addAppShortcut, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) },
                text = {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 540.dp)
                    ) {
                        SearchField(
                            value = appQuery,
                            onValueChange = { appQuery = it },
                            placeholder = strings.searchInstalledApps,
                            leadingIcon = Icons.Default.Search
                        )
                        Spacer(Modifier.height(8.dp))
                        if (isLoadingApps) {
                            Box(Modifier.fillMaxWidth().height(100.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            LazyColumn {
                                items(
                                    installedApps.filter { it.label.contains(appQuery, true) || it.packageName.contains(appQuery, true) }.take(150),
                                    key = { it.packageName }
                                ) { app ->
                                    TextButton(
                                        onClick = {
                                            saveShortcuts((shortcuts.filterNot { it.packageName == app.packageName }) + app)
                                            appPickerOpen = false
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
                                    ) {
                                        Text(app.label, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                        Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    OutlinedTextButton(
                        onClick = { appPickerOpen = false },
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ) { Text(strings.close) }
                }
            )
        }
    }
}

@Composable
private fun SettingSwitch(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            thumbContent = if (checked) {
                { Icon(Icons.Default.Check, null, Modifier.size(SwitchDefaults.IconSize)) }
            } else null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedIconColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                uncheckedBorderColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

@Composable
private fun LinkLegend(label: String, color: Color) {
    Surface(
        color = color,
        shape = CircleShape
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            color = PillText,
            fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.labelMedium
        )
    }
}
