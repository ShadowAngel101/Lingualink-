package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LanguageCategory
import com.example.data.SUPPORTED_LANGUAGES

@Composable
fun LanguagePickerDialog(
    selectedLanguage: String,
    includeEnglish: Boolean = true,
    onlyAncient: Boolean = false,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember(onlyAncient) {
        mutableStateOf<LanguageCategory?>(if (onlyAncient) LanguageCategory.ANCIENT_DEAD else null)
    }

    val trimmedQuery = query.trim()
    val pool = remember(includeEnglish, onlyAncient) {
        SUPPORTED_LANGUAGES.filter {
            (if (onlyAncient) it.category == LanguageCategory.ANCIENT_DEAD else true) &&
                (includeEnglish || it.name != "English")
        }
    }
    val filtered = remember(pool, trimmedQuery, selectedCategory) {
        pool.filter { lang ->
            val catOk = selectedCategory == null || lang.category == selectedCategory
            val queryOk = trimmedQuery.isBlank() ||
                lang.name.contains(trimmedQuery, ignoreCase = true) ||
                lang.nativeLabel.contains(trimmedQuery, ignoreCase = true) ||
                lang.scriptName.contains(trimmedQuery, ignoreCase = true) ||
                lang.code.equals(trimmedQuery, ignoreCase = true)
            catOk && queryOk
        }
    }
    val hasExactMatch = remember(trimmedQuery, filtered) {
        trimmedQuery.isNotEmpty() && filtered.any { it.name.equals(trimmedQuery, ignoreCase = true) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Language,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(if (onlyAncient) "Ancient & Lost Languages" else "Choose Any Language")
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (onlyAncient) {
                        "Pick an ancient, classical, or dead script—or type a lost language to study & verify."
                    } else {
                        "Browse by category (${SUPPORTED_LANGUAGES.size} languages), or type any language on Earth."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!onlyAncient) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = selectedCategory == null,
                                onClick = { selectedCategory = null },
                                label = { Text("All (${pool.size})") },
                                modifier = Modifier.testTag("lang_cat_all")
                            )
                        }
                        items(LanguageCategory.entries) { cat ->
                            val count = pool.count { it.category == cat }
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text("${cat.label} ($count)") },
                                modifier = Modifier.testTag("lang_cat_${cat.name.lowercase()}")
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { if (it.length <= 40) query = it },
                    placeholder = {
                        Text(if (onlyAncient) "Search Cuneiform, Maya, Norse…" else "Search or type any language…")
                    },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("language_picker_search_input")
                )

                if (trimmedQuery.isNotEmpty() && !hasExactMatch) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelect(trimmedQuery)
                                onDismiss()
                            }
                            .testTag("language_picker_use_custom")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Use custom: \"$trimmedQuery\"",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                ) {
                    items(filtered, key = { it.name }) { lang ->
                        val isSelected = lang.name.equals(selectedLanguage, ignoreCase = true)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    onSelect(lang.name)
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = lang.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    if (!onlyAncient && selectedCategory == null) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = when (lang.category) {
                                                LanguageCategory.COMMON -> MaterialTheme.colorScheme.secondaryContainer
                                                LanguageCategory.LESS_SPOKEN -> MaterialTheme.colorScheme.primaryContainer
                                                LanguageCategory.ANCIENT_DEAD -> MaterialTheme.colorScheme.tertiaryContainer
                                            }
                                        ) {
                                            Text(
                                                text = lang.category.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${lang.scriptName} • ${lang.nativeLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
