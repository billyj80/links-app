package com.home.servicelinks.ui.components

import com.home.servicelinks.ui.theme.AppFieldShape

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.home.servicelinks.model.CategoryPalette
import com.home.servicelinks.model.ServiceCategory
import com.home.servicelinks.ui.i18n.AppStrings

@Composable
fun CategoryManagerDialog(
    categories: List<ServiceCategory>,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onEditCategory: (ServiceCategory?, List<ServiceCategory>) -> Unit,
    onSave: (List<ServiceCategory>) -> Unit
) {
    var working by remember(categories) { mutableStateOf(categories) }
    var deleteTarget by remember { mutableStateOf<ServiceCategory?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(strings.manageCategories, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 560.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.categoriesTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    FilledTonalButton(onClick = { onEditCategory(null, working) }) {
                        Icon(Icons.Default.Add, null, Modifier.size(18.dp)); Spacer(Modifier.width(5.dp))
                        Text(strings.add)
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.weight(1f, fill = false), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(working, key = { it.id }) { category ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest).padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(14.dp).clip(CircleShape).background(parseCategoryColor(category.color)))
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(category.nameEn, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text(category.namePl, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { onEditCategory(category, working) }) { Icon(Icons.Default.Edit, strings.edit, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                            IconButton(onClick = { deleteTarget = category }, enabled = working.size > 1) { Icon(Icons.Default.Delete, strings.delete, tint = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(working) }, shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
            ) { Text(strings.done) }
        },
        dismissButton = {
            OutlinedTextButton(onClick = onDismiss, contentColor = MaterialTheme.colorScheme.onSurfaceVariant) {
                Text(strings.cancel)
            }
        }
    )

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(strings.deleteCategoryTitle) },
            text = { Text(strings.deleteCategoryText) },
            confirmButton = {
                OutlinedTextButton(onClick = { working = working.filterNot { it.id == target.id }; deleteTarget = null }, contentColor = MaterialTheme.colorScheme.error) {
                    Text(strings.delete, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { OutlinedTextButton(onClick = { deleteTarget = null }) { Text(strings.cancel) } }
        )
    }
}

@Composable
fun CategoryEditorDialog(
    category: ServiceCategory?,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onSave: (ServiceCategory) -> Unit
) {
    var nameEn by remember(category?.id) { mutableStateOf(category?.nameEn.orEmpty()) }
    var namePl by remember(category?.id) { mutableStateOf(category?.namePl.orEmpty()) }
    var selectedColor by remember(category?.id) { mutableStateOf(category?.color ?: CategoryPalette.first()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
        shape = RoundedCornerShape(28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = {
            Text(
                if (category == null) { strings.newCategory }
                else { strings.editCategory },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(Modifier.fillMaxWidth()) {
                OutlinedTextField(nameEn, { nameEn = it }, label = { Text(strings.englishNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = AppFieldShape)
                Spacer(Modifier.height(7.dp))
                OutlinedTextField(namePl, { namePl = it }, label = { Text(strings.polishNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = AppFieldShape)
                Spacer(Modifier.height(10.dp))
                Text(strings.colourLabel, style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CategoryPalette.take(6).forEach { color -> ColorChoice(color, selectedColor == color) { selectedColor = color } }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CategoryPalette.drop(6).take(6).forEach { color -> ColorChoice(color, selectedColor == color) { selectedColor = color } }
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    CategoryPalette.drop(12).forEach { color -> ColorChoice(color, selectedColor == color) { selectedColor = color } }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val en = nameEn.trim(); val pl = namePl.trim()
                    if (en.isNotBlank() && pl.isNotBlank()) {
                        onSave(ServiceCategory(category?.id ?: "custom_${java.util.UUID.randomUUID()}", en, pl, selectedColor))
                    }
                },
                enabled = nameEn.isNotBlank() && namePl.isNotBlank(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentColor = MaterialTheme.colorScheme.onSecondaryContainer)
            ) { Text(strings.save) }
        },
        dismissButton = {
            OutlinedTextButton(onClick = onDismiss, contentColor = MaterialTheme.colorScheme.onSurfaceVariant) {
                Text(strings.cancel)
            }
        }
    )
}

@Composable
private fun ColorChoice(hex: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).background(parseCategoryColor(hex)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) Text("✓", color = Color(0xFF101827), fontWeight = FontWeight.Black)
    }
}

fun parseCategoryColor(value: String): Color = runCatching { Color(android.graphics.Color.parseColor(value)) }.getOrDefault(Color(0xFF38BDF8))
