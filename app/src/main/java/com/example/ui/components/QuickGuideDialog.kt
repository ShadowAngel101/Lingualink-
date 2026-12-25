package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun QuickGuideDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.HelpOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("How to Use LinguaLink") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Quick simple steps to get started:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                GuideStepRow(
                    number = "1",
                    icon = Icons.Outlined.Public,
                    title = "Share & Explore the Feed",
                    description = "Post thoughts, stories, photos, or art for free. Switch between For You, Worldwide, My Location, and Saved."
                )
                GuideStepRow(
                    number = "2",
                    icon = Icons.Outlined.Repeat,
                    title = "Like, Repost, Bookmark & Share",
                    description = "Tap the heart to like, arrows to repost to the feed, bookmark to save into your Profile Library, or share anywhere."
                )
                GuideStepRow(
                    number = "3",
                    icon = Icons.Outlined.GroupAdd,
                    title = "Add Friends & Start Chats",
                    description = "Open Discover to add friends, save profiles, connect on social media, or start encrypted 1-on-1 DMs and shared rooms."
                )
                GuideStepRow(
                    number = "4",
                    icon = Icons.Outlined.Translate,
                    title = "Translate & Practice",
                    description = "Use instant chat translation, voice pronunciation coaching, quizzes, and free study video rooms in the Learn tab."
                )
                GuideStepRow(
                    number = "5",
                    icon = Icons.Outlined.BookmarkBorder,
                    title = "Manage Your Library & Account",
                    description = "Open Profile to view saved posts, saved profiles, friends, linked social accounts, and your encrypted recovery vault."
                )

                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Disclaimer & Important Notes",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "• LinguaLink is designed for friendly language exchange, learning, and creative sharing. AI translations and coaching are assistive tools and may occasionally be imperfect.\n" +
                                "• Explicit or adult content is strictly prohibited. Reported or detected violations trigger an automatic 1-week ban.\n" +
                                "• 1-on-1 direct messages are end-to-end encrypted on your device. Recovery vaults and saved libraries are private to your account.\n" +
                                "• Connected social media links are user-provided and open external apps or websites outside LinguaLink.\n" +
                                "• If LinguaLink itself is ever sold or transferred to a new owner, data remaining in the app may transfer to the buyer to keep running the service. You can delete your account data anytime in Profile.\n" +
                                "• Core features, photos, art, and study video rooms are 100% free & ad-free. Optional LinguaLink Plus ($4.99/mo via Google Play) unlocks video posting.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("quick_guide_got_it_button")
            ) {
                Text("Got It")
            }
        }
    )
}

@Composable
private fun GuideStepRow(
    number: String,
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer)
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
