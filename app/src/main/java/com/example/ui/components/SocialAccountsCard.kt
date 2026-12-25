package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.util.SocialPlatform
import com.example.util.formatSocialHandlePreview
import com.example.util.normalizeSocialUrl
import com.example.util.openSafeExternalSocialUrl

@Composable
fun SocialAccountsCard(
    socialLinks: Map<String, String>,
    showSocialLinksPublic: Boolean,
    onUpdateSocialLinks: (Map<String, String>, Boolean) -> Unit,
    onStatusMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var editingPlatform by remember { mutableStateOf<SocialPlatform?>(null) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Connected Social Accounts", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Link your other profiles so friends can connect with you.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Show on Discover profile", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Let other learners open your linked profiles",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = showSocialLinksPublic,
                    onCheckedChange = { enabled -> onUpdateSocialLinks(socialLinks, enabled) },
                    modifier = Modifier.testTag("show_social_links_switch")
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            SocialPlatform.entries.forEach { platform ->
                val url = socialLinks[platform.key].orEmpty()
                val connected = url.isNotBlank()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = platform.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (connected) formatSocialHandlePreview(platform, url) else "Not connected",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (connected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (connected) {
                        IconButton(
                            onClick = {
                                if (!openSafeExternalSocialUrl(context, url)) {
                                    onStatusMessage("Could not open ${platform.label} link.")
                                }
                            },
                            modifier = Modifier.testTag("open_social_${platform.key}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInNew,
                                contentDescription = "Open ${platform.label}",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText(platform.label, url))
                                onStatusMessage("${platform.label} link copied!")
                            },
                            modifier = Modifier.testTag("copy_social_${platform.key}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Copy ${platform.label} link",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { editingPlatform = platform },
                            modifier = Modifier.testTag("edit_social_${platform.key}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit ${platform.label}",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val updated = socialLinks - platform.key
                                onUpdateSocialLinks(updated, showSocialLinksPublic)
                            },
                            modifier = Modifier.testTag("remove_social_${platform.key}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Disconnect ${platform.label}",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        TextButton(
                            onClick = { editingPlatform = platform },
                            modifier = Modifier.testTag("connect_social_${platform.key}")
                        ) {
                            Text("Connect")
                        }
                    }
                }
            }
        }
    }

    editingPlatform?.let { platform ->
        var input by remember(platform) { mutableStateOf(socialLinks[platform.key].orEmpty()) }
        var error by remember(platform) { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingPlatform = null },
            icon = { Icon(Icons.Outlined.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            title = { Text("Connect ${platform.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter your username or full ${platform.label} https:// link.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = input,
                        onValueChange = {
                            input = it
                            error = null
                        },
                        label = { Text(platform.placeholder) },
                        singleLine = true,
                        isError = error != null,
                        supportingText = error?.let { { Text(it) } },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("social_link_input_${platform.key}")
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Links are verified to use ${platform.allowedHosts.first()} over HTTPS only.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val normalized = normalizeSocialUrl(platform, input)
                        if (normalized == null) {
                            error = "Please enter a valid ${platform.label} handle or HTTPS link."
                        } else {
                            onUpdateSocialLinks(socialLinks + (platform.key to normalized), showSocialLinksPublic)
                            editingPlatform = null
                        }
                    },
                    modifier = Modifier.testTag("save_social_link_button")
                ) {
                    Text("Save Link")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPlatform = null }) { Text("Cancel") }
            }
        )
    }
}
